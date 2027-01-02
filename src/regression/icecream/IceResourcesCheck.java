package com.newmaa.othtech.common.machine.icecream;

import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import com.newmaa.othtech.utils.ShapeLoader;

/** Check actual shipped data, including dynamic keys which a missing-translation scan cannot infer. */
final class IceResourcesCheck {

    private static final String ROOT = "/assets/123technology/";
    private static final Pattern ARGUMENT = Pattern.compile("%\\d+\\$[sdf]|§.");

    private IceResourcesCheck() {}

    private static void require(boolean valid, String reason) {
        if (!valid) throw new AssertionError(reason);
    }

    private static Map<String, List<String>> language(String locale) throws IOException {
        Map<String, List<String>> keys = new LinkedHashMap<>();
        try (InputStream stream = IceResourcesCheck.class.getResourceAsStream(ROOT + "lang/" + locale + ".lang")) {
            require(stream != null, locale);
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            boolean inShop = false;
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("#")) {
                    inShop = "#ICM".equals(line);
                    continue;
                }
                if (!inShop || line.trim().isEmpty()) continue;
                int split = line.indexOf('=');
                require(split > 0 && !line.substring(split + 1).trim().isEmpty(), line);
                String key = line.substring(0, split);
                List<String> arguments = new ArrayList<>();
                Matcher m = ARGUMENT.matcher(line.substring(split + 1));
                while (m.find()) arguments.add(m.group());
                Collections.sort(arguments);
                require(keys.put(key, arguments) == null, "duplicate " + key);
            }
        }
        return keys;
    }

    private static void series(Map<String, ?> keys, String group, int start, int end) {
        for (int i = start; i <= end; i++) {
            String key = "ote.icm." + group + "." + i;
            require(keys.containsKey(key), "Missing " + key);
        }
    }

    private static void structure() {
        String[][] shape = ShapeLoader.loadCompressed(ROOT + "structures/ote/OTEIceCreamMachine_shapeMain.shape.gz");
        int solid = 0, air = 0, trim = 0, buses = 0, energy = 0;
        require(shape.length == 5, "shop depth");
        for (String[] plane : shape) {
            require(plane.length == 5, "shop height");
            for (String row : plane) {
                require(row.length() == 7, "shop width");
                for (char code : row.toCharArray()) {
                    if (code == '-') air++;
                    else if (code != ' ') solid++;
                    if ("AFGIJMPQ".indexOf(code) >= 0) trim++;
                    if (code == 'H') buses++;
                    if (code == 'R') energy++;
                }
            }
        }
        require(solid == 123 && air == 24 && trim == 71, "shop palette or interior changed");
        require(buses == 6 && shape[1][3].equals("HHH~HHH") && shape[1][2].equals("GIILIIG"), "front bus slots");
        require(energy == 1 && shape[4][3].equals("GIIRIIG"), "dedicated rear energy hatch");
        require(shape[4][2].equals("GIIJIIG"), "upper pair of rear windows on each side of the central panel");
        require(shape[2][3].equals("DEF-FED") && shape[3][3].equals("D-----D"), "service ports or dispensers");
    }

    private static void treats(Map<String, ?> keys) throws IOException {
        require(keys.containsKey("item.othIceDessert.unknown.name") && keys.containsKey("ote.icm.treat.biebie"),
            "dessert fallback and Blue Dog chat");
        series(keys, "treat", 0, IceOrder.SHOP_FLAVORS - 1);
        List<int[]> images = new ArrayList<>();
        for (int id = 0; id < IceOrder.SHOP_FLAVORS; id++) {
            require(keys.containsKey("item.othIceDessert." + id + ".name"), "dessert name " + id);
            String path = ROOT + "textures/items/icecream/" + id + ".png";
            try (InputStream stream = IceResourcesCheck.class.getResourceAsStream(path)) {
                require(stream != null, path);
                BufferedImage image = ImageIO.read(stream);
                require(image != null && image.getWidth() == 16 && image.getHeight() == 16, "dessert size " + id);
                int[] pixels = image.getRGB(0, 0, 16, 16, null, 0, 16);
                require(Arrays.stream(pixels).anyMatch(rgb -> rgb < 0)
                    && Arrays.stream(pixels).anyMatch(rgb -> (rgb >>> 24) == 0), "dessert silhouette " + id);
                for (int[] previous : images) require(!Arrays.equals(pixels, previous), "duplicate dessert " + id);
                images.add(pixels);
            }
        }
    }

    static void run() throws IOException {
        structure();
        Map<String, List<String>> cn = language("zh_CN");
        Map<String, List<String>> en = language("en_US");
        require(cn.equals(en) && new ArrayList<>(cn.keySet()).equals(new ArrayList<>(en.keySet())), "language mismatch");
        treats(cn);
        for (String group : new String[] { "node", "hint", "diag" }) series(cn, group, 0, IceShop.NODES - 1);
        series(cn, "port", 0, 3);
        series(cn, "mech.part", 0, 6);
        series(cn, "mech.fault", 0, 25);
        series(cn, "mech.action", 150, 162);
        series(cn, "ui.bench.layer", 0, 2);
        series(cn, "ui.bench.part", 0, IceShop.NODES - 1);
        series(cn, "ui.task", 100, 122);
        series(cn, "ui.result", 1, 9);
        series(cn, "ui.status", 0, 8);
        System.out.println("Shop resources verified: 123 blocks, 71 matching decorations, " + cn.size() + " bilingual keys");
    }
}
