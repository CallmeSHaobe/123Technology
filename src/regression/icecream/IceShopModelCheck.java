package com.newmaa.othtech.client.effects;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

import javax.imageio.ImageIO;

/** Exercise the actual cuboids without loading Minecraft, creating a world or opening a GL context. */
public final class IceShopModelCheck {

    private IceShopModelCheck() {}

    private static void require(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    public static void run() throws IOException {
        Set<Integer> tiles = new HashSet<>();
        Set<Integer> cabinetColumns = new HashSet<>();
        Set<Integer> rearCells = new HashSet<>();
        Set<Integer> returns = new HashSet<>();
        IceShopModel.build((group, x1, y1, z1, x2, y2, z2, tile) -> {
            require(x1 < x2 && y1 < y2 && z1 < z2, group + " has an empty part");
            require(y1 > -16, group + " intersects the pavement");
            require(z1 >= -58, group + " projects more than 1/8 block from the rear wall");
            if (z1 < -56) {
                if (y1 < 16 && y2 > 0) require(x1 >= 8 || x2 <= -8, group + " covers the rear cable socket");
                if (z2 > -55 && y2 > 0 && y1 < 32) {
                    require(x1 >= 56 || x2 <= -56, group + " crosses the rear glass");
                }
                for (int x = -48; x <= 48; x += 16) {
                    for (int y = -8; y <= 56; y += 16) {
                        if (x1 <= x && x2 >= x && y1 <= y && y2 >= y) rearCells.add(x * 100 + y);
                        if ((Math.abs(x) == 16 || Math.abs(x) == 32) && (y == 8 || y == 24)) {
                            require(x1 >= x + 5 || x2 <= x - 5 || y1 >= y + 3 || y2 <= y - 5,
                                group + " hides a Chisel window pane at " + x + "," + y);
                        }
                    }
                }
                if (z2 > -54 && y1 < 8 && y2 > 8) returns.add(x1 < 0 ? -1 : 1);
            }
            if (z2 > 8 && y1 < -8 && y2 > -8) {
                for (int x = -48; x <= 48; x += 16) {
                    if (x1 < x && x2 > x) cabinetColumns.add(x);
                }
            }
            require(tile >= 0 && tile < 64, group + " has an invalid atlas index");
            tiles.add(tile);
            if (z1 < -8 && z2 > -40 && y1 < 16 && y2 > 0) {
                require(x1 >= -56 && x2 <= 56, group + " obscures a service cover");
            }
            if (z2 > 8 && y1 < 15 && y2 > 1) {
                require(x1 >= 7 || x2 <= -7, group + " obscures the controller");
            }
            if (z2 > .68 * 16 && y1 < 28.16 && y2 > 19.2) {
                for (int x : new int[] { -24, 0, 24 }) {
                    double halfWidth = x == 0 ? 7.52 : 14.24;
                    require(x1 >= x + halfWidth || x2 <= x - halfWidth, group + " obscures the ticket display");
                }
            }
        });
        // Every rear cell has a finish except eight panes and the single energy hatch.
        require(rearCells.size() == 7 * 5 - 8 - 1, "Missing rear panels: " + rearCells);
        require(returns.size() == 2, "Missing return on a rear corner");
        require(cabinetColumns.size() == 7, "Missing cabinet below a front bus or controller");
        require(!tiles.isEmpty(), "Missing storefront");
        for (int port = -3; port <= 3; port++) checkInspection(port);
        for (String skin : new String[] { "cocoa", "strawberry" }) {
            String resource = "/assets/123technology/textures/models/icecream/" + skin + ".png";
            try (InputStream stream = IceShopModelCheck.class.getResourceAsStream(resource)) {
                require(stream != null, resource);
                BufferedImage image = ImageIO.read(stream);
                require(image != null && image.getWidth() == 256 && image.getHeight() == 256, resource);
                for (int tile : tiles) {
                    int x = (tile % 8) * 32;
                    int y = (tile / 8) * 32;
                    require((image.getRGB(x, y) & 0xffffff) != 0, skin + " has no material in tile " + tile);
                }
            }
        }
        System.out.println("Shop models verified: both atlases, rear wall, glass, cable, service covers and six ports");
    }

    private static void checkInspection(int port) {
        for (int[] front : new int[][] { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } }) {
            int x = port * front[1], z = -port * front[0];
            require(IceShopModel.port(x, 0, z, front[0], front[1]) == port, "rotated hatch selection");
            require(IceShopModel.port(x, 1, z, front[0], front[1]) == 0, "inspection above hatch");
            require(IceShopModel.port(x + front[0], 0, z + front[1], front[0], front[1]) == 0, "other depth");
            require(IceShopModel.port(4 * front[1], 0, -4 * front[0], front[0], front[1]) == 0, "other shop");
        }
        Set<Integer> covered = new HashSet<>();
        IceShopModel.build(IceShopModel.inspect(port, (group, x1, y1, z1, x2, y2, z2, tile) -> {
            require(x1 < x2 && y1 < y2 && z1 < z2, "inspection produced an empty part");
            if (z2 <= 8 || y2 <= 0 || y1 >= 16) return;
            if (port != 0) require(x2 <= port * 16 - 8 || x1 >= port * 16 + 8, group + " obscures " + port);
            for (int x = -3; x <= 3; x++) {
                if (x != 0 && x1 <= x * 16 && x2 >= x * 16 && y1 <= 8 && y2 >= 8) covered.add(x);
            }
        }));
        require(covered.size() == (port == 0 ? 6 : 5), "wrong number of closed panels, inspected " + port);
    }
}
