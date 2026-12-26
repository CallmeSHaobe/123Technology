package com.newmaa.othtech.utils;

import static com.newmaa.othtech.utils.OTHLocalization.text;
import static net.minecraft.util.StatCollector.canTranslate;

import java.util.ArrayList;
import java.util.List;

import gregtech.api.util.MultiblockTooltipBuilder;

/** Numbered machine descriptions follow the active language, including its separator positions. */
public final class OTHMachineTooltip {

    private OTHMachineTooltip() {}

    public static void addInfoLines(MultiblockTooltipBuilder tt, String prefix) {
        for (int i = 1; canTranslate(prefix + i); i++) {
            String line = text(prefix + i);
            if ("---".equals(line)) tt.addSeparator();
            else tt.addInfo(line);
        }
    }

    private static List<String> structureHints(String prefix) {
        List<String> hints = new ArrayList<>();
        for (int i = 0; canTranslate(prefix + i); i++) hints.add(text(prefix + i));
        return hints;
    }

    public static void addStructureLines(MultiblockTooltipBuilder tt, String prefix) {
        for (String hint : structureHints(prefix)) tt.addStructureInfo(hint);
    }

    public static String[] structureDescription(String nameKey, String prefix, String buildKey) {
        List<String> lines = structureHints(prefix);
        lines.add(0, "§b" + text("otht.con") + ": " + text(nameKey));
        lines.add(text(buildKey));
        return lines.toArray(new String[0]);
    }
}
