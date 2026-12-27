package com.newmaa.othtech.client.effects;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;

/** Block units about the centre of the 7x7x7 working volume. All four arms share a radial pose. */
final class WireChamberModel {

    private static final int BLACK = 0x202935, DARK = 0x364554, STEEL = 0x647787, SILVER = 0xA6B8C2, WHITE = 0xDCE5E0,
        ORANGE = 0xFFA133, CYAN = 0x57E3EF, RED = 0xFF3930, BEAM = 0xFF7965;
    private static final int[][] FACES = { { 4, 5, 7, 6 }, { 1, 0, 2, 3 }, { 5, 1, 3, 7 }, { 0, 4, 6, 2 },
        { 6, 7, 3, 2 }, { 0, 1, 5, 4 } };
    private static final double[] LIGHT = { .85, .85, .68, .68, 1, .52 };
    private final double[] vx = new double[8], vy = new double[8], vz = new double[8];
    private double cosYaw = 1, sinYaw;

    static double ramp(double p, double start, double end) {
        double t = Math.max(0, Math.min(1, (p - start) / (end - start)));
        return t * t * (3 - 2 * t);
    }

    void yaw(double radians) {
        cosYaw = Math.cos(radians);
        sinYaw = Math.sin(radians);
    }

    void machinery(double p, double merge, double laser) {
        double reach = ramp(p, .075, .30) * (1 - ramp(p, .76, .916));
        double drop = ramp(p, .16, .34) * (1 - ramp(p, .71, .84));
        yaw(0);
        box(0, -3.32, 0, 7, .36, 7, BLACK);
        box(0, -3.02, 0, 6.9, .24, 6.9, STEEL);
        box(0, -2.74, 0, 5.26, .32, 5.26, DARK);
        box(0, -2.555, 0, 5, .05, 5, BLACK);
        box(0, -2.54, 0, 2.25, .055, 2.25, CYAN);
        box(0, -2.52, 0, 1.93, .04, 1.93, STEEL);
        box(0, 3.385, 0, 1, .23, 1, STEEL);
        yaw(-Math.PI / 4);
        box(0, 3.29, 0, 6.06 * Math.sqrt(2), .19, .32, DARK);
        for (int i = 0; i < 4; i++) {
            double angle = i * Math.PI / 2;
            yaw(angle);
            box(3.08, -3.04, 3.08, .82, .87, .82, STEEL);
            box(3.375, .025, 3.375, .123, 5.42, .123, STEEL);
            box(3.05, 3.05, 3.05, .88, .90, .88, DARK);
            box(3.05, 3.22, 3.05, .90, .21, .90, ORANGE);
            box(3.24, 3.27, 0, .235, .235, 5.4, STEEL);
            box(3.27, -2.83, 0, .24, .22, 5.4, SILVER);
            box(3.487, -3.27, 0, .024, .086, 2.95, CYAN);
            box(3.105, -1.51, 0, .27, 2.72, .29, DARK);
            box(3.115, 0, 0, .56, .63, .63, STEEL);
            box(3.39, 0, 0, .16, .48, .48, DARK);
            box(2.75, 0, 0, .26, .45, .45, BLACK);
            int lens = laser > 0 ? RED : 0x8B2724;
            box(2.56, 0, 0, .12, .29, .29, lens);
            box(3.481, 0, 0, .032, .15, .15, lens);
            yaw(angle + Math.PI / 2);
            arm(reach, merge);
        }
        drill(drop, p);
        if (p > .672 && p < .9) {
            yaw(0);
            double size = ramp(p, .672, .78);
            box(0, 0, 0, .79 * size, .25 * size, .25 * size, p >= .87 ? CYAN : SILVER);
        }
    }

    private static final double WALL = -2.985;

    private void arm(double extension, double merge) {
        // Local X runs along the wall. Even the closed jaws stop outside the 5-block cavity.
        double reach = extension * (.72 + .28 * merge);
        double wrist = 1.92 - 1.04 * reach, height = 2.41 - 1.88 * reach;
        double elbow = 2.83 - .49 * reach, bend = 1.59 - .44 * reach;
        link(2.96, 2.84, elbow, bend, .445, SILVER);
        link(elbow, bend, wrist, height, .35, WHITE);
        box(elbow, bend, WALL, .57, .57, .61, BLACK);
        box(wrist, height, WALL, .44, .45, .39, DARK);
        for (int s = -1; s <= 1; s += 2) {
            box(elbow, bend, WALL + .321 * s, .32, .32, .056, ORANGE);
            double jaw = wrist + s * (.28 - .12 * reach);
            box(jaw, height, -2.825, .13, .16, .34, SILVER);
            box(jaw, height, -2.60 + .02 * reach, .15, .27, .16, BLACK);
        }
    }

    private void link(double x, double y, double endX, double endY, double width, int color) {
        double dx = endX - x, dy = endY - y;
        double length = Math.hypot(dx, dy), tilt = Math.atan2(dy, dx);
        cuboid(x + dx * .5, y + dy * .5, WALL, length, width * .67, width * .66, tilt, DARK, 255, null);
        cuboid(x + dx * .47, y + dy * .47, WALL, length * .7, width, width, tilt, color, 255, null);
        cuboid(x + dx * .69, y + dy * .69, WALL, length * .14, width + .025, width + .025, tilt, ORANGE, 255, null);
    }

    private void drill(double drop, double p) {
        double tip = 2.79 - .29 * drop;
        yaw(0);
        box(0, 3.242, 0, .81, .2, .81, DARK);
        box(0, 3.181, 0, .84, .098, .84, ORANGE);
        box(0, tip + .583, 0, .64, .14, .64, STEEL);
        // Square drill sections repeat every quarter turn. Finish on the idle orientation.
        double spin = Math.max(0, Math.min(1, (p - .173) / .60)) * Math.PI * 4;
        for (int i = 0; i < 5; i++) {
            yaw(spin + i * .63);
            double width = .16 + .093 * i;
            box(0, tip + .053 + i * .105, 0, width, .106, width, i % 2 == 0 ? WHITE : STEEL);
        }
    }

    void beams(double strength, boolean glow) {
        double width = strength * (glow ? .15 : .045);
        for (int i = 0; i < 4; i++) {
            yaw(i * Math.PI / 2);
            cuboid(1.25, 0, 0, 2.5, width, width, 0, glow ? RED : BEAM, glow ? 148 : 255, null);
        }
    }

    void outline() {
        for (int i = 0; i < 4; i++) {
            yaw(i * Math.PI / 2);
            cuboid(2.51, 0, 2.51, .02, 5, .02, 0, CYAN, 84, null);
            for (int s = -1; s <= 1; s += 2) {
                cuboid(2.51, s * 2.51, 0, .02, .02, 5.02, 0, CYAN, 84, null);
            }
        }
    }

    private void box(double x, double y, double z, double w, double h, double d, int color) {
        cuboid(x, y, z, w, h, d, 0, color, 255, null);
    }

    // Rotate in the arm plane first, then around the chamber's vertical axis. Batch all opaque parts together.
    void cuboid(double x, double y, double z, double w, double h, double d, double tilt, int color, int alpha,
        IIcon icon) {
        double c = Math.cos(tilt), s = Math.sin(tilt);
        for (int i = 0; i < 8; i++) {
            double dx = (i & 1) == 0 ? -w / 2 : w / 2;
            double dy = (i & 2) == 0 ? -h / 2 : h / 2;
            double a = x + dx * c - dy * s;
            double b = z + ((i & 4) == 0 ? -d / 2 : d / 2);
            vx[i] = a * cosYaw - b * sinYaw;
            vy[i] = y + dx * s + dy * c;
            vz[i] = b * cosYaw + a * sinYaw;
        }
        faces(color, color, alpha, alpha, icon, false, 0, 1);
    }

    // Two rectangular cross sections in a corner's diagonal plane. Omit internal caps between slices.
    void slice(double length, double a, double b, double wa, double wb, double ha, double hb, int sideColor,
        int topColor, int sideAlpha, int topAlpha, IIcon icon) {
        for (int i = 0; i < 8; i++) {
            boolean end = (i & 1) != 0;
            double x = length * (end ? b : a);
            double z = (end ? wb : wa) * ((i & 4) == 0 ? -1 : 1);
            vx[i] = x * cosYaw - z * sinYaw;
            vy[i] = (end ? hb : ha) * ((i & 2) == 0 ? -1 : 1);
            vz[i] = z * cosYaw + x * sinYaw;
        }
        faces(sideColor, topColor, sideAlpha, topAlpha, icon, true, a, b);
    }

    void rim(double a, double b, double wa, double wb, double ha, double hb, int color, int alpha) {
        if (alpha <= 0) return;
        Tessellator t = Tessellator.instance;
        t.setColorRGBA(color >> 16 & 255, color >> 8 & 255, color & 255, alpha);
        for (int s = -1; s <= 1; s += 2) {
            double za = s * wa, zb = s * wb;
            double ia = s * Math.max(0, wa - .027), ib = s * Math.max(0, wb - .027);
            point(t, a, ha, s > 0 ? za : ia);
            point(t, b, hb, s > 0 ? zb : ib);
            point(t, b, hb, s > 0 ? ib : zb);
            point(t, a, ha, s > 0 ? ia : za);
        }
    }

    private void point(Tessellator t, double x, double y, double z) {
        t.addVertex(x * cosYaw - z * sinYaw, y, z * cosYaw + x * sinYaw);
    }

    private void faces(int wall, int top, int wallAlpha, int topAlpha, IIcon icon, boolean stream, double a, double b) {
        Tessellator t = Tessellator.instance;
        for (int side = 0; side < FACES.length; side++) {
            if (stream && (side == 2 || side == 3)) continue;
            int color = side == 4 ? top : wall;
            int alpha = side == 4 ? topAlpha : wallAlpha;
            double light = alpha < 255 || color == RED || color == CYAN || color == BEAM ? 1 : LIGHT[side];
            t.setColorRGBA(
                (int) ((color >> 16 & 255) * light),
                (int) ((color >> 8 & 255) * light),
                (int) ((color & 255) * light),
                alpha);
            for (int j = 0; j < 4; j++) {
                int v = FACES[side][j];
                if (icon == null) t.addVertex(vx[v], vy[v], vz[v]);
                else {
                    double u = stream ? ((v & 1) == 0 ? a : b) : (j == 0 || j == 3 ? 0 : 1);
                    t.addVertexWithUV(
                        vx[v],
                        vy[v],
                        vz[v],
                        icon.getMinU() + u * (icon.getMaxU() - icon.getMinU()),
                        j < 2 ? icon.getMaxV() : icon.getMinV());
                }
            }
        }
    }
}
