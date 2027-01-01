package com.newmaa.othtech.client.effects;

import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;

import com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmAnimation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import tectech.thing.block.TileEntityEyeOfHarmony;

@SideOnly(Side.CLIENT)
public final class MicrocosmRenderer {

    @FunctionalInterface
    public interface Animation {

        void draw(TileEntityEyeOfHarmony eye, double x, double y, double z, float partial, MicrocosmAnimation frame);
    }

    private static Animation custom;

    /** Install once on the render thread. Coordinates are camera-relative, at the eye block origin. */
    public static void install(Animation renderer) {
        custom = java.util.Objects.requireNonNull(renderer);
    }

    public static void draw(TileEntityEyeOfHarmony eye, double x, double y, double z, float partial, int mode,
        long batch, double elapsed, int duration) {
        if (MachineEffectSettings.quality() == MachineEffectSettings.Quality.OFF) return;
        if (mode == 0) nativeEye(eye, x, y, z, partial);
        else if (mode == 1) {
            long seed = batch * 31 + eye.xCoord * 101L + eye.zCoord * 113L;
            MicrocosmAnimation frame = MicrocosmAnimation.sample(elapsed, duration, seed);
            if (custom == null) MicrocosmGalaxy.draw(eye, x, y, z, batch, frame);
            else custom.draw(eye, x, y, z, partial, frame);
        }
    }

    private static void nativeEye(TileEntityEyeOfHarmony eye, double x, double y, double z, float partial) {
        var renderer = TileEntityRendererDispatcher.instance.getSpecialRenderer(eye);
        if (renderer != null) renderer.renderTileEntityAt(eye, x, y, z, partial);
    }
}
