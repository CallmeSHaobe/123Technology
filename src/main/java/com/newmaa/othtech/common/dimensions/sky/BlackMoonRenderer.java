package com.newmaa.othtech.common.dimensions.sky;

import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Ross123b's original tangent plane. A distant observer scales the whole disc and corona together. */
@SideOnly(Side.CLIENT)
final class BlackMoonRenderer {

    static final double DEPTH = 100;
    static final double RADIUS = 78;
    private static final int SEGMENTS = 96;
    private static final double[] RADII = { RADIUS, 78.65, 79.7, 81.6, 86, 96, 118 };
    private static final float[] OPACITY = { 0.96F, 1, 0.91F, 0.58F, 0.28F, 0.10F, 0 };

    private BlackMoonRenderer() {}

    static void draw(long ticks, float partialTicks, boolean shaderPass) {
        Tessellator tess = Tessellator.instance;
        tess.startDrawing(GL11.GL_TRIANGLE_FAN);
        if (shaderPass) tess.setTextureUV(0.5, 0.5);
        tess.setColorRGBA_F(0.009F, 0.002F, 0.006F, 1.0F);
        tess.addVertex(0, 0, -DEPTH);
        for (int i = 0; i <= SEGMENTS; i++) {
            double angle = Math.PI * 2 * i / SEGMENTS;
            tess.addVertex(Math.cos(angle) * RADIUS, Math.sin(angle) * RADIUS, -DEPTH);
        }
        tess.draw();

        double phase = (ticks % 6000 + partialTicks) * Math.PI * 2 / 6000;
        tess.startDrawingQuads();
        if (shaderPass) tess.setTextureUV(0.5, 0.5);
        for (int i = 0; i < SEGMENTS; i++) {
            double a = i * Math.PI * 2 / SEGMENTS;
            double b = (i + 1) * Math.PI * 2 / SEGMENTS;
            double flareA = flare(a, phase), flareB = flare(b, phase);
            for (int j = 1; j < RADII.length; j++) {
                coronaVertex(tess, a, flareA, j - 1);
                coronaVertex(tess, b, flareB, j - 1);
                coronaVertex(tess, b, flareB, j);
                coronaVertex(tess, a, flareA, j);
            }
        }
        tess.draw();
    }

    private static double flare(double a, double phase) {
        return 1 + 0.17 * Math.cos(5 * a + phase)
            + 0.11 * Math.sin(13 * a - 2 * phase)
            + 0.06 * Math.sin(31 * a + 3 * phase);
    }

    private static void coronaVertex(Tessellator tess, double a, double flare, int j) {
        double radius = RADIUS + (RADII[j] - RADIUS) * flare;
        float hot = j == 1 ? (float) flare : 0;
        tess.setColorRGBA_F(j < 4 ? 1 : 0.78F, 0.035F + 0.34F * hot, 0.045F + 0.12F * hot, OPACITY[j]);
        tess.addVertex(radius * Math.cos(a), radius * Math.sin(a), -DEPTH);
    }
}
