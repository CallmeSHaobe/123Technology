package com.newmaa.othtech.common.dimensions;

import com.newmaa.othtech.OTHTechnology;

import galacticgreg.api.Enums;
import galacticgreg.api.ModDimensionDef;

/** The GT Mods enum has no 123Technology entry for GalacticGreg's ModContainer. */
public final class OTHDimensionDef extends ModDimensionDef {

    private final String identifier;

    public OTHDimensionDef(String name, String provider) {
        super(name, provider, Enums.DimensionType.Planet);
        identifier = OTHTechnology.MODID + "_" + name;
    }

    // Use GalacticGreg's modid_dimension convention for void miner data sticks. World names stay unchanged.
    @Override
    public String getDimIdentifier() {
        return identifier;
    }
}
