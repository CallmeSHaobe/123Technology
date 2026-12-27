package com.newmaa.othtech.utils;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.stream.Stream;
import java.util.zip.GZIPOutputStream;

/** Standalone regression: real resource loading, exact whitespace, cache isolation, and corruption handling. */
public final class ShapeLoaderCheck {

    public static void main(String[] args) throws Exception {
        Path resourceRoot = Paths.get(args[0]);
        Path fixtures = resourceRoot.resolve("assets/123technology/structures/check");
        Files.createDirectories(fixtures);
        write(fixtures.resolve("exact.shape.gz"), "[[\" ~ \",\"\",\"A  \"],[\"B\"]]");
        String path = "/assets/123technology/structures/check/exact.shape.gz";
        String[][] shape = ShapeLoader.loadCompressed(path);
        if (!Arrays.deepEquals(shape, new String[][] { { " ~ ", "", "A  " }, { "B" } })) {
            throw new AssertionError("Whitespace or ragged layers changed");
        }
        shape[0][0] = "mutated";
        shape[1] = new String[] { "replaced" };
        if (!ShapeLoader.loadCompressed(path)[0][0].equals(" ~ ")
            || !ShapeLoader.loadCompressed(path)[1][0].equals("B")) {
            throw new AssertionError("Caller modified cached data");
        }
        write(fixtures.resolve("invalid.shape.gz"), "[[null]]");
        expectFailure("/assets/123technology/structures/check/invalid.shape.gz");
        Files.write(fixtures.resolve("corrupt.shape.gz"), "not gzip".getBytes(StandardCharsets.UTF_8));
        expectFailure("/assets/123technology/structures/check/corrupt.shape.gz");
        expectFailure("/assets/123technology/structures/check/missing.shape.gz");
        int loaded = 0;
        Path realRoot = Paths.get(args[1]);
        try (Stream<Path> paths = Files.walk(realRoot)) {
            for (Path file : (Iterable<Path>) paths.filter(
                p -> p.toString()
                    .endsWith(".shape.gz"))::iterator) {
                String relative = realRoot.relativize(file)
                    .toString()
                    .replace('\\', '/');
                String[][] actual = ShapeLoader.loadCompressed("/assets/123technology/structures/ote/" + relative);
                if (actual.length == 0) throw new AssertionError("Empty resource: " + file);
                loaded++;
            }
        }
        checkDronePlatformPieces();
        checkWirelessCharger();
        checkAntimonyFieldGenerator();
        checkIsaPerimeterColumns();
        checkBBPlasmaModulePieces();
        System.out.println(
            "PASS: " + loaded
                + " production structures; exact whitespace, ragged layers, cache isolation, corrupt/missing resource rejection");
    }

    private static void checkWirelessCharger() {
        // Transposed scans are stored as height, depth, width.
        String prefix = "/assets/123technology/structures/ote/OTEWirelessCharger_shape";
        String[][] t1 = ShapeLoader.loadCompressed(prefix + "T1.shape.gz");
        checkScan(t1, 10, 9, 13, "ABCDE~ ", new int[] { 37, 8, 47, 78, 7, 1, 992 });
        if (t1[9][0].charAt(6) != '~' || t1[9][1].charAt(6) != 'A' || t1[9][8].charAt(6) != 'C') {
            throw new AssertionError("Wrong T1 controller, tier marker or rear casing");
        }
        String[][] t2 = ShapeLoader.loadCompressed(prefix + "T2.shape.gz");
        checkScan(t2, 19, 21, 25, "PMWGH~ ", new int[] { 374, 321, 86, 108, 12, 1, 9073 });
        if (!t2[18][0].startsWith("HHH~HHH", 9) || !t2[18][20].startsWith("HHHMHHH", 9)
            || t2[18][1].charAt(12) != 'M') {
            throw new AssertionError("Wrong T2 controller, tier marker or energy hatch positions");
        }
    }

    private static void checkAntimonyFieldGenerator() {
        // This scan is already in StructureLib order: depth, height, width.
        String[][] scan = ShapeLoader.loadCompressed(
            "/assets/123technology/structures/ote/OTEExtraLargeAntimonyFieldGenerator_shapeMain.shape.gz");
        checkScan(
            scan,
            81,
            73,
            81,
            "0123456789ABCDEFGH~ ",
            new int[] { 256, 128, 512, 8812, 24107, 2624, 32, 312, 1416, 16996, 2000, 512, 32, 1232, 64, 32, 6026, 512,
                1, 413347 });
        if (!scan[0][72].startsWith("44~44", 38)) throw new AssertionError("Wrong generator controller position");
        checkGeneratorRings(scan);
        for (int i = -18; i <= 18; i++) {
            char expected = Math.abs(i) == 18 ? 'G' : ' ';
            if (at(scan, 40 + i, 36, 40) != expected || at(scan, 40, 36 + i, 40) != expected
                || at(scan, 40, 36, 40 + i) != expected) {
                throw new AssertionError("Wrong antimony field cavity or glass shell at offset " + i);
            }
        }
    }

    private static void checkGeneratorRings(String[][] scan) {
        // Compare a quarter turn around the field axis, treating the controller as its original pipe casing.
        for (int y = -36; y <= 36; y++) {
            for (int x = -40; x <= 40; x++) {
                double radius = Math.hypot(x, y);
                for (int z = -40; z <= 40; z++) {
                    char block = at(scan, 40 + x, 36 - y, 40 - z);
                    char rotated = at(scan, 40 + z, 36 - y, 40 + x);
                    if ((block == '~' ? '4' : block) != (rotated == '~' ? '4' : rotated)) {
                        throw new AssertionError("Generator faces differ at " + x + ", " + y + ", " + z);
                    }
                    if (radius < 17.5 && block != ' ' && block != 'G') {
                        throw new AssertionError("Obstructed generator aperture at " + x + ", " + y + ", " + z);
                    }
                }
                // The solid backing plate is 36 blocks from the field centre.
                if (Math.abs(x) > 24 || Math.abs(y) > 24) continue;
                boolean onRing = radius >= 17.5 && radius < 24.5;
                if (onRing != (at(scan, 40 + x, 36 - y, 4) != ' ')) {
                    throw new AssertionError("Wrong generator ring profile at " + x + ", " + y);
                }
            }
        }
    }

    private static void checkScan(String[][] scan, int layers, int rows, int width, String symbols, int[] expected) {
        if (scan.length != layers) throw new AssertionError("Wrong scan layer count");
        int[] counts = new int[symbols.length()];
        for (String[] layer : scan) {
            if (layer.length != rows) throw new AssertionError("Wrong scan row count");
            for (String row : layer) {
                if (row.length() != width) throw new AssertionError("Wrong scan width");
                for (char c : row.toCharArray()) {
                    int index = symbols.indexOf(c);
                    if (index < 0) throw new AssertionError("Unknown scan symbol: " + c);
                    counts[index]++;
                }
            }
        }
        if (!Arrays.equals(counts, expected)) {
            throw new AssertionError("Wrong scan block counts: " + Arrays.toString(counts));
        }
    }

    private static void checkDronePlatformPieces() {
        String prefix = "/assets/123technology/structures/ote/OTEDroneLaunchPlatform_shape";
        String[] names = { "Main", "Rail", "End" };
        String[][][] expected = { { { "---", "---", "---", "BDB", "A~A" } }, { { "---", "---", "---", "BDB", "ACA" } },
            { { "---", "---", "---", "AAA", "AAA" } } };
        for (int i = 0; i < names.length; i++) {
            if (!Arrays.deepEquals(ShapeLoader.loadCompressed(prefix + names[i] + ".shape.gz"), expected[i])) {
                throw new AssertionError("Incorrect drone platform piece: " + names[i]);
            }
        }
    }

    private static void checkIsaPerimeterColumns() {
        String[][] isa = ShapeLoader
            .loadCompressed("/assets/123technology/structures/ote/OTEMegaIsaForge_shapeMain.shape.gz");
        // Issue #205: all eight columns follow the same profile; the front-left one was at (21,8).
        int[][] centers = { { 22, 8 }, { 42, 8 }, { 8, 22 }, { 56, 22 }, { 8, 42 }, { 56, 42 }, { 22, 56 },
            { 42, 56 } };
        String[][] profile = { { " E ", "EEE", " E " }, { " M ", "MDM", " M " }, { " M ", "MDM", " M " },
            { "EEE", "EDE", "EEE" } };
        for (int[] center : centers) {
            for (int v = 0; v < profile.length; v++) {
                for (int b = 0; b < 3; b++) {
                    for (int h = 0; h < 3; h++) {
                        if (at(isa, center[0] + h - 1, 44 + v, center[1] + b - 1) != profile[v][b].charAt(h)) {
                            throw new AssertionError("Incorrect ISA perimeter column at " + Arrays.toString(center));
                        }
                    }
                }
            }
        }
        for (int v = 44; v <= 47; v++) {
            for (int b = 7; b <= 9; b++) {
                if (at(isa, 20, v, b) != ' ') throw new AssertionError("Old ISA perimeter column footprint remains");
            }
        }
        System.out.println("PASS: ISA #205 perimeter columns align without the old protrusion");
    }

    private static void checkBBPlasmaModulePieces() {
        String root = "/assets/123technology/structures/ote/";
        String[][] isa = ShapeLoader.loadCompressed(root + "OTEMegaIsaForge_shapeMain.shape.gz");
        String[][] facades = ShapeLoader.loadCompressed(root + "OTEMegaIsaForge_shapeBBFacades.shape.gz");
        String[][] ring = ShapeLoader.loadCompressed(root + "OTEBBPlasmaForgeModule_shapeMain.shape.gz");
        // The ring origin is (8,8,8); the ISA facade overlay starts at (31,9,20).
        if (at(isa, 32, 46, 19) != '~' || at(isa, 30, 11, 20) != 'E'
            || at(isa, 34, 11, 20) != 'E'
            || at(facades, 1, 2, 0) != 'Z'
            || at(facades, 1, 2, 24) != 'G'
            || at(ring, 24, 3, 12) != '~') {
            throw new AssertionError("Incorrect controller anchor or stabilisation field placeholders");
        }
        int facadeBlocks = 0;
        if (facades.length != 25) throw new AssertionError("Wrong facade depth");
        for (int b = 0; b < facades.length; b++) {
            if (facades[b].length != 5) throw new AssertionError("Wrong facade height");
            for (int v = 0; v < facades[b].length; v++) {
                if (facades[b][v].length() != 3) throw new AssertionError("Wrong facade width");
                for (int h = 0; h < 3; h++) {
                    char c = at(facades, h, v, b);
                    if (asField(c) != asField(at(facades, h, v, 24 - b)) || c != at(facades, 2 - h, v, b)) {
                        throw new AssertionError("Asymmetric ISA connection faces");
                    }
                    if (c == ' ') continue;
                    facadeBlocks++;
                    if ((b != 0 && b != 24) || at(isa, h + 31, v + 9, b + 20) != ' '
                        || (at(ring, h + 23, v + 1, b + 12) != ' ' && c != 'Z')) {
                        throw new AssertionError("Invalid or shared ISA facade block");
                    }
                }
            }
        }
        int ports = 0;
        int coils = 0;
        int controllers = 0;
        if (ring.length != 49) throw new AssertionError("Incorrect orbital ring depth");
        for (int b = 0; b < 49; b++) {
            if (ring[b].length != 7) throw new AssertionError("Incorrect orbital ring height");
            for (int v = 0; v < 7; v++) {
                if (ring[b][v].length() != 49) throw new AssertionError("Incorrect orbital ring width");
                for (int h = 0; h < 49; h++) {
                    char c = at(ring, h, v, b);
                    if (ringBlock(c) != ringBlock(at(ring, 48 - h, v, b))
                        || ringBlock(c) != ringBlock(at(ring, h, v, 48 - b))
                        || ((h - 24) * (h - 24) + (b - 24) * (b - 24) >= 18 * 18
                            && ringBlock(c) != ringBlock(at(ring, b, v, h)))) {
                        throw new AssertionError("Asymmetric ring material or elevation");
                    }
                    if (c == ' ') continue;
                    if ("BDFGJKMPV~".indexOf(c) < 0 || at(isa, h + 8, v + 8, b + 8) != ' ') {
                        throw new AssertionError("Unmapped ring material or overlap with the stock ISA structure");
                    }
                    if (c == 'P') ports++;
                    if (c == 'D') coils++;
                    if (c == '~') controllers++;
                }
            }
        }
        if (controllers != 1 || ports != 248
            || coils != 514
            || facadeBlocks != 26
            || at(ring, 23, 5, 11) != 'J'
            || at(ring, 23, 5, 37) != 'J') {
            throw new AssertionError("Unexpected controller, hatch, coil or facade contact count");
        }
        for (int cap : new int[] { 7, 41 }) {
            for (int h = 23; h <= 25; h++) {
                for (int v = 1; v <= 5; v++) {
                    if (at(ring, h, v, cap) == ' ') throw new AssertionError("Open outward face of the service well");
                }
            }
        }
        for (int b = 8; b <= 11; b++) {
            for (int depth : new int[] { b, 48 - b }) {
                for (int h = 23; h <= 25; h++) {
                    if (at(ring, h, 5, depth) != 'J') throw new AssertionError("Missing solid service well floor");
                    for (int v = 0; v < 5; v++) {
                        if (at(ring, h, v, depth) != ' ') throw new AssertionError("Blocked top-entry service well");
                    }
                    for (int v = 0; v < 13; v++) {
                        if (at(isa, h + 8, v, depth + 8) != ' ') throw new AssertionError("ISA blocks top access");
                    }
                }
            }
        }
        for (int b = 8; b <= 11; b++) {
            for (int depth : new int[] { b, 48 - b }) {
                for (int v = 3; v <= 4; v++) {
                    if (at(ring, 22, v, depth) != 'P' || at(ring, 26, v, depth) != 'P') {
                        throw new AssertionError("Missing accessible BB service wall hatch position");
                    }
                }
            }
        }
        for (int side : new int[] { -1, 1 }) {
            if (at(isa, 32 + 10 * side, 11, 32) != 'A') {
                throw new AssertionError("Missing original globe glass at the side contact");
            }
            for (int r = 11; r <= 13; r++) {
                for (int v = 1; v <= 5; v++) {
                    for (int b = 23; b <= 25; b++) {
                        if (at(ring, 24 + r * side, v, b) == ' ') {
                            throw new AssertionError("Gap between the BB side arm and the globe");
                        }
                    }
                }
            }
        }
        for (int b = 13; b <= 35; b++) {
            for (int h = 23; h <= 25; h++) {
                for (int v = 2; v <= 4; v++) {
                    if (at(ring, h, v, b) == ' ' && at(isa, h + 8, v + 8, b + 8) == ' ') {
                        throw new AssertionError("Unfilled BB core between the front and rear mounts");
                    }
                }
            }
        }
        System.out.println(
            "PASS: top-entry BB service wells, closed front caps, wall hatch access and preserved ISA contacts");
    }

    private static char asField(char c) {
        return c == 'Z' ? 'G' : c;
    }

    private static char ringBlock(char c) {
        return c == '~' ? ' ' : c;
    }

    private static char at(String[][] shape, int h, int v, int b) {
        if (b < 0 || b >= shape.length || v < 0 || v >= shape[b].length || h < 0 || h >= shape[b][v].length()) {
            return ' ';
        }
        return shape[b][v].charAt(h);
    }

    private static void write(Path path, String json) throws Exception {
        try (GZIPOutputStream gzip = new GZIPOutputStream(Files.newOutputStream(path))) {
            gzip.write(json.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void expectFailure(String path) {
        try {
            ShapeLoader.loadCompressed(path);
            throw new AssertionError("Accepted invalid resource " + path);
        } catch (IllegalStateException expected) {
            // Missing/corrupt structures must never silently become valid empty machines.
        }
    }
}
