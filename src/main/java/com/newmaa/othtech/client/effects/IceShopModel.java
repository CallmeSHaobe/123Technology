package com.newmaa.othtech.client.effects;

/**
 * The fitted shopfront. One block is 16 units. The origin is the centre of the controller's bottom face.
 * +X is the customer's right and +Z points towards the street. Both finishes use the same joinery.
 */
final class IceShopModel {

    interface Sink {

        void box(String group, double x1, double y1, double z1, double x2, double y2, double z2, int tile);
    }

    // Rows in the two 8 by 8 material atlases. The first three rows are architectural finishes.
    private static final int FRAME = 0, TIMBER = 1, RAIL = 2, RECESS = 3, BRASS = 4, IVORY = 5, BRONZE = 6, ICING = 7;
    private static final int RED = 8, WHITE = 9, HEM = 10, PIPING = 11, FASCIA = 13, WAFER = 14, ROOF = 15;
    private static final int TILE = 16, SHADOW = 17, METAL = 18, PEWTER = 19, RUBBER = 20, ENAMEL = 21, LAMP = 22,
        ROSE = 23;
    private static final int MINT = 24, BLUSH = 25, VANILLA = 26, FUDGE = 27, CUP = 28, TOFFEE = 29, WALL = 30,
        VENT = 31;
    private static final int CONE = 32, SUNDAE = 33, CREST = 34, FLUTING = 35, PANEL = 36, LOUVRE = 37;

    private final Sink sink;
    private String group;
    private int side = 1;

    private IceShopModel(Sink sink) {
        this.sink = sink;
    }

    static void build(Sink sink) {
        IceShopModel shop = new IceShopModel(sink);
        shop.roof();
        shop.awning();
        shop.cabinets();
        shop.till();
        shop.rearWall();
        for (int side = -1; side <= 1; side += 2) {
            shop.side = side;
            shop.pillar();
            shop.casework();
            shop.dispenser();
            shop.endWall();
            shop.rearWing();
        }
    }

    /** Invert the renderer's horizontal rotation and accept only the six H cells in HHH~HHH. */
    static int port(int dx, int dy, int dz, int frontX, int frontZ) {
        if (dy != 0 || dx * frontX + dz * frontZ != 0) return 0;
        int column = dx * frontZ - dz * frontX;
        return column >= -3 && column <= 3 ? column : 0;
    }

    /** Cut the selected one-block aperture out of the display trim, leaving the underlying GT bus intact. */
    static Sink inspect(int port, Sink out) {
        if (port == 0) return out;
        double left = port * 16 - 8, right = left + 16;
        return (group, x1, y1, z1, x2, y2, z2, tile) -> {
            if (z2 <= 8 || x2 <= left || x1 >= right || y2 <= 0 || y1 >= 16) {
                out.box(group, x1, y1, z1, x2, y2, z2, tile);
                return;
            }
            // Split solids, rather than dropping their front faces and exposing their hollow backs.
            if (x1 < left) out.box(group, x1, y1, z1, left, y2, z2, tile);
            if (x2 > right) out.box(group, right, y1, z1, x2, y2, z2, tile);
            if (y1 < 0) out.box(group, Math.max(x1, left), y1, z1, Math.min(x2, right), 0, z2, tile);
            if (y2 > 16) out.box(group, Math.max(x1, left), 16, z1, Math.min(x2, right), y2, z2, tile);
        };
    }

    private void block(double x1, double y1, double z1, double x2, double y2, double z2, int tile) {
        sink.box(group, side > 0 ? x1 : -x2, y1, z1, side > 0 ? x2 : -x1, y2, z2, tile);
    }

    private void part(String name) {
        group = (side > 0 ? "Right / " : "Left / ") + name;
    }

    // ===================== Parapet and raised sign =====================

    private void roof() {
        group = "Roof";
        block(-56.35, 48, -55.65, 56.35, 64.15, 8.35, ICING);
        for (int i = 0; i < 7; i++) {
            double x = -56 + i * 16;
            for (int j = 0; j < 4; j++) {
                double z = -55.84 + j * 15.96;
                block(x, 64, z, x + 15.98, 64.33, z + 15.95, ROOF);
            }
        }
        block(-56.75, 62.5, -55.92, 56.75, 64.65, -54, FRAME);
        block(-56.75, 62.5, 6, 56.75, 64.65, 8.75, FRAME);
        for (int x : new int[] { -56, 55 }) block(x - .75, 62.5, -54, x + 1.75, 64.65, 6, FRAME);
        block(-56.85, 62, -55.85, 56.85, 62.58, 8.85, BRASS);
        block(-56.65, 48.5, -55.8, 56.65, 49.5, 8.65, BRONZE);
        for (int corner : new int[] { -48, 48 }) {
            block(corner - 7, 49.6, 8.25, corner + 7, 62.1, 9.0, BRONZE);
            block(corner - 6.5, 50, 8.9, corner + 6.5, 61.7, 9.5, BRASS);
            block(corner - 5.5, 50.4, 9.4, corner + 5.5, 61.4, 9.9, CREST);
        }
        group = "Marquee";
        block(-40.3, 48.4, 8, 40.3, 63.3, 15.15, FRAME);
        block(-39.4, 49.3, 15, 39.4, 62.6, 15.6, BRASS);
        block(-38.75, 49.95, 15.5, 38.75, 61.95, 15.95, FASCIA);
        // The lettering is cut from the same ivory stock as the trim. Each run is one solid relief.
        int[][] letters = { { 31, 4, 4, 4, 4, 4, 31 }, { 14, 17, 16, 16, 16, 17, 14 }, { 31, 16, 16, 30, 16, 16, 31 },
            { 14, 17, 16, 16, 16, 17, 14 }, { 30, 17, 17, 30, 20, 18, 17 }, { 31, 16, 16, 30, 16, 16, 31 },
            { 14, 17, 17, 31, 17, 17, 17 }, { 17, 27, 21, 21, 17, 17, 17 } };
        for (int i = 0; i < letters.length; i++) {
            double x = -32.5 + i * 7.8 + (i >= 3 ? 3.9 : 0);
            for (int v = 0; v < 7; v++) {
                int mask = letters[i][v];
                for (int u = 0; u < 5; u++) {
                    if ((mask & (16 >> u)) == 0) continue;
                    int start = u;
                    while (u < 4 && (mask & (8 >> u)) != 0) u++;
                    block(x + start * 1.3, 59.5 - v * 1.28, 15.9, x + (u + 1) * 1.3, 60.78 - v * 1.28, 17.05, IVORY);
                }
            }
        }
        for (int x : new int[] { -36, 36 }) {
            block(x - 1.5, 55.4, 15.9, x + 1.5, 56.6, 16.25, BRASS);
            block(x - .6, 54.5, 16.15, x + .6, 57.5, 16.5, BRASS);
        }
    }

    // ===================== Seven original canvas stripes =====================

    private void awning() {
        group = "Canopy";
        block(-56.4, 32.05, 8, 56.4, 33.05, 24.15, FRAME);
        block(-56.4, 31.7, 8.1, 56.4, 32.1, 23.8, RECESS);
        for (int i = 0; i < 7; i++) {
            double x = -56 + i * 16;
            int cloth = (i & 1) == 0 ? RED : WHITE;
            int edge = (i & 1) == 0 ? HEM : PIPING;
            double left = x - (i == 0 ? .55 : 0), right = x + 16 + (i == 6 ? .55 : 0);
            block(left, 32, 8.02, right, 48.36, 24.38, cloth);
            block(x + .6, 33, 24.3, x + 15.4, 47.8, 24.8, cloth);
            block(left, 46.85, 24.25, right, 48.15, 24.92, edge);
            // Shallow stepped valance, giving the projecting cloth a hem without lowering the signs.
            block(left, 31.8, 22.7, right, 34, 25.05, edge);
            block(x + .8, 30.9, 22.85, x + 15.2, 32, 25.18, cloth);
            block(x + 2, 30.25, 23, x + 14, 31.6, 25.27, cloth);
            block(x + 3, 29.95, 23.1, x + 13, 30.8, 25.33, edge);
            block(x + 3.2, 30.35, 25.28, x + 12.8, 30.8, 25.44, IVORY);
            if (i != 0) block(x - .25, 33.45, 24.1, x + .25, 47.1, 24.7, BRONZE);
        }
        for (int x : new int[] { -24, 24 }) {
            block(x - 9, 31.15, 12, x + 9, 31.85, 17, BRONZE);
            block(x - 8.5, 30.82, 12.5, x + 8.5, 31.2, 16.5, LAMP);
        }
    }

    // The existing A/B/C floor sits on the pavement. Its front is a full-height cabinet below the hatches.
    private void cabinets() {
        group = "Cabinetry";
        block(-56.3, -15.94, 7.9, 56.3, -.04, 8.5, FRAME);
        block(-56.5, -15.97, 8.3, 56.5, -13.99, 9.1, RECESS);
        block(-56.6, -14.12, 8.4, 56.6, -13.42, 9.45, BRASS);
        block(-56.4, -1.55, 8.25, 56.4, -.02, 9.55, RAIL);
        block(-56.5, -1.8, 8.44, 56.5, -1.3, 9.65, BRASS);
        block(-7.6, -13.35, 8.28, 7.6, -1.78, 9.32, RAIL);
        block(-6.4, -11.95, 9.18, 6.4, -3.18, 9.6, BRONZE);
        block(-6, -11.53, 9.52, 6, -3.62, 9.79, LOUVRE);
        for (int hand : new int[] { -1, 1 }) {
            side = hand;
            block(40, -13.46, 8.31, 56.32, -.16, 9.32, TIMBER);
            block(42.4, -12.88, 9.2, 53.4, -.25, 9.68, FLUTING);
            block(39.65, -13.62, 8.9, 41.5, -.15, 9.99, RAIL);
            block(54, -13.63, 8.86, 56.4, -.14, 9.97, RAIL);
            for (int x : new int[] { 8, 24 }) {
                block(x + .2, -13.3, 8.4, x + 15.8, -1.82, 9.27, TIMBER);
                block(x + 1.36, -12.32, 9.15, x + 14.64, -2.95, 9.54, BRONZE);
                block(x + 1.75, -11.95, 9.45, x + 14.25, -3.32, 9.75, PANEL);
            }
            for (int x : new int[] { 21, 27 }) {
                block(x - .82, -8.67, 9.64, x + .82, -5.31, 10.12, BRONZE);
                block(x - .46, -8.37, 10.02, x + .46, -5.61, 10.65, BRASS);
            }
            block(55.9, -15.93, -55.82, 56.37, -.03, 8.34, FRAME);
            for (int i = 0; i < 4; i++) {
                double z = -55.61 + 15.94 * i;
                block(56.26, -13.37, z, 56.73, -1.84, z + 15.49, TIMBER);
            }
            block(56.28, -14.12, -55.89, 56.89, -13.42, 8.43, BRASS);
            block(56.28, -1.8, -55.87, 56.93, -1.3, 8.41, BRASS);
        }
    }

    private void till() {
        group = "Operator";
        // Exposed GT controller at y=0..16, flanked by jambs outside its clickable front.
        block(-8, 16, 7.95, 8, 31.95, 9.4, FRAME);
        block(-7.92, 18.65, 9.15, 7.92, 28.75, 10.49, BRASS);
        block(-7.75, 18.95, 10.35, 7.75, 28.45, 10.66, RUBBER);
        block(-8, .1, 7.98, -7.34, 17, 9.55, BRASS);
        block(7.34, .1, 7.98, 8, 17, 9.55, BRASS);
        block(-7.35, 15.42, 8, 7.35, 16.5, 9.27, BRONZE);
        block(-7.35, .08, 8, 7.35, .6, 9.25, BRONZE);
        block(-6.5, 16.55, 9.12, 6.5, 17.8, 9.65, VENT);
    }

    private void pillar() {
        part("Shopfront");
        block(40, -.12, -8, 56.35, 31.93, 8.32, FRAME);
        block(41, .5, 8.15, 54.8, 31.1, 9.36, TIMBER);
        block(42.4, 1, 9.26, 53.4, 31, 9.7, FLUTING);
        block(39.5, .05, 8, 41.5, 31.8, 10, RAIL);
        block(54, 0, 8, 56.4, 31.7, 10, RAIL);
        block(39.2, 0, 7, 56.65, 2.35, 10.55, FRAME);
        block(39.45, 2.3, 8, 56.6, 3, 10.42, BRASS);
        block(39.15, 29, 7.75, 56.75, 31.65, 10.65, RAIL);
        block(39.5, 28.4, 9, 56.45, 29.22, 10.55, BRASS);
        // Framed pictograms on the posts are deliberately below the electronic tickets.
        block(41.2, 7.45, 9.4, 54.8, 24.55, 10.15, BRONZE);
        block(41.5, 7.75, 10.1, 54.5, 24.25, 10.5, BRASS);
        block(42, 8, 10.4, 54, 24, 10.81, side > 0 ? SUNDAE : CONE);
    }

    // ===================== Serving windows =====================

    private void casework() {
        part("Window");
        block(8, 0, 7.95, 40, 32, 8.22, SHADOW);
        block(8.05, 1.15, 8.12, 39.85, 18.9, 8.39, TILE);
        // The two electronic displays sit at Z=10.88, in front of the brass bezels.
        block(8.2, 18.6, 8.2, 39.8, 28.88, 10.34, BRONZE);
        block(9, 18.95, 10.22, 39, 28.6, 10.55, BRASS);
        block(9.5, 19, 10.46, 38.5, 28.45, 10.68, RUBBER);
        block(8.15, 29, 8.1, 39.85, 31.8, 10, RAIL);
        block(8.15, 29.04, 9.9, 39.85, 29.65, 10.39, BRASS);
        block(8.03, .18, 8.15, 9.08, 29, 10.48, FRAME);
        block(38.92, .18, 8.15, 39.97, 29, 10.48, FRAME);
        block(8.4, 17.87, 8.45, 39.6, 18.72, 12.3, FRAME);
        block(9.5, 17.56, 9.3, 38.5, 18.04, 11.8, LAMP);
        // The serving ledge is just above the cabinets, below the centres of the real buses.
        block(8, -.18, 8.11, 40, 1.45, 15.45, FRAME);
        block(7.95, 1.37, 8.25, 40.05, 2.36, 15.85, BRASS);
        block(7.85, 2.24, 8.2, 40.15, 2.9, 16.1, IVORY);
        block(18, 2.83, 10.25, 30, 3.33, 15.75, PEWTER);
        for (int i = 0; i < 6; i++) block(18.9 + i * 1.83, 3.29, 10.5, 19.6 + i * 1.83, 3.47, 15.52, RUBBER);
    }

    private void dispenser() {
        part("Dispenser");
        block(16.25, 3, 8.23, 31.75, 17.8, 9.5, PEWTER);
        block(17.5, 3, 9.3, 30.5, 11.25, 9.76, RUBBER);
        block(16.5, 3.08, 9.24, 17.95, 12.45, 11.2, METAL);
        block(30.05, 3.08, 9.24, 31.5, 12.45, 11.2, METAL);
        block(16, 10.8, 9, 32, 17.46, 13.2, ENAMEL);
        block(16.15, 10.24, 10, 31.85, 11.05, 13.41, BRONZE);
        block(17, 12.1, 13.15, 31, 16.62, 13.52, PEWTER);
        for (int x : new int[] { 20, 24, 28 }) {
            int flavor = x == 24 ? VANILLA : x == 20 ? FUDGE : BLUSH;
            block(x - 1.26, 12.65, 13.32, x + 1.26, 16.05, 13.88, RUBBER);
            block(x - .41, 13.1, 13.75, x + .41, 16.03, 14.48, METAL);
            block(x - 1.15, 15.12, 14.1, x + 1.15, 16.8, 15.07, flavor);
            block(x - .98, 9.54, 11.55, x + .98, 10.35, 13.2, METAL);
            block(x - .56, 8.8, 11.92, x + .56, 9.56, 12.95, PEWTER);
        }
        part("Counter");
        // Waffle cones by the outer post, a filled sundae toward the controller.
        block(32.28, 2.84, 9.5, 38.1, 5.9, 13.85, FUDGE);
        block(32.12, 5.55, 9.3, 38.24, 6.53, 14.05, BRASS);
        for (int i = 0; i < 2; i++) {
            double x = 33.71 + i * 2.78, z = 11.37 + i * .9;
            for (int j = 0; j < 4 + i; j++) {
                double y = 6.45 + j * 1.32;
                block(x - 1.04, y, z - 1.04, x + 1.04, y + 1.14, z + 1.04, TOFFEE);
                block(x - 1.29, y + 1.09, z - 1.29, x + 1.29, y + 1.45, z + 1.29, WAFER);
            }
        }
        block(10.93, 2.85, 10.84, 14.94, 4.05, 14.9, IVORY);
        block(10.73, 3.95, 10.68, 15.14, 6.22, 15.1, CUP);
        block(10.46, 6.04, 10.44, 15.38, 6.78, 15.36, IVORY);
        block(10.88, 6.72, 10.95, 15, 7.91, 15.05, side == 1 ? MINT : BLUSH);
        block(11.33, 7.82, 11.38, 14.52, 8.99, 14.57, VANILLA);
        block(12.08, 8.91, 12.09, 13.78, 10.03, 13.78, ROSE);
    }

    // ===================== Side panelling and air intakes =====================

    private void endWall() {
        part("Joinery");
        // Both service plates are exposed at Y=0..16 and Z=-40..-8.
        block(55.92, 0, -55.83, 56.36, 32, -40, FRAME);
        block(56.2, 2, -55.25, 56.75, 30, -41, TIMBER);
        block(56.25, 2, -7.6, 56.84, 30, 7.2, TIMBER);
        block(55.94, 16, -40, 56.42, 32, -8, WALL);
        block(56.32, 17.51, -38.55, 56.84, 30.72, -9.41, RAIL);
        block(56.78, 18.41, -37.61, 57.19, 29.86, -10.36, BRASS);
        for (int j = 0; j < 2; j++) {
            double z = -36.72 + j * 12.97;
            block(57.09, 19.1, z, 57.55, 29.1, z + 12.4, LOUVRE);
        }
        block(55.95, 31.65, -55.68, 56.92, 47.86, 8, RAIL);
        block(56.86, 32.12, -55.82, 57.02, 33.43, 8, BRASS);
        block(56.9, 46.12, -55.8, 57.1, 47.88, 8, BRONZE);
        for (int k = 0; k < 4; k++) {
            double z = -55.6 + k * 15.94;
            block(56.84, 34.33, z, 57.21, 45.44, z + 15.49, PANEL);
        }
        block(56.24, 50.16, -55.45, 56.71, 61.45, 7.32, ICING);
        for (int k = 0; k < 4; k++) {
            double z = -54.36 + k * 15.03;
            block(56.63, 51.12, z, 57.14, 60.8, z + 12.8, WAFER);
        }
        block(56.24, 29, -8, 56.72, 31.27, 6, BRONZE);
    }

    // ===================== Rear service wall =====================

    // Relief is measured outwards from the solid rear wall at Z=-56, in sixteenths of a block.
    private void back(double x1, double y1, double x2, double y2, double base, double relief, int tile) {
        block(x1, y1, -56 - relief, x2, y2, -56 - base, tile);
    }

    private void rearWall() {
        group = "Rear / Cornice";
        back(-56.35, 48, 56.35, 64.15, -.35, .24, ICING);
        back(-56.75, 62.5, 56.75, 64.65, -.08, .75, FRAME);
        back(-56.85, 62, 56.85, 62.58, -.15, .85, BRASS);
        back(-56.65, 48.5, 56.65, 49.5, -.2, .65, BRONZE);
        back(-56.45, 31.67, 56.45, 47.99, -.25, .32, RAIL);
        back(-57.02, 32.12, 57.02, 33.43, -.18, .77, BRASS);
        back(-57.1, 46.12, 57.1, 47.88, -.2, .74, BRONZE);
        back(-7.58, 33.58, 7.58, 46.03, .26, .65, BRASS);
        back(-7.08, 34.03, 7.08, 45.58, .54, .96, FASCIA);
        back(-5.98, 34.22, 5.98, 45.34, .9, 1.26, CREST);

        group = "Rear / Power";
        // A recessed electrical panel above the energy hatch. The entire R cell remains open for a cable.
        back(-8.35, 16.35, 8.35, 31.93, -.18, .37, FRAME);
        back(-7.26, 17.1, 7.26, 31.11, .33, .7, BRONZE);
        back(-6.65, 17.72, 6.65, 30.54, .64, .93, RUBBER);
        for (int x : new int[] { -5, 5 }) {
            for (int y : new int[] { 19, 29 }) back(x - .34, y - .34, x + .34, y + .34, .82, 1.14, PEWTER);
        }
        // Gold stepped lightning bolt.
        back(-.95, 26.5, 2.21, 29.05, .87, 1.3, BRASS);
        back(-2.25, 24.68, .87, 26.5, .87, 1.3, BRASS);
        back(-3.42, 23.18, 3.26, 24.68, .87, 1.3, BRASS);
        back(-.88, 21.45, 2.03, 23.18, .87, 1.3, BRASS);
        back(-1.84, 19.94, .35, 21.45, .87, 1.3, BRASS);
        back(-2.54, 19.12, -.84, 19.94, .87, 1.3, BRASS);

        group = "Rear / Plinth";
        back(-56.38, -15.94, 56.38, -.16, -.23, .36, FRAME);
        back(-56.89, -14.12, 56.89, -13.42, -.11, .86, BRASS);
        back(-56.93, -1.8, 56.93, -1.3, -.13, .89, BRASS);
        back(-7.61, -13.34, 7.61, -1.84, .29, .68, PEWTER);
        back(-6.84, -12.58, 6.84, -2.57, .61, .97, LOUVRE);
    }

    private void rearWing() {
        part("Rear cornice");
        // Wafer or strawberry chocolate squares with a piped, uneven icing edge.
        for (int x : new int[] { 8, 24, 40 }) {
            back(x + .56, 50.1, x + 15.44, 61.34, .15, .62, WAFER);
            back(x + 1.37, 58.9, x + 3.55, 60.32, .56, .99, ICING);
            back(x + 10.63, 57.7, x + 13.75, 60.32, .56, .99, ICING);
        }
        back(.18, 60.32, 55.56, 61.82, .18, 1.02, ICING);
        back(.22, 50.1, 7.46, 60.31, .18, .72, WAFER);
        // Ventilated transom above the two-by-two glass panes.
        back(8.47, 33.84, 39.54, 45.74, .26, .66, BRONZE);
        back(9.14, 34.41, 38.88, 45.18, .57, .87, BRASS);
        for (int x : new int[] { 10, 24 }) back(x, 35.03, x + 13.74, 44.56, .8, 1.15, LOUVRE);
        back(40.53, 34.31, 55.48, 45.45, .26, .93, PANEL);

        part("Rear sash");
        // GIIJIIG above GIIRIIG. Keep the real Chisel glass exposed, including the lower panes.
        back(8.37, .13, 9.56, 31.79, -.17, .92, FRAME);
        back(38.51, .13, 40.05, 31.79, -.17, .94, FRAME);
        back(23.32, .21, 24.68, 30.81, -.11, .75, TIMBER);
        back(23.74, 1.48, 24.26, 29.81, .68, .93, BRASS);
        back(9.43, 15.28, 38.65, 16.72, -.12, .96, FRAME);
        back(9.64, 15.72, 38.43, 16.26, .83, 1.1, BRASS);
        back(8.32, -.22, 39.89, 1.21, -.11, 1.41, RAIL);
        back(8.56, 1.01, 39.65, 1.63, .12, 1.62, IVORY);
        back(8.18, 29.08, 39.97, 31.87, -.16, 1.2, RAIL);
        // Shallow canvas valance picks up the colours of the street awning.
        for (int i = 0; i < 6; i++) {
            double x = 8.55 + 5.15 * i;
            int cloth = (i & 1) == 0 ? RED : WHITE;
            back(x, 28.55, x + 5.15, 30.94, .64, 1.42, cloth);
            back(x + .57, 27.89, x + 4.58, 28.55, 1.04, 1.42, cloth);
        }
        back(8.27, 30.82, 39.76, 31.48, .91, 1.6, BRASS);

        part("Rear lantern");
        back(39.96, -.17, 56.4, 31.85, -.26, .37, FRAME);
        back(41.55, .2, 54.57, 31.56, .3, .72, TIMBER);
        back(42.7, 1.31, 53.22, 29.47, .64, .92, FLUTING);
        back(39.79, .02, 41.95, 31.82, .29, 1.07, RAIL);
        back(54.06, .02, 56.76, 31.82, -.28, 1.1, RAIL);
        back(39.61, 29, 56.83, 31.27, -.18, 1.21, BRONZE);
        back(39.76, .12, 56.88, 2.9, -.23, 1.22, FRAME);
        back(39.92, 2.56, 56.72, 3.13, .72, 1.31, BRASS);
        back(44.5, 11.08, 51.5, 22.9, .83, 1.22, BRONZE);
        back(45.33, 12.3, 50.67, 21.68, 1.16, 1.55, LAMP);
        for (double y : new double[] { 11.84, 21.23 }) back(44.18, y, 51.82, y + .92, 1.04, 1.83, BRASS);
        for (double x : new double[] { 46, 49.44 }) back(x, 12.74, x + .56, 21.26, 1.47, 1.69, BRONZE);

        part("Rear cabinet");
        for (int x : new int[] { 8, 24 }) {
            back(x + .12, -13.31, x + 15.88, -1.91, .23, .63, TIMBER);
            back(x + 1.06, -12.41, x + 14.94, -2.75, .56, .9, PANEL);
        }
        for (int x : new int[] { 21, 27 }) back(x - .57, -9.42, x + .57, -5.91, .82, 1.36, BRASS);
        back(40.2, -13.34, 56.4, -1.87, .27, .64, TIMBER);
        back(42.69, -12.87, 53.31, -2.33, .58, .91, FLUTING);

        part("Rear corner");
        // Turn the column, rails and cornice around the corner without entering either service cover.
        block(56.25, .04, -56.89, 56.99, 31.81, -53.9, RAIL);
        block(56.39, .11, -56.96, 57.21, 2.92, -40.34, FRAME);
        block(56.62, 2.56, -56.72, 57.3, 3.13, -40.27, BRASS);
        block(56.24, 29, -55.82, 57.13, 31.27, -40.16, BRONZE);
        block(56.51, 3.25, -53.76, 56.94, 28.78, -42.06, FLUTING);
        block(56.28, 47.99, -56.25, 56.83, 62, -54.02, ICING);
        block(56.66, 60.32, -56.34, 57.32, 61.82, 7.34, ICING);
    }
}
