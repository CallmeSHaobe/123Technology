package com.newmaa.othtech.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.common.machine.machineclass.AntimonyField;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** A camera-facing silver disc with a separate additive corona. Both masks are shared across reactors. */
@SideOnly(Side.CLIENT)
public final class AntimonyFieldRenderer {

    private static final int SIZE = 256;
    private static ResourceLocation disc;
    private static ResourceLocation halo;

    private AntimonyFieldRenderer() {}

    private static ResourceLocation texture(boolean glow) {
        DynamicTexture image = new DynamicTexture(SIZE, SIZE);
        int[] pixels = image.getTextureData();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double dx = (x + 0.5 - SIZE / 2) / 80.0;
                double dy = (y + 0.5 - SIZE / 2) / 80.0;
                double r = Math.sqrt(dx * dx + dy * dy);
                double edge = Math.abs(r - 1);
                double alpha = glow ? Math.exp(-edge * 8) * Math.min(1, Math.max(0, (r - 0.95) * 20))
                    : Math.min(1, Math.max(0, (1.005 - r) * 80));
                if (alpha == 0) continue;
                int gray = glow ? 224
                    : (int) (169 + 30 * (1 - r)
                        - 12 * dy
                        - 8 * dx
                        + 58 * Math.exp(-edge * 55)
                        + 17 * Math.exp(-Math.abs(r - 0.94) * 100));
                gray = Math.min(243, gray);
                pixels[y * SIZE + x] = ((int) (alpha * 255) << 24) | (gray << 16) | ((gray + 5) << 8) | (gray + 12);
            }
        }
        image.updateDynamicTexture();
        return Minecraft.getMinecraft()
            .getTextureManager()
            .getDynamicTextureLocation(glow ? "oth_sb_halo" : "oth_sb_disc", image);
    }

    public static void render(double x, double y, double z, int strength, long tick, float partialTicks) {
        float intensity = strength / (float) AntimonyField.MAX_STRENGTH;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            if (disc == null) disc = texture(false);
            if (halo == null) halo = texture(true);
            GL11.glTranslated(x, y, z);
            RenderManager camera = RenderManager.instance;
            GL11.glRotatef(-camera.playerViewY, 0, 1, 0);
            GL11.glRotatef(camera.playerViewX, 1, 0, 0);
            if (intensity > 0.75f && noise(tick / 4) > 0.25) {
                double amplitude = (intensity - 0.75) * 0.20;
                GL11.glTranslated(
                    amplitude * jitter(tick, partialTicks),
                    amplitude * jitter(tick + 91, partialTicks),
                    0);
            }
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDepthMask(false);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            draw(disc, 0.97f);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            draw(halo, 0.12f + 0.88f * intensity);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static double jitter(long tick, float partialTicks) {
        return noise(tick) * (1 - partialTicks) + noise(tick + 1) * partialTicks;
    }

    private static double noise(long tick) {
        double n = Math.sin(tick * 12.9898) * 43758.5453;
        return 2 * (n - Math.floor(n)) - 1;
    }

    private static void draw(ResourceLocation mask, float alpha) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(mask);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setBrightness(0xF000F0);
        t.setColorRGBA_F(1, 1, 1, alpha);
        t.addVertexWithUV(-1.92, -1.92, 0, 0, 1);
        t.addVertexWithUV(1.92, -1.92, 0, 1, 1);
        t.addVertexWithUV(1.92, 1.92, 0, 1, 0);
        t.addVertexWithUV(-1.92, 1.92, 0, 0, 0);
        t.draw();
    }
}
