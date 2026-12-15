package com.newmaa.othtech.common.render.materials;

/** Six GT forms, one 120-tick material effect. Coordinates are in inventory texels. */
final class SolaronSurface {

    static final int PERIOD = 120;
    static final int SIZE = 16;
    static final int HALO_SIZE = 40;
    private final int[] base = new int[256];
    private final double[] metal = new double[256];
    private final double[] bevel = new double[256];
    final int[] pixels = new int[256];
    final int[] halo = new int[HALO_SIZE * HALO_SIZE];
    final int lipX;
    final int lipY;
    private final double floor;
    private final double melt;
    private final double glow;
    private int lastTick = -1;
    double phase;
    double swell;
    double opacity;

    SolaronSurface(String form, int[] body, int[] overlay, short[] tint) {
        for (int i = 0; i < body.length; i++) {
            int over = overlay == null ? 0 : overlay[i];
            double b = (over >>> 24) / 255.0;
            double a = (body[i] >>> 24) / 255.0 * (1 - b);
            if (a + b == 0) continue;
            // GT multiplies the base by the material colour and paints the overlay in white.
            int argb = channel(255 * (a + b)) << 24;
            for (int c = 0; c < 3; c++) {
                int shift = 16 - c * 8;
                double lit = (body[i] >>> shift & 255) * tint[c] / 255.0;
                argb |= channel((lit * a + (over >>> shift & 255) * b) / (a + b)) << shift;
            }
            base[i] = argb;
            metal[i] = channel(255 * a) / 255.0;
        }
        floor = switch (form) {
            case "dust" -> .77;
            case "plate" -> .70;
            case "oreRaw" -> .29;
            default -> .403;
        };
        lipX = "ingot".equals(form) ? 9 : "plate".equals(form) ? 6 : -1;
        int bottom = SIZE - 1;
        while (bottom >= 0 && !covered(lipX, bottom)) bottom--;
        lipY = bottom;
        melt = lipY >= 0 ? 1 : "oreRaw".equals(form) ? .58 : .24;
        glow = form.startsWith("crushed") ? .15 : .32;
        for (int i = 0; i < base.length; i++) {
            int x = i % SIZE;
            int y = i / SIZE;
            if (!covered(x, y)) continue;
            bevel[i] = !covered(x, y + 1) ? 1 : !covered(x, y + 2) ? .55 : !covered(x, y + 3) ? .12 : 0;
            if (!covered(x - 1, y) || !covered(x + 1, y) || !covered(x, y - 1) || !covered(x, y + 1)) addGlow(x, y);
        }
    }

    private boolean covered(int x, int y) {
        return x >= 0 && x < SIZE && y >= 0 && y < SIZE && (base[x + SIZE * y] >>> 24) != 0;
    }

    // Cache a half-texel falloff outside the silhouette. It never fills a bright outline into the body.
    private void addGlow(int x, int y) {
        for (int y2 = 2 * y; y2 < 2 * y + 10; y2++) for (int x2 = 2 * x; x2 < 2 * x + 10; x2++) {
            if (covered(x2 / 2 - 2, y2 / 2 - 2)) continue;
            double dx = Math.max(0, Math.abs(.5 * x2 - 2.25 - x) - .48);
            double dy = Math.max(0, Math.abs(.5 * y2 - 2.25 - y) - .48);
            int index = x2 + HALO_SIZE * y2;
            halo[index] = Math.max(halo[index], channel(255 * Math.exp(-(dx * dx + dy * dy) / .75)));
        }
    }

    void update(int tick) {
        tick = Math.floorMod(tick, PERIOD);
        if (tick == lastTick) return;
        lastTick = tick;
        phase = tick * 2 * Math.PI / PERIOD;
        opacity = glow + .05 * Math.sin(2 * phase);
        swell = lipY < 0 ? 0 : Math.pow(.5 + .5 * Math.cos(phase - (lipX == 9 ? 2.8 : 4.6)), 2.5);
        double sweep = -5 + 26.0 * (tick - 4) / 101;
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = metal[i] == 0 ? base[i] : illuminate(i, sweep);
        }
    }

    private int illuminate(int i, double sweep) {
        int x = i % SIZE;
        int y = i / SIZE;
        double light = (base[i] >>> 16 & 255) / 255.0;
        double f = clamp((light - floor) / (1 - floor));
        double sun = smooth((f - .34) / .66);
        double shine = .5 + .5 * Math.sin(phase * 2 + .2 * x - .22 * y);
        double d = x - .42 * (y - 7.5) - sweep;
        double stripe = wave(d / .90) * .95 + .26 * wave(d / 2.2);
        double v = Math.PI * y / 8;
        double fold = .5 + .5 * Math.cos(Math.PI * x / 4 + v * .37 - phase * 2 + .55 * Math.sin(v + phase));
        double rivulet = swell * wave((x - lipX) / .94) * wave((y - lipY) / 1.42);
        double drop = Math.max(.84 * melt * bevel[i] * Math.pow(fold, 5) * (.68 + .32 * shine), rivulet);
        double white = clamp(stripe * (.24 + .76 * smooth((light - .47) / .54)) + .12 * drop + .38 * rivulet);
        double red = 213 + 42 * smooth(f * 4.1) + 8 * shine;
        double green = 131 + 86 * Math.pow(f, .59) + 31 * sun + 7 * shine;
        double blue = 4 + 13 * f + 146 * sun * sun + shine * 11;
        return (base[i] & 0xff000000) | component(i, 16, red, 255, 255, drop, white) << 16
            | component(i, 8, green, 240, 255, drop, white) << 8
            | component(i, 0, blue, 91, 252, drop, white);
    }

    private int component(int i, int shift, double hot, int rim, int peak, double drop, double white) {
        double color = hot + (rim - hot) * drop * .90;
        color += (peak - color) * white;
        int original = base[i] >>> shift & 255;
        return channel(original + (color - original) * metal[i]);
    }

    private static int channel(double value) {
        return Math.min(255, Math.max(0, (int) Math.round(value)));
    }

    private static double clamp(double x) {
        return Math.min(1, Math.max(0, x));
    }

    private static double smooth(double x) {
        x = clamp(x);
        return x * x * (3 - 2 * x);
    }

    private static double wave(double x) {
        return Math.exp(-x * x);
    }
}
