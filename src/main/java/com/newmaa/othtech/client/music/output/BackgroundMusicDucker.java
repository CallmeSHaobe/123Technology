package com.newmaa.othtech.client.music.output;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;

public final class BackgroundMusicDucker {

    private static float factor = 1;
    private static long last;
    private static float previousTarget = 1, rate;

    private BackgroundMusicDucker() {}

    public static float gain() {
        return factor;
    }

    public static void update(Minecraft mc, boolean active, float ratio) {
        long now = System.nanoTime();
        float seconds = Math.min(.1f, (now - last) / 1e9f);
        last = now;
        float target = active ? Math.max(.00001f, ratio) : 1;
        if (previousTarget != target) {
            rate = Math.abs(factor - target) / (active ? .3f : .8f);
            previousTarget = target;
        }
        float step = seconds * rate;
        float next = mc.thePlayer == null ? 1
            : factor < target ? Math.min(target, factor + step) : Math.max(target, factor - step);
        if (next == factor) return;
        factor = next;
        // Refresh existing sources without changing GameSettings. Zero would actually stop a 1.7.10 source.
        mc.getSoundHandler()
            .setSoundLevel(SoundCategory.MUSIC, mc.gameSettings.getSoundLevel(SoundCategory.MUSIC));
    }
}
