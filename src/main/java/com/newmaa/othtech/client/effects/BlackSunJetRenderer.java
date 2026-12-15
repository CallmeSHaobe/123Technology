package com.newmaa.othtech.client.effects;

import static java.lang.Math.cos;
import static java.lang.Math.sin;

import net.minecraft.client.renderer.Tessellator;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Local to the arm assembly, +Z toward the panel. The caller supplies depth testing and additive blending. */
@SideOnly(Side.CLIENT)
final class BlackSunJetRenderer {

    static final int UPPER = 1;
    static final int LOWER = 2;
    static final int ARMS = 4;
    static final int PANEL = 8;
    // The field floats below the assembly origin. The arm anchors and front panel stay on the casing.
    static final double CORE_Y = -1.5;

    private final Tessellator mesh = Tessellator.instance;
    private final double time;
    private final boolean detail;
    private double px, py, pz, dx, dy, dz, brightness;

    private BlackSunJetRenderer(double time, boolean detail) {
        this.time = time;
        this.detail = detail;
    }

    static void draw(double time, double radius, double power, boolean detail, int mask, double upperFade,
        double lowerFade, double armsFade, double panelFade) {
        // During ignition the panel lights up before the arms, and the jets ignite last.
        if (upperFade <= 0) mask &= ~UPPER;
        if (lowerFade <= 0) mask &= ~LOWER;
        if (armsFade <= 0) mask &= ~ARMS;
        if (panelFade <= 0) mask &= ~PANEL;
        if (power <= 0 || (mask & (UPPER | LOWER | ARMS | PANEL)) == 0) return;
        BlackSunJetRenderer jets = new BlackSunJetRenderer(time, detail);
        jets.mesh.startDrawingQuads();
        if ((mask & UPPER) != 0) jets.jet(1, radius, power * upperFade);
        if ((mask & LOWER) != 0) jets.jet(-1, radius, power * lowerFade);
        if ((mask & ARMS) != 0) {
            jets.outerDisk(power * armsFade);
            for (int arm = 0; arm < STREAMS.length; arm++) jets.feed(arm, power * armsFade);
        }
        if ((mask & PANEL) != 0) jets.panel(power * panelFade);
        jets.mesh.draw();
    }

    private static final double UPPER_GATE = 17.5;
    private static final double LOWER_GATE = 22.75;
    private static final int SECTORS = 8;

    private void jet(int sign, double radius, double opacity) {
        boolean upper = sign > 0;
        double growth = Math.max(0, Math.min(1, (radius - 1.5) / 5.5));
        double end = upper ? 32 + 43 * growth : 28;
        double root = Math.max(.5, radius - .4);
        double clock = 6.4 * time - .52 * sign;
        int sections = upper ? (detail ? 64 : 16) : (detail ? 28 : 8);
        int strands = detail ? (upper ? 6 : 5) : 1;
        // Spend the old helix budget on the field emitters and a pair of crossed, feathered layers.
        for (int layer = -4; layer < strands; layer++) {
            double angle = layer < 0 ? layer * Math.PI * .5 + (layer < -2 ? 0 : .73) : layer * 2.39996 + sign * .47;
            double sx = cos(angle), sz = sin(angle);
            for (int i = 0; i <= sections; i++) {
                double u = i / (double) sections;
                double d = root + (end - root) * u;
                double y = sign * d;
                // The upper field holds the flow through its throat. Only the exposed jet can fan out.
                double exit = d - UPPER_GATE - 3;
                double release = upper ? smooth(exit / 5.6) : 0;
                double pinch = upper ? smooth((d - 9) / (UPPER_GATE - 9)) : smooth((d - 15) / (LOWER_GATE - 15));
                double open = upper ? release * (.48 + .52 * smooth(exit / (end - UPPER_GATE - 3)))
                    : smooth((d - 9) / 5) * (1 - pinch);
                double phase = upper ? exit * (.47 - .0016 * exit) - clock : (d - LOWER_GATE) * .57 - clock;
                double front = .5 + .5 * cos(phase + .34 * sin(phase * .65));
                double knot = front * front * front;
                double fade = smooth((1 - u) * (upper ? 3.7 : 6));
                double heat = .30 + .49 * knot + .20 * pinch * (1 - release);
                double throat = (1 - pinch) * (2.6 + .6 * growth) + pinch * (1.46 - .50 * knot);
                double spread = upper ? open * (4.5 + 5.8 * growth) : open * 2.1;
                double width = throat * (.78 + .22 * front) + spread * (.47 + .53 * front);
                width *= .24 + .76 * smooth((d - root) / 2.6);
                double drift = upper ? open * (.55 + .85 * growth) : 0;
                double x = drift * sin(phase * .36 + .57 * time);
                // The polar axis follows the disk normal. Below the hole it straightens into the base bore.
                double z = -.1 * y * (upper ? 1 : 1 - pinch) + drift * cos(phase * .34);
                if (layer < 0) {
                    boolean core = layer < -2;
                    double w = core ? width * (.22 + .4 * heat) : width;
                    double alpha = core ? (.07 + .79 * heat) * (1 - .78 * open) : (.24 + .37 * heat) * (1 - .28 * open);
                    ribbon(i, core ? 0xCFF8FF : 0x395EFF, opacity * fade * alpha, x, CORE_Y + y, z, w * sx, 0, w * sz);
                } else {
                    double wave = phase + layer * 3.71 + .57 * sin(phase * .83 + 2 * layer);
                    double gust = .5 + .5 * sin(wave);
                    double r = width * (.45 + .24 * gust + .12 * sin(wave * .51));
                    double w = width * (.067 + .14 * gust + .06 * open) * (detail ? 1 : 1.6);
                    if (upper && (layer & 1) == 0 && detail) w *= .36;
                    double bend = (.08 + .3 * open) * sin(.52 * wave + .65 * layer);
                    double split = upper ? smooth((1 - u) * 4 - .65 * sin(layer * 4.2) - .16) : 1;
                    double alpha = (.27 + .62 * gust * gust) * (.61 + .39 * front) * split;
                    int tint = layer % 3 == 0 ? 0x58E8FF : layer % 3 == 1 ? 0x7956FF : 0x3569FF;
                    ribbon(
                        i,
                        tint,
                        opacity * fade * alpha,
                        x + (sx - bend * sz) * r,
                        CORE_Y + y,
                        z + (sz + bend * sx) * r,
                        w * (sx + .63 * sz),
                        0,
                        w * (sz - .63 * sx));
                }
            }
        }
        gate(upper, clock, opacity);
    }

    /** The upper field narrows toward the outlet. The lower one seats on the base ring. */
    private void gate(boolean upper, double clock, double opacity) {
        double d = upper ? UPPER_GATE : LOWER_GATE;
        double cy = CORE_Y + (upper ? d : -d);
        double cz = upper ? -.1 * d : 0;
        double radius = upper ? 6.8 : 7.54;
        double pitch = Math.PI * 2 / SECTORS;
        for (int sector = 0; sector < SECTORS; sector++) {
            double center = pitch * sector;
            double pulse = .5 + .5 * cos(clock + (upper ? 1.4 : 0) + .28 * sin(2 * center));
            double drive = opacity * (.48 + .52 * pulse);
            int pieces = detail ? 6 : (upper ? 3 : 2);
            for (int pass = 0; pass < (detail ? 2 : 1); pass++) {
                int steps = pieces - pass;
                double r = radius - pass * (upper ? 1.48 + .84 * pulse : .75 + .61 * pulse);
                for (int i = 0; i <= steps; i++) {
                    double a = center + pitch * .83 * (i / (double) steps - .5);
                    double x = cos(a), z = sin(a);
                    double height = upper ? .1 * r * z + pass * 1.24 : pass * .63;
                    double w = pass == 0 ? .48 : .3;
                    // Thicker pole ends keep gaps visible edge-on.
                    double rim = i == 0 || i == steps ? 1.35 : 1;
                    ribbon(
                        i,
                        pass == 0 ? 0x65DBFF : 0x91A5FF,
                        drive,
                        r * x,
                        cy + height,
                        cz + r * z,
                        w * x * rim,
                        pass == 0 ? .52 * rim : -.24 * rim,
                        w * z * rim);
                }
            }
            int steps = detail ? (upper ? 8 : 7) : 2;
            for (int i = 0; i <= steps; i++) {
                double u = i / (double) steps;
                double a = center - .14 * u;
                double x = cos(a), z = sin(a);
                double r = radius - (radius - 1.05) * smooth(u);
                double h = upper ? 3.8 * u + .1 * r * z : 5.8 * sin(Math.PI * u) - 1.76 * u;
                double w = (.38 + .66 * (1 - u)) * (detail ? 1 : 1.2);
                double light = .34 + .61 * (.5 + .5 * cos(4 * (u - 1) - clock));
                ribbon(
                    i,
                    upper ? 0x568BFF : 0x8977FF,
                    opacity * light,
                    r * x,
                    cy + h,
                    cz + r * z - (upper ? .36 * u : 0),
                    -w * z + .22 * x,
                    .20,
                    w * x + .22 * z);
            }
        }
    }

    // Center (x,y,z) and half-width along each sloping light channel, relative to the assembly.
    // The roots touch faces common to UMV, UXV and MAX. The three free arcs turn in decreasing
    // atan2(z, x) and end tangent to the tilted disk, clear of the solid arm tips.
    private static final double[][][] STREAMS = {
        // Foreground: follow the low rail down, bank back up from below the disk.
        { { 35, -3.48, 20, 0 }, { 30, -.25, 21, 2.8 }, { 24, .6, 23, 3.6 }, { 18, 0, 24.6, 3.7 },
            { 12, -2.7, 26.4, 3.7 }, { 6, -6.7, 28.2, 3.7 }, { 0, -9, 29.3, 3.8 }, { -6, -9.8, 28, 4.2 },
            { -8, -8.5, 23, 4.6 }, { -4, -6.2, 17, 4.5 }, { 3, -4.3, 13, 3.7 }, { 7.9, -2.4, 7.6, 2.4 },
            { 8.85, -.6, 2, 1.05 }, { 8.1, -.4, -3.7, 1 }, { 5.3, -.7, -7, .7 } },
        // Left shoulder: sweep downhill, then skim the near rim.
        { { -40, 4.52, 0, 0 }, { -37, 9, -3.3, 2.3 }, { -32, 10, -3, 3.6 }, { -27, 8, -1.4, 3.7 },
            { -22, 5.7, .2, 3.6 }, { -17, 3, 1.8, 3.5 }, { -13, .6, 3.2, 3.3 }, { -9, -1.8, 5.3, 3.2 },
            { -5, -1.2, 9, 3.2 }, { 0, .4, 10.4, 2.5 }, { 4.9, .95, 8.4, 1.7 }, { 8, .5, 4.6, 1 }, { 8.8, 0, 0, .7 } },
        // Rear tower: crest the upper rail and spill over its left lip into the near side.
        { { 25, 23.52, -32, 0 }, { 21, 26, -30.4, 2.8 }, { 16, 23.8, -28.7, 3.5 }, { 11, 22.2, -27, 3.7 },
            { 6, 18.2, -25.2, 3.8 }, { 1, 17.7, -23.4, 3.8 }, { -4, 16, -21.7, 3.9 }, { -9, 14.2, -19, 4.2 },
            { -13, 12.8, -14, 4.5 }, { -15, 10.5, -7, 4.7 }, { -13, 7.5, 0, 4 }, { -10, 4.1, 4, 3 },
            { -6.5, 1.8, 7.2, 2 }, { -2, .9, 8.8, 1.2 }, { 2.4, .85, 8.5, .7 } } };

    private static final int SEGMENTS = 48;
    private static final Station[][] PATHS = new Station[STREAMS.length][SEGMENTS + 1];

    static {
        for (int arm = 0; arm < STREAMS.length; arm++) {
            for (int j = 0; j <= SEGMENTS; j++) {
                PATHS[arm][j] = new Station(STREAMS[arm], j / (double) SEGMENTS);
            }
        }
    }

    /** Fixed cross sections shared by every reactor, sampled once at both detail levels. */
    private static final class Station {

        final double x, y, z, nx, nz, width, height;

        Station(double[][] path, double u) {
            x = coordinate(path, 0, u);
            y = coordinate(path, 1, u) + CORE_Y * smooth((u - .52) / .35);
            z = coordinate(path, 2, u);
            double tx = coordinate(path, 0, u + .01) - coordinate(path, 0, u - .01);
            double tz = coordinate(path, 2, u + .01) - coordinate(path, 2, u - .01);
            double length = Math.sqrt(tx * tx + tz * tz);
            nx = tz / length;
            nz = -tx / length;
            width = coordinate(path, 3, u);
            height = width * .52;
        }
    }

    private static double interpolate(double a, double b, double c, double d, double t) {
        return b + .5 * t * ((c - a) + t * ((2 * a - 5 * b + 4 * c - d) + t * (3 * (b - c) + d - a)));
    }

    private static double coordinate(double[][] path, int axis, double u) {
        double position = Math.max(0, Math.min(1, u)) * (path.length - 1);
        int i = Math.min((int) position, path.length - 2);
        return interpolate(
            path[Math.max(i - 1, 0)][axis],
            path[i][axis],
            path[i + 1][axis],
            path[Math.min(path.length - 1, i + 2)][axis],
            position - i);
    }

    private void feed(int arm, double opacity) {
        int sections = detail ? SEGMENTS : SEGMENTS / 2;
        int filaments = detail ? 10 : 4;
        double phase = time * 2.7 - arm * 2.1;
        for (int layer = -3; layer < filaments; layer++) {
            for (int i = 0; i <= sections; i++) {
                double u = i / (double) sections;
                Station point = PATHS[arm][detail ? i : 2 * i];
                double width = point.width, height = point.height;
                double nx = point.nx, nz = point.nz;
                double wave = (38 * u - 9 * u * u) - phase * 2.7;
                double gain = opacity * (.58 + .42 * smooth(u * 6)) * smooth((1 - u) * 3.7);
                double pulse = .5 + .5 * cos(wave + .58 * sin(u * 13 - phase));
                // Keep a moving front across the whole band even when the far view drops individual filaments.
                gain *= .70 + .36 * pulse;
                double bend = .56 * sin(9 * u - phase * .41 + arm) + .14 * sin(wave);
                if (layer < 0) {
                    boolean haze = layer == -3;
                    boolean vertical = layer == -2;
                    double w = width * (haze ? 1.22 : vertical ? .22 : .64);
                    double h = height * (haze ? bend : vertical ? 1.08 : .8 * bend);
                    double alpha = (haze ? .54 : vertical ? .37 : .45) * (.46 + .38 * pulse);
                    ribbon(
                        i,
                        haze ? 0xFF310B : vertical ? 0xFF4B14 : 0xFF8317,
                        gain * alpha,
                        point.x,
                        point.y,
                        point.z,
                        w * nx,
                        h,
                        w * nz);
                } else {
                    double v = (layer + .5) / filaments * 2 - 1;
                    // Offset the speed across the fan. A hot knot stretches as it falls inward.
                    double shear = wave - phase * (.18 + .23 * cos(layer * 2.8)) + layer * 2.4;
                    double flicker = .5 + .5 * sin(shear + .7 * cos(wave * 1.4 + v));
                    double lateral = width * (v + .08 * sin(wave * .53 + 5 * v)) * .94;
                    double lift = height * (v * bend + .20 * cos(wave * .61 + layer * 4.7));
                    double w = (.09 + .20 * flicker + width * .021) * (detail ? 1 : 1.54) * smooth(u * 16);
                    double alpha = (.16 + .80 * flicker * flicker) * (1 - .42 * Math.abs(v));
                    int tint = Math.abs(v) < .33 ? 0xFFE597 : Math.abs(v) < .7 ? 0xFF9E26 : 0xFF4815;
                    ribbon(
                        i,
                        tint,
                        gain * alpha,
                        point.x + nx * lateral,
                        point.y + lift,
                        point.z + nz * lateral,
                        w * nx,
                        w * (layer % 2 == 0 ? .9 : -.9),
                        w * nz);
                }
            }
        }
    }

    /** Across the open sectors only. Taper the disk at the arm tips instead of intersecting the metal. */
    private void outerDisk(double opacity) {
        int bands = detail ? 16 : 7;
        int steps = detail ? 100 : 48;
        for (int k = 0; k < bands; k++) {
            double u = (k + .5) / bands;
            double spin = -time * (1.9 - 1.48 * u);
            for (int i = 0; i <= steps; i++) {
                double a = 2 * Math.PI * i / steps;
                double s = sin(a), c = cos(a);
                double aperture = smooth((Math.abs(s) - .38) * 2.4);
                double ripple = .5 + .5 * sin(3 * a - spin * 2 + 9 * u);
                double edge = 1.8 + aperture * (12 + 2.6 * ripple);
                double r = 8.4 + edge * u;
                double h = CORE_Y + .10 * r * s
                    + .30 * sin(a * 4 - spin + 4 * u)
                    + aperture * .63 * sin(2 * a + 5 * u + .44 * time);
                double width = 1.08 * edge / bands;
                double density = .6 + .25 * cos(5 * a - spin * 2 + 11 * u) + .15 * sin(13 * a - spin * 5 + 23 * u);
                double fade = smooth(1.2 - u) * (.15 + .85 * aperture);
                int tint = u < .17 ? 0xFFA53E : u < .48 ? 0xFF5714 : 0xE72A0A;
                ribbon(i, tint, opacity * fade * density * .79, r * c, h, r * s, width * c, .19, width * s);
            }
        }
    }

    private void panel(double opacity) {
        // Five P blocks, three above the controller. Pulse from either side toward the middle.
        for (int x = -2; x <= 2; x++) {
            double pulse = .5 + .5 * cos(time * 4.2 + Math.abs(x) * 1.7);
            double alpha = opacity * (.1 + .85 * pulse * pulse);
            for (int i = 0; i <= 2; i++) {
                ribbon(i, 0x61DFFF, i == 1 ? alpha : 0, x, -25.48 + .48 * i, 48.52, .49, 0, 0);
            }
        }
    }

    private static double smooth(double u) {
        double t = Math.max(0, Math.min(1, u));
        return t * t * (3 - 2 * t);
    }

    /** Cache one cross-section. Each pair of quads interpolates from a bright spine to transparent edges. */
    private void ribbon(int index, int tint, double alpha, double x, double y, double z, double wx, double wy,
        double wz) {
        if (index > 0) {
            for (int side = -1; side <= 1; side += 2) {
                mesh.setColorRGBA_I(tint, (int) (255 * brightness));
                mesh.addVertex(px, py, pz);
                mesh.setColorRGBA_I(tint, (int) (255 * alpha));
                mesh.addVertex(x, y, z);
                mesh.setColorRGBA_I(tint, 0);
                mesh.addVertex(x + side * wx, y + side * wy, z + side * wz);
                mesh.addVertex(px + side * dx, py + side * dy, pz + side * dz);
            }
        }
        px = x;
        py = y;
        pz = z;
        dx = wx;
        dy = wy;
        dz = wz;
        brightness = alpha;
    }
}
