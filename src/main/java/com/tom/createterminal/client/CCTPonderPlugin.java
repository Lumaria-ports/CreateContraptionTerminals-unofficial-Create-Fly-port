package com.tom.createterminal.client;

import net.minecraft.resources.Identifier;

import com.zurrtum.create.client.infrastructure.ponder.AllCreatePonderTags;
import com.zurrtum.create.client.ponder.api.registration.PonderPlugin;
import com.zurrtum.create.client.ponder.api.registration.PonderSceneRegistrationHelper;

import com.tom.createterminal.CreateTerminals;
import com.tom.storagemod.Content;
import com.tom.storagemod.platform.GameObject;

public class CCTPonderPlugin implements PonderPlugin {

	@Override
	public String getModId() {
		return CreateTerminals.MODID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<Identifier> helper) {
		PonderSceneRegistrationHelper<GameObject<?>> HELPER = helper.withKeyFunction(GameObject::getId);

		HELPER.forComponents(Content.terminal, Content.craftingTerminal)
		.addStoryBoard("terminal", PonderScenes::terminals, AllCreatePonderTags.LOGISTICS);
	}
}
