package com.newmaa.othtech.mixin;

import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.newmaa.othtech.common.dimensions.dogma.WorldProviderCentralDogma;
import com.newmaa.othtech.common.dimensions.geofront.WorldProviderGeoFront;

import ganymedes01.etfuturum.world.EtFuturumLateWorldGenerator;
import ganymedes01.etfuturum.world.EtFuturumWorldGenerator;

/** Forge invokes these independently after the provider builds its chunk, even with an empty populate(). */
@Mixin(value = { EtFuturumWorldGenerator.class, EtFuturumLateWorldGenerator.class }, remap = false)
public abstract class EtFuturumUndergroundMixin {

    @Inject(method = "generate", at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private void oth$preserveUnderground(Random random, int chunkX, int chunkZ, World world, IChunkProvider generator,
        IChunkProvider provider, CallbackInfo ci) {
        if (world.provider instanceof WorldProviderGeoFront || world.provider instanceof WorldProviderCentralDogma) {
            ci.cancel();
        }
    }
}
