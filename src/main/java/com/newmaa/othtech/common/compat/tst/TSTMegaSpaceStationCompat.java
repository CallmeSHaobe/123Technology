package com.newmaa.othtech.common.compat.tst;

import net.minecraft.util.StatCollector;

import com.Nxer.TwistSpaceTechnology.common.GTCMItemList;
import com.Nxer.TwistSpaceTechnology.common.machine.multiStructureMachine.structure.spaceStationModular.TST_MegaUniversalSpaceStation;
import com.Nxer.TwistSpaceTechnology.config.Config;
import com.newmaa.othtech.OTHTechnology;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;
import gregtech.api.GregTechAPI;

public final class TSTMegaSpaceStationCompat {

    // The original TST ID 19018 is now Elven Workshop. Use a fixed ID in 123Technology's range.
    private static final int CONTROLLER_ID = 23600;

    private TSTMegaSpaceStationCompat() {}

    public static void registerMissingController() {
        ModContainer tst = Loader.instance()
            .getIndexedModList()
            .get("TwistSpaceTechnology");
        if (tst == null || !"0.8.0".equals(tst.getVersion())
            || !Config.activateMegaSpaceStation
            || GTCMItemList.megaUniversalSpaceStation.hasBeenSet()) return;

        if (GregTechAPI.METATILEENTITIES[CONTROLLER_ID] != null) {
            throw new IllegalStateException(
                "Cannot register the TST space station: GregTech meta ID " + CONTROLLER_ID
                    + " is already occupied by "
                    + GregTechAPI.METATILEENTITIES[CONTROLLER_ID].getMetaName());
        }

        // Keep the native name: TST also uses it to locate the bundled structure.
        GTCMItemList.megaUniversalSpaceStation.set(
            new TST_MegaUniversalSpaceStation(
                CONTROLLER_ID,
                "NameMegaUniversalSpaceStation",
                StatCollector.translateToLocal("tst.common.machine.MegaUniversalSpaceStation.name")));
        OTHTechnology.LOG
            .info("Registered missing TST 0.8.0 Mega Universal Space Station controller ({})", CONTROLLER_ID);
    }
}
