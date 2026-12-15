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

    // Four rows of 16px tiles. Only the forward face of the hood has eyes.
    private static final int FACE = 0, HOOD = 1, CROWN = 2, GLASS = 3;
    private static final int WING = 4;
    private static final int ROOT = 8, RIBBON = 9, TIP = 10, CURL = 11;
    private static final int HEART = 12, HOT = 13, HEM = 14, FRILL = 15;
    private static final double[] X = { -.55, .55, 1, 1, .55, -.55, -1, -1 };
    private static final double[] Z = { 1, 1, .43, -.43, -1, -1, -.43, .43 };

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
            // Draw only the outward faces so the back of each fin doesn't double its opacity.
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glCullFace(GL11.GL_BACK);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDepthMask(false);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.setBrightness(0xF000F0);
            for (int side = -1; side <= 1; side += 2) wing(t, time, charge, side);
            for (int i = -2; i <= 2; i++) tendril(t, time, charge, i);
            double pulse = Math.sin(time * .13) * .24 + charge * (1.45 + .36 * Math.sin(time * .65));
            int core = charge > .45F ? HOT : HEART;
            band(t, core, 5.4, 0, .5, 4 + pulse);
            band(t, core, .5, 4 + pulse, -5.3, 0);
            band(t, CROWN, 12.5, 0, 9, 8);
            band(t, HOOD, 9, 8, 5.8, 7.8);
            band(t, HOOD, 5.8, 7.8, 5.8, 0);
            band(t, FRILL, -6, 8.9, -8.6, 8.3);
            band(t, FRILL, -8.6, 8.3, -7, 0);
            band(t, GLASS, 5.9, 7.4, -5.8, 10.5);
            band(t, HEM, -5.8, 10.5, -6.8, 10.6);
            t.draw();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    // Multiplied by the atlas alpha. The bell already has transparent panes and brighter seams.
    private static int opacity(int tile) {
        return switch (tile) {
            case GLASS -> 205;
            case HEART, FACE -> 158;
            case HOT -> 197;
            case HEM, TIP -> 139;
            case ROOT, RIBBON, HOOD, CURL -> 105;
            default -> 90;
        };
    }

    private static void band(Tessellator t, int tile, double top, double r1, double bottom, double r2) {
        for (int i = 0; i < 8; i++) {
            int j = (i + 1) % 8;
            int face = tile == HOOD && i == 0 && top != bottom ? FACE : tile;
            t.setColorRGBA_I(i % 2 == 0 ? 0xFFFFFF : 0xDCCAF3, opacity(face));
            vertex(t, face, X[i] * r1, top, Z[i] * r1, false, false);
            vertex(t, face, X[i] * r2, bottom, Z[i] * r2, false, true);
            vertex(t, face, X[j] * r2, bottom, Z[j] * r2, true, true);
            vertex(t, face, X[j] * r1, top, Z[j] * r1, true, false);
        }
    }

    private void wing(Tessellator t, double time, float charge, int s) {
        double wave = Math.sin(time * .085) * (1 - charge) + 2 * charge;
        start(4 * s, 8.6, 0, 0, 0);
        link(t, WING, 14 * s, 7.5 + wave, -3, 4.4, 10);
        link(t, WING + 1, 23 * s, 9 + wave * 2.4, -3, 3.3, 7.5);
        link(t, WING + 2, 28 * s, 12.6 + wave * 3.8, -4, 2.6, 4.8);
        link(t, WING + 3, 30 * s, 18 + wave * 4.5, -5, 0, 0);
        start(5 * s, 8, 6, 2, 1.7);
        link(t, CURL, 9 * s, 2.8, 10, 1.55, 1.3);
        link(t, CURL, 11 * s, 2, 10, 1, 1);
        link(t, CURL, 12 * s, 2.7, 10, .85, .85);
        link(t, CURL, 12.3 * s, 4, 9, 0, 0);
    }

    private void tendril(Tessellator t, double time, float charge, int index) {
        double phase = time * .095 + index * .75;
        double length = 24 - 3.6 * Math.abs(index);
        double x = index * 3.5;
        double z = index % 2 == 0 ? 1 : -3.8;
        start(x, -7.6, z, 0, 0);
        for (int i = 1; i <= 7; i++) {
            double sway = (1 - charge) * Math.min(i * .68, 3.2);
            double width = i == 7 ? 0 : 1.32 - i * .085;
            double dx = sway * Math.sin(phase - i * .98) + index * i * .35;
            double dz = sway * Math.cos(phase - i * .82);
            int tile = i <= 2 ? ROOT : i >= 6 ? TIP : RIBBON;
            link(t, tile, x + dx, -7.5 - i * length / 7, z + dz, width, width);
        }
    }

    // Connect successive diamond sections along the wing or down a tendril, without allocating a mesh per frame.
    private double px, py, pz, pw, pd;

    private void start(double x, double y, double z, double w, double d) {
        px = x;
        py = y;
        pz = z;
        pw = w;
        pd = d;
    }

    private void link(Tessellator t, int tile, double x, double y, double z, double w, double d) {
        boolean horizontal = tile < ROOT || tile == CURL;
        boolean mirrored = horizontal && x < px;
        for (int i = 0; i < 4; i++) {
            t.setColorRGBA_I(i == 0 ? 0xFFFFFF : i == 3 ? 0xD6BEEA : 0x9378AF, opacity(tile));
            int a = mirrored ? i + 1 : i;
            int b = mirrored ? i : i + 1;
            edge(t, tile, horizontal, px, py, pz, pw, pd, a, false, mirrored);
            edge(t, tile, horizontal, px, py, pz, pw, pd, b, false, !mirrored);
            edge(t, tile, horizontal, x, y, z, w, d, b, true, !mirrored);
            edge(t, tile, horizontal, x, y, z, w, d, a, true, mirrored);
        }
        start(x, y, z, w, d);
    }

    private static void edge(Tessellator t, int tile, boolean horizontal, double x, double y, double z, double w,
        double d, int i, boolean end, boolean bottom) {
        double a = i == 0 || i == 4 ? w : i == 2 ? -w : 0;
        double b = i == 1 ? d : i == 3 ? -d : 0;
        vertex(t, tile, horizontal ? x : x + a, horizontal ? y + a : y, z + b, end, bottom);
    }

    private static void vertex(Tessellator t, int tile, double x, double y, double z, boolean right, boolean bottom) {
        double u = (tile % 4 * 16 + (right ? 15.96 : .04)) / 64;
        double v = (tile / 4 * 16 + (bottom ? 15.96 : .04)) / 64;
        t.addVertexWithUV(x, y, z, u, v);
    }
}
