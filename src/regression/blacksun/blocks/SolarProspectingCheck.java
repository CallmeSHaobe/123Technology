package com.newmaa.othtech.common.dimensions.gtoregen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.sinthoras.visualprospecting.database.veintypes.VeinType;
import com.sinthoras.visualprospecting.database.veintypes.VeinTypeCaching;

import gregtech.common.OreMixBuilder;

/** Standalone JVM only. Run after the island fixture has registered its three test layers. */
public final class SolarProspectingCheck {

    private SolarProspectingCheck() {}

    public static void run() {
        List<OreMixBuilder> builders = new ArrayList<>();
        for (OreMixBuilder builder : AntimoniaGTOreVeinReg.getBuilders()) {
            if (builder.oreMixName.startsWith("otht.vein.solar.")) builders.add(builder);
        }
        check(builders.size() == 3, "Solar vein definitions");
        check(VisualProspectingOreVeinBridge.inject(builders.subList(0, 1)), "Initial VP entry");
        check(!VisualProspectingOreVeinBridge.verifyRegistered(builders), "One entry hid missing veins");
        check(VisualProspectingOreVeinBridge.inject(builders), "VP registration");

        String name = builders.get(1).oreMixName;
        VeinType original = VeinTypeCaching.getVeinType(name);
        check(VeinTypeCaching.getVeinTypesForOre(original.primaryOre).remove(original), "Missing primary index");
        check(!VisualProspectingOreVeinBridge.verifyRegistered(builders), "Missing ore index accepted");
        check(VisualProspectingOreVeinBridge.inject(builders), "Repair ore index");
        check(VeinTypeCaching.getVeinType(name) == original, "Replaced an existing vein");

        check(VeinTypeCaching.getVeinTypes().remove(original), "Missing name index");
        check(!VisualProspectingOreVeinBridge.verifyRegistered(builders), "Missing vein accepted");
        check(VisualProspectingOreVeinBridge.inject(builders), "Repair name index");
        check(VisualProspectingOreVeinBridge.inject(builders), "VP retry");
        List<VeinType> entries = VeinTypeCaching.getVeinTypesForOre(original.primaryOre);
        check(!entries.contains(original), "Stale vein after retry");
        for (OreMixBuilder builder : builders) {
            VeinType vein = VeinTypeCaching.getVeinType(builder.oreMixName);
            check(Collections.frequency(VeinTypeCaching.getVeinTypesForOre(builder.primary), vein) == 1,
                "Duplicate or missing VP entry " + builder.oreMixName);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
