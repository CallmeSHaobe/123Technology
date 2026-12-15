package com.newmaa.othtech.common.blocks.solar;

import com.newmaa.othtech.common.OTHItemList;

/** World metadata is persistent. Keep these IDs contiguous and independent of the blueprint palette. */
public enum SolarCasing {

    SOLARON_FLUX_YOKE(0, "solaron_flux_yoke", OTHItemList.SolaronFluxYoke),
    SOLARON_FLOW_CONDUIT(1, "solaron_flow_conduit", OTHItemList.SolaronFlowConduit),
    SOLAR_PHASE_SEPARATOR(2, "solar_phase_separator", OTHItemList.SolarPhaseSeparator),
    ANTIMATTER_CELL(3, "antimatter_cell", OTHItemList.AntimatterBreedingChamber),
    PHASE_CONJUGATE(4, "phase_conjugate", OTHItemList.PhaseConjugateCasing),
    CRYSTAL_LIGHTGUIDE(5, "crystal_lightguide", OTHItemList.SolarCrystalLightGuide),
    SINGULARITY_CONTAINMENT(6, "singularity_containment", OTHItemList.SingularityContainmentCasing),
    GRAVITATIONAL_LENS(7, "gravitational_lens", OTHItemList.GravitationalLensMatrix),
    LAGRANGE_STABILIZER(8, "lagrange_stabilizer", OTHItemList.LagrangeStabilizer),
    POLARIZATION_GRILLE(9, "polarization_grille", OTHItemList.PolarizationGrille),
    POLARIZATION_CORE_UMV(10, "polarization_core_umv", OTHItemList.PolarizationCoreUMV),
    POLARIZATION_CORE_UXV(11, "polarization_core_uxv", OTHItemList.PolarizationCoreUXV),
    LAGRANGE_PHASE_LOCKER(12, "lagrange_stabilizer", OTHItemList.LagrangePhaseLocker),
    EVENT_HORIZON_CONFLUENCE_VALVE(13, "solaron_flow_conduit", OTHItemList.EventHorizonConfluenceValve);

    static final SolarCasing[] VALUES = values();

    public final int meta;
    final String texture;
    final OTHItemList item;

    SolarCasing(int meta, String texture, OTHItemList item) {
        this.meta = meta;
        this.texture = texture;
        this.item = item;
    }

    static int validMeta(int meta) {
        return meta >= 0 && meta < VALUES.length ? meta : 0;
    }
}
