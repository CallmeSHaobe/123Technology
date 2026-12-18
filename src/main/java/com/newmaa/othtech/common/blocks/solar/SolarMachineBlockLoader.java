package com.newmaa.othtech.common.blocks.solar;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import com.newmaa.othtech.common.OTHItemList;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.GregTechAPI;

public final class SolarMachineBlockLoader {

    public static Block casing;
    public static Block window;

    private SolarMachineBlockLoader() {}

    public static void initialize() {
        casing = new BlockSolarCasing();
        GameRegistry.registerBlock(casing, ItemBlockSolarCasing.class, "solarCasing");
        GregTechAPI.registerMachineBlock(casing, (1 << SolarCasing.VALUES.length) - 1);
        for (SolarCasing type : SolarCasing.VALUES) {
            type.item.set(new ItemStack(casing, 1, type.meta));
        }

        window = new BlockSolarWindow();
        GameRegistry.registerBlock(window, "solarCrystalWindow");
        GregTechAPI.registerMachineBlock(window, 1);
        OTHItemList.SolarCrystalWindow.set(new ItemStack(window));
    }
}
