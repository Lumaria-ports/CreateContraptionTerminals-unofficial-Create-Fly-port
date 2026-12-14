package com.tom.createterminal.test;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.zurrtum.create.api.behaviour.movement.MovementBehaviour;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.glue.SuperGlueEntity;

import com.tom.createterminal.CreateTerminals;
import com.tom.createterminal.behaviour.TerminalBehaviour;
import com.tom.createterminal.menu.ITerminal;
import com.tom.storagemod.Content;
import com.tom.storagemod.api.MultiblockInventoryAPI;
import com.tom.storagemod.block.AbstractStorageTerminalBlock;
import com.tom.storagemod.block.entity.StorageTerminalBlockEntity;
import com.tom.storagemod.inventory.StoredItemStack;
import com.tom.storagemod.menu.CraftingTerminalMenu;
import com.tom.storagemod.menu.StorageTerminalMenu;

public class TerminalTests {

	/** Powers the bearing. Done a few ticks after building, so Tom's Storage has finished loading the placed terminals. */
	public static void startMotor(ServerLevel level, BlockPos pos) {
		level.setBlockAndUpdate(pos, AllBlocks.CREATIVE_MOTOR.defaultBlockState()
				.setValue(BlockStateProperties.FACING, Direction.UP));
	}

	/**
	 * Motor at pos (placed by startMotor), bearing above, then a chest with 20 diamonds, a storage terminal and a crafting terminal
	 * stacked on top and glued together. The bearing assembles them into a contraption.
	 */
	public static void build(ServerLevel level, BlockPos pos) {
		level.setBlockAndUpdate(pos.above(), AllBlocks.MECHANICAL_BEARING.defaultBlockState()
				.setValue(BlockStateProperties.FACING, Direction.UP));
		neverPlace(level, pos.above());
		level.setBlockAndUpdate(pos.above(2), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
		((ChestBlockEntity) level.getBlockEntity(pos.above(2))).setItem(0, new ItemStack(Items.DIAMOND, 20));
		level.setBlockAndUpdate(pos.above(3), Content.terminal.get().defaultBlockState()
				.setValue(AbstractStorageTerminalBlock.FACING, Direction.SOUTH));
		level.setBlockAndUpdate(pos.above(4), Content.craftingTerminal.get().defaultBlockState()
				.setValue(AbstractStorageTerminalBlock.FACING, Direction.SOUTH));
		level.addFreshEntity(new SuperGlueEntity(level, AABB.encapsulatingFullBlocks(pos.above(2), pos.above(4))));
	}

	/** Sets the bearing to "never place blocks", so the contraption stays assembled when it stops turning. */
	static void neverPlace(ServerLevel level, BlockPos bearing) {
		try {
			var f = com.zurrtum.create.content.contraptions.bearing.MechanicalBearingBlockEntity.class.getDeclaredField("movementMode");
			f.setAccessible(true);
			var mode = (com.zurrtum.create.foundation.blockEntity.behaviour.scrollValue.ServerScrollValueBehaviour) f.get(level.getBlockEntity(bearing));
			mode.setValue(com.zurrtum.create.content.contraptions.IControlContraption.RotationMode.ROTATE_NEVER_PLACE.ordinal());
		} catch (ReflectiveOperationException ex) {
			throw new RuntimeException(ex);
		}
	}

	public static AbstractContraptionEntity find(ServerLevel level, BlockPos pos) {
		List<AbstractContraptionEntity> found = level.getEntitiesOfClass(AbstractContraptionEntity.class, new AABB(pos).inflate(6));
		return found.isEmpty() ? null : found.getFirst();
	}

	static ITerminal terminal(AbstractContraptionEntity e, Block block) {
		for (var actor : e.getContraption().getActors()) {
			if (actor.left.state().is(block)) {
				var mb = MovementBehaviour.REGISTRY.get(actor.left.state());
				return ((TerminalBehaviour) mb).getInstanceFrom(actor.right);
			}
		}
		return null;
	}

	static BlockPos localPos(AbstractContraptionEntity e, Block block) {
		for (var actor : e.getContraption().getActors())
			if (actor.left.state().is(block))return actor.left.pos();
		return null;
	}

	/** What the terminal currently shows. Asking also requests a refresh, which happens on the next tick, as for Tom's own terminals. */
	static long shown(StorageTerminalBlockEntity t, net.minecraft.world.item.Item item) {
		return t.getStacks().values().stream().filter(s -> s.getStack().is(item)).mapToLong(s -> s.getQuantity()).sum();
	}

	@GameTest
	public void registered(GameTestHelper helper) {
		BlockState term = Content.terminal.get().defaultBlockState();
		BlockState craft = Content.craftingTerminal.get().defaultBlockState();
		helper.assertTrue(MovementBehaviour.REGISTRY.get(term) instanceof TerminalBehaviour, "no movement behaviour for the storage terminal");
		helper.assertTrue(MovementBehaviour.REGISTRY.get(craft) instanceof TerminalBehaviour, "no movement behaviour for the crafting terminal");
		helper.assertTrue(MovingInteractionBehaviour.REGISTRY.get(term) != null, "no interaction for the storage terminal");
		helper.assertTrue(MovingInteractionBehaviour.REGISTRY.get(craft) != null, "no interaction for the crafting terminal");
		helper.assertTrue(MovementBehaviour.REGISTRY.get(Blocks.STONE.defaultBlockState()) == null, "stone got a terminal behaviour");
		helper.succeed();
	}

	@GameTest(maxTicks = 300)
	public void terminalOnContraption(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos motor = helper.absolutePos(new BlockPos(2, 1, 2));
		build(level, motor);
		AbstractContraptionEntity[] e = new AbstractContraptionEntity[1];
		ITerminal[] t = new ITerminal[2];
		helper.startSequence()
		.thenExecuteAfter(5, () -> startMotor(level, motor))
		.thenWaitUntil(() -> helper.assertTrue(find(level, motor) != null, "nothing was assembled"))
		.thenExecute(() -> {
			e[0] = find(level, motor);
			t[0] = terminal(e[0], Content.terminal.get());
			t[1] = terminal(e[0], Content.craftingTerminal.get());
			helper.assertTrue(t[0] != null, "storage terminal is not an actor on the contraption");
			helper.assertTrue(t[1] != null, "crafting terminal is not an actor on the contraption");
			shown((StorageTerminalBlockEntity) t[0], Items.DIAMOND);
		})
		// polled every tick, like an open terminal menu does
		.thenWaitUntil(() -> helper.assertTrue(shown((StorageTerminalBlockEntity) t[0], Items.DIAMOND) == 20, "terminal does not show 20 diamonds"))
		.thenExecute(() -> {
			StorageTerminalBlockEntity st = (StorageTerminalBlockEntity) t[0];
			long diamonds = shown(st, Items.DIAMOND);
			CreateTerminals.LOGGER.info("TEST: terminal sees {} diamonds, {} slots, {} free", diamonds, st.getSlotCount(), st.getFreeCount());
			helper.assertTrue(diamonds == 20, "terminal sees " + diamonds + " diamonds, expected 20");
			helper.assertTrue(st.getSlotCount() == 27 && st.getFreeCount() == 26, "slot counts " + st.getSlotCount() + "/" + st.getFreeCount());

			StoredItemStack pulled = t[0].pullStack(new StoredItemStack(new ItemStack(Items.DIAMOND)), 5);
			helper.assertTrue(pulled != null && pulled.getQuantity() == 5, "pulled " + (pulled == null ? 0 : pulled.getQuantity()));

			StoredItemStack rest = t[0].pushStack(new StoredItemStack(new ItemStack(Items.EMERALD), 100));
			helper.assertTrue(rest == null, "100 emeralds did not all fit");

			// a full contraption gives back what does not fit
			StoredItemStack overflow = t[0].pushStack(new StoredItemStack(new ItemStack(Items.STONE), 64L * 30));
			helper.assertTrue(overflow != null && overflow.getQuantity() == 64L * 30 - 64L * 24, "overflow " + (overflow == null ? 0 : overflow.getQuantity()));
			shown((StorageTerminalBlockEntity) t[1], Items.EMERALD);
		})
		.thenWaitUntil(() -> helper.assertTrue(shown((StorageTerminalBlockEntity) t[0], Items.DIAMOND) == 15, "15 diamonds should be left"))
		.thenWaitUntil(() -> helper.assertTrue(shown((StorageTerminalBlockEntity) t[1], Items.EMERALD) == 100, "crafting terminal does not see the emeralds"))
		.thenExecute(() -> {
			StorageTerminalBlockEntity st = (StorageTerminalBlockEntity) t[0];
			helper.assertTrue(shown(st, Items.DIAMOND) == 15, "15 diamonds should be left, terminal shows " + shown(st, Items.DIAMOND));
			helper.assertTrue(shown(st, Items.EMERALD) == 100, "emeralds not shown");
			helper.assertTrue(shown((StorageTerminalBlockEntity) t[1], Items.EMERALD) == 100, "crafting terminal does not see the emeralds");

			// a player right-clicking the blocks on the contraption gets the menus
			ServerPlayer p = helper.makeMockServerPlayerInLevel();
			p.snapTo(e[0].position().x, e[0].position().y, e[0].position().z);
			var interaction = MovingInteractionBehaviour.REGISTRY.get(Content.terminal.get().defaultBlockState());
			helper.assertTrue(interaction.handlePlayerInteraction(p, InteractionHand.MAIN_HAND, localPos(e[0], Content.terminal.get()), e[0]), "interaction refused");
			helper.assertTrue(p.containerMenu instanceof StorageTerminalMenu, "no storage terminal menu, got " + p.containerMenu);
			helper.assertTrue(p.containerMenu.stillValid(p), "menu not valid next to the terminal");
			p.containerMenu.broadcastChanges();
			p.doCloseContainer();

			interaction = MovingInteractionBehaviour.REGISTRY.get(Content.craftingTerminal.get().defaultBlockState());
			helper.assertTrue(interaction.handlePlayerInteraction(p, InteractionHand.MAIN_HAND, localPos(e[0], Content.craftingTerminal.get()), e[0]), "interaction refused");
			helper.assertTrue(p.containerMenu instanceof CraftingTerminalMenu, "no crafting terminal menu, got " + p.containerMenu);
			p.containerMenu.broadcastChanges();
			p.doCloseContainer();

			// too far away: not usable
			p.snapTo(e[0].position().x + 20, e[0].position().y, e[0].position().z);
			helper.assertTrue(!t[0].canInteractWith(p, true), "terminal usable from 20 blocks away");

			// stop the contraption (it stays assembled): the terminal must still refresh
			level.setBlockAndUpdate(motor, Blocks.STONE.defaultBlockState());
		})
		.thenExecuteAfter(10, () -> {
			StoredItemStack got = t[0].pullStack(new StoredItemStack(new ItemStack(Items.EMERALD)), 40);
			var inv = e[0].getContraption().getStorage().getAllItems();
			StringBuilder sb = new StringBuilder();
			for (int i = 0; i < inv.getContainerSize(); i++) if (!inv.getItem(i).isEmpty()) sb.append(inv.getItem(i)).append(' ');
			CreateTerminals.LOGGER.info("TEST: pulled {} emeralds from the stopped contraption; it holds {}", got == null ? 0 : got.getQuantity(), sb);
			helper.assertTrue(got != null && got.getQuantity() == 40, "could not pull 40 emeralds");
			shown((StorageTerminalBlockEntity) t[0], Items.EMERALD);
		})
		.thenWaitUntil(() -> {
			long em = shown((StorageTerminalBlockEntity) t[0], Items.EMERALD);
			helper.assertTrue(em == 60, "stopped contraption: terminal shows " + em + " emeralds, expected 60");
		})
		.thenExecute(() -> CreateTerminals.LOGGER.info("TEST: stopped contraption, terminal shows 60 emeralds"))
		.thenSucceed();
	}

	@GameTest(maxTicks = 100)
	public void vaultDetector(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos a = helper.absolutePos(new BlockPos(1, 1, 1));
		level.setBlockAndUpdate(a, AllBlocks.ITEM_VAULT.defaultBlockState());
		level.setBlockAndUpdate(a.east(), AllBlocks.ITEM_VAULT.defaultBlockState());
		helper.succeedWhen(() -> {
			java.util.Set<BlockPos> found = new java.util.HashSet<>();
			MultiblockInventoryAPI.EVENT.invoker().detectMultiblocks(level, a, level.getBlockState(a), found::add);
			helper.assertTrue(found.size() == 2 && found.contains(a.east()), "vault blocks found: " + found);
		});
	}
}
