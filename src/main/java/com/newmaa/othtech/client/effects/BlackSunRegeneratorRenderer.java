package com.newmaa.othtech.client.effects;

import static java.lang.Math.abs;
import static java.lang.Math.cos;
import static java.lang.Math.floor;
import static java.lang.Math.min;
import static java.lang.Math.sin;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Two pressure fronts meet at the core. Three staggered condensers feed the lower indicator tiles. */
@SideOnly(Side.CLIENT)
final class BlackSunRegeneratorRenderer extends BlackSunProcessorRenderer {

    private static final double PERIOD = 3.6;
    private int frost, deep;
    private final V[][] ribs = new V[2][6];
    private final V[] path = new V[4];

    @Override
    void emit(double t, boolean uxv, int mask) {
        frost = uxv ? 0x41edff : 0xc58cff;
        deep = uxv ? 0x196cff : 0x7033ff;
        double now = t + .56;
        double phase = cycle(now);
        feed(phase);
        for (int sign = -1; sign <= 1; sign += 2) {
            resetVectors();
            pressure(sign, phase, false);
            if (detail && uxv) pressure(sign, cycle(now - .17), true);
        }
        resetVectors();
        coupling(phase);
        console(phase);
        for (int i = 0; i < 3; i++) {
            resetVectors();
            condenser(12 + 9 * i, 23 - 4 * i, cycle(now - 1.30 - .45 * i), i);
        }
    }

    // The raised plinth hides the main chamber from the deck. Repeat the motion beside the hatch grid.
    private void console(double phase) {
        double pressure = window(phase, 0, 1.36, 1.54, 3.51);
        for (int side = -1; side <= 1; side += 2) {
            for (int step = 0; step < 3; step++) {
                double release = window(cycle(phase - 1.30 - .45 * step), .08, .38, .68, 1.26);
                V c = p(side * 2, 7 - step, 6.56);
                V edge = p(.19, 0, 0);
                band(
                    c.plus(0, -.39, 0),
                    c.plus(0, .39, 0),
                    edge,
                    edge,
                    frost,
                    .32 + release * .68,
                    .32 + release * .68);
                if (detail && release > .02) glow(c, .51, ICE, .60 * release);
            }
            for (int sign = -1; sign <= 1; sign += 2) {
                V jaw = p(side * 2, 6 + sign * (1.36 - 1.17 * pressure), 6.59);
                V h = p(0, .15, 0);
                band(jaw.plus(-.32, 0, 0), jaw.plus(.32, 0, 0), h, h, ICE, .86, .86);
                if (detail) glow(jaw, .39, frost, .30);
            }
            V foot = p(side * 2, 1, 11.56);
            double pulse = window(cycle(phase - 1.28), 1.64, 1.90, 2.10, 2.74);
            ray(foot.plus(0, -.4, 0), foot.plus(0, .4, 0), .45, ICE, .26 + .74 * pulse);
            glow(foot, .86, frost, .22 + .60 * pulse);
        }
    }

    private static double cycle(double t) {
        return PERIOD * fract(t / PERIOD);
    }

    private static double smooth(double x) {
        x = clamp(x);
        return x * x * (3 - 2 * x);
    }

    private static double window(double s, double in, double peak, double fall, double end) {
        return smooth((s - in) / (peak - in)) * smooth((end - s) / (end - fall));
    }

    private static V at(V a, V b, double f) {
        return a.plus(
            b.sub(a)
                .mul(f));
    }

    // Actual inlaid gold steps on the left brace. Keep the gap between the two banks.
    private void feed(double phase) {
        for (int y = 5; y <= 18; y++) {
            if (y > 10 && y < 16) continue;
            double x = floor(-22 + (y - 1) * .66) + 1;
            double f = cycle(phase + .38 - .049 * (y - 5));
            double k = window(f, 0, .14, .21, .62);
            V c = p(x, y, 4.56);
            ray(c.plus(0, -.46, 0), c.plus(0, .46, 0), .48, ICE, .14 + .67 * k);
            if (detail && k > .01) glow(c, 1.36, frost, .34 * k);
        }
    }

    // Follow the cut corners of the window, easing out past the protruding end clamps.
    private static final double[] SHELL_X = { 0, 1.6, 3.30, 4.82, 5.72, 5.7, 3.95 };
    private static final double[] SHELL_Z = { 4.88, 4.88, 4.78, 2.65, .35, -1.6, -3.3 };

    private V shell(int side, int pole, int j, double height) {
        double scale = 1 + .21 * smooth((height - 4.1) / 2.65);
        double lead = min(1, j / 3.) * min(1, (9 - height) * .7);
        // The left buttress wraps the glass. Seat this end on the front chamfer.
        if (side < 0 && j == 3) return p(-4.27, 20 + pole * (height + lead), 3.98);
        return p(side * SHELL_X[j] * scale, 20 + pole * (height + lead), SHELL_Z[j] * scale);
    }

    private void pressure(int pole, double s, boolean echo) {
        double squeeze = smooth(s / 1.36);
        double h = 9 - 8.04 * squeeze + 8.04 * smooth((s - 1.54) / 1.97);
        double power = echo ? .37 * window(s, 0, .25, 1.25, 1.65) : .24 + .76 * window(s, 0, .34, 1.37, 1.93);
        if (power <= .001) return;
        int tint = pole > 0 ? frost : mix(frost, 0x53baff, .62);
        double trail = echo ? .68 : min(3.25, 9 - h);
        for (int side = -1; side <= 1; side += 2) {
            for (int j = 0; j < (side < 0 ? 3 : SHELL_X.length - 1); j++) {
                V a = shell(side, pole, j, h), b = shell(side, pole, j + 1, h);
                V u = shell(side, pole, j, min(9, h + trail));
                V v = shell(side, pole, j + 1, min(9, h + trail));
                double k = power * (1 - .06 * j);
                quad(a, b, v, u, deep, .23 * k);
                V spread = p(0, echo ? .48 : 1.3, 0);
                band(a, b, spread, spread, tint, .54 * k, .54 * k);
                ray(a, b, echo ? .13 : .23, ICE, .95 * k);
                if (echo || !detail) continue;
                // The field folds back along each panel seam as the two plates meet.
                V m = at(a, b, .5);
                quad(a, m, b, at(u, v, .5), tint, .19 * k);
                V line = b.sub(a)
                    .mul(.22);
                band(m, at(u, v, .5), line, line.mul(.12), ICE, .7 * k, 0);
                ray(u, v, .12, tint, .4 * k);
                if (j < 3) gem(m, .10, .22, .10, ICE, .55 * k);
            }
        }
        if (!echo) glow(shell(1, pole, 0, h), 1.8, tint, .30 * power);
    }

    // The actual replaceable core is the open centre of these four guide blocks.
    private void coupling(double s) {
        double flash = window(s, 1.04, 1.36, 1.42, 2.04);
        double after = window(s, 1.32, 1.47, 1.56, 2.19);
        for (int j = 0; j < 4; j++) {
            double a = TAU * j / 4;
            V n = p(cos(a), sin(a), 0), m = p(-sin(a), cos(a), 0);
            V c = p(0, 20, 4.65).plus(n);
            band(
                c.sub(m.mul(.46)),
                c.plus(m.mul(.46)),
                n.mul(.54),
                n.mul(.54),
                ICE,
                .16 + .84 * flash,
                .16 + .84 * flash);
            if (flash > 0) glow(c, 1.44, frost, .54 * flash);
            if (after > 0) {
                double d = 1.16 + 2.15 * smooth((s - 1.32) / .87);
                V o = p(0, 20, 4.91);
                ray(o.plus(n.mul(d)), o.plus(m.mul(d)), .22, frost, .66 * after);
            }
        }
    }

    // A low, pleated mantle condenses over the recessed roof grille and rolls over the lip.
    private void roof(double x, double h, double t, int stage) {
        double k = window(t, 0, .31, .51, 1.17);
        if (k <= .001) return;
        V[] prev = null;
        int stride = detail ? 1 : 2;
        for (int j = -4; j <= 4; j += stride) {
            double u = j * .25;
            double rise = (3.5 - 1.35 * u * u + .42 * sin(j * 4.9 + stage + t * 5)) * k;
            V[] rib = ribs[(j / stride) & 1];
            rib[0] = p(x - 2 + 1.32 * u, h + .83, -5.25);
            rib[1] = p(x - 2 + 2.48 * u, h + .86 + rise * .74, -2.69);
            rib[2] = p(x - 1.72 + 2.83 * u, h + .86 + rise, .52);
            rib[3] = p(x - 1.53 + 2.15 * u, h + .83 + rise * .25, 3.66);
            rib[4] = p(x - 1.46 + 1.54 * u, h - 1.0, 3.79);
            rib[5] = p(x + .62 * u, h - 2.82, 3.78);
            for (int q = 0; q < rib.length - 1; q++) {
                V a = rib[q], b = rib[q + 1];
                int color = q < 3 ? frost : ICE;
                if (prev != null) quad(prev[q], a, b, prev[q + 1], j % 2 == 0 ? deep : frost, .18 * k);
                V spread = p(.48, .20, 0);
                band(a, b, spread, spread, color, k * .32, k * .32);
                if (j % (2 * stride) == 0) ray(a, b, .115, color, k * .68);
                double position = 5 * (t - .06 * abs(u)) / .73 - q;
                if (detail && position > 0 && position <= 1) gem(at(a, b, position), .14, .25, .15, ICE, .91 * k);
            }
            prev = rib;
        }
        glow(p(x - 1.45, h - 1, 3.65), 2.2, frost, .36 * k);
    }

    private void condenser(double x, double h, double t, int stage) {
        roof(x, h, t, stage);
        // A cold meniscus descends the inset gauge. The wide facets taper into a single drop.
        double u = clamp((t - .43) / 1.04);
        double y = h - 2.75 - (h - 7.75) * u * (.64 + .36 * u);
        double k = window(t, .31, .59, 1.44, 1.60);
        V cap = p(x, h - 2.7, 2.65), foot = p(x, 5, 2.65);
        V gauge = p(.47, 0, 0);
        band(cap, foot, gauge, gauge, frost, .16 + .43 * k, .16 + .43 * k);
        if (k > 0) {
            double reach = min(5.4, h - 1.5 - y);
            V drop = p(x, y, 3.99);
            for (int side = -1; side <= 1; side += 2) {
                double w = side < 0 ? 2.55 : 1.46;
                // At the bottom the diagonal brace stands one block proud of the gauge.
                double z = 3.88 + .89 * smooth((11 - y) / 3);
                V wing = p(x + side * w, y + reach * .56, z);
                V crown = p(x + side * w * .73, y + reach, z);
                V mid = p(x, y + reach, 3.87);
                quad(drop, wing, crown, mid, deep, .24 * k);
                V spread = p(.56, 0, 0);
                band(drop, wing, spread, spread, frost, .75 * k, .34 * k);
                ray(drop, wing, .17, ICE, .9 * k);
                band(wing, crown, spread, spread, frost, .61 * k, 0);
                band(drop, mid, p(.73, 0, 0), p(.24, 0, 0), ICE, .49 * k, 0);
            }
            gem(drop, .45, .78, .38, ICE, k * .85);
            glow(drop, 1.83, frost, .48 * k);
        }
        collect(x, t);
    }

    // Follow the front edge of the plinth, then split across the three low indicator tiles.
    private void collect(double x, double t) {
        path[0] = p(x, 5, 3.99);
        path[1] = p(x, 4.06, 4.17);
        path[2] = p(x + 2, 4.06, 6.91);
        path[3] = p(x + 2, 2, 6.91);
        double run = window(t, 1.39, 1.52, 1.80, 2.03);
        if (run > 0) {
            double f = 3 * clamp((t - 1.47) / .33);
            for (int i = 0; i < 3 && i < f; i++) {
                V end = at(path[i], path[i + 1], clamp(f - i));
                ray(path[i], end, .36, frost, .76 * run);
                if (f - i <= 1) gem(end, .37, .47, .33, ICE, .87 * run);
            }
        }
        double flash = window(t, 1.70, 1.85, 1.98, 2.54);
        double w = 1.43 * smooth((t - 1.70) / .31);
        V c = path[3];
        if (flash > 0) {
            ray(c.plus(-w, 0, 0), c.plus(w, 0, 0), .57, ICE, .95 * flash);
            glow(c, 2.25, frost, .45 * flash);
        }
    }
}
