package com.newmaa.othtech.client.effects;

import static com.newmaa.othtech.client.effects.IceServiceTextures.*;

/** A block assembly in pixel units. +Z faces the customer. Both skins lift off without changing installed parts. */
public final class IceServiceModel {

    public interface FaceSink {

        void face(int part, int rgb, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy,
            float cz, float dx, float dy, float dz);
    }

    private static final int FIXED = -1, COVER = -2;
    private static final int BLACK = 0x141821, DARK = 0x2D333B, GREY = 0x525B64, SILVER = 0xB2BBC5;
    private static final int WATER = 0x257DC4, ICE = 0x75DDFF, LIGHT = 0xD6FAFF, RED = 0xD83528, GOLD = 0xFFBA28;
    private static final int WIRE = 0xC76228, GREEN = 0x63D355, BACK = 0x182A37;
    private static final int STEEL_DARK = STEEL & 0xFF707986;
    private static final int STEEL_PALE = HULL & 0xFFE1F0FF;

    // A single uninterrupted skin covers each bank of blocks. These are the physical mounting faces beneath it.
    // Each row holds a yaw, horizontal offset on that face, height and distance from centre.
    // spotless:off
    private static final float[][] MOUNTS = {
        { 0, -14, -15, 10 }, { 0, -14, -21, 11 }, { 0, -5, -15, 9 }, { 0, -5, -21, 11 },
        { 0, 5, -15, 9 }, { 0, 5, -21, 11 }, { 0, 14, -15, 11 }, { 0, 14, -21, 11 },
        { -90, 7, -2, 13 }, { -90, 7, 11, 13 }, { 90, 7, 10, 13 }, { 90, 7, -5, 13 },
        { -90, -7, -2, 13 }, { -90, -7, 11, 13 }, { 90, -7, 0, 13 }, { 90, -7, 13, 13 },
        { 90, -7, -18, 13 }, { 90, 7, -18, 13 }, { 0, -15, -6, 11 }, { 0, -15, 2, 11 },
        { -90, -7, -18, 13 }, { -90, 7, -18, 13 }, { 0, 15, 2, 11 }, { 0, -8, -2, 7 },
        { 0, 0, -10, 14 }, { 0, 0, 1, 7 }, { 0, -8, 4, 7 }, { 0, 15, -6, 11 },
        { 0, 8, -3, 7 }, { 180, -11, -18, 11 }, { 180, 8, -21, 10 }, { 180, 8, -15, 10 },
        { 180, -10, 12, 11 }, { 180, 10, 12, 11 }, { 180, -10, -3, 11 }, { 180, 10, -3, 11 }
    };
    // spotless:on

    private final FaceSink sink;
    private final int layer;
    private final long upgrades;
    private int part;
    private int sin, cos;
    private double u, v, w;
    private boolean installed;

    private IceServiceModel(int layer, long upgrades, FaceSink sink) {
        this.layer = layer;
        this.upgrades = upgrades;
        this.sink = sink;
    }

    public static void build(int layer, long upgrades, FaceSink sink) {
        IceServiceModel model = new IceServiceModel(layer, upgrades, sink);
        model.frame();
        if (layer == 0) {
            model.body();
            model.dispenser();
        } else {
            model.cylinders();
            model.driveTrain();
            model.controlPanel();
            model.counter();
            model.payments();
        }
    }

    public static float yaw(int part) {
        return part >= 0 && part < MOUNTS.length ? MOUNTS[part][0] : 0;
    }

    public static float[] anchor(int part) {
        if (part < 0 || part >= MOUNTS.length) return new float[3];
        float[] m = MOUNTS[part];
        switch ((int) m[0]) {
            case 90:
                return new float[] { m[3], m[2], -m[1] };
            case -90:
                return new float[] { -m[3], m[2], m[1] };
            case 180:
                return new float[] { -m[1], m[2], -m[3] };
            default:
                return new float[] { m[1], m[2], m[3] };
        }
    }

    // ===================== Local drawing planes and convex solids =====================

    private void plane(int id, int angle, double x, double y, double z) {
        part = id;
        sin = angle == 90 ? 1 : angle == -90 ? -1 : 0;
        cos = angle == 0 ? 1 : angle == 180 ? -1 : 0;
        u = x;
        v = y;
        w = z;
        installed = id >= 0 && (upgrades & (1L << id)) != 0;
    }

    private void select(int id) {
        float[] m = MOUNTS[id];
        plane(id, (int) m[0], m[1], m[2], m[3]);
    }

    private float x(double a, double c) {
        return (float) ((a + u) * cos + (c + w) * sin);
    }

    private float z(double a, double c) {
        return (float) ((c + w) * cos - (a + u) * sin);
    }

    private void face(int color, double a, double b, double c, double d, double e, double f, double g, double h,
        double i, double j, double k, double l) {
        sink.face(
            part,
            color,
            x(a, c),
            (float) (b + v),
            z(a, c),
            x(d, f),
            (float) (e + v),
            z(d, f),
            x(g, i),
            (float) (h + v),
            z(g, i),
            x(j, l),
            (float) (k + v),
            z(j, l));
    }

    private void box(int color, double x, double y, double z, double width, double height, double depth) {
        double a = x - width / 2, b = x + width / 2, l = y - height / 2, h = y + height / 2;
        double n = z - depth / 2, f = z + depth / 2;
        face(color, a, l, f, b, l, f, b, h, f, a, h, f);
        face(color, b, l, n, a, l, n, a, h, n, b, h, n);
        face(color, b, l, f, b, l, n, b, h, n, b, h, f);
        face(color, a, l, n, a, l, f, a, h, f, a, h, n);
        face(color, a, h, f, b, h, f, b, h, n, a, h, n);
        face(color, a, l, n, b, l, n, b, l, f, a, l, f);
    }

    // Keep covers flush. Item parts stand two texels proud of the block, like held items in Minecraft.
    private void sprite(int icon, double x, double y, double z, double size) {
        int[] pixels = itemSprite(icon) ? get(icon >>> 24) : null;
        if (pixels == null) {
            plate(icon, x, y, z, size, size);
            return;
        }
        double unit = size / 16, front = z + unit * 2;
        plate(icon, x, y, front, size, size);
        // Trace the alpha contour including holes. No geometry between two neighbouring opaque pixels.
        for (int row = 0; row < 16; row++) {
            double t = y + (8 - row) * unit, b = t - unit;
            double start = 0;
            for (int col = 0; col < 16; col++) {
                int p = row * 16 + col;
                if (pixels[p] >= 0) continue;
                double l = x + (col - 8) * unit, r = l + unit;
                int side = multiply(pixels[p], icon);
                if (col == 0 || pixels[p - 1] >= 0) {
                    start = l;
                    face(side, l, b, z, l, b, front, l, t, front, l, t, z);
                }
                if (col == 15 || pixels[p + 1] >= 0) {
                    face(side, r, b, front, r, b, z, r, t, z, r, t, front);
                    // One rear plate per continuous run, even when the part overhangs its mount.
                    face(DARK, r, b, z, start, b, z, start, t, z, r, t, z);
                }
                if (row == 0 || pixels[p - 16] >= 0) face(side, l, t, front, r, t, front, r, t, z, l, t, z);
                if (row == 15 || pixels[p + 16] >= 0) face(side, l, b, z, r, b, z, r, b, front, l, b, front);
            }
        }
    }

    private void plate(int icon, double x, double y, double z, double width, double height) {
        double a = x - width / 2, b = x + width / 2, l = y - height / 2, h = y + height / 2;
        face(icon, a, l, z, b, l, z, b, h, z, a, h, z);
    }

    private void frame() {
        plane(FIXED, 0, 0, 0, 0);
        box(STEEL_DARK, 0, -24, 0, 40, 2, 32);
        box(STEEL_DARK, 0, -11, 0, 40, 2, 32);
        box(STEEL_DARK, 0, 20, 0, 40, 2, 32);
        box(DARK, 0, -1, -1, 26, 44, 16);
        box(HULL, 0, 22, 0, 40, 2, 32);
        for (int i : new int[] { -1, 1 }) {
            for (int j : new int[] { -1, 1 }) {
                box(BLACK, 16 * i, -26, 12 * j, 6, 2, 6);
                box(STEEL_DARK, 19 * i, -2, 15 * j, 2, 42, 2);
            }
            // Two square top-fill hoppers with a shared copper return pipe.
            double x = i * 9;
            box(STEEL_DARK, x, 23.5, 1, 16, 1, 16);
            box(TIN, x, 25, 1, 14, 2, 14);
            if (layer == 2) {
                box(BLACK, x, 26, 1, 12, 1, 12);
                box(i < 0 ? 0xFFF6D5 : 0x874630, x, 26.5, 1, 10, 1, 10);
                box(STEEL, x, 27, 1, 2, 2, 2);
            } else {
                plane(COVER, 0, 0, 0, 0);
                box(HULL, x, 26.5, 1, 16, 1, 16);
                box(DARK, x, 27.5, 1, 8, 1, 2);
                box(i < 0 ? ICE : RED, x, 25, 8.125, 4, 2, .25);
                plane(FIXED, 0, 0, 0, 0);
            }
            box(COPPER, 15 * i, 24, -10, 3, 4, 3);
            box(COPPER, 15 * i, 25, -7, 3, 2, 4);
        }
        box(COPPER, 0, 25, -10, 27, 2, 2);
        box(STEEL_DARK, 0, 24, -10, 6, 4, 5);
    }

    private void body() {
        plane(COVER, 0, 0, 0, 0);
        box(STEEL_PALE, 0, 12, 0, 40, 16, 32);
        box(STEEL_PALE, 0, -18, 0, 40, 12, 32);
        box(HULL, 0, -3, -5, 40, 14, 22);
        box(BACK, 0, -3, 6, 32, 14, 1);
        for (int i : new int[] { -1, 1 }) {
            box(STEEL_PALE, i * 17, -3, 11, 6, 14, 10);
            box(DARK, i * 17, -3, 16.25, 2, 10, .5);
            int level = i < 0 ? 7 : 4;
            box(WATER, i * 17, -8 + level * .5, 16.57, 2, level, .25);
            box(ICE, i * 17, -8 + level, 16.75, 2, 1, .25);
        }
        // Single front control fascia. The two end icons are the GT refrigerator and maintenance covers.
        box(DARK, 0, 14, 16.5, 18, 8, 1);
        box(BLACK, 0, 14, 17, 16, 6, .5);
        for (int i = 0; i < 6; i++) {
            box(i < 4 ? ICE : BACK, i * 2 - 2.5, 15, 17.35, 1, 2, .2);
            box(i < 3 ? GREEN : DARK, i * 2 - 2.5, 12.5, 17.35, 1, 1, .2);
        }
        // Pixel snowflake.
        box(LIGHT, -5.5, 14, 17.35, 5, 1, .25);
        box(LIGHT, -5.5, 14, 17.35, 1, 5, .25);
        for (int i : new int[] { -1, 1 })
            for (int j : new int[] { -1, 1 }) box(ICE, -5.5 + i, 14 + j, 17.35, 1, 1, .25);
        sprite(FRIDGE, -14, 14, 16.2, 10);
        box(DARK, 14, 14, 16.5, 6, 6, 1);
        box(GOLD, 14, 14, 17.5, 4, 4, 1);
        box(RED, 14, 14, 18.5, 3, 3, 1);
        sprite(WRENCH, 13, -18, 16.1, 12);
        plate(PIPES, 0, -18, 16.1, 12, 8);
        box(DARK, -13, -18, 16.5, 8, 8, 1);
        box(GOLD, -13, -17, 17.5, 4, 4, 1);
        box(BLACK, -13, -17, 18.1, 1, 3, .25);
        box(GREEN, -13, -20.5, 17.1, 4, 1, .25);
        for (int a : new int[] { -90, 90 }) {
            plane(COVER, a, 0, 0, 0);
            plate(HULL, 0, 4.5, 20.025, 32, 29);
            sprite(VENT, 0, 8, 20.12, 16);
            plate(STRIPES, 0, -5, 20.12, 16, 2);
            plate(GRILLS, 0, -18, 20.12, 28, 10);
            for (int i : new int[] { -1, 1 }) {
                box(COPPER, i * 12, 5, 21, 2, 26, 2);
                for (int y : new int[] { -7, 16 }) box(STEEL_DARK, i * 12, y, 21, 4, 4, 4);
            }
        }
        plane(COVER, 180, 0, 0, 0);
        plate(HULL, 0, 4.5, 16.05, 40, 29);
        sprite(WARNING, 0, 5, 16.12, 14);
        for (int i : new int[] { -1, 1 }) {
            plate(GRATE, 13 * i, 5, 16.12, 8, 22);
            sprite(ENERGY, 10 * i, -18, 16.13, 16);
        }
    }

    private void dispenser() {
        plane(COVER, 0, 0, 0, 0);
        box(STEEL_DARK, 0, 6, 16, 26, 4, 6);
        for (int i = -1; i <= 1; i++) {
            int x = 8 * i;
            box(TIN, x, 5, 19, 6, 6, 4);
            box(DARK, x, 6, 21, 4, 4, 2);
            box(SILVER, x, 7, 22, 2, 4, 2);
            box(BLACK, x, 9, 22, 4, 2, 2);
            box(i == 0 ? RED : i < 0 ? ICE : GOLD, x, 9, 23.25, 2, 1, .5);
            box(DARK, x, 1, 18, 3, 2, 3);
        }
        box(STEEL_DARK, 0, -10, 15, 30, 2, 14);
        for (int i = -6; i <= 6; i++) box(TIN, i * 2, -9, 16, 1, 1, 10);
        box(0xF2E8D5, 0, -7, 17, 5, 3, 5);
        box(RED, 0, -7, 17, 5.25, 1, 5.25);
        box(0xFFF7E5, 0, -5, 17, 6, 1, 6);
        box(0xFFCA8B, 0, -4, 17, 5, 1, 5);
        box(0xFFF3CB, -.5, -3, 17, 4, 1, 4);
        box(0xFFDA97, .5, -2, 17, 2, 1, 2);
        box(0xFFF1CF, 1, -1, 17, 1, 1, 1);
    }

    // The cap, bearing, and gearbox are separate depths. A tool cannot touch an axle through a cap.
    private void cylinders() {
        for (int sign : new int[] { -1, 1 }) {
            int x = sign * 9;
            plane(FIXED, 0, 0, 0, 0);
            box(COPPER, 17 * sign, 12, 11, 2, 16, 2);
            box(COPPER, 13 * sign, 18, 11, 7, 2, 2);
            box(STEEL_DARK, 17 * sign, 6, 11, 3, 4, 3);
            box(STEEL_DARK, x, 12, 8, 14, 14, 4);
            if (layer == 1) {
                // The sealed cartridge replaces the whole hub, including the relief of its optional motor.
                plane(COVER, 0, x, 12, 0);
                box(TIN, 0, 0, 13, 14, 14, 6);
                sprite(sign < 0 ? MOTOR : GEARBOX, 0, 0, 16.05, 14);
                box(COPPER, 0, -6, 16, 3, 4, 3);
                box(STEEL_DARK, 0, -8, 16, 4, 2, 4);
                continue;
            }
            // Square cooling jacket with stepped corners around the scraper hub.
            plane(sign < 0 ? 8 : 10, 0, x, 12, 0);
            box(FROST, 0, 0, 11, 14, 10, 4);
            box(FROST, 0, 0, 11, 10, 14, 4);
            box(BACK, 0, 0, 13, 10, 10, 1);
            sprite(GEAR & 0xFFBAC8D9, 0, 0, 13.6, 11);
            box(STEEL_DARK, 0, 0, 14, 2, 2, 2);
            if (installed) {
                for (int i : new int[] { -1, 1 }) {
                    box(COPPER, i * 6, 0, 13.5, 1, 10, 1);
                    box(COPPER, 0, i * 6, 13.5, 10, 1, 1);
                }
                sprite(sign < 0 ? MOTOR_MV : SENSOR_MV, 4, -4, 15.5, 6);
            }
        }
    }

    private void driveTrain() {
        for (int a : new int[] { -90, 90 }) {
            plane(FIXED, a, 0, 0, 0);
            box(STEEL_DARK, 0, 4, 13, 28, 30, 2);
            box(STEEL_DARK, 0, -18, 13, 28, 12, 2);
            box(COPPER, 0, 4, 15, 2, 30, 2);
            box(COPPER, 0, -18, 15, 26, 2, 2);
            for (int x : new int[] { -7, 7 }) {
                box(COPPER, x, 5, 15, 13, 2, 2);
                box(TIN, x, 4, 15, 2, 29, 2);
            }
        }

        // Right rear. The heat trace, probe and scraper on the same shaft share the defrost upgrade.
        select(10);
        box(FROST, 0, 0, 4, 10, 16, 5);
        if (installed) {
            for (int i = 0; i < 3; i++) {
                int h = -6 + i * 6;
                box(COPPER, 0, h, 4, 11, 2, 6);
            }
            sprite(SENSOR_MV, 2, 5, 7.2, 6);
            sprite(CIRCUIT, -2, -5, 7.2, 5);
        }
        box(DARK, 0, 0, 7, 8, 8, 1);
        sprite(BLADE, 0, 0, 7.6, 8);
        select(11);
        valve(false);
        select(15);
        valve(true);
        select(14);
        box(STEEL, 0, 0, 3, 11, 16, 5);
        box(DARK, 0, 0, 5.5, 10, 14, 1);
        sprite(GEAR, -1, 3, 6.2, 9);
        sprite(COG, 2, -1, 6.4, 8);
        sprite(installed ? MOTOR_MV : MOTOR_LV, -1, -4, 6.7, 7);
        if (installed) {
            box(COPPER, 4, -4, 6, 1, 5, 1);
            sprite(COG & 0xFFFFA641, 3, -5, 6.72, 5);
        }

        select(8);
        box(STEEL_DARK, 0, 0, 3, 10, 12, 5);
        sprite(installed ? MOTOR_MV : MOTOR_LV, 0, 1, 5.65, 10);
        if (installed) sprite(CIRCUIT, 0, -3, 5.9, 6);
        select(9);
        pump();
        select(12);
        box(TIN, 0, 0, 3, 10, 13, 4);
        box(DARK, -2, 0, 5.2, 4, 12, 1);
        box(WATER, -2, -2, 5.8, 2, 7, .4);
        box(ICE, -2, 2, 5.8, 2, 1, .4);
        sprite(installed ? SENSOR_MV : SENSOR_LV, 1, 2, 6, 8);
        sprite(VALVE, 2, -3, 6, 8);
        if (installed) box(GREEN, 2, -1, 6, 3, 1, 1);
        select(13);
        pump();
        select(16);
        pump();
        select(17);
        pump();
        select(20);
        reader(CHIP_LV, CIRCUIT);
        select(21);
        reader(EMITTER_LV, EMITTER_MV);

        if (layer != 1) return;
        for (int a : new int[] { 90, -90 }) {
            plane(COVER, a, 0, 0, 0);
            box(HULL, -7, 1, 21, 13, 20, 1);
            sprite(a == 90 ? GEARBOX : SCREEN, -7, 2, 21.62, 12);
            box(TIN, 7, 10, 21, 12, 18, 1);
            sprite(a == 90 ? GRATE : PUMP, 7, 10, 21.62, 12);
            plate(STRIPES, 7, 3, 21.62, 10, 2);
        }
    }

    private void valve(boolean inlet) {
        box(COPPER, 0, 0, 4, 3, 10, 3);
        box(STEEL, 0, 0, 5, 8, 6, 3);
        box(DARK, 0, 0, 7, 4, 4, 1);
        box(inlet ? RED : WATER, 0, 1, 8, 8, 2, 1);
        box(SILVER, 0, 0, 8.5, 2, 2, 1);
        if (installed) sprite(inlet ? FLOW_MV : PUMP_MV, 2, -2, 9.1, 6);
    }

    private void pump() {
        box(STEEL, 0, 0, 3, 10, 10, 4);
        sprite(installed ? PUMP_MV : PUMP_LV, 0, 0, 5.15, 10);
        if (installed) {
            box(COPPER, -4, -3, 5.33, 1, 3, 1);
            box(COPPER, -2, -4, 5.33, 5, 1, 1);
            box(GREEN, 4, 4, 5.33, 1, 1, 1);
        }
    }

    private void reader(int first, int upgrade) {
        box(STEEL_DARK, 0, 0, 3, 11, 10, 4);
        sprite(installed ? upgrade : first, 0, 0, 5.15, 10);
        if (installed) box(GREEN, 4, 4, 5.33, 1, 1, 1);
    }

    private void controlPanel() {
        plane(FIXED, 180, 0, 0, 0);
        box(PCB & 0xFF739E9B, 0, 5, 10, 36, 30, 2);
        box(STEEL_DARK, 0, -18, 10, 36, 12, 2);
        for (int s : new int[] { -1, 1 }) {
            box(s > 0 ? WIRE : GOLD, s * 1.5, 5, 11.6, 1, 30, 1);
            for (int h : new int[] { -8, 4, 17 }) box(s > 0 ? WIRE : GOLD, s * 8, h, 11.6, 12, 1, 1);
            box(COPPER, s * 16, -18, 12, 2, 12, 2);
        }
        select(32);
        box(DARK, 0, 0, 4, 14, 11, 3);
        sprite(installed ? SCREEN : CHIP_LV, 0, 0, 5.6, installed ? 16 : 10);
        if (installed) box(ICE, 0, -4, 6, 9, 1, 1);
        select(33);
        box(STEEL_DARK, 0, 0, 4, 12, 10, 2);
        sprite(installed ? EMITTER_MV : EMITTER_LV, -1, 0, 5.25, 10);
        if (installed) box(RED, 5, 0, 6, 3, 4, 2);
        select(34);
        box(GREY, -3, -1, 4, 6, 8, 3);
        sprite(installed ? ARM_MV : ARM_LV, 0, 0, 6, 14);
        if (installed) sprite(COG & 0xFFFFBB63, -4, -2, 6.2, 6);
        select(35);
        box(TIN, 0, 0, 4, 12, 10, 2);
        sprite(installed ? SENSOR_MV : SENSOR_LV, 0, 0, 5.15, 10);
        if (installed) sprite(CHIP_MV, 4, -2, 5.4, 6);
        select(29);
        box(STEEL, 0, 0, 4, 11, 10, 2);
        sprite(installed ? CIRCUIT : COG, 0, 0, 5.2, 10);
        if (installed) sprite(GEAR, -3, -3, 5.5, 6);
        select(30);
        box(DARK, -2, 0, 4, 13, 4, 2);
        box(installed ? GREEN : RED, installed ? 2 : -5, 0, 6, 4, 3, 2);
        if (installed) sprite(PISTON_MV, -5, 0, 6.15, 6);
        select(31);
        box(PCB, -2, 0, 4, 14, 4, 1);
        sprite(installed ? CHIP_HV : CHIP_LV, -4, 0, 4.75, 6);
        if (installed) sprite(CHIP_HV, 1, 0, 4.75, 6);
        if (layer != 1) return;
        plane(COVER, 180, 0, 0, 0);
        box(HULL, 0, -3, 18, 34, 14, 2);
        plate(PIPES, 0, -3, 19.1, 24, 10);
        box(STEEL_DARK, 6, -18, 17, 20, 11, 2);
        sprite(ENERGY, 6, -18, 18.1, 14);
    }

    // The cup rail remains attached when the levers are removed.
    private void counter() {
        plane(FIXED, 0, 0, 0, 0);
        box(STEEL_DARK, 0, -2, 7, 36, 16, 2);
        for (int s : new int[] { -1, 1 }) box(STEEL_DARK, s * 15, -2, 10, 6, 16, 5);
        box(TIN, 0, -8, 9, 34, 2, 2);
        for (int i : new int[] { -1, 1 }) box(COPPER, 12 * i, -1, 9, 1, 13, 2);
        select(18);
        box(HULL, 0, 0, 3, 4, 6, 3);
        box(ICE, 0, 0, 4.66, 2, 4, .6);
        if (installed) sprite(ARM_MV, 1, 0, 5.1, 7);
        smallPart(19, SENSOR_LV, SENSOR_MV);
        smallPart(22, BELT_LV, BELT_MV);
        smallPart(23, EMITTER_LV, EMITTER_MV);
        select(24);
        box(STEEL_DARK, 0, 0, 0, 26, 2, 8);
        box(TIN, 0, 1, 2, 24, 1, 2);
        for (int s : new int[] { -1, 1 }) {
            if (installed) {
                sprite(BELT_MV, 5 * s, 0, 4.1, 8);
                box(GREEN, 10 * s, 0, 4.25, 2, 1, 1);
            }
        }
        select(25);
        box(BLACK, 0, 0, 3, 9, 6, 3);
        if (installed) sprite(SCREEN, 0, 0, 4.6, 11);
        else box(ICE, 0, 0, 4.6, 5, 1, .5);
        smallPart(26, CHIP_LV, CHIP_HV);
        select(27);
        for (int i = -1; i <= 1; i++) box(TIN, 0, i * 1.75, 3, 6, 1, 4);
        if (installed) sprite(ARM_MV, -1, 0, 5.25, 8);
        select(28);
        box(TIN, 0, 0, 3, 5, 8, 3);
        sprite(installed ? PISTON_MV : PISTON_LV, 0, 0, 4.61, 7);
        if (installed) box(COPPER, 0, -4, 4, 6, 1, 4);
    }

    private void smallPart(int id, int initial, int replacement) {
        select(id);
        box(GREY, 0, 0, 2, 6, 5, 2);
        sprite(installed ? replacement : initial, 0, 0, 3.1, 7);
        if (installed) box(GREEN, 2, -2, 3.4, 1, 1, 1);
    }

    private void payments() {
        plane(FIXED, 0, 0, 0, 0);
        box(STEEL_DARK, 0, -18, 10, 36, 12, 4);
        box(COPPER, 0, -18, 12.5, 32, 1, 1);
        select(0);
        box(TIN, 0, 0, 4, 6, 5, 2);
        box(BLACK, 0, 0, 5.25, 1, 4, .5);
        if (installed) sprite(PISTON_MV, 2, 0, 6, 7);
        smallPart(1, SENSOR_LV, SENSOR_MV);
        select(2);
        box(PCB, 0, 0, 4, 10, 5, 2);
        sprite(installed ? CHIP_MV : CHIP_LV, -2, 0, 5.1, 5);
        if (installed) sprite(CHIP_MV, 2, 0, 5.1, 5);
        smallPart(3, CHIP_MV, CIRCUIT);
        select(4);
        box(STEEL, 0, 0, 4, 8, 4, 2);
        box(BLACK, 0, 0, 5.25, 6, 1, .5);
        if (installed) sprite(ARM_MV, 0, 0, 5.61, 7);
        smallPart(5, BELT_LV, BELT_MV);
        smallPart(6, CHIP_LV, CIRCUIT);
        smallPart(7, EMITTER_LV, EMITTER_MV);
        if (layer != 1) return;
        plane(COVER, 0, 0, 0, 0);
        box(HULL, 5, -18, 16, 27, 12, 2);
        plate(STRIPES, 5, -14, 17.1, 24, 2);
        box(BLACK, 5, -19, 17.25, 12, 3, .5);
        box(TIN, 5, -20, 18, 10, 1, 3);
    }
}
