package com.newmaa.othtech.client.effects;

import static com.newmaa.othtech.client.effects.MachineEffectSettings.message;

import java.util.Arrays;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.command.ICommandSender;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** One bounded, local sample. A render tick can contain multiple world passes, including both anaglyph views. */
@SideOnly(Side.CLIENT)
final class MachineEffectProfiler {

    private final World world;
    private final MachineEffectSettings.Quality quality = MachineEffectSettings.quality();
    private final ShaderPackStatus shaders = ShaderPackStatus.current();
    private final int width, height, chunks, fpsLimit, particles;
    private final boolean vsync;
    private final long[] intervals, submissions;
    private final int[] counts = new int[6];
    private final long[] totals = new long[6];
    private long previous, submitNanos;
    private int size, skipped;
    private boolean rendered;

    MachineEffectProfiler(Minecraft mc, int frames) {
        world = mc.theWorld;
        width = mc.displayWidth;
        height = mc.displayHeight;
        GameSettings options = mc.gameSettings;
        chunks = options.renderDistanceChunks;
        fpsLimit = options.limitFramerate;
        vsync = options.enableVsync;
        particles = options.particleSetting;
        intervals = new long[frames];
        submissions = new long[frames];
    }

    String progress() {
        return size + "/" + intervals.length;
    }

    void submit(long nanos, int tracked, int visible, int drawn, int detailed, int lenses, int volumes) {
        if (previous == 0) return;
        rendered = true;
        submitNanos += nanos;
        counts[0] = Math.max(counts[0], tracked);
        counts[1] = Math.max(counts[1], visible);
        counts[2] = Math.max(counts[2], drawn);
        counts[3] = Math.max(counts[3], detailed);
        counts[4] = Math.max(counts[4], lenses);
        counts[5] = Math.max(counts[5], volumes);
    }

    // Commit a frame at the next START. Its actual elapsed time includes the swap, frame limiter and client ticks.
    boolean next(Minecraft mc, long now) {
        GameSettings options = mc.gameSettings;
        if (mc.theWorld != world || mc.thePlayer == null
            || quality != MachineEffectSettings.quality()
            || shaders != ShaderPackStatus.current()
            || width != mc.displayWidth
            || height != mc.displayHeight
            || chunks != options.renderDistanceChunks
            || fpsLimit != options.limitFramerate
            || vsync != options.enableVsync
            || particles != options.particleSetting) {
            message(mc.thePlayer, "interrupted");
            report(mc.thePlayer);
            return false;
        }
        if (mc.isGamePaused() || mc.currentScreen != null || !mc.inGameHasFocus) {
            previous = 0;
            return true;
        }
        if (previous != 0) {
            long elapsed = now - previous;
            // Ignore lost render passes and long interruptions, keep genuine frame spikes in the report.
            if (rendered && elapsed > 0 && elapsed <= 10_000_000_000L && submitNanos >= 0 && submitNanos <= elapsed) {
                intervals[size] = elapsed;
                submissions[size] = submitNanos;
                for (int i = 0; i < totals.length; i++) totals[i] += counts[i];
                if (++size == intervals.length) {
                    report(mc.thePlayer);
                    return false;
                }
            } else skipped++;
        }
        previous = now;
        submitNanos = 0;
        rendered = false;
        Arrays.fill(counts, 0);
        return true;
    }

    void report(ICommandSender sender) {
        if (size == 0) {
            message(sender, "empty");
            return;
        }
        message(sender, "sample", size, skipped, quality, shaders, width, height, chunks, fpsLimit, vsync, particles);
        message(sender, "times", timings(intervals), timings(submissions));
        String[] means = new String[totals.length];
        for (int i = 0; i < means.length; i++) means[i] = String.format(Locale.ROOT, "%.1f", totals[i] / (double) size);
        message(sender, "counts", (Object[]) means);
    }

    private String timings(long[] data) {
        Arrays.sort(data, 0, size);
        double median = (data[(size - 1) / 2] + data[size / 2]) / 2.0;
        int p95 = (95 * size - 1) / 100;
        return String.format(Locale.ROOT, "%.3f / %.3f / %.3f", median / 1e6, data[p95] / 1e6, data[size - 1] / 1e6);
    }
}
