package com.newmaa.othtech.common.machine.mint;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

/** Keep the die library, registered item names and formatted strings consistent across both locales. */
final class MintAssetsCheck {

    private static final String ROOT = "src/main/resources/assets/123technology/";
    private static final Pattern ARGUMENT = Pattern.compile("%[0-9]+\\$[sd]");

    private MintAssetsCheck() {}

    static void run() throws IOException {
        Map<String, List<String>> zh = language("zh_CN");
        Map<String, List<String>> en = language("en_US");
        require(new ArrayList<>(zh.keySet()).equals(new ArrayList<>(en.keySet())), "language key order");
        for (String key : zh.keySet()) require(zh.get(key).equals(en.get(key)), "different arguments in " + key);
        for (int id = 1; id <= MintMath.GT_GOLD; id++) {
            require(zh.containsKey("ote.mint.coin." + id), "missing coin name " + id);
            if (id < MintMath.GT_GOLD) {
                require(zh.containsKey("item.othMintDie" + id + ".name"), "missing die name " + id);
                texture("items/mint/die_" + id, 16);
            }
        }
        for (String name : new String[] { "Application", "Verified", "License" }) {
            require(zh.containsKey("item.othMint" + name + ".name"), "missing document " + name);
            texture("items/mint/" + name.toLowerCase(java.util.Locale.ROOT), 16);
        }
        for (int status = 0; status <= 7; status++) {
            require(zh.containsKey("ote.mint.ui.status." + status), "missing status " + status);
        }
        for (String icon : new String[] { "MACHINE_CASING_SOLID_STEEL", "OVERLAY_FRONT_MULTI_COMPRESSOR",
            "OVERLAY_FRONT_MULTI_COMPRESSOR_ACTIVE", "OVERLAY_FRONT_MULTI_COMPRESSOR_GLOW",
            "OVERLAY_FRONT_MULTI_COMPRESSOR_ACTIVE_GLOW" }) {
            String path = "/assets/gregtech/textures/blocks/iconsets/" + icon + ".png";
            require(MintAssetsCheck.class.getResource(path) != null, "missing GT controller layer " + icon);
        }
        System.out.println("Mint assets passed: 17 item textures, 5 GT layers, " + zh.size() + " bilingual keys.");
    }

    private static Map<String, List<String>> language(String locale) throws IOException {
        Map<String, List<String>> keys = new LinkedHashMap<>();
        boolean mint = false;
        for (String line : Files.readAllLines(Paths.get(ROOT, "lang", locale + ".lang"), StandardCharsets.UTF_8)) {
            if (line.startsWith("#")) {
                mint = line.equals("#MINT");
                continue;
            }
            if (!mint || line.trim().isEmpty()) continue;
            int split = line.indexOf('=');
            require(split > 0 && !line.substring(split + 1).trim().isEmpty(), locale + " empty entry " + line);
            Matcher matcher = ARGUMENT.matcher(line);
            List<String> arguments = new ArrayList<>();
            while (matcher.find()) arguments.add(matcher.group());
            Collections.sort(arguments);
            require(keys.put(line.substring(0, split), arguments) == null, "duplicate entry " + line);
        }
        return keys;
    }

    private static void texture(String path, int size) throws IOException {
        try (InputStream stream = Files.newInputStream(Paths.get(ROOT, "textures", path + ".png"))) {
            BufferedImage image = ImageIO.read(stream);
            require(image != null && image.getWidth() == size && image.getHeight() == size, "bad texture " + path);
        }
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }
}
