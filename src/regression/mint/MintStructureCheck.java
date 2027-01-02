package com.newmaa.othtech.common.machine.mint;

import java.util.HashMap;
import java.util.Map;

import com.newmaa.othtech.utils.ShapeLoader;

/** Checks the shipped bank with the production loader, without a Minecraft or GT runtime. */
public final class MintStructureCheck {

    private MintStructureCheck() {}

    public static void main(String[] args) throws Exception {
        run();
        System.out.println("Mint structure passed (2992 fixed blocks, 8 ports, 1 controller).");
    }

    public static void run() throws Exception {
        String[][] shape = ShapeLoader
            .loadCompressed("/assets/123technology/structures/ote/OTECounterfeitMint_shapeMain.shape.gz");
        require(shape.length == 21, "depth");
        Map<Character, Integer> counts = new HashMap<>();
        int occupied = 0;
        for (String[] slice : shape) {
            require(slice.length == 16, "height");
            for (String row : slice) {
                require(row.length() == 21, "width or trimmed trailing spaces");
                for (int a = 0; a < row.length(); a++) {
                    char symbol = row.charAt(a);
                    require(symbol == row.charAt(20 - a), "broken left/right symmetry");
                    if (symbol == ' ') continue;
                    occupied++;
                    counts.merge(symbol, 1, Integer::sum);
                }
            }
        }
        // The original 20 bronze gearboxes include the controller placeholder. The eight ports replace 4+3+1 MTEs.
        require(occupied == 3001, "all 2992 fixed blocks, eight rear ports and the controller are required");
        expect(counts, "ABCDEFG", 215, 20, 4, 24, 2, 14, 21);
        expect(counts, "HIJKLMNOPQ", 8, 14, 32, 19, 12, 22, 87, 124, 4, 13);
        expect(counts, "RSTUVWXY", 559, 45, 344, 457, 873, 39, 6, 42);
        expect(counts, "~", 1);

        // GTStructure's south-facing model has its street at z=20 and its service entrance at z=2.
        require(shape[6][10].charAt(10) == '~', "controller offset (10,10,6)");
        require(at(shape, 4, 3, 20) == 'E' && at(shape, 9, 0, 20) == 'G', "front lights and stairs");
        require(at(shape, 2, 3, 17) == 'D' && at(shape, 4, 4, 17) == 'B', "hedges and columns");
        require(at(shape, 10, 15, 18) == 'A' && at(shape, 10, 13, 18) == 'Q', "pediment");
        require(at(shape, 4, 3, 11) == 'F' && at(shape, 10, 4, 9) == 'Q', "furniture and press");
        require(at(shape, 9, 0, 0) == 'X', "rear step");
        for (int y = 3; y <= 4; y++) {
            for (int x = 8; x <= 12; x++) {
                require(at(shape, x, y, 2) == (x == 10 ? 'R' : 'H'), "rear ports and marble divider");
                require(at(shape, x, y, 1) == ' ' && at(shape, x, y, 0) == ' ', "rear wiring space");
            }
            require(at(shape, 10, y, 3) == ' ', "clear interior behind divider");
        }
    }

    private static char at(String[][] shape, int x, int y, int z) {
        return shape[20 - z][15 - y].charAt(x);
    }

    private static void expect(Map<Character, Integer> counts, String symbols, int... amounts) {
        require(symbols.length() == amounts.length, "invalid palette fixture");
        for (int i = 0; i < amounts.length; i++) {
            char symbol = symbols.charAt(i);
            require(counts.getOrDefault(symbol, 0) == amounts[i], "count of " + symbol);
        }
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new AssertionError("Mint structure: " + message);
    }
}
