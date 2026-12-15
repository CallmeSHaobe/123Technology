package com.newmaa.othtech.common.item.itemsHelper;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.newmaa.othtech.common.materials.OTHMaterials;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.items.MetaGeneratedItem;
import gregtech.api.objects.ItemData;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.common.items.ItemFluidDisplay;

/** Read translations on hover so resource reloads and client language changes work in multiplayer. */
@SideOnly(Side.CLIENT)
public final class BlackSunTooltips {

    private static final String FLUID_PREFIX = "oth.blacksun.";

    private BlackSunTooltips() {}

    public static void append(List<String> lines, String component) {
        String prefix = "oth.blacksun.component." + component + ".";
        for (int row = 0; StatCollector.canTranslate(prefix + row); row++) {
            String line = StatCollector.translateToLocal(prefix + row);
            if (!"§r".equals(line)) lines.add(line);
        }
    }

    // Local items add their own text. Only handle GT's generated forms and fluid display stacks here.
    public static void appendGregTech(List<String> lines, ItemStack stack) {
        if (stack.getItem() instanceof ItemFluidDisplay) {
            Fluid fluid = FluidRegistry.getFluid(stack.getItemDamage());
            if (fluid == null) return;
            String name = fluid.getName();
            if (name.startsWith(FLUID_PREFIX)) append(lines, "fluid." + name.substring(FLUID_PREFIX.length()));
        } else if (stack.getItem() instanceof MetaGeneratedItem) {
            ItemData data = GTOreDictUnificator.getAssociation(stack);
            if (data == null || data.mMaterial == null || data.mMaterial.mMaterial == null) return;
            String component = materialKey(data.mMaterial.mMaterial, data.mPrefix);
            if (component != null) append(lines, component);
        }
    }

    private static String materialKey(Materials material, OrePrefixes prefix) {
        if (material == OTHMaterials.StellarRock && prefix == OrePrefixes.dust) return "stellarDust";
        if (material == OTHMaterials.SolarCoreCrystal) {
            if (prefix == OrePrefixes.rawOre) return "crystalRaw";
            if (prefix == OrePrefixes.crushed) return "crushed";
            if (prefix == OrePrefixes.crushedPurified) return "purified";
            if (prefix == OrePrefixes.dust) return "crystalDust";
        } else if (material == OTHMaterials.Solaron) {
            if (prefix == OrePrefixes.rawOre) return "solaronRaw";
            if (prefix == OrePrefixes.crushed) return "solaronCrushed";
            if (prefix == OrePrefixes.crushedPurified) return "solaronPurified";
            if (prefix == OrePrefixes.dust) return "solaronDust";
            if (prefix == OrePrefixes.ingot) return "solaronIngot";
            if (prefix == OrePrefixes.plate) return "solaronPlate";
            if (prefix == OrePrefixes.plateDouble) return "solaronDouble";
            if (prefix == OrePrefixes.stickLong) return "solaronRod";
            if (prefix == OrePrefixes.bolt) return "solaronBolt";
        }
        return null;
    }
}
