package com.newmaa.othtech.common.dimensions.solar;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import com.Nxer.TwistSpaceTechnology.common.api.giver.ItemStacksGiver;
import com.Nxer.TwistSpaceTechnology.system.OreProcess.logic.OP_Logic;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.blacksun.BlackSunItems;
import com.newmaa.othtech.common.materials.OTHMaterials;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;

/** Loaded only by the TST compatibility mixin, after its automatic ore recipes. */
public final class SolarOreFactory {

    private SolarOreFactory() {}

    public static void register(OP_Logic factory) {
        add(factory, SolarWorld.SOLAR_ORE, OTHMaterials.Solaron, OTHMaterials.Solaron.getDust(8));
        add(
            factory,
            SolarWorld.CRYSTAL_ORE,
            OTHMaterials.SolarCoreCrystal,
            BlackSunItems.part(SolarCrystalProcessing.CHIPPED, 4),
            BlackSunItems.part(SolarCrystalProcessing.FLAWED, 2));
    }

    private static void add(OP_Logic factory, Block block, Materials material, ItemStack... outputs) {
        for (ItemStack output : outputs) {
            if (!GTUtility.isStackValid(output) || output.stackSize <= 0) {
                OTHTechnology.LOG.error("Missing TST ore processing output for {}", material);
                return;
            }
        }
        ItemStack ore = new ItemStack(block);
        ItemStack raw = GTOreDictUnificator.get(OrePrefixes.rawOre, material, 1);
        ItemStack[] inputs = GTUtility.isStackValid(raw) ? new ItemStack[] { ore, raw } : new ItemStack[] { ore };
        // addOne registers both input keys, the shared output multiplier and a single NEI page.
        factory.addOne(ItemStacksGiver.create(outputs), inputs);
    }
}
