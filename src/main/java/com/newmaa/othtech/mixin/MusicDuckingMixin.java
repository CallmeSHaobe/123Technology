package com.newmaa.othtech.mixin;

import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.client.audio.SoundPoolEntry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.newmaa.othtech.client.music.output.BackgroundMusicDucker;

@Mixin(SoundManager.class)
public abstract class MusicDuckingMixin {

    @Inject(method = "getNormalizedVolume", at = @At("RETURN"), cancellable = true)
    private void oth$musicGain(ISound sound, SoundPoolEntry entry, SoundCategory category,
        CallbackInfoReturnable<Float> ci) {
        if (category == SoundCategory.MUSIC) ci.setReturnValue(ci.getReturnValueF() * BackgroundMusicDucker.gain());
    }
}
