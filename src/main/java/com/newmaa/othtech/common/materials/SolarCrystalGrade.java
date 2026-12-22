package com.newmaa.othtech.common.materials;

import net.minecraft.item.ItemStack;

import com.newmaa.othtech.common.OTHItemList;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;

/** GT assigns each grade a different prefix, not a contiguous range of item damage values. */
public enum SolarCrystalGrade {

    CHIPPED(OrePrefixes.gemChipped, OTHItemList.SolarCrystalChipped, "chipped"),
    FLAWED(OrePrefixes.gemFlawed, OTHItemList.SolarCrystalFlawed, "flawed"),
    NORMAL(OrePrefixes.gem, OTHItemList.SolarCrystal, "crystal"),
    FLAWLESS(OrePrefixes.gemFlawless, OTHItemList.SolarCrystalFlawless, "flawless"),
    EXQUISITE(OrePrefixes.gemExquisite, OTHItemList.SolarCrystalExquisite, "exquisite");

    private static final SolarCrystalGrade[] GRADES = values();

    public final OrePrefixes prefix;
    public final String key;
    private final OTHItemList item;

    SolarCrystalGrade(OrePrefixes prefix, OTHItemList item, String key) {
        this.prefix = prefix;
        this.item = item;
        this.key = key;
    }

    public static SolarCrystalGrade fromPrefix(OrePrefixes prefix) {
        for (SolarCrystalGrade grade : GRADES) {
            if (grade.prefix == prefix) return grade;
        }
        return null;
    }

    /** Called in init, after GT creates its meta-items and before TST and the Black Sun recipes read the list. */
    public static void bindItems() {
        Materials crystal = OTHMaterials.SolarCoreCrystal;
        if (crystal == null) throw new IllegalStateException("SolarCoreCrystal material missing");
        for (SolarCrystalGrade grade : GRADES) {
            ItemStack stack = GTOreDictUnificator.get(grade.prefix, crystal, 1);
            if (!GTUtility.isStackValid(stack) || stack.stackSize != 1) {
                throw new IllegalStateException("Missing GT crystal grade " + grade.prefix.get(crystal));
            }
            grade.item.set(stack);
        }
    }
}
