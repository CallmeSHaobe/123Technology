package com.newmaa.othtech.common.item.itemsHelper;

import static com.newmaa.othtech.utils.OTHChatFormatting.RESET;
import static com.newmaa.othtech.utils.OTHLocalization.styledLine;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.newmaa.othtech.common.materials.OTHMaterials;
import com.newmaa.othtech.common.materials.SolarCrystalGrade;

import codechicken.nei.item.ItemFluidDisplay;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.items.MetaGeneratedItem;
import gregtech.api.objects.ItemData;
import gregtech.api.util.GTOreDictUnificator;

/** Read translations on hover so resource reloads and client language changes work in multiplayer. */
@SideOnly(Side.CLIENT)
public final class BlackSunTooltips {

    private static final String FLUID_PREFIX = "oth.blacksun.";

    private BlackSunTooltips() {}

    public static void append(List<String> lines, String component) {
        String prefix = "oth.blacksun.component." + component + ".";
        for (int row = 0; StatCollector.canTranslate(prefix + row); row++) {
            String line = styledLine(prefix + row);
            if (!RESET.equals(line)) lines.add(line);
        }
    }

    public static void appendFluid(List<String> lines, Fluid fluid) {
        if (fluid == null) return;
        String name = fluid.getName();
        if (name.startsWith(FLUID_PREFIX)) append(lines, "fluid." + name.substring(FLUID_PREFIX.length()));
    }

    // NEI uses its own display item. GT display items and ModularUI tanks share GT's fluid tooltip hook.
    public static void appendExternalItem(List<String> lines, ItemStack stack) {
        if (stack.getItem() instanceof ItemFluidDisplay) {
            appendFluid(lines, FluidRegistry.getFluid(stack.getItemDamage()));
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
            SolarCrystalGrade grade = SolarCrystalGrade.fromPrefix(prefix);
            if (grade != null) return grade.key;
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
