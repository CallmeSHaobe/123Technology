package com.newmaa.othtech.client.effects;

import static com.newmaa.othtech.client.effects.WireChamberModel.ramp;

import net.minecraft.util.IIcon;

/** Client-only geometry. All dimensions are local to the chamber and no world blocks are changed. */
final class WireChamberFluid {

    enum Style {

        HELIUM(0xC73B0C, 0xFF802F, 0xFFD792, 64, 31),
        LIQUID_HELIUM(0x4DA1E6, 0xA0DDFF, 0xDCF9FF, 92, 99),
        SPACE_TIME(0x7729C2, 0xB860FF, 0xEDC5FF, 86, 87);

        final int wall, top, bright, opacity, surface;

        Style(int wall, int top, int bright, int opacity, int surface) {
            this.wall = wall;
            this.top = top;
            this.bright = bright;
            this.opacity = opacity;
            this.surface = surface;
        }
    }

    private static final double R = 2.5;
    private static final int SLICES = 12;
    private final WireChamberModel model;

    WireChamberFluid(WireChamberModel model) {
        this.model = model;
    }

    // The texture pass and the plain colour pass use identical geometry. A missing sprite only skips the first pass.
    void draw(double p, double opacity, Style style, IIcon icon, int tint, double cameraX, double cameraZ) {
        if (p <= .20 || p >= .87 || opacity <= 0) return;
        if (p <= .43) {
            fill(p, style, icon, tint);
            return;
        }
        double flow = (p - .43) / .44;
        double pinch = ramp(p, .43, .69), tail = ramp(p, .655, .87);
        double length = R * Math.sqrt(2) * (1 - .34 * ramp(p, .43, .87) - .66 * tail);
        double width = length * (1 - .835 * pinch);
        double thin = 1 - .90 * tail;
        // Draw the farthest quadrant first. At zero pinch the four diamonds tile the full square.
        int near = (cameraX < 0 ? 1 : 0) | (cameraZ < 0 ? 2 : 0);
        int middle = Math.abs(cameraX) > Math.abs(cameraZ) ? 1 : 2;
        for (int i = 0; i < 4; i++) {
            int quadrant = near ^ (i == 0 ? 3 : i == 1 ? middle : i == 2 ? 3 - middle : 0);
            double angle = ((quadrant & 1) == 0 ? 1 : 3) * Math.PI / 4;
            model.yaw((quadrant & 2) == 0 ? angle : -angle);
            stream(style, length, width, pinch, thin, flow, opacity, icon, tint);
        }
    }

    private void fill(double p, Style style, IIcon icon, int tint) {
        double height = 5 * ramp(p, .20, .35);
        double top = height - R;
        model.yaw(0);
        if (icon != null) {
            model.cuboid(0, top - height / 2, 0, 5, height, 5, 0, tint, 57, icon);
            return;
        }
        solid(0, top - height / 2, 0, 5, height, 5, style.wall, style.opacity);
        double film = Math.min(height, .036);
        solid(0, top - film / 2, 0, 5, film, 5, style.top, style.surface);
        if (style == Style.HELIUM || height < .06) return;
        double fade = ramp(p, .20, .235) * (1 - ramp(p, .415, .43));
        ring(top, R, .04, style.bright, 184);
        if (style == Style.LIQUID_HELIUM) {
            for (int i = 0; i < 2; i++) {
                double t = (p * 3.7 + .5 * i) % 1;
                ring(top, .13 + 2.35 * t, .032, style.bright, (int) (130 * Math.sin(Math.PI * t) * fade));
            }
            for (int i = 0; i < 30; i++) {
                double t = (i * .382 + p * 2.72) % 1;
                double x = 2.07 * Math.sin(i * 7.4 + p * .95), z = 2.19 * Math.cos(i * 83 - p * 1.04);
                double w = .08 + .59 * Math.sin(Math.PI * t);
                double alpha = Math.sin(Math.PI * t) * fade;
                double mistY = Math.max(-2.44, Math.min(top + .18 * t, 2.44) - .03);
                solid(x, mistY, z, w, .107, w * .56, style.bright, (int) (84 * alpha));
                solid(x, -2.47 + (height - .06) * t, z, .05, .05, .05, 0xDCFFFF, (int) (178 * alpha));
            }
        } else {
            for (int i = 0; i < 28; i++) {
                double x = i * 1.731 % 4.74 - 2.37, z = i * 3.872 % 4.74 - 2.37;
                double y = -2.47 + (height - .06) * ((i * .279 + 3 * p) % 1);
                solid(x, y, z, .05, .05, .05, style.bright, (int) (158 * fade));
                if (i % 3 == 0) solid(x, top - .01, z, .19, .015, .083, style.bright, (int) (118 * fade));
            }
        }
    }

    private void ring(double top, double radius, double w, int color, int alpha) {
        for (int s = -1; s <= 1; s += 2) {
            solid(s * (radius - w / 2), top - .02, 0, w, .04, 2 * radius, color, alpha);
            solid(0, top - .02, s * (radius - w / 2), 2 * radius, .04, w, color, alpha);
        }
    }

    private static double halfHeight(double u, double length, double pinch, double thin) {
        return Math.min(length * 1.5 / Math.sqrt(2), R * (1 - pinch) + (.16 + .42 * u * u) * thin * pinch);
    }

    private void stream(Style style, double length, double width, double pinch, double thin, double flow,
        double opacity, IIcon icon, int tint) {
        boolean gas = style == Style.HELIUM, ice = style == Style.LIQUID_HELIUM;
        double fade = Math.min(1, length * 1.4);
        int wall = (int) (style.opacity + (ice ? 42 : 40) * pinch);
        for (int j = 0; j < SLICES; j++) {
            double a = (double) j / SLICES, b = (double) (j + 1) / SLICES;
            double wa = width * Math.min(a, 1 - a), wb = width * Math.min(b, 1 - b);
            double ha = halfHeight(a, length, pinch, thin), hb = halfHeight(b, length, pinch, thin);
            double wave = ice ? .5 + .5 * Math.cos(2 * Math.PI * (2 * a + flow * 3.1)) : 0;
            int top = (int) (gas ? 76 + 47 * pinch : ice ? 112 + pinch * (26 + wave * 37) : 109 + 35 * pinch);
            // Inside faces begin coincident. Reveal them only as the gap opens.
            double exposed = j < SLICES / 2 ? ramp(pinch, 0, .14) : 1;
            if (icon != null) {
                model.slice(
                    length,
                    a,
                    b,
                    wa,
                    wb,
                    ha,
                    hb,
                    tint,
                    tint,
                    (int) (57 * exposed * opacity),
                    (int) (57 * opacity),
                    icon);
            } else {
                model.slice(
                    length,
                    a,
                    b,
                    wa,
                    wb,
                    ha,
                    hb,
                    style.wall,
                    style.top,
                    (int) (wall * exposed * opacity),
                    (int) (top * opacity),
                    null);
                if (!gas) {
                    int shine = (int) (opacity * fade
                        * exposed
                        * (174 + 32 * Math.cos(2 * Math.PI * (3 * a + flow * 5))));
                    model.rim(length * a, length * b, wa, wb, ha, hb, style.bright, shine);
                }
            }
        }
        // Helium is deliberately featureless during both filling and absorption.
        if (icon != null || gas) return;
        double appear = opacity * ramp(flow, 0, .1);
        for (int j = 0; j < 15; j++) {
            double u = 1 - (j * .61803399 + flow * (1.9 + (j % 3) * .51)) % 1;
            double size = (j % 3 == 0 ? .12 : .066) * fade * (.55 + .45 * Math.sin(Math.PI * u));
            double y = halfHeight(u, length, pinch, thin) * .86 * Math.cos(17 * j);
            double z = width * Math.min(u, 1 - u) * .78 * Math.sin(j * 91);
            size = Math.min(size, R * Math.sqrt(2) - u * length - Math.abs(z));
            int alpha = (int) ((88 + pinch * 136) * Math.sin(Math.PI * u) * appear);
            solid(u * length, y, z, size, size, size, j % 4 == 0 ? 0xDCFFFF : style.bright, alpha);
        }
        for (int j = 0; j < 3; j++) {
            double u = 1 - (flow * (ice ? 2.7 : 3) + j / 3.0) % 1;
            double w = .08 * pinch * fade;
            if (ice) {
                double span = 1.8 * width * Math.min(u, 1 - u);
                solid(
                    Math.min(u * length, R * Math.sqrt(2) - span / 2 - .031 * fade),
                    Math.min(halfHeight(u, length, pinch, thin), R - .014 * fade),
                    0,
                    .061 * fade,
                    .027 * fade,
                    span,
                    0xDCFFFF,
                    (int) (opacity * 191 * pinch * Math.sin(Math.PI * u)));
            } else {
                double l = Math.min(.14, u) * length;
                solid(u * length - l / 2, 0, 0, l, w, w, style.bright, (int) (opacity * 167 * Math.sin(Math.PI * u)));
            }
        }
    }

    private void solid(double x, double y, double z, double w, double h, double d, int color, int alpha) {
        if (alpha > 0 && w > 0 && d > 0) model.cuboid(x, y, z, w, h, d, 0, color, alpha, null);
    }
}
