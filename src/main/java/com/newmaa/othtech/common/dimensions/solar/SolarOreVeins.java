package com.newmaa.othtech.common.dimensions.solar;

import com.newmaa.othtech.common.dimensions.gtoregen.AntimoniaGTOreVeinReg;
import com.newmaa.othtech.common.materials.OTHMaterials;

import gregtech.api.interfaces.IOreMaterial;
import gregtech.common.GTWorldgenerator;
import gregtech.common.OreMixBuilder;
import gregtech.common.WorldgenGTOreLayer;
import gtPlusPlus.core.material.MaterialsElements;

/** GT owns the vein definitions, NEI and prospecting index. The provider owns the island masks. */
public final class SolarOreVeins {

    private static WorldgenGTOreLayer ordinary, heavy, grove;

    private SolarOreVeins() {}

    public static void register() {
        register(OTHMaterials.Solaron, OTHMaterials.SolarCoreCrystal, MaterialsElements.getInstance().FERMIUM);
    }

    static void register(IOreMaterial sun, IOreMaterial gem, IOreMaterial fm) {
        OreMixBuilder fermium = mix("fermium", 28, sun, fm, gem);
        // GT's name builder only accepts Materials, while the fermium seam belongs to GT++.
        fermium.materialKeys.add(fm.getLocalizedNameKey());
        ordinary = AntimoniaGTOreVeinReg.register(mix("solaron", 55, sun, sun, gem));
        heavy = AntimoniaGTOreVeinReg.register(fermium);
        grove = AntimoniaGTOreVeinReg.register(mix("crystal", 17, gem, sun, gem));
    }

    private static OreMixBuilder mix(String name, int weight, IOreMaterial main, IOreMaterial band,
        IOreMaterial trace) {
        // The biome chooses the mix. Weights describe the relative island frequencies for NEI.
        return new OreMixBuilder().name("otht.vein.solar." + name)
            .enableInDim(SolarCoreLoader.DIMENSION_NAME)
            .heightRange(19, 232)
            .weight(weight)
            .density(7)
            .size(32)
            .primary(main)
            .secondary(main)
            .inBetween(band)
            .sporadic(trace);
    }

    static WorldgenGTOreLayer at(int biome) {
        return biome == 3 ? heavy : biome == 4 ? grove : ordinary;
    }

    static IOreMaterial ore(WorldgenGTOreLayer vein, int layer) {
        return switch (layer) {
            case SolarVeinShape.PRIMARY -> vein.mPrimary;
            case SolarVeinShape.SECONDARY -> vein.mSecondary;
            case SolarVeinShape.BETWEEN -> vein.mBetween;
            case SolarVeinShape.SPORADIC -> vein.mSporadic;
            default -> throw new IllegalArgumentException("Not a vein layer: " + layer);
        };
    }

    // VisualProspecting indexes the GT seed chunk, not the physical centre of the island.
    static int prospectingChunk(int chunk) {
        if (chunk < 0 && GTWorldgenerator.getOregenPattern() != GTWorldgenerator.OregenPattern.EQUAL_SPACING) {
            return chunk - chunk % 3 - 1;
        }
        return chunk - Math.floorMod(chunk, 3) + 1;
    }
}
