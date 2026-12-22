package com.newmaa.othtech.common.materials;

import gregtech.api.enums.MaterialBuilder;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.SubTag;
import gregtech.api.enums.TextureSet;

final class HyperologyMaterials {

    private HyperologyMaterials() {}

    static MaterialRegistrar polymethane() {
        return new MaterialRegistrar(
            "Polymethane",
            () -> new MaterialBuilder().setName("Polymethane")
                .setDefaultLocalName("Polymethane")
                .setChemicalFormula("(CH₄)ₙ")
                .setIconSet(TextureSet.SET_DULL)
                .setARGB(0xFFD9E9CF)
                .setMeltingPoint(400000000)
                .setTool(320000000, 10, 300F)
                .addMaterial(Materials.Carbon, 1)
                .addMaterial(Materials.Hydrogen, 4)
                // GT uses weighted mean atomic mass: (12 + 4) * 6250 / 5 = 20000.
                .setDensity(6_250, 1)
                .addDustItems()
                .addMetalItems()
                .addGearItems()
                .addToolHeadItems()
                .addOrePrefix(OrePrefixes.round)
                .addOrePrefix(OrePrefixes.cellMolten)
                .addSubTag(SubTag.METAL)
                .addSubTag(SubTag.MULTI_PLATE)
                .addSubTag(SubTag.SMELTING_TO_FLUID)
                .constructMaterial()
                .setProcessingMaterialTierEU(250),
            material -> OTHMaterials.assign("Polymethane", material));
    }

    static MaterialRegistrar kagaminelenium() {
        // Hyperology's Ka is distinct from BartWorks' Californium (Cf).
        return new MaterialRegistrar(
            "Kagaminelenium",
            () -> metal("Kagaminelenium", "Kagaminelenium", "Ka", 0xFF63C775, 523).addOreItems()
                .setMiningLevel(3)
                .constructMaterial(),
            material -> OTHMaterials.assign("Kagaminelenium", material));
    }

    private static MaterialBuilder metal(String name, String display, String formula, int color, int meltingPoint) {
        return new MaterialBuilder().setName(name)
            .setDefaultLocalName(display)
            .setChemicalFormula(formula)
            .setIconSet(TextureSet.SET_METALLIC)
            .setARGB(color)
            .setMeltingPoint(meltingPoint)
            .addDustItems()
            .addMetalItems()
            .addGearItems()
            .addOrePrefix(OrePrefixes.round)
            .addOrePrefix(OrePrefixes.cellMolten)
            .addSubTag(SubTag.METAL)
            .addSubTag(SubTag.MULTI_PLATE)
            .addSubTag(SubTag.SMELTING_TO_FLUID);
    }
}
