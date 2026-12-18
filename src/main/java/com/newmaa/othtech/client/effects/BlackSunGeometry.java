package com.newmaa.othtech.client.effects;

import static java.lang.Math.cos;
import static java.lang.Math.sin;

import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** No world-side placeholders or spawned particles. Batch each machine's luminous surfaces into one draw. */
@SideOnly(Side.CLIENT)
final class BlackSunGeometry {

    private static final double TAU = 2 * Math.PI;
    private static final int WHITE = 0xFFF6C9;
    private static final int SOLAR = 0xFFAD26;
    private static final int ICE = 0xB7EDFF;

    private final Tessellator mesh = Tessellator.instance;
    private final double time;
    private final double opacity;
    private final boolean detail;
    private final int steps;

    private BlackSunGeometry(double time, double opacity, boolean detail) {
        this.time = time;
        this.opacity = opacity;
        this.detail = detail;
        steps = detail ? 64 : 24;
    }

    /** An opaque sphere supplies the depth occlusion for the far side of the tilted disk. */
    private void horizon(double radius) {
        int slices = detail ? 36 : 18;
        int bands = slices / 2;
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDepthMask(true);
        mesh.startDrawingQuads();
        mesh.setColorOpaque_I(0x020108);
        for (int i = 0; i < bands; i++) {
            double lower = Math.PI * (i / (double) bands - .5);
            double upper = lower + Math.PI / bands;
            for (int j = 0; j < slices; j++) {
                double a = TAU * j / slices;
                double b = a + TAU / slices;
                sphereVertex(radius, lower, a);
                sphereVertex(radius, lower, b);
                sphereVertex(radius, upper, b);
                sphereVertex(radius, upper, a);
            }
        }
        mesh.draw();
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
    }

    private void sphereVertex(double radius, double latitude, double longitude) {
        double ring = radius * cos(latitude);
        mesh.addVertex(ring * cos(longitude), radius * sin(latitude), ring * sin(longitude));
    }

    static void ignite(double time, double phase, double opacity, boolean detail) {
        if (phase < .18) return;
        BlackSunGeometry geometry = new BlackSunGeometry(time, opacity, detail);
        geometry.collapse(phase);
    }

    private void collapse(double phase) {
        double charge = BlackSunAnimation.ramp(phase, .18, .60);
        double burst = BlackSunAnimation.ramp(phase, .59, .82);
        mesh.startDrawingQuads();
        if (phase < .62) {
            for (int i = 0; i < 3; i++) {
                double r = .22 + (1 - charge) * (4 + i * 1.55);
                orbit(0, 0, r, .23, r * (i - 1) * .7, -time * 4, ICE, .72);
            }
            for (int i = 0; i < (detail ? 72 : 20); i++) {
                double u = fraction(i * .618 - time * .9);
                double angle = i * 2.4 - time * 2 - u;
                double r = u * 8 * (1 - charge * .7);
                packet(r * cos(angle), r * .65 * sin(5 * i), r * sin(angle), .12, SOLAR, (1 - u) * .9);
            }
        }
        double light = charge * (1 - burst);
        packet(0, 0, 0, .18 + light * 1.25, WHITE, light);
        packet(0, 0, 0, .3 + light * 2.2, ICE, light * .43);
        if (burst > 0) orbit(0, 0, 1 + 9 * burst, .55, burst, -time, WHITE, 1 - burst);
        mesh.draw();
    }

    /** Compatible path: draw the near disk over an opaque horizon and bend its far image around the limb. */
    static void hole(double time, double radius, double power, double opacity, boolean detail, double x, double y,
        double z) {
        BlackSunGeometry geometry = new BlackSunGeometry(time, opacity, detail);
        double r = radius * Math.sqrt(opacity);
        geometry.horizon(r);
        geometry.accretion(r, power, x, y, z);
    }

    private void accretion(double horizon, double power, double x, double y, double z) {
        double edge = horizon + .18;
        int bands = detail ? 18 : 8;
        double width = (9.8 - edge) / bands;
        double light = .11 + .89 * power;
        mesh.startDrawingQuads();
        for (int i = 0; i < bands; i++) {
            double u = i / (double) bands;
            double r = edge + (i + .5) * width;
            double phase = -time * 3 * Math.pow(edge / r, 1.5) - u * 5;
            int tint = i == 0 ? WHITE : u < .32 ? SOLAR : u < .72 ? 0xFF5E24 : 0xC43252;
            orbit(0, 0, r, width * 1.09, r * .10, phase, tint, (1 - u) * light);
        }
        orbit(0, 0, edge, .15, edge * .10, -time, WHITE, light);
        // Screen-plane basis from the sight line and disk normal. Unlike a fixed tilted hoop the arc
        // follows the observer around the machine and flattens into the disk for polar views.
        double distance = Math.sqrt(x * x + y * y + z * z);
        if (distance > horizon) {
            x /= distance;
            y /= distance;
            z /= distance;
            double rightX = z + .10 * y, rightY = -.10 * x, rightZ = -x;
            double length = Math.sqrt(rightX * rightX + rightY * rightY + rightZ * rightZ);
            if (length < .0001) {
                rightX = 1;
                rightY = rightZ = 0;
            } else {
                rightX /= length;
                rightY /= length;
                rightZ /= length;
            }
            double upX = y * rightZ - z * rightY;
            double upY = z * rightX - x * rightZ;
            double upZ = x * rightY - y * rightX;
            double depth = horizon * horizon / distance;
            double rim = Math.sqrt(horizon * horizon - depth * depth);
            for (int i = 0; i < (detail ? 6 : 3); i++) {
                double u = i / (detail ? 6D : 3D);
                for (int j = 0; j < steps; j++) {
                    double a = TAU * j / steps;
                    double glow = .68 + .17 * cos(3 * a - 2 * time + i) + .15 * cos(a);
                    color(i == 0 ? WHITE : u < .5 ? SOLAR : 0xFF5625, glow * light * (1 - u));
                    for (int k = 0; k < 4; k++) {
                        double theta = (k == 1 || k == 2) ? a + TAU / steps : a;
                        double r = rim * (1.015 + .31 * u * Math.abs(sin(theta)) * length)
                            + (k >= 2 ? .11 + u * .28 : 0);
                        double horizontal = r * cos(theta), vertical = r * sin(theta);
                        mesh.addVertex(
                            x * depth + horizontal * rightX + vertical * upX,
                            y * depth + horizontal * rightY + vertical * upY,
                            z * depth + horizontal * rightZ + vertical * upZ);
                    }
                }
            }
        }
        if (detail && power > 0) {
            for (int i = 0; i < 42; i++) {
                double u = fraction(i * .618033989 - time * .26);
                double a = i * 2.39996 + time * 1.5 - u * u * 3;
                double r = edge + u * (9.7 - edge);
                packet(
                    r * cos(a),
                    r * .10 * sin(a) + u * sin(i * 17),
                    r * sin(a),
                    .105,
                    i % 4 == 0 ? ICE : SOLAR,
                    .82 * power * (1 - u));
            }
        }
        mesh.draw();
    }

    private void orbit(double x, double y, double r, double width, double slope, double phase, int tint, double alpha) {
        for (int i = 0; i < steps; i++) {
            double a = TAU * i / steps;
            double b = a + TAU / steps;
            double ya = y + slope * sin(a);
            double yb = y + slope * sin(b);
            color(tint, alpha * (.71 + .22 * cos(2 * (a - phase)) + .07 * sin(7 * (a - phase))));
            polar(x, ya - width * .26, r - width * .5, a);
            polar(x, yb - width * .26, r - width * .5, b);
            polar(x, yb + width * .26, r + width * .5, b);
            polar(x, ya + width * .26, r + width * .5, a);
        }
    }

    private void polar(double x, double y, double radius, double angle) {
        mesh.addVertex(x + radius * cos(angle), y, radius * sin(angle));
    }

    private void packet(double x, double y, double z, double r, int tint, double alpha) {
        // Three intersecting diamonds remain visible from any approach without relying on wide GL lines.
        color(tint, alpha);
        mesh.addVertex(x - r, y, z);
        mesh.addVertex(x, y + r, z);
        mesh.addVertex(x + r, y, z);
        mesh.addVertex(x, y - r, z);
        mesh.addVertex(x, y, z - r);
        mesh.addVertex(x, y + r, z);
        mesh.addVertex(x, y, z + r);
        mesh.addVertex(x, y - r, z);
        mesh.addVertex(x - r, y, z);
        mesh.addVertex(x, y, z - r);
        mesh.addVertex(x + r, y, z);
        mesh.addVertex(x, y, z + r);
    }

    private void color(int rgb, double alpha) {
        mesh.setColorRGBA_I(rgb, (int) (255 * Math.min(1, alpha * opacity)));
    }

    private static double fraction(double value) {
        return value - Math.floor(value);
    }
}
