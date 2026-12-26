package com.newmaa.othtech.common.dimensions.gtoregen;

import com.newmaa.othtech.common.materials.OTHMaterials;

import galacticgreg.api.enums.DimensionDef;
import gregtech.api.enums.Materials;
import gregtech.common.OreMixBuilder;

public final class OverworldGTOreVeinReg {

    private OverworldGTOreVeinReg() {}

    public static void registerAll() {
        AntimoniaGTOreVeinReg.register(reg());
    }

    private static OreMixBuilder reg() {
        return new OreMixBuilder().name("otht.vein.ow.ka")
            .enableInDim(DimensionDef.Overworld)
            .heightRange(1, 20)
            .weight(30)
            .density(2)
            .size(12)
            .primary(Materials.Antimony)
            .secondary(Materials.Lapis)
            .inBetween(Materials.Tin)
            .sporadic(OTHMaterials.Kagaminelenium);
    }
}
