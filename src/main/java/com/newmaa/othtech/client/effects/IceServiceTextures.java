package com.newmaa.othtech.client.effects;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

/**
 * The same GregTech dependency supplies the icons on the client and in headless tests.
 * No GregTech art is copied into this mod. A material byte selects an icon, the low bytes tint it.
 */
public final class IceServiceTextures {

    public interface Source {

        InputStream open(String path) throws IOException;
    }

    private static final List<String> PATHS = new ArrayList<>();
    private static final int[][] ICONS = new int[256][];
    private static final int[] MISSING = new int[0];
    private static Source source = path -> IceServiceTextures.class.getResourceAsStream("/assets/gregtech/" + path);

    private IceServiceTextures() {}

    private static int path(String name) {
        PATHS.add("textures/" + name + ".png");
        return PATHS.size() << 24 | 0xFFFFFF;
    }

    private static int block(String name) {
        return path("blocks/iconsets/" + name);
    }

    private static int item(int index) {
        return path("items/gt.metaitem.01/" + index);
    }

    // Use the MC resource manager on the client. The classpath is sufficient for the offline renderer.
    public static void reload(Source loader) {
        source = loader;
        java.util.Arrays.fill(ICONS, null);
    }

    static int[] get(int index) {
        if (index < 1 || index > PATHS.size()) return null;
        if (ICONS[index] == MISSING) return null;
        if (ICONS[index] != null) return ICONS[index];
        try (InputStream stream = source.open(PATHS.get(index - 1))) {
            BufferedImage atlas = stream == null ? null : ImageIO.read(stream);
            if (atlas != null) return ICONS[index] = sprite(atlas);
        } catch (IOException | RuntimeException ignored) {
            // Keep the part selectable if a resource pack drops a texture.
        }
        // Hundreds of faces may share one icon. Only retry a broken resource after the next reload.
        ICONS[index] = MISSING;
        return null;
    }

    private static int[] sprite(BufferedImage image) {
        int[] pixels = new int[256];
        int size = Math.min(image.getWidth(), image.getHeight());
        // Sample the first frame even with animated or HD replacement sprites.
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++)
                pixels[y * 16 + x] = image.getRGB((x * 2 + 1) * size / 32, (y * 2 + 1) * size / 32);
        }
        return pixels;
    }

    static int count() {
        return PATHS.size();
    }

    static boolean itemSprite(int icon) {
        int index = icon >>> 24;
        return index != 0 && PATHS.get(index - 1)
            .startsWith("textures/items/");
    }

    static int multiply(int texel, int tint) {
        if (tint == 0xFFFFFF) return texel & 0xFFFFFF;
        int r = ((texel >> 16 & 255) * (tint >> 16 & 255) + 127) / 255;
        int g = ((texel >> 8 & 255) * (tint >> 8 & 255) + 127) / 255;
        int b = ((texel & 255) * (tint & 255) + 127) / 255;
        return r << 16 | g << 8 | b;
    }

    static final int HULL = block("MACHINE_LV_SIDE"), STEEL = block("BLOCK_STEEL"), TIN = block("BLOCK_TIN"),
        COPPER = block("BLOCK_COPPER"), FROST = block("MACHINE_CASING_FROST_PROOF"),
        GRATE = block("MACHINE_CASING_GRATE"), VENT = block("MACHINE_CASING_VENT_T2"),
        PIPES = block("MACHINE_CASING_PIPE_STEEL"), STRIPES = block("MACHINE_CASING_STRIPES_A"),
        PCB = block("MACHINE_CASING_PCB_TIER_1"), SCREEN = block("OVERLAY_SCREEN"),
        ENERGY = block("OVERLAY_ENERGY_IN_LV"), WRENCH = block("OVERLAY_MAINTENANCE"), VALVE = block("OVERLAY_VALVE"),
        FRIDGE = block("OVERLAY_FRONT_FRIDGE"), WARNING = block("MACHINE_CASING_FROSTHAZARD"),
        GEARBOX = block("MACHINE_CASING_GEARBOX_STEEL"), PUMP = block("MACHINE_CASING_PUMP"),
        MOTOR = block("MACHINE_CASING_MOTOR"), GRILLS = block("MACHINE_HV_SIDE");

    static final int GEAR = path("items/materialicons/SHINY/gearGt"),
        COG = path("items/materialicons/SHINY/gearGtSmall"), BLADE = path("items/materialicons/METALLIC/turbineBlade"),
        CIRCUIT = path("items/gt.metaitem.03/305"), MOTOR_LV = item(600), MOTOR_MV = item(601), PUMP_LV = item(610),
        PUMP_MV = item(611), BELT_LV = item(630), BELT_MV = item(631), PISTON_LV = item(640), PISTON_MV = item(641),
        ARM_LV = item(650), ARM_MV = item(651), FLOW_MV = item(661), EMITTER_LV = item(680), EMITTER_MV = item(681),
        SENSOR_LV = item(690), SENSOR_MV = item(691), CHIP_LV = item(701), CHIP_MV = item(702), CHIP_HV = item(703);
}
