package com.newmaa.othtech.common.dimensions.solar;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.OTHTechnology;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class SolarWispRenderer extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        OTHTechnology.MODID,
        "textures/entity/solar_wisp.png");

    // The lower half of the 64px atlas repeats the same 16px cells in the warning colours.
    private static final int EYES = 0, HOOD = 1, CROWN = 2, HEM = 3, GLASS = 4, HEART = 5, WING = 6, TENDRIL = 7;
    private static final int HOT = 8;

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        double time = entity.ticksExisted + partialTicks + (entity.getEntityId() & 63);
        float charge = ((EntitySolarWisp) entity).charge(partialTicks);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            bindEntityTexture(entity);
            GL11.glTranslated(x, y + .75 + .05 * Math.sin(time * .09), z);
            GL11.glRotatef(-yaw, 0, 1, 0);
            GL11.glScaled(.0625, .0625, .0625);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glCullFace(GL11.GL_BACK);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDepthMask(false);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.setBrightness(0xF000F0);
            draw(t, time, charge);
            t.draw();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    // 42 quads in one batch: two fins, five crossed trails, and three boxes. Draw the glass over the heart.
    private static void draw(Tessellator t, double time, float charge) {
        int warning = charge > 0 ? HOT : 0;
        int flare = charge > .45F ? HOT : 0;
        double flutter = Math.sin(time * .085) * (1 - charge);
        t.setColorRGBA_I(0xFFFFFF, 235);
        for (int side = -1; side <= 1; side += 2) {
            double span = side * (17 + 5 * charge);
            double lift = 2 + 3 * flutter + 11 * charge;
            quad(t, WING + warning, 16, 12, side * 6, 11, -2, span, lift, -6, 0, -12, 0, true);
        }
        for (int i = -2; i <= 2; i++) {
            double phase = time * .095 + i * .75;
            double sway = 1.8 * (1 - charge);
            double x = i * 3.2, z = i % 2 == 0 ? 2 : -3;
            double dx = i * 1.65 + sway * Math.sin(phase);
            double dy = -19 + 3 * Math.abs(i);
            double dz = sway * Math.cos(phase);
            quad(t, TENDRIL + flare, 5, 16, x - 2, -7, z, 4, 0, 0, dx, dy, dz, true);
            quad(t, TENDRIL + flare, 5, 16, x, -7, z - 2, 0, 0, 4, dx, dy, dz, true);
        }

        double pulse = .23 * Math.sin(time * .13) + charge * (1.65 + .35 * Math.sin(time * .65));
        double r = 2.8 + pulse;
        int heart = HEART + warning;
        box(t, r, -2 + r, -2 - r, heart, heart, heart, heart, 8, 8);
        // Both sides of the seam must sit behind the hood and the near glass in the translucent pass.
        t.setColorRGBA_I(0xDFD6F2, 255);
        quad(t, HEM + flare, 16, 16, -8, 3, -8, 16, 0, 0, 0, 0, 16, true);
        box(t, 7, 12, 3, EYES + warning, HOOD + warning, CROWN + flare, -1, 16, 10);
        box(t, 8, 3, -8, GLASS + flare, GLASS + flare, -1, HEM + flare, 16, 12);
    }

    private static void box(Tessellator t, double r, double top, double bottom, int front, int side, int cap, int base,
        int w, int h) {
        double d = r * 2, dy = bottom - top;
        t.setColorRGBA_I(0xFFFFFF, 255);
        quad(t, front, w, h, -r, top, r, d, 0, 0, 0, dy, 0, false);
        if (cap >= 0) quad(t, cap, w, w, -r, top, -r, d, 0, 0, 0, 0, d, false);
        t.setColorRGBA_I(0xDFD6F2, 255);
        quad(t, side, w, h, r, top, r, 0, 0, -d, 0, dy, 0, false);
        quad(t, side, w, h, -r, top, -r, 0, 0, d, 0, dy, 0, false);
        quad(t, side, w, h, r, top, -r, -d, 0, 0, 0, dy, 0, false);
        t.setColorRGBA_I(0xBAACD8, 255);
        if (base >= 0) quad(t, base, w, w, -r, bottom, r, d, 0, 0, 0, 0, -d, false);
    }

    // Top left, then the two edge vectors. Flat surfaces need reverse winding as well.
    private static void quad(Tessellator t, int tile, int w, int h, double x, double y, double z, double ux, double uy,
        double uz, double vx, double vy, double vz, boolean bothSides) {
        double u = (tile % 4 * 16 + .04) / 64, v = (tile / 4 * 16 + .04) / 64;
        double endU = u + (w - .08) / 64, endV = v + (h - .08) / 64;
        t.addVertexWithUV(x, y, z, u, v);
        t.addVertexWithUV(x + vx, y + vy, z + vz, u, endV);
        t.addVertexWithUV(x + ux + vx, y + uy + vy, z + uz + vz, endU, endV);
        t.addVertexWithUV(x + ux, y + uy, z + uz, endU, v);
        if (bothSides) {
            t.addVertexWithUV(x, y, z, u, v);
            t.addVertexWithUV(x + ux, y + uy, z + uz, endU, v);
            t.addVertexWithUV(x + ux + vx, y + uy + vy, z + uz + vz, endU, endV);
            t.addVertexWithUV(x + vx, y + vy, z + vz, u, endV);
        }
    }
}
