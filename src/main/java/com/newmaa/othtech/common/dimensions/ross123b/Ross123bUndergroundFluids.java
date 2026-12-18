package com.newmaa.othtech.common.dimensions.ross123b;

import java.util.ArrayList;

import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.materials.OTHMaterials;

import gregtech.GTMod;
import gregtech.api.objects.GTUODimension;
import gregtech.api.util.GTConfig;

public final class Ross123bUndergroundFluids {

    /** 必须同时对上 WorldProvider 类名与 DimensionHelper 的 trimmedName。 */
    private static final String DIM_NAME = "Ross123b";
    private static final String BASE = "undergroundfluid.ross123b";

    private Ross123bUndergroundFluids() {}

    public static void register() {
        Configuration cfg = GTConfig.undergroundFluidsFile;
        if (cfg == null || GTMod.proxy == null || GTMod.proxy.mUndergroundOil == null) {
            OTHTechnology.LOG
                .warn("[OTHT] GT underground fluid config is not ready, Ross123b LCL fluid wells will be missing");
            return;
        }

        // Remove legacy wells from Forge's category index as well as the parent tree.
        String name = OTHMaterials.RawLCL.mFluid.getName();
        String cat = BASE + "." + name;
        ConfigCategory root = cfg.getCategory(BASE);
        for (ConfigCategory child : new ArrayList<>(root.getChildren())) {
            if (!cat.equals(child.getQualifiedName())) cfg.removeCategory(child);
        }

        cfg.get(BASE, "Dimension", DIM_NAME)
            .getString();

        cfg.get(cat, "Registry", name)
            .set(name);
        cfg.get(cat, "MinAmount", 200);
        cfg.get(cat, "MaxAmount", 2000);
        cfg.get(cat, "Chance", 100);
        cfg.get(cat, "DecreasePerOperationAmount", 5);
        cfg.save();

        // GT 只在 preInit 的 getConfig 里重建这张表, 这里直接塞进去才能不重启生效
        GTUODimension dimension = new GTUODimension(root);
        GTMod.proxy.mUndergroundOil.getDimensionList()
            .put(DIM_NAME, dimension);
        OTHTechnology.LOG.info(
            "[OTHT] Ross123b underground fluid wells registered: {} fluid types",
            dimension.getFluids()
                .size());
    }

}
