package com.newmaa.othtech.client.effects;

import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.nio.FloatBuffer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.newmaa.othtech.OTHTechnology;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** One front-facing 352 by 288 pixel dial. The controller's own 32 by 32 icon shows through the center. */
@SideOnly(Side.CLIENT)
public final class MicrocosmPanelRenderer {

    private static final ResourceLocation PANEL = new ResourceLocation(
        OTHTechnology.MODID,
        "textures/model/microcosm/panel.png");
    private static final FloatBuffer BASIS = BufferUtils.createFloatBuffer(16);
    // 32 pixels per block. The dial and the controller share the center of the 11 by 9 panel.
    private static final int CENTER_X = 176, CENTER_Y = 144;
    private static final double ATLAS = 512D;
    // Left-hand traces in panel pixels. Mirror these across the center for columns 05 through 08.
    private static final int[][] TRACES = { { 62, 45, 87, 45, 116, 74 }, { 62, 111, 85, 111, 90, 116 },
        { 62, 176, 85, 176, 90, 171 }, { 62, 242, 87, 242, 116, 213 } };
    private static final int CYAN = 0x61F6FF;
    private static final String[] NUMBERS = { "01", "02", "03", "04", "05", "06", "07", "08" };

    private MicrocosmPanelRenderer() {}

    public static void draw(double x, double y, double z, int facing, String[] states, int[] progress, double ticks) {
        if (MachineEffectSettings.quality() == MachineEffectSettings.Quality.OFF) ticks = 0;
        ExtendedFacing pose = ExtendedFacing.byIndex(facing);
        ForgeDirection n = pose.getDirection();
        ForgeDirection down = pose.getRelativeDownInWorld();
        // Keep the text readable even when the structure's A axis is mirrored.
        ForgeDirection right = n.getRotation(down);
        float lightX = OpenGlHelper.lastBrightnessX, lightY = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + .5 + .503 * n.offsetX, y + .5 + .503 * n.offsetY, z + .5 + .503 * n.offsetZ);
            BASIS.clear();
            axis(right);
            axis(down);
            axis(n);
            BASIS.put(0)
                .put(0)
                .put(0)
                .put(1)
                .flip();
            GL11.glMultMatrix(BASIS);
            GL11.glScalef(1F / 32, 1F / 32, 1F / 32);
            GL11.glTranslatef(-CENTER_X, -CENTER_Y, 0);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(false);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            GL11.glColor4f(1, 1, 1, 1);
            Minecraft mc = Minecraft.getMinecraft();
            mc.getTextureManager()
                .bindTexture(PANEL);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.setColorOpaque_I(0xFFFFFF);
            t.addVertexWithUV(0, 0, 0, 0, 0);
            t.addVertexWithUV(0, 288, 0, 0, 288 / ATLAS);
            t.addVertexWithUV(352, 288, 0, 352 / ATLAS, 288 / ATLAS);
            t.addVertexWithUV(352, 0, 0, 352 / ATLAS, 0);
            int running = 0;
            for (int i = 0; i < states.length; i++) {
                if ("running".equals(states[i])) running++;
                column(i, states[i], progress[i], ticks);
            }
            boolean animate = running > 0 && ticks > 0;
            spiral(t, animate ? ticks * .006 : 0, running > 0);
            if (animate) {
                comet(ticks * .037, 64, CYAN);
                comet(-ticks * .052, 43, 0xFFB660);
                double pulse = 3 + Math.sin(ticks * .14);
                diamond(CENTER_X, CENTER_Y - 92, pulse, 0xF6FFFF);
                diamond(CENTER_X, CENTER_Y + 92, pulse, 0xF6FFFF);
            }
            t.draw();
            for (int i = 0; i < states.length; i++) {
                int center = i < 4 ? 39 : 313;
                int top = 14 + i % 4 * 66;
                int color = color(states[i]);
                label(mc.fontRenderer, NUMBERS[i], center, top + 10, 2.4F, 36, color);
                label(mc.fontRenderer, text("ote.mcc.panel." + states[i]), center, top + 31, 1.45F, 46, color);
            }
            label(mc.fontRenderer, text("ote.tm.mcc.0"), CENTER_X, 19, 1.8F, 106, 0xFFCF72);
            label(
                mc.fontRenderer,
                format("ote.mcc.gui.active", running),
                CENTER_X,
                255,
                1.65F,
                106,
                running > 0 ? CYAN : 0xA8BFDD);
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static void column(int index, String state, int progress, double ticks) {
        boolean right = index >= 4;
        int row = index % 4;
        int[] trace = TRACES[row];
        double cx = trace[trace.length - 2] + .5;
        if (right) cx = 352 - cx;
        double cy = trace[trace.length - 1] + .5;
        int color = color(state);
        boolean active = "running".equals(state);
        diamond(cx, cy, active ? 5 : 3, color);
        diamond(141 + index * 10, 283.5, 2.5, color);
        if (active) {
            diamond(cx, cy, 2.5, 0xF5FFFF);
            if (ticks > 0) {
                // A pulse travels along the corresponding trace to the dial.
                double phase = (ticks + index * 6) % 48 / 48;
                int segments = trace.length / 2 - 1;
                double u = phase * segments;
                int k = (int) u * 2;
                double f = u - (int) u;
                double x = trace[k] + .5 + (trace[k + 2] - trace[k]) * f;
                double y = trace[k + 1] + .5 + (trace[k + 3] - trace[k + 1]) * f;
                diamond(right ? 352 - x : x, y, 2.5, CYAN);
            }
        }
        if (progress > 0) {
            int left = right ? 292 : 18;
            int top = 61 + row * 66;
            double width = 42 * progress / 255D;
            bar(left, top, width, 6, color);
            bar(left, top, width, 1, 0xE2F8FF);
        }
    }

    // Only the transparent spiral turns. The bezel, controller opening and text remain fixed.
    private static void spiral(Tessellator t, double angle, boolean active) {
        double x = Math.cos(angle) * 76;
        double y = Math.sin(angle) * 76;
        t.setColorRGBA_I(0xFFFFFF, active ? 255 : 96);
        t.addVertexWithUV(CENTER_X - x + y, CENTER_Y - y - x, 0, 0, 300 / ATLAS);
        t.addVertexWithUV(CENTER_X - x - y, CENTER_Y - y + x, 0, 0, 452 / ATLAS);
        t.addVertexWithUV(CENTER_X + x - y, CENTER_Y + y + x, 0, 152 / ATLAS, 452 / ATLAS);
        t.addVertexWithUV(CENTER_X + x + y, CENTER_Y + y - x, 0, 152 / ATLAS, 300 / ATLAS);
    }

    private static void axis(ForgeDirection axis) {
        BASIS.put(axis.offsetX)
            .put(axis.offsetY)
            .put(axis.offsetZ)
            .put(0);
    }

    private static int color(String state) {
        return switch (state) {
            case "running" -> CYAN;
            case "empty", "offline" -> 0x859AB6;
            case "standby", "idle", "unlocked" -> 0xBCDFFF;
            case "return", "output" -> 0xC59AFF;
            case "paused", "supply" -> 0xFFCB6A;
            default -> 0xFF786A;
        };
    }

    private static void label(FontRenderer font, String value, int x, int y, float scale, int maxWidth, int color) {
        int width = font.getStringWidth(value);
        scale = Math.min(scale, (float) maxWidth / Math.max(1, width));
        GL11.glPushMatrix();
        GL11.glTranslatef(x - width * scale / 2, y, 0);
        GL11.glScalef(scale, scale, 1);
        font.drawString(value, 0, 0, color);
        GL11.glPopMatrix();
    }

    private static void comet(double angle, int radius, int color) {
        for (int i = 10; i >= 0; i--) {
            double a = angle - Math.copySign(i * .05, angle);
            diamond(
                CENTER_X + radius * Math.cos(a),
                CENTER_Y + radius * Math.sin(a),
                3.2 - .245 * i,
                i == 0 ? 0xFFFFFF : color);
        }
    }

    private static void diamond(double x, double y, double radius, int color) {
        Tessellator.instance.setColorOpaque_I(color);
        vertex(x - radius, y);
        vertex(x, y + radius);
        vertex(x + radius, y);
        vertex(x, y - radius);
    }

    private static void bar(double x, double y, double width, double height, int color) {
        Tessellator.instance.setColorOpaque_I(color);
        vertex(x, y);
        vertex(x, y + height);
        vertex(x + width, y + height);
        vertex(x + width, y);
    }

    private static void vertex(double x, double y) {
        // White texel outside the dial, shared by every tinted quad in this batch.
        Tessellator.instance.addVertexWithUV(x, y, 0, 394.5 / ATLAS, 4.5 / ATLAS);
    }
}
