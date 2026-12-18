package com.newmaa.othtech.common.dimensions.solar;

import java.util.Arrays;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Untextured sky for the standard Minecraft vertex-colour pass. Caller owns the GL state guard. */
@SideOnly(Side.CLIENT)
final class SolarFallbackSkyRenderer {

    private static final int COLUMNS = 64;
    private static final int ROWS = 32;
    private static final int COUNT = COLUMNS * (ROWS + 1);
    private static final int SAMPLES_PER_SECOND = 4;

    // Same biome order and colour stops as solar/plasma.frag.
    private static final int[] LOW = { 0x7D110C, 0x8C0B0E, 0x5C113D, 0x751B0D, 0xA2334D, 0xCC3B0E };
    private static final int[] MID = { 0xEC4F10, 0xFF350D, 0xBA2249, 0xC74911, 0xF27B36, 0xFF8B1C };
    private static final int[] HOT = { 0xFFB93F, 0xFF991E, 0xFF9541, 0xFFB424, 0xFFDE91, 0xFFE16C };
    private static final float[] SPEED = { 0.08F, 0.32F, 0.22F, 0.08F, 0.12F, 0.16F };

    private final float[] x = new float[COUNT];
    private final float[] y = new float[COUNT];
    private final float[] z = new float[COUNT];
    private final int[] colors = new int[COUNT];
    private final int[][] frames = new int[2 * SPEED.length][COUNT];
    private final int[] stamps = new int[frames.length];

    SolarFallbackSkyRenderer() {
        for (int row = 0; row <= ROWS; row++) {
            double angle = Math.PI * row / ROWS;
            double radius = row == 0 || row == ROWS ? 0D : Math.sin(angle);
            for (int col = 0; col < COLUMNS; col++) {
                int i = row * COLUMNS + col;
                double longitude = 2D * Math.PI * col / COLUMNS;
                x[i] = (float) (radius * Math.cos(longitude));
                y[i] = (float) Math.cos(angle);
                z[i] = (float) (radius * Math.sin(longitude));
            }
        }
        Arrays.fill(stamps, Integer.MIN_VALUE);
    }

    void render(int from, int to, float blend, float elapsed) {
        float clock = elapsed * SAMPLES_PER_SECOND;
        int step = (int) clock;
        if (blend >= 1F) from = to;
        int[] a = sample(from, step);
        int[] b = sample(from, step + 1);
        int[] c = sample(to, step);
        int[] d = sample(to, step + 1);
        for (int i = 0; i < COUNT; i++) {
            int first = mix(a[i], b[i], clock - step);
            colors[i] = from == to ? first : mix(first, mix(c[i], d[i], clock - step), blend);
        }

        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        Tessellator mesh = Tessellator.instance;
        mesh.startDrawingQuads();
        for (int row = 0; row < ROWS; row++) {
            int start = row * COLUMNS;
            for (int col = 0; col < COLUMNS; col++) {
                int left = start + col;
                int right = start + (col + 1) % COLUMNS;
                vertex(mesh, left);
                vertex(mesh, left + COLUMNS);
                vertex(mesh, right + COLUMNS);
                vertex(mesh, right);
            }
        }
        mesh.draw();
    }

    private void vertex(Tessellator mesh, int i) {
        mesh.setColorOpaque_I(colors[i]);
        mesh.addVertex(30D * x[i], 30D * y[i], 30D * z[i]);
    }

    // Alternate the two frames per zone. A time jump or boundary reversal only samples missing endpoints.
    private int[] sample(int zone, int step) {
        int slot = 2 * zone + (step & 1);
        int[] result = frames[slot];
        if (stamps[slot] != step) {
            float seconds = step / (float) SAMPLES_PER_SECOND;
            float t = seconds * SPEED[zone];
            float pulse = zone == 5 ? 0.16F + 0.08F * MathHelper.sin(seconds * 0.63F) : 0F;
            for (int i = 0; i < COUNT; i++) {
                result[i] = plasma(zone, x[i], y[i], z[i], t, pulse);
            }
            stamps[slot] = step;
        }
        return result;
    }

    // A warped field on the unit sphere keeps both poles and the longitude seam continuous.
    private static int plasma(int zone, float x, float y, float z, float t, float pulse) {
        float drift = MathHelper.sin(4F * x - 3F * z + t + zone);
        float eddy = MathHelper.sin(5F * z + 3F * y - t + drift);
        float wave = MathHelper.sin(7F * x + 8F * y + 2F * eddy + t);
        float fold = MathHelper.sin(12F * z - 5F * x + 2F * wave - t);
        float heat = 0.42F + pulse + 0.18F * eddy + 0.17F * wave + 0.09F * fold;
        float axis = zone == 2 ? x + 0.42F * y : y - 0.45F * x;
        float distance = axis + 0.22F * z + 0.26F * drift + 0.08F * fold;
        float ribbon = 1F / (1F + 42F * distance * distance);
        if (zone == 1) heat += 0.12F * wave;
        if (zone == 3) heat += 0.21F / (1F + 26F * eddy * eddy);
        if (zone != 2) heat += 0.29F * ribbon;
        int color = heat < 0.5F ? mix(LOW[zone], MID[zone], 2F * heat) : mix(MID[zone], HOT[zone], 2F * heat - 1F);
        if (heat > 0.8F) color = mix(color, 0xFFF9D1, (heat - 0.8F) * 3F);
        if (zone == 2) return mix(color, 0xFFA6FF, ribbon);
        if (zone == 4) return mix(color, 0x80E3FF, ribbon * (0.56F + 0.26F * wave));
        return color;
    }

    private static int mix(int a, int b, float amount) {
        int w = Math.min(256, Math.max(0, (int) (amount * 256F + 0.5F)));
        int rb = (a & 0xFF00FF) * (256 - w) + (b & 0xFF00FF) * w;
        int g = (a & 0x00FF00) * (256 - w) + (b & 0x00FF00) * w;
        return ((rb >>> 8) & 0xFF00FF) | ((g >>> 8) & 0x00FF00);
    }
}
