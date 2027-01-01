package com.newmaa.othtech.mixin;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.newmaa.othtech.common.blocks.LegacyMetaBlocks;

@Mixin(ItemStack.class)
public abstract class LegacyMetaItemStackMixin {

    @Inject(method = "readFromNBT", at = @At("RETURN"))
    private void oth$convertLegacyBlock(NBTTagCompound tag, CallbackInfo ci) {
        LegacyMetaBlocks.convertStack((ItemStack) (Object) this);
    }
}
