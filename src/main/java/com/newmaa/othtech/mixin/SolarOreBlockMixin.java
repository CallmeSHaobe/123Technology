package com.newmaa.othtech.mixin;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.newmaa.othtech.common.materials.SolarMaterials;

import gregtech.api.enums.Materials;
import gregtech.api.enums.StoneType;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.common.blocks.GTBlockOre;
import gregtech.common.ores.GTOreAdapter;
import gregtech.common.ores.OreInfo;

/**
 * GT checks support once with a null host, then loops over the whole block series. Handle the two solar materials
 * before that loop, or IOreAdapter.getStack falls back to Stone and registers it under every other host's prefix.
 */
@Mixin(value = GTBlockOre.class, remap = false)
public abstract class SolarOreBlockMixin {

    @Shadow
    @Final
    public List<StoneType> stoneTypes;

    @WrapOperation(
        method = "<init>",
        at = @At(
            value = "INVOKE",
            target = "Lgregtech/common/ores/GTOreAdapter;supports(Lgregtech/common/ores/OreInfo;)Z"),
        require = 1)
    private boolean oth$registerSolarOre(GTOreAdapter adapter, OreInfo<Materials> info, Operation<Boolean> original) {
        if (!SolarMaterials.isSolar(info.material)) return original.call(adapter, info);
        if (stoneTypes.contains(StoneType.Stone) && original.call(adapter, info)) {
            info.stoneType = StoneType.Stone;
            ItemStack stack = adapter.getStack(info, 1);
            if (stack != null) GTOreDictUnificator.set(StoneType.Stone.getPrefix(), info.material, stack);
        }
        return false;
    }

    // The creative-list method is client-only in some Forge environments. Match both MCP and SRG names.
    @WrapOperation(
        method = { "getSubBlocks", "func_149666_a" },
        at = @At(
            value = "INVOKE",
            target = "Lgregtech/common/ores/GTOreAdapter;supports(Lgregtech/common/ores/OreInfo;)Z"),
        require = 0,
        expect = 2)
    private boolean oth$listSolarOre(GTOreAdapter adapter, OreInfo<Materials> info, Operation<Boolean> original,
        Item item, CreativeTabs tab, List<ItemStack> items) {
        if (!SolarMaterials.isSolar(info.material)) return original.call(adapter, info);
        if (!info.isSmall && stoneTypes.contains(StoneType.Stone) && original.call(adapter, info)) {
            info.stoneType = StoneType.Stone;
            ItemStack stack = adapter.getStack(info, 1);
            if (stack != null) items.add(stack);
        }
        return false;
    }
}
