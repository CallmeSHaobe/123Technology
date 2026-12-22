package com.newmaa.othtech.mixin;

import java.util.Random;

import net.minecraft.block.Block;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.gtnewhorizon.gtnhlib.util.data.BlockMeta;
import com.gtnewhorizon.gtnhlib.util.data.ImmutableBlockMeta;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.newmaa.othtech.common.dimensions.solar.SolarOres;

import gregtech.common.GTProxy.OreDropSystem;
import gregtech.common.ores.GTPPOreAdapter;
import gregtech.common.ores.OreInfo;
import gtPlusPlus.core.material.Material;
import gtPlusPlus.core.material.MaterialsElements;

/** GT++ normally treats even a placed ore as natural and rolls Fortune without checking the flag. */
@Mixin(value = GTPPOreAdapter.class, remap = false)
public abstract class SolarFermiumMixin {

    @ModifyReturnValue(method = "getBlock", at = @At("RETURN"), require = 1)
    private ImmutableBlockMeta oth$naturalFermium(ImmutableBlockMeta result, OreInfo<?> info) {
        if (result != null && info.isNatural && info.material == MaterialsElements.getInstance().FERMIUM) {
            return new BlockMeta(result.getBlock(), SolarOres.NATURAL_FERMIUM);
        }
        return result;
    }

    @ModifyReturnValue(method = "getOreInfo", at = @At("RETURN"), require = 1)
    private OreInfo<Material> oth$recognizeFermium(OreInfo<Material> info, Block block, int meta) {
        if (info != null && info.material == MaterialsElements.getInstance().FERMIUM) {
            info.isNatural = meta == SolarOres.NATURAL_FERMIUM;
        }
        return info;
    }

    @ModifyArg(
        method = "getOreDrops",
        at = @At(
            value = "INVOKE",
            target = "Lgregtech/common/ores/GTPPOreAdapter;getBigOreDrops(Ljava/util/Random;Lgregtech/common/GTProxy$OreDropSystem;Lgregtech/common/ores/OreInfo;I)Ljava/util/ArrayList;"),
        index = 3,
        require = 1)
    private int oth$noPlacedFermiumBonus(Random random, OreDropSystem mode, OreInfo<Material> info, int fortune) {
        return !info.isNatural && info.material == MaterialsElements.getInstance().FERMIUM ? 0 : fortune;
    }
}
