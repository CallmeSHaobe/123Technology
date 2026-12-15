package com.newmaa.othtech.mixin;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;

@Mixin(Chunk.class)
public abstract class SolarWaterMixin {

    @Shadow
    public World worldObj;

    // Buckets and ice already see isHellWorld. Reject direct liquid placements before they can schedule flow.
    @Inject(method = "func_150807_a", at = @At("HEAD"), cancellable = true, require = 1)
    private void oth$evaporateWater(int x, int y, int z, Block block, int meta,
        CallbackInfoReturnable<Boolean> result) {
        if ((block == Blocks.water || block == Blocks.flowing_water) && SolarCoreLoader.isCore(worldObj)) {
            result.setReturnValue(false);
        }
    }
}
