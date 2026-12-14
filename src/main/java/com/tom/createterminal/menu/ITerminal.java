package com.tom.createterminal.menu;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.tom.createterminal.behaviour.ContraptionWorld;
import com.tom.createterminal.mixin.CraftingTerminalBlockEntityAccessor;
import com.tom.createterminal.mixin.StorageTerminalBlockEntityAccessor;
import com.tom.storagemod.Config;
import com.tom.storagemod.inventory.IInventoryAccess.IInventoryChangeTracker;
import com.tom.storagemod.inventory.StoredItemStack;
import com.tom.storagemod.inventory.TerminalItemStack;
import com.tom.storagemod.util.Util;
import com.tom.storagemod.util.WorldStates;

public interface ITerminal extends MenuProvider {
	StoredItemStack pushStack(StoredItemStack stack);
	StoredItemStack pullStack(StoredItemStack stack, long max);
	void dropItem(ItemStack st);
	void updateServer();
	boolean canInteractWith(Player player, boolean menuCheck);
	Level getLevel0();
	int getChangeCount();

	ContraptionWorld getContraption();

	public static interface ITerminalImpl extends ITerminal {

		/** Every item inventory on the contraption, as Create sees it. */
		default Container getContraptionItems() {
			return getContraption().getContraption().getStorage().getAllItems();
		}

		/** The same inventory through Fabric's transfer API, which Tom's Storage tracks. Cached by Fabric per container. */
		default ContainerStorage getContraptionStorage() {
			Container c = getContraptionItems();
			return c == null ? null : ContainerStorage.of(c, null);
		}

		@Override
		public default void dropItem(ItemStack st) {
			getContraption().popItem(st);
		}

		@Override
		public default void updateServer() {
			StorageTerminalBlockEntityAccessor ac = (StorageTerminalBlockEntityAccessor) this;
			if(ac.isUpdateItems()) {
				Container inv = getContraptionItems();
				ContainerStorage itemHandler = getContraptionStorage();
				if (itemHandler == null)return;
				IInventoryChangeTracker tr = WorldStates.getTracker(itemHandler);
				long ct = tr.getChangeTracker(getLevel0());
				if (ac.getChangeTracker() != ct) {
					ac.setChangeTracker(ct);
					Map<StoredItemStack, TerminalItemStack> items;
					if (Config.get().runMultithreaded) {
						items = tr.streamWrappedStacks(true).map(TerminalItemStack::new)
								.collect(Collectors.groupingBy(Function.identity(), Util.reducingWithCopy(null, TerminalItemStack::merge, TerminalItemStack::new)));
					} else {
						Map<StoredItemStack, TerminalItemStack> map = new HashMap<>();
						tr.streamWrappedStacks(false).map(TerminalItemStack::new)
						.forEach(s -> map.merge(s, s, TerminalItemStack::merge));
						map.replaceAll((k, v) -> new TerminalItemStack(v));
						items = map;
					}
					ac.setItems(items);
					int slots = inv.getContainerSize();
					ac.setSlotCount(Mth.clamp(slots, 0, Short.MAX_VALUE));
					int empty = 0;
					for(int i = 0;i<slots;i++) {
						if(inv.getItem(i).isEmpty())empty++;
					}
					ac.setFreeCount(Mth.clamp(empty, 0, Short.MAX_VALUE));
					ac.setChangeCount(getChangeCount() + 1);
				}
				ac.setUpdateItems(false);
			}
		}

		@Override
		default boolean canInteractWith(Player player, boolean menuCheck) {
			return getContraption().isValid() && player.distanceToSqr(getContraption().getActualPosition()) < 64;
		}

		@Override
		default StoredItemStack pullStack(StoredItemStack stack, long max) {
			ContainerStorage itemHandler = getContraptionStorage();
			if(stack != null && itemHandler != null && max > 0) {
				ItemStack st = stack.getStack();
				try (Transaction tx = Transaction.openOuter()) {
					long pulled = itemHandler.extract(ItemVariant.of(st), max, tx);
					tx.commit();
					if (pulled > 0)return new StoredItemStack(st, pulled);
				}
			}
			return null;
		}

		@Override
		default StoredItemStack pushStack(StoredItemStack stack) {
			ContainerStorage itemHandler = getContraptionStorage();
			if(stack != null && itemHandler != null) {
				long count = stack.getQuantity();
				long inserted;
				try (Transaction tx = Transaction.openOuter()) {
					// Fill existing stacks first, like the original's insertItemStacked
					inserted = StorageUtil.insertStacking(itemHandler.getSlots(), ItemVariant.of(stack.getStack()), count, tx);
					tx.commit();
				}
				if (inserted >= count)return null;
				return new StoredItemStack(stack.getStack(), count - inserted);
			}
			return stack;
		}
	}

	public static interface ICraftingTerminalImpl extends ITerminalImpl {

		@Override
		default void updateServer() {
			ITerminalImpl.super.updateServer();
			((CraftingTerminalBlockEntityAccessor) this).setCraftingCooldown(0);
		}
	}
}
