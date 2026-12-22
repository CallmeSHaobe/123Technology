package com.newmaa.othtech.common.dimensions;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;

import galacticgreg.api.Enums;
import galacticgreg.api.ModDimensionDef;

/** The GT Mods enum has no 123Technology entry for GalacticGreg's ModContainer. */
public final class OTHDimensionDef extends ModDimensionDef {

    private final String identifier;

    public OTHDimensionDef(String name, String provider) {
        super(name, provider, Enums.DimensionType.Planet);
        identifier = OTHTechnology.MODID + "_" + name;
    }

    // Solar islands place their registered GT layers themselves. A 0% vein roll still schedules the
    // generic generator, including small ores and cached empty veins. Void mining has a separate flag.
    @Override
    public boolean generatesOre() {
        return !SolarCoreLoader.DIMENSION_NAME.equals(getDimensionName()) && super.generatesOre();
    }

    // Use GalacticGreg's modid_dimension convention for void miner data sticks. World names stay unchanged.
    @Override
    public String getDimIdentifier() {
        return identifier;
    }
}
