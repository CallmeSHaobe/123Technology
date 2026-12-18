package com.newmaa.othtech.client.effects;

import static java.lang.Math.PI;
import static java.lang.Math.abs;
import static java.lang.Math.cos;
import static java.lang.Math.floor;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.round;
import static java.lang.Math.sin;
import static java.lang.Math.sqrt;

import java.util.Arrays;

import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Model-space quads for the three processing machines. +Z points to the controller face. */
@SideOnly(Side.CLIENT)
abstract class BlackSunProcessorRenderer {

    @FunctionalInterface
    interface Matter {

        /** Four poles, each containing A, B, normalPhase and axisPhase in model coordinates. */
        boolean draw(float[] fields, double opacity);
    }

    static final double TAU = 2 * PI;
    static final int GOLD = 0xffac29, AMBER = 0xff6014, WHITE = 0xfff6cc, CYAN = 0x28edff, ICE = 0xb5ecff;
    static final V UP = new V().set(0, 1, 0);

    private static final BlackSunSiphonRenderer SIPHON = new BlackSunSiphonRenderer();
    private static final BlackSunBreederRenderer BREEDER = new BlackSunBreederRenderer();
    private static final BlackSunRegeneratorRenderer REGENERATOR = new BlackSunRegeneratorRenderer();

    boolean detail;
    private double opacity;

    static boolean draw(int kind, int tier, double time, double opacity, boolean detail, Matter matter, int mask) {
        if (opacity <= 0 || (kind == 1 && (mask & 3) == 0)) return false;
        BlackSunProcessorRenderer scene = switch (kind) {
            case 0 -> SIPHON;
            case 1 -> BREEDER;
            case 3 -> REGENERATOR;
            default -> null;
        };
        if (scene == null) return false;
        scene.detail = detail;
        scene.opacity = opacity;
        resetVectors();
        Tessellator mesh = Tessellator.instance;
        mesh.startDrawingQuads();
        scene.emit(time, tier > 0, mask);
        boolean cloud = scene == BREEDER && (mask & 1) != 0 && BREEDER.hasMatter();
        mesh.draw();
        if (!cloud) return false;
        if (detail && matter != null && matter.draw(BREEDER.fields, opacity)) return true;
        // Mask the bright white ribs behind the cloud instead of burning its filaments to white.
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        try {
            mesh.startDrawingQuads();
            BREEDER.fallback();
            mesh.draw();
        } finally {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        }
        return false;
    }

    abstract void emit(double time, boolean uxv, int mask);

    // Single render thread, like Tessellator. Rewind between independent parts of a machine.
    // No temporary vector, including a ribbon endpoint, may outlive a reset.
    private static V[] scratch = new V[512];
    private static int cursor;

    static void resetVectors() {
        cursor = 0;
    }

    static V p(double x, double y, double z) {
        if (cursor == scratch.length) scratch = Arrays.copyOf(scratch, cursor * 2);
        V v = scratch[cursor];
        if (v == null) scratch[cursor] = v = new V();
        cursor++;
        return v.set(x, y, z);
    }

    static final class V {

        double x, y, z;

        private V set(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
            return this;
        }

        V plus(V b) {
            return p(x + b.x, y + b.y, z + b.z);
        }

        V plus(double dx, double dy, double dz) {
            return p(x + dx, y + dy, z + dz);
        }

        V sub(V b) {
            return p(x - b.x, y - b.y, z - b.z);
        }

        V mul(double s) {
            return p(x * s, y * s, z * s);
        }

        V unit() {
            return mul(1 / max(1e-9, sqrt(x * x + y * y + z * z)));
        }

        V cross(V b) {
            return p(y * b.z - z * b.y, z * b.x - x * b.z, x * b.y - y * b.x);
        }
    }

    static V polar(double r, double y, double a) {
        return p(r * cos(a), y, r * sin(a));
    }

    static double fract(double x) {
        return x - floor(x);
    }

    static double clamp(double x) {
        return max(0, min(1, x));
    }

    static int mix(int a, int b, double u) {
        int value = 0;
        for (int shift = 0; shift < 24; shift += 8) {
            int left = (a >> shift) & 255, right = (b >> shift) & 255;
            value |= (int) round(left + (right - left) * clamp(u)) << shift;
        }
        return value;
    }

    private void vertex(double x, double y, double z, int tint, double alpha) {
        Tessellator mesh = Tessellator.instance;
        mesh.setColorRGBA_I(tint, (int) round(255 * clamp(alpha) * opacity));
        mesh.addVertex(x, y, z);
    }

    private void vertex(V v, int tint, double alpha) {
        vertex(v.x, v.y, v.z, tint, alpha);
    }

    final void quad(V a, V b, V c, V d, int color, double alpha) {
        vertex(a, color, alpha);
        vertex(b, color, alpha);
        vertex(c, color, alpha);
        vertex(d, color, alpha);
    }

    final void band(V a, V b, V da, V db, int color, double alphaA, double alphaB) {
        vertex(a.x - da.x, a.y - da.y, a.z - da.z, color, 0);
        vertex(b.x - db.x, b.y - db.y, b.z - db.z, color, 0);
        vertex(b, color, alphaB);
        vertex(a, color, alphaA);
        vertex(a, color, alphaA);
        vertex(b, color, alphaB);
        vertex(b.x + db.x, b.y + db.y, b.z + db.z, color, 0);
        vertex(a.x + da.x, a.y + da.y, a.z + da.z, color, 0);
    }

    final void ray(V a, V b, double r, int color, double alpha) {
        V axis = b.sub(a)
            .unit(),
            side = axis.cross(abs(axis.y) > .96 ? p(1, 0, 0) : UP)
                .unit()
                .mul(r);
        V up = axis.cross(side);
        band(a, b, side, side, color, alpha, alpha);
        band(a, b, up, up, color, alpha, alpha);
    }

    final void gem(V c, double rx, double ry, double rz, int color, double alpha) {
        V top = c.plus(0, ry, 0), bottom = c.plus(0, -ry, 0);
        V right = c.plus(rx, 0, 0), front = c.plus(0, 0, rz), left = c.plus(-rx, 0, 0), back = c.plus(0, 0, -rz);
        quad(top, right, bottom, front, color, alpha * .51);
        quad(top, front, bottom, left, color, alpha * .81);
        quad(top, left, bottom, back, color, alpha * .36);
        quad(top, back, bottom, right, color, alpha * .64);
    }

    // Degenerate quads form a smooth radial gradient on any tilted plane.
    final void halo(V c, V a, V b, int col, double alpha, int sides) {
        double x = c.x + a.x, y = c.y + a.y, z = c.z + a.z;
        for (int j = 1; j <= sides; j++) {
            vertex(c, col, alpha);
            vertex(x, y, z, col, 0);
            double u = TAU * j / sides, ca = cos(u), sa = sin(u);
            x = c.x + a.x * ca + b.x * sa;
            y = c.y + a.y * ca + b.y * sa;
            z = c.z + a.z * ca + b.z * sa;
            vertex(x, y, z, col, 0);
            vertex(c, col, alpha);
        }
    }

    final void glow(V c, double r, int color, double alpha) {
        int sides = detail ? 8 : 5;
        V x = p(r, 0, 0), y = p(0, r, 0), z = p(0, 0, r);
        halo(c, x, y, color, alpha, sides);
        halo(c, y, z, color, alpha, sides);
        halo(c, z, x, color, alpha, sides);
    }
}
