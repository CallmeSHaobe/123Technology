package com.newmaa.othtech.common.machine.bureau;

import java.util.HashMap;
import java.util.Map;

import com.newmaa.othtech.utils.ShapeLoader;

/** Offline checks for the real compressed blueprints and administrative casing rules. */
public final class BureauStructureRegression {

    private BureauStructureRegression() {}

    public static void main(String[] args) {
        String[][] main = load("Main");
        String[][] porch = load("Porch");
        Map<Character, Integer> office = new HashMap<>();
        Map<Character, Integer> trim = new HashMap<>();
        for (int z = 0; z < 13; z++) {
            for (int y = 0; y < 13; y++) {
                for (int x = -11; x <= 11; x++) {
                    char body = at(main, x, y, z);
                    char decoration = at(porch, x, y, z);
                    boolean floor = y == 0;
                    boolean roof = y >= 9 && y <= 11;
                    boolean exhaust = x == 0 && y == 12 && z == 6;
                    boolean wall = Math.abs(x) <= 4 && ((z == 8 && y >= 1 && y <= 4)
                        || ((z == 9 || z == 10) && y == 4)
                        || (z == 9 && y == 3 && Math.abs(x) == 4));
                    boolean controller = x == 0 && y == 1 && z == 4;
                    if (y != 1 || z != 8 || Math.abs(x) > 2) {
                        require(body == at(main, -x, y, z), "Uneven building at " + x + "," + y + "," + z);
                    }
                    require(decoration == at(porch, -x, y, z), "Uneven trim");
                    require((body == '-') == exhaust, "Only the roof vent requires air");
                    if (wall || controller) require(body != ' ', "Missing service wall or controller");
                    if (!floor && !roof && !wall && !controller && !exhaust) {
                        require(body == ' ', "An optional part became mandatory");
                    }
                    if (floor || roof || y == 12) require(decoration == ' ', "Optional foundation or roof");
                    require(body == ' ' || decoration == ' ', "Porch overlaps office");
                    if (Math.abs(x) <= 3 && z > 8 && y >= 1 && y < 4) {
                        require(body == ' ' && decoration == ' ', "Rear service access");
                    }
                    char cell = body == ' ' ? decoration : body;
                    if (y > 0 && (cell == 'V' || cell == 'W')) {
                        char lower = at(main, x, y - 1, z);
                        if (lower == ' ') lower = at(porch, x, y - 1, z);
                        require(lower != 'V' && lower != 'W', "Adjacent stone brick slabs could merge");
                    }
                    if (body != ' ') office.merge(body, 1, Integer::sum);
                    if (decoration != ' ') trim.merge(decoration, 1, Integer::sum);
                }
            }
        }
        expect(office, "ABCFNSVWabe~MPLTO-", 58, 51, 1, 21, 18, 6, 134, 12, 20, 432, 12, 1, 1, 1, 2, 1, 1, 1);
        expect(trim, "EFIJKRSVWabcde", 66, 10, 22, 126, 22, 3, 2, 11, 65, 231, 32, 149, 3, 17);
        require(at(main, 0, 1, 4) == '~', "Controller position");
        require(at(main, 0, 0, 4) == 'C', "Administrative casing directly below controller");
        casingTiers();
        require(at(main, 0, 11, 6) == 'M' && at(main, 0, 12, 6) == '-', "Ridge exhaust");
        require(at(main, 0, 5, 6) == ' ' && at(porch, 0, 5, 6) == ' ', "Removed inner ceiling");
        for (int x = -2; x <= 2; x++) {
            require(at(main, x, 1, 8) == "POTLL".charAt(x + 2), "Rear ports");
            require(at(main, x, 0, 0) == 'F', "Entry stairs");
            require(at(porch, x, 3, 1) == (Math.abs(x) == 2 ? 'c' : 'R'), "Entrance lintel");
        }
        for (int z = 0; z < 4; z++) {
            for (int y = 1; y <= 2; y++) require(at(porch, 0, y, z) == ' ', "Blocked front entrance");
        }
        for (int x = -3; x <= 3; x++) {
            require(at(main, x, 9, 2) == 'F' && at(main, x, 9, 11) == 'N', "Opposing roof slopes");
            require(at(main, x, 11, 7) == 'b', "Ridge");
        }
        for (int side : new int[] { -1, 1 }) {
            int x = side * 8;
            require(at(porch, x, 1, 1) == 'K', "Planter");
            require(at(porch, x, 8, 2) == 'a' && at(porch, x, 8, 11) == 'd', "Marble and rear lattice");
            require(at(main, x, 10, 2) == 'e' && at(main, x, 11, 1) == 'b', "Gable ornaments");
            require(at(main, side * 6, 0, 4) == 'S' && at(porch, side * 2, 2, 2) == 'S', "Lighting");
            require(at(porch, side * 11, 3, 1) == 'a' && at(porch, x, 4, 2) == 'c', "Marble and timber");
        }
        System.out.println("Environmental bureau structure passed (772 required, 759 optional, one exhaust space).");
    }

    private static void casingTiers() {
        for (int meta = 0; meta < 16; meta++) {
            int tier = meta >= 1 && meta <= 6 ? meta : 0;
            require(BureauStructure.casingTier(true, false, meta) == tier, "GT machine casing " + meta);
            require(BureauStructure.casingTier(false, true, meta) == (meta == 0 ? 1 : 0), "Old stone floor " + meta);
            require(BureauStructure.casingTier(false, false, meta) == 0, "Unrelated floor " + meta);
            require(BureauStructure.placementTier(meta) == Math.max(1, Math.min(6, meta)), "Placement tier " + meta);
        }
    }

    private static String[][] load(String piece) {
        String[][] shape = ShapeLoader.loadCompressed(
            "/assets/123technology/structures/ote/OTEEnvironmentalBureau_shape" + piece + ".shape.gz");
        require(shape.length == 13, "Depth");
        for (String[] slice : shape) {
            require(slice.length == 13, "Height including the exhaust space");
            for (String row : slice) require(row.length() == 23, "Width");
        }
        return shape;
    }

    // In a north-facing StructureLib piece columns advance west and rows descend.
    private static char at(String[][] shape, int x, int y, int z) {
        return shape[z][12 - y].charAt(11 - x);
    }

    private static void expect(Map<Character, Integer> actual, String keys, int... counts) {
        require(actual.size() == keys.length(), "Unexpected shape symbol");
        for (int i = 0; i < counts.length; i++) {
            require(actual.getOrDefault(keys.charAt(i), 0) == counts[i], "Count of " + keys.charAt(i));
        }
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
