package com.tom.createterminal;

import org.slf4j.Logger;

import net.fabricmc.api.ModInitializer;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.zurrtum.create.api.behaviour.movement.MovementBehaviour;

import com.tom.createterminal.behaviour.CraftingTerminalInstance;
import com.tom.createterminal.behaviour.StorageTerminalInstance;
import com.tom.createterminal.behaviour.TerminalBehaviour;
import com.tom.createterminal.behaviour.TerminalInteraction;
import com.tom.storagemod.Content;
import com.tom.storagemod.api.MultiblockInventoryAPI;

public class CreateTerminals implements ModInitializer {
	public static final String MODID = "createcontraptionterminals";
	public static final Logger LOGGER = LogUtils.getLogger();

	@Override
	public void onInitialize() {
		LOGGER.info("Create Contraption Terminals starting");

		TerminalBehaviour term = new TerminalBehaviour(StorageTerminalInstance::new);
		TerminalBehaviour cTerm = new TerminalBehaviour(CraftingTerminalInstance::new);
		TerminalInteraction termInteraction = new TerminalInteraction(term);
		TerminalInteraction cTermInteraction = new TerminalInteraction(cTerm);

		// Looked up lazily, so it does not matter whether Tom's Storage has registered its blocks yet
		MovementBehaviour.REGISTRY.registerProvider(block -> {
			if (block == Content.terminal.get())return term;
			if (block == Content.craftingTerminal.get())return cTerm;
			return null;
		});
		MovingInteractionBehaviour.REGISTRY.registerProvider(block -> {
			if (block == Content.terminal.get())return termInteraction;
			if (block == Content.craftingTerminal.get())return cTermInteraction;
			return null;
		});

		MultiblockInventoryAPI.EVENT.register(VaultMultiblockDetector::checkVault);
	}
}
