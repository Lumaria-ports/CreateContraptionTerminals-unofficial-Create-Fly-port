package com.tom.createterminal.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.tom.storagemod.block.entity.CraftingTerminalBlockEntity;

@Mixin(CraftingTerminalBlockEntity.class)
public interface CraftingTerminalBlockEntityAccessor {
	@Accessor
	void setCraftingCooldown(int v);
}
