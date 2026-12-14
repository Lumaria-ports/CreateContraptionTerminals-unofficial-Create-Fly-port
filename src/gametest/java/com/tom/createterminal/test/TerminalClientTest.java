package com.tom.createterminal.test;


import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

import com.zurrtum.create.client.content.contraptions.ContraptionHandlerClient;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import com.zurrtum.create.client.catnip.gui.ScreenOpener;
import com.zurrtum.create.client.ponder.foundation.ui.PonderUI;

import com.tom.createterminal.CreateTerminals;
import com.tom.storagemod.Content;
import com.tom.storagemod.block.AbstractStorageTerminalBlock;
import com.tom.storagemod.screen.CraftingTerminalScreen;
import com.tom.storagemod.screen.StorageTerminalScreen;

/** Right-clicks the terminals on a stopped contraption, then opens its Ponder scene, taking pictures. */
public class TerminalClientTest implements FabricClientGameTest {
	private static final int Y = -60;

	/** Turns the player to look at the middle of a block on the contraption, wherever it has turned to. */
	private static void aimAt(ClientGameTestContext context, net.minecraft.world.level.block.Block block) {
		context.runOnClient(mc -> {
			var player = mc.player;
			var e = mc.level.getEntitiesOfClass(AbstractContraptionEntity.class, player.getBoundingBox().inflate(8)).getFirst();
			// the terminal is a thin panel on the side it faces
			BlockPos local = TerminalTests.localPos(e, block);
			var facing = e.getContraption().getBlocks().get(local).state().getValue(AbstractStorageTerminalBlock.FACING);
			Vec3 target = e.toGlobalVector(Vec3.atCenterOf(local).add(facing.getStepX() * 0.3125, 0, facing.getStepZ() * 0.3125), 1);
			player.lookAt(EntityAnchorArgument.Anchor.EYES, target);
			CreateTerminals.LOGGER.info("TEST: aiming at {} on the contraption, at {}", block, target);
		});
	}

	/**
	 * Right-clicks what the player looks at through Create's own contraption click handler, the code a real
	 * right-click runs. (A simulated mouse press in the test client does not reach Create's hook.)
	 */
	private static void rightClick(ClientGameTestContext context) {
		boolean handled = context.computeOnClient(mc -> ContraptionHandlerClient.rightClickingOnContraptionsGetsHandledLocally(mc, InteractionHand.MAIN_HAND));
		if (!handled)throw new AssertionError("the click did not hit the contraption");
		context.waitTicks(20);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			var server = world.getServer();
			context.waitTicks(40);
			server.runCommand("time set day");
			BlockPos motor = new BlockPos(0, Y, 0);
			server.runOnServer(s -> TerminalTests.build(s.overworld(), motor));
			context.waitTicks(5);
			server.runOnServer(s -> TerminalTests.startMotor(s.overworld(), motor));
			context.waitTicks(20);
			// stop the bearing so the contraption stands still; it is set to stay assembled
			server.runOnServer(s -> s.overworld().setBlockAndUpdate(motor, Blocks.STONE.defaultBlockState()));
			context.waitTicks(20);
			server.runCommand("tp @p 0.5 " + Y + " 2.5 180 0");
			context.waitTicks(20);
			aimAt(context, Content.terminal.get());
			context.waitTicks(2);
			context.takeScreenshot("contraption");

			rightClick(context);
			context.takeScreenshot("storage_terminal");
			boolean storage = context.computeOnClient(mc -> mc.gui.screen() instanceof StorageTerminalScreen);
			CreateTerminals.LOGGER.info("TEST: storage terminal screen open: {}", storage);
			if (!storage)throw new AssertionError("right-clicking the terminal on the contraption did not open it");
			context.runOnClient(mc -> mc.player.closeContainer());
			context.waitTicks(5);

			// stand higher, so the line of sight does not clip the storage terminal below
			server.runOnServer(s -> s.overworld().setBlockAndUpdate(new BlockPos(0, Y, 3), Blocks.GLASS.defaultBlockState()));
			server.runCommand("tp @p 0.5 " + (Y + 1) + " 3.5 180 0");
			context.waitTicks(10);
			aimAt(context, Content.craftingTerminal.get());
			context.waitTicks(2);
			rightClick(context);
			context.takeScreenshot("crafting_terminal");
			boolean crafting = context.computeOnClient(mc -> mc.gui.screen() instanceof CraftingTerminalScreen);
			CreateTerminals.LOGGER.info("TEST: crafting terminal screen open: {}", crafting);
			if (!crafting)throw new AssertionError("right-clicking the crafting terminal on the contraption did not open it");
			context.runOnClient(mc -> mc.player.closeContainer());
			context.waitTicks(5);

			context.runOnClient(mc -> ScreenOpener.open(PonderUI.of(new ItemStack(Content.terminal.get()))));
			context.waitTicks(100);
			context.takeScreenshot("ponder_1");
			context.waitTicks(160);
			context.takeScreenshot("ponder_2");
			context.waitTicks(140);
			context.takeScreenshot("ponder_3");
			context.runOnClient(mc -> mc.gui.setScreen(null));
		}
	}
}
