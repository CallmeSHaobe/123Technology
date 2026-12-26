package com.newmaa.othtech.common.blocks.hyperology;

import net.minecraft.item.ItemStack;

import com.newmaa.othtech.common.OTHItemList;

import cpw.mods.fml.common.registry.GameRegistry;

public final class HyperologyCasings {

    public static BlockCasingsHypero hyperologyCasings;

    private HyperologyCasings() {}

    public static void initialize() {
        hyperologyCasings = new BlockCasingsHypero();
        GameRegistry.registerBlock(hyperologyCasings, ItemBlockCasingsHypero.class, BlockCasingsHypero.NAME);
        register(OTHItemList.RodinCoilIV, BlockCasingsHypero.RODIN_IV);
        register(OTHItemList.RodinCoilLuV, BlockCasingsHypero.RODIN_LUV);
        register(OTHItemList.RodinCoilZPM, BlockCasingsHypero.RODIN_ZPM);
        register(OTHItemList.PlutoniumAntimonyCasing, BlockCasingsHypero.PLUTONIUM_ANTIMONY);
        register(OTHItemList.PlutoniumAntimonyPipeCasing, BlockCasingsHypero.PLUTONIUM_ANTIMONY_PIPE);
        register(OTHItemList.HyperologyExcitationCasing, BlockCasingsHypero.EXCITATION);
        register(OTHItemList.IndustrialFieldConcentrator, BlockCasingsHypero.CONCENTRATOR);
        register(OTHItemList.HyperologyElectronGenerator, BlockCasingsHypero.ELECTRON_GENERATOR);
        register(OTHItemList.AntimonyFieldCollimator, BlockCasingsHypero.COLLIMATOR);
        register(OTHItemList.GadoliniumBerylliumCasing, BlockCasingsHypero.GADOLINIUM_BERYLLIUM);
    }

    private static void register(OTHItemList item, int meta) {
        item.set(new ItemStack(hyperologyCasings, 1, meta));
    }
}
