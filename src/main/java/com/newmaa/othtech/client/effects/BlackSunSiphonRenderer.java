package com.newmaa.othtech.client.effects;

import static java.lang.Math.PI;
import static java.lang.Math.abs;
import static java.lang.Math.cos;
import static java.lang.Math.exp;
import static java.lang.Math.min;
import static java.lang.Math.sin;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Pressure lifts four folded streams through the main tower and descends through the UXV side towers. */
@SideOnly(Side.CLIENT)
final class BlackSunSiphonRenderer extends BlackSunProcessorRenderer {

    private static final double PERIOD = 2.5;
    private static final int EMBER = 0xff3610, HONEY = 0xffbc30, AZURE = 0x157cff;

    private final Fold[] folds = { new Fold(), new Fold() };

    @Override
    void emit(double t, boolean uxv, int mask) {
        for (int k = 0; k < 4; k++) {
            resetVectors();
            lift(k, t);
        }
        if (!uxv) return;
        for (int side = -1; side <= 1; side += 2) {
            resetVectors();
            bridge(side, t);
            for (int k = 0; k < 4; k++) {
                resetVectors();
                cascade(side, k, t);
            }
        }
    }

    private static double ease(double a, double b, double x) {
        double f = clamp((x - a) / (b - a));
        return f * f * (3 - 2 * f);
    }

    private static double phase(double t, double delay) {
        return (t - delay) * TAU / PERIOD;
    }

    // A compact leading front pulls a smaller eddy behind it.
    private static double pressure(double a) {
        return exp(5 * (cos(a) - 1)) + .38 * exp(7 * (cos(a - 1.16) - 1));
    }

    // Contact light belongs to the casing face. A spherical glow would cut through the wall.
    private void contact(V at, V right, V up, int tint, double strength) {
        halo(at, right, up, tint, strength, detail ? 12 : 6);
    }

    private static final class Fold {

        private V center, edge, depth;
        private double curl, intensity;

        Fold set(V center, V edge, V depth, double curl, double intensity) {
            this.center = center;
            this.edge = edge;
            this.depth = depth;
            this.curl = curl;
            this.intensity = intensity;
            return this;
        }

        V at(double u) {
            return center.plus(edge.mul(u))
                .plus(depth.mul(curl * u * u));
        }
    }

    // Two crossed gradients give each folded ribbon volume even when seen edge-on.
    private void fabric(Fold a, Fold b, boolean hot) {
        int rim = hot ? EMBER : AZURE, body = hot ? HONEY : CYAN, core = hot ? WHITE : ICE;
        double u = a.intensity, v = b.intensity;
        if (!detail) {
            band(a.center, b.center, a.edge, b.edge, body, .96 * u, .96 * v);
            band(a.center, b.center, a.depth, b.depth, core, .82 * u, .82 * v);
            return;
        }
        band(a.center, b.center, a.edge.mul(1.18), b.edge.mul(1.18), rim, .61 * u, .61 * v);
        band(a.center, b.center, a.depth, b.depth, body, .66 * u, .66 * v);
        band(a.center, b.center, a.edge.mul(.72), b.edge.mul(.72), body, .74 * u, .74 * v);
        band(a.at(a.curl * .34), b.at(b.curl * .34), a.edge.mul(.28), b.edge.mul(.28), core, .88 * u, .88 * v);
        band(a.at(-.74), b.at(-.74), a.edge.mul(.23), b.edge.mul(.23), rim, .81 * u, .81 * v);
        band(a.at(.72), b.at(.72), a.edge.mul(.16), b.edge.mul(.16), hot ? AMBER : ICE, .71 * u, .71 * v);
    }

    // The four intake lips start outside the glass at y=5. The player can see them over the
    // foundation even when the tower axis is fully occluded. Only turn once inside the pillars.
    private static Fold rising(Fold sample, int k, double y, double t) {
        double seat = ease(5.3, 8.4, y), bend = ease(8, 12.7, y);
        double open = 1 - ease(12.7, 16.4, y) + ease(20.6, 24, y) - ease(26, 29.45, y);
        double delay = .106 * (y - 5) - .24 * ease(15, 22, y);
        double a = phase(t, delay) + .14 * sin(k * 2.42);
        double push = pressure(a), ripple = sin(4 * a + k * 1.7 + .48 * sin(y));
        double fold = sin(2 * a + 2.9 * k + .16 * y);
        double twist = .42 * (y - 10.7) + .54 * sin(.27 * y - a) - .38 * sin(a);
        double theta = k * PI / 2 + ease(9.8, 13.5, y) * twist + .05 * seat * fold;
        double inner = .68 + .21 * push + open * (.76 + 1.20 * push + .16 * ripple);
        double radius = (9.76 - 1.24 * seat) * (1 - bend) + inner * bend;
        double width = (1 - bend) * (1.50 + .76 * seat + .52 * push)
            + bend * (.73 + .19 * push + open * (.65 + .67 * push + .14 * ripple));
        double depth = (1 - bend) * (.12 + .51 * seat) + bend * (.43 + .17 * push + open * (.27 + .45 * push));
        V radial = polar(1, 0, theta), tangent = polar(1, 0, theta + PI / 2);
        V edge = tangent.plus(radial.mul(.19 * bend * fold))
            .plus(0, .23 * seat * open * fold, 0);
        V normal = radial.plus(0, .94 * sin(bend * PI), 0);
        double light = (.43 + .49 * push + .10 * ripple) * ease(4.95, 5.65, y) * (1 - .40 * ease(29, 29.45, y));
        return sample.set(
            radial.mul(radius)
                .plus(0, y, 0),
            edge.mul(width),
            normal.mul(depth),
            fold,
            light);
    }

    private void lift(int k, double t) {
        int steps = detail ? 56 : 22;
        Fold prev = rising(folds[0], k, 5, t);
        for (int i = 1; i <= steps; i++) {
            Fold next = rising(folds[i & 1], k, 5 + 24.45 * i / steps, t);
            fabric(prev, next, true);
            prev = next;
        }
        // Small, irregular slivers travel with the flow. They mark the direction between surges.
        for (int j = 0; detail && j < 14; j++) {
            double f = fract(t / PERIOD + j * .618034 + k * .134);
            double y = 5.42 + 23.55 * f;
            Fold a = rising(folds[0], k, y, t), b = rising(folds[1], k, y + .28 + .17 * sin(j), t);
            double u = .87 * sin(j * 2.53 + k);
            double fade = ease(0, .06, f) * ease(1, .94, f);
            ray(a.at(u), b.at(u), .049 + .028 * a.intensity, WHITE, .95 * fade);
        }
        double hit = pressure(phase(t, .11));
        V mouth = polar(9.66, 5.72, k * PI / 2);
        contact(mouth, polar(1.7 + hit, 0, (k + 1) * PI / 2), p(0, 1.13, 0), AMBER, .55 + .44 * hit);
    }

    // The top conduit is solid. Trace only the exposed front and rear faces, leaving visible
    // breaks at the three armoured clamps. A gold pulse turns blue on its way to the elbow.
    private void bridge(int side, double t) {
        for (int face = -1; face <= 1; face += 2) {
            V vertical = p(0, 1, 0), horizontal = p(side, 0, 0);
            for (int bay = 0; bay < 3; bay++) {
                double start = 10.53 + 4 * bay;
                V a = p(side * start, 34, face * 1.54);
                V b = p(side * min(start + 2.94, 20), 34, face * 1.54);
                relay(a, b, vertical, start - 10, t);
            }
            relay(p(side * 20, 34, face * 1.54), p(side * 20, 31.54, face * 1.54), horizontal, 10, t);
            double surge = pressure(phase(t, 2.96));
            double size = .67 + .73 * surge;
            contact(p(side * 20, 34, face * 1.62), horizontal.mul(size), vertical.mul(size), CYAN, .52 + .45 * surge);
        }
        // The round phase separators signal the packet crossing the two enclosed sections.
        for (int k = 0; k < 4; k++) {
            for (int y = 25; y >= 15; y -= 10) {
                double push = pressure(phase(t, y == 25 ? 3.23 : 3.93));
                V node = polar(y == 25 ? 6.57 : 4.57, y, k * PI / 2).plus(20 * side, 0, 0);
                double size = .65 + .64 * push;
                contact(node, polar(size, 0, (k + 1) * PI / 2), p(0, size, 0), CYAN, .34 + .62 * push);
            }
        }
    }

    private void relay(V a, V b, V normal, double offset, double t) {
        V path = b.sub(a);
        double length = abs(path.x) + abs(path.y);
        int steps = detail ? 7 : 2;
        for (int i = 0; i < steps; i++) {
            double lo = (double) i / steps, hi = (double) (i + 1) / steps;
            double s = offset + length * lo, e = offset + length * hi;
            double u = pressure(phase(t, 2.46 + .05 * s)), v = pressure(phase(t, 2.46 + .05 * e));
            int tint = mix(GOLD, CYAN, ease(1, 9, s));
            V x = a.plus(path.mul(lo)), y = a.plus(path.mul(hi));
            band(x, y, normal.mul(.48), normal.mul(.48), tint, .62 + .36 * u, .62 + .36 * v);
            band(x, y, normal.mul(.20), normal.mul(.20), ICE, .17 + .82 * u, .17 + .82 * v);
        }
    }

    // The cold curtains fall in mirror image. They squeeze through the y=14..15 separator,
    // then fan out toward the four edges of the deck. No vertical beam behind the curtains.
    private static Fold falling(Fold sample, int side, int k, double y, double t) {
        double a = phase(t, 3.40 + .081 * (21.5 - y));
        double push = pressure(a), ripple = sin(4 * a + k * 2.4);
        double lip = ease(8.2, 5.64, y);
        double open = ease(15.58, 18.6, y) + ease(13.46, 10, y);
        double r = .49 + .18 * push + open * (.59 + .78 * push + .14 * ripple);
        double turn = .31 * (21.46 - y) + .27 * sin(a + k * 1.8);
        double theta = k * PI / 2 + side * (turn * (1 - lip) + 1.5 * PI * lip);
        double width = .56 + .17 * push + open * (.43 + .27 * push) + .32 * lip;
        V radial = polar(1, 0, theta);
        V point = radial.mul(r * (1 - lip) + 4.47 * lip)
            .plus(side * 20, y, 0);
        V edge = polar(width, .12 * sin(a) * open * sin(PI * (21.46 - y) / 15.82), theta + PI / 2);
        V depth = radial.mul(.34 + open * .28)
            .plus(0, .43 * sin(lip * PI), 0);
        double light = (.34 + .43 * push + .06 * ripple) * (1 - .43 * lip);
        return sample.set(point, edge, depth, sin(2 * a + k * 1.3), light);
    }

    private void cascade(int side, int k, double t) {
        int steps = detail ? 32 : 12;
        Fold prev = falling(folds[0], side, k, 21.46, t);
        for (int i = 1; i <= steps; i++) {
            Fold next = falling(folds[i & 1], side, k, 21.46 - 15.82 * i / steps, t);
            fabric(prev, next, false);
            prev = next;
        }
        double hit = pressure(phase(t, 4.69));
        double size = .89 + .82 * hit;
        contact(prev.center, p(size, 0, 0), p(0, 0, size), CYAN, .46 + .53 * hit);
    }
}
