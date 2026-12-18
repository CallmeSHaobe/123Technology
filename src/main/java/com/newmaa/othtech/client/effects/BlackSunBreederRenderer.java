package com.newmaa.othtech.client.effects;

import static java.lang.Math.PI;
import static java.lang.Math.abs;
import static java.lang.Math.cos;
import static java.lang.Math.exp;
import static java.lang.Math.floor;
import static java.lang.Math.max;
import static java.lang.Math.pow;
import static java.lang.Math.signum;
import static java.lang.Math.sin;
import static java.lang.Math.sqrt;
import static java.lang.Math.tanh;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Four warm field lobes pull one volume apart before it returns on two rails. */
@SideOnly(Side.CLIENT)
final class BlackSunBreederRenderer extends BlackSunProcessorRenderer {

    private static final int BRASS = 0xe49338, HEAT = 0xffbe51, EDGE = 0xffdb89, LIGHT = 0xffefc0;
    private static final double[] SX = { 14.3, 14.3, 13.80, 12.05 };
    private static final double[] SZ = { 26.7, 26.7, 26.2, 24.45 };
    private static final double[] A = { 0, 4, 8, 12 }, B = { 0, 6, 10, 14 };
    private double time;
    private boolean upgraded;
    final float[] fields = new float[4 * 16];

    boolean hasMatter() {
        return fields[11] > 0 || fields[27] > 0 || fields[43] > 0 || fields[59] > 0;
    }

    private final double[] age = new double[4];
    private final int[] layer = new int[4];

    private static V at(int pole, int face, double x, double y, double z) {
        return p(
            ((pole + 1) & 2) == 0 ? (face == 0 ? x : z) : -(face == 0 ? x : z),
            y,
            pole < 2 ? (face == 0 ? z : x) : -(face == 0 ? z : x));
    }

    private static double pulse(double d, double span) {
        double f = clamp(1 - abs(d) / span);
        return f * f * (3 - 2 * f);
    }

    private static double smooth(double a, double b, double s) {
        double x = clamp((s - a) / (b - a));
        return x * x * (3 - 2 * x);
    }

    private static double gate(double t, double rise, double peak, double fall, double end) {
        return smooth(rise, peak, t) * (1 - smooth(fall, end, t));
    }

    private static double pinch(double s) {
        return gate(s, 1.0, 2.38, 2.43, 3.36);
    }

    private static V lerp(V a, V b, double t) {
        return a.plus(
            b.sub(a)
                .mul(t));
    }

    private static V curve(V a, V b, V c, V d, double t) {
        double s = 1 - t;
        return a.mul(s * s * s)
            .plus(b.mul(3 * s * s * t))
            .plus(c.mul(3 * s * t * t))
            .plus(d.mul(t * t * t));
    }

    private void beat(int k) {
        // One coincident contraction per 18-second UXV cycle. The two pairs then alternate.
        if (upgraded) {
            double s = 18 * fract(time / 18.);
            double[] starts = (k % 2 == 0) ? A : B;
            int j = 3;
            while (j > 0 && starts[j] > s) j--;
            age[k] = s - starts[j];
            layer[k] = j;
        } else {
            double q = (time - (k % 2) * 2) / 4;
            age[k] = 4 * fract(q);
            layer[k] = ((int) floor(q)) & 3;
        }
    }

    private static V axis(int pole, int face) {
        return at(pole, face, 1, 0, 1).unit();
    }

    private static V normal(int pole, int face) {
        return at(pole, face, -1, 0, 1).unit();
    }

    private static V centre(int pole, int face, int level) {
        return at(pole, face, SX[level], 25.5 + 9 * level, SZ[level]);
    }

    // One warm trace per leaf. Its troughs descend between the towers.
    private V crest(int k, double u) {
        double t = age[k], load = pinch(t), h = abs(2 * u - 1), v = 1 - h;
        double r = 24.8 - 5.92 * load + .58 * pulse(t - 2.86, .28);
        double a = PI * .25 + k * PI * .5;
        double f = r * (v * v * v + 3 * v * v * h) + 11.6 * 3 * v * h * h + 7.06 * h * h * h;
        double q = signum(u - .50) * (3 * v * v * h * (14.7 - 2.2 * load) + 3 * v * h * h * 1.4 + 7.06 * h * h * h);
        V x = polar(f, 0, a).plus(polar(q, 0, a + PI / 2));
        double y = 81.76 - 6.20 * tanh(x.z / 7.8) - 12.75 * pow(h, 2.18);
        return x.plus(0, y + .46 * sin(TAU * u) * sin(PI * u), 0);
    }

    private void pole(int k) {
        double s = age[k], load = pinch(s);
        V a = null, old = null, oldUp = null;
        double af = 0;
        int steps = detail ? 48 : 16;
        for (int j = 0; j <= steps; j++) {
            double u = (double) j / steps;
            V b = crest(k, u);
            double flow = pow(.5 + .5 * cos(TAU * (u * 2 - time * .5)), 7);
            double bf = .46 + .27 * load + .19 * flow, weight = .85 + .16 * flow;
            V direction = crest(k, u + .0001).sub(crest(k, u - .0001))
                .unit();
            V width = UP.cross(direction)
                .unit()
                .mul(weight);
            V vertical = direction.cross(width);
            if (j != 0) {
                band(a, b, old, width, BRASS, af * .56, bf * .56);
                band(a, b, old.mul(.30), width.mul(.30), EDGE, af, bf);
                if (detail) band(a, b, oldUp, vertical, BRASS, af * .46, bf * .46);
                if (detail) band(a, b, oldUp.mul(.25), vertical.mul(.25), HEAT, af * .85, bf * .85);
            }
            a = b;
            old = width;
            af = bf;
            oldUp = vertical;
        }
        V pad = at(k, 0, 12.5, k < 2 ? 73.60 : 85.60, 12.5);
        V along = axis(k, 0), transverse = normal(k, 0);
        for (int side = -1; side <= 1; side += 2) {
            V tip = crest(k, .5 + .065 * side);
            V base = pad.plus(transverse.mul(side * .7));
            ray(base, tip, .15, BRASS, .28 + .38 * load);
            band(
                base.sub(along.mul(.59)),
                base.plus(along.mul(.59)),
                transverse.mul(.19),
                transverse.mul(.19),
                LIGHT,
                .54 + .24 * load,
                .54 + .24 * load);
        }
    }

    // A short moving highlight on the exposed lip of each pole. No permanently lit cable.
    private V feed(int k, int face, double u) {
        double top = k < 2 ? 73.67 : 85.67;
        V a = at(k, face, 12.5, top, 12.50);
        V b = at(k, face, 9.40, top + .21, 15.68);
        V c = at(k, face, 9.24, top - 6.45, 18.40);
        V d = at(k, face, 10.08, 56.70, 22.47);
        V end = centre(k, face, layer[k]).plus(0, 1.55, 0);
        if (u < .14) return lerp(a, b, u / .14);
        if (u < .34) return lerp(b, c, (u - .14) / .20);
        if (u < .60) return lerp(c, d, (u - .34) / .26);
        return curve(d, d.plus(0, -2.1, 0), end.plus(at(k, face, -1.42, 4.1, -1.42)), end, (u - .6) / .4);
    }

    private void pulseStrip(int k, int face) {
        double s = age[k], head = (s - .20) / 1.74;
        if (head < 0 || head > 1.27) return;
        V a = feed(k, face, 0);
        double prev = 0;
        int steps = detail ? 50 : 15;
        for (int i = 1; i <= steps; i++) {
            double u = (double) i / steps, strength = pulse(u - head, .17) * .66;
            V b = feed(k, face, u);
            if (prev + strength > .03) {
                V axis = axis(k, face);
                band(a, b, axis.mul(.56), axis.mul(.56), BRASS, prev, strength);
                if (detail) band(a, b, axis.mul(.135), axis.mul(.135), LIGHT, prev, strength);
            }
            a = b;
            prev = strength;
        }
    }

    private void panels(int k, int face) {
        double s = age[k];
        for (int l = 0; l < 4; l++) {
            double wake = gate(s, -.07 + .22 * l, .20 + .22 * l, .38 + .22 * l, .72 + .22 * l);
            double work = l == layer[k] ? gate(s, .84, 1.37, 2.62, 3.3) : 0;
            double power = .46 * wake + .52 * work;
            if (power < .01) continue;
            V window = centre(k, face, l).sub(normal(k, face).mul(1.55));
            V edge = axis(k, face).mul(1.75);
            for (int j = -1; j <= 1; j += 2) {
                V line = window.plus(0, j * (2.46 - .2 * work), 0);
                band(line.sub(edge), line.plus(edge), UP.mul(.22), UP.mul(.22), HEAT, power, power);
            }
        }
    }

    private V pathTo(int k, int lane, double u) {
        int l = layer[k];
        V c = centre(k, 0, l);
        V socket = at(k, 0, 2.55, 43 + lane * 2.13, 11.25);
        V neck = at(k, 0, 4.35, 43 + lane * 4.1, 17.60);
        if (lane == 0) return curve(socket, neck, at(k, 0, 6.75, c.y - .24, SZ[l] + .8), c, u);
        V dock = c.plus(axis(k, 0).mul(lane * 2.04))
            .plus(0, lane * .96, 0);
        V p = at(k, 0, lane > 0 ? 8.62 : 5.88, c.y + lane * 4.8, SZ[l] + (lane > 0 ? 5.68 : .85));
        return curve(socket, neck, p, dock, u);
    }

    private double flight(int sign, double s) {
        return smooth(2.83 + (sign < 0 ? .09 : 0), 3.97, s);
    }

    private void trace(int k, int lane) {
        double s = age[k];
        boolean outward = lane == 0;
        double fade = outward ? gate(s, .02, .18, 1.02, 1.47) : gate(s, 2.67, 3.14, 3.7, 4);
        if (fade <= 0) return;
        double pos = outward ? smooth(.04, 1.05, s) : 1 - flight(lane, s);
        V last = pathTo(k, lane, 0);
        double prev = 0;
        int steps = detail ? 28 : 10;
        for (int i = 1; i <= steps; i++) {
            double u = (double) i / steps;
            V b = pathTo(k, lane, u);
            V dir = b.sub(last)
                .unit(),
                side = dir.cross(UP)
                    .unit(),
                up = side.cross(dir);
            double val = fade * (.24 + .45 * pulse(u - pos + (outward ? .12 : -.12), .31));
            band(last, b, up.mul(.64), up.mul(.64), BRASS, prev * .64, val * .64);
            band(last, b, up.mul(.115), up.mul(.115), EDGE, prev, val);
            if (detail) band(last, b, side.mul(.17), side.mul(.17), HEAT, prev * .76, val * .76);
            prev = val;
            last = b;
        }
    }

    private static double bell(double x) {
        return exp(-x * x);
    }

    private void vector(int start, V v, double w) {
        fields[start] = (float) v.x;
        fields[start + 1] = (float) v.y;
        fields[start + 2] = (float) v.z;
        fields[start + 3] = (float) w;
    }

    private void packet(int k) {
        double s = age[k];
        double amount = smooth(.00, .22, s) * (1 - smooth(3.69, 3.985, s));
        double strain = smooth(1.03, 2.50, s);
        double roll = smooth(1.43, 2.35, s);
        double recoil = smooth(2.40, 2.87, s);
        double load = smooth(.25, 1.03, s);
        double radius = (.58 + .65 * load) * (1 - .56 * smooth(2.89, 3.99, s));
        V rail = pathTo(k, 0, smooth(.04, 1.05, s));
        V along = axis(k, 0), depth = normal(k, 0);
        // Offset the smaller daughter first. The heavier portion lags as the field changes direction.
        double extent = .04 + .97 * strain + .99 * roll + .26 * recoil;
        double bias = .38 * roll * (1 - recoil);
        double theta = .17 + .30 * roll + .08 * sin(s * 6) * strain * (1 - recoil);
        double dx = cos(theta) * extent, dy = sin(theta) * extent;
        V shift = along.mul(bias)
            .plus(depth.mul(.095 * sin(5 * s + k) * load * (1 - recoil)));
        V split = along.mul(dx)
            .plus(0, dy, 0);
        V a = rail.plus(shift)
            .sub(split),
            b = rail.plus(shift)
                .plus(split);
        V wa = pathTo(k, -1, 1 - flight(-1, s)), wb = pathTo(k, 1, 1 - flight(1, s));
        a = lerp(a, wa, recoil);
        b = lerp(b, wb, recoil);
        V lift = along.mul(-sin(theta))
            .plus(0, cos(theta), 0);
        a = a.plus(lift.mul(-.19 * bell((s - 2.58) / .144)));
        b = b.plus(lift.mul(.26 * bell((s - 2.57) / .152)));
        vector(k * 16, a, radius);
        vector(k * 16 + 4, b, s);
        vector(k * 16 + 8, depth, amount);
        vector(k * 16 + 12, along, k * .915 + layer[k] * .61);
    }

    @Override
    void emit(double t, boolean uxv, int mask) {
        time = t;
        upgraded = uxv;
        for (int k = 0; k < 4; k++) beat(k);
        if ((mask & 1) != 0) {
            for (int k = 0; k < 4; k++) {
                resetVectors();
                packet(k);
                pole(k);
                for (int face = 0; face < 2; face++) {
                    panels(k, face);
                    pulseStrip(k, face);
                }
                for (int lane = -1; lane <= 1; lane++) trace(k, lane);
            }
        }
        if ((mask & 2) == 0) return;
        resetVectors();
        for (int i = 0; i < 2; i++) {
            int sign = i == 0 ? 1 : -1;
            double f = pinch(age[i]);
            V bar = p(1.72 * sign, 7, 41.55);
            V end = bar.plus(-sign * (.54 + .94 * f), 0, 0);
            ray(bar, end, .105, HEAT, .50 + .35 * f);
            V socket = p(6 * sign, 5, 40.57);
            band(
                socket.plus(0, -.4, 0),
                socket.plus(0, .4, 0),
                p(.37, 0, 0),
                p(.37, 0, 0),
                EDGE,
                .38 + .57 * f,
                .38 + .57 * f);
        }
    }

    private V vector(int at) {
        return p(fields[at], fields[at + 1], fields[at + 2]);
    }

    // No texture or GL program is needed for the compatible path. Use the same clump trajectories
    // and rupture clock, with crossed gradients and curved filaments instead of solid facets.
    void fallback() {
        for (int i = 0; i < fields.length; i += 16) {
            double amount = fields[i + 11];
            if (amount <= 0) continue;
            resetVectors();
            V a = vector(i), b = vector(i + 4);
            double size = fields[i + 3], s = fields[i + 7], wind = s * 2.45 + fields[i + 15];
            double pull = smooth(1.10, 2.23, s);
            V along = b.sub(a)
                .unit();
            V up = vector(i + 12).cross(UP)
                .cross(along)
                .unit();
            V depth = along.cross(up);
            double light = amount * (.55 + .45 * pull);
            eddy(a, along, up, depth, size * (1 - .13 * pull), wind, light);
            eddy(b, along, up, depth, size * (1 - .32 * pull), wind - 4.35 * max(s - 1.64, 0), light);
            if (pull > 0 && s < 2.79) thread(a, b, up, depth, size, s, wind, amount * pull);
        }
    }

    private void eddy(V c, V x, V y, V z, double radius, double wind, double alpha) {
        glow(c, radius * 1.30, 0xff8013, .50 * alpha);
        glow(c, radius * .78, HEAT, .88 * alpha);
        if (!detail) return;
        for (int arm = 0; arm < 2; arm++) {
            V prev = null, edge = null;
            double brightness = 0;
            for (int j = 0; j <= 12; j++) {
                double u = j / 12., t = wind + arm * PI + u * 4.7;
                double r = (.15 + .66 * u) * radius;
                V v = x.mul(cos(t))
                    .plus(y.mul(.82 * sin(t)));
                V next = c.plus(v.mul(r))
                    .plus(z.mul(.27 * r * sin(2 * t + arm)));
                V side = v.mul((.06 + .20 * u) * radius);
                double intensity = sin(PI * u) * alpha;
                if (j > 0) band(prev, next, edge, side, LIGHT, .88 * brightness, .88 * intensity);
                prev = next;
                edge = side;
                brightness = intensity;
            }
        }
    }

    private void thread(V a, V b, V y, V z, double size, double s, double wind, double alpha) {
        double thin = smooth(1.68, 2.40, s), snap = smooth(2.425, 2.79, s);
        int steps = detail ? 18 : 8;
        V prev = null, edge = null, side = null;
        double power = 0;
        for (int j = 0; j <= steps; j++) {
            double u = (double) j / steps, f = 4 * u * (1 - u);
            double r = size * (.10 + .54 * (1 - thin) + .41 * (1 - f));
            V c = lerp(a, b, u).plus(y.mul(-.18 * f * size * sin(5.3 * u + .89 * wind)))
                .plus(z.mul(-.24 * f * size * sin(5.1 * u - 1.04 * wind)));
            double t = 1.28 * wind + 6.5 * u;
            V across = y.mul(cos(t) * r)
                .plus(z.mul(sin(t) * r));
            V normal = y.mul(-sin(t) * r)
                .plus(z.mul(cos(t) * r));
            double weight = alpha * sqrt(f) * smooth(-.12, .03, abs(u - .55) - snap * .65) * (1 - snap);
            if (j > 0 && power + weight > 0) {
                band(prev, c, edge, across, HEAT, power, weight);
                band(prev, c, side, normal, BRASS, power, weight);
                if (detail) band(
                    prev.plus(edge.mul(.36)),
                    c.plus(across.mul(.36)),
                    side.mul(.28),
                    normal.mul(.28),
                    LIGHT,
                    .84 * power,
                    .84 * weight);
            }
            prev = c;
            edge = across;
            side = normal;
            power = weight;
        }
    }
}
