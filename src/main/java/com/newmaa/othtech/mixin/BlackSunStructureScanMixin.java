package com.newmaa.othtech.mixin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.google.common.collect.Iterables;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunBlueprintHost;

import blockrenderer6343.client.utils.ConstructableData;
import blockrenderer6343.integration.gregtech.GTConstructableScan;

@Mixin(value = GTConstructableScan.class, remap = false)
public abstract class BlackSunStructureScanMixin {

    // BR infers tiers from changed blocks. The breeder changes only a slot, and the other machines
    // use separate static shapes rather than tiered elements. Supply first-use tiers in the same scan.
    @WrapOperation(
        method = "run",
        at = @At(
            value = "INVOKE",
            target = "Lblockrenderer6343/integration/nei/StructureHacks;getStacksForElement(Ljava/lang/Object;Lcom/gtnewhorizon/structurelib/structure/IStructureElement;Lblockrenderer6343/client/utils/ConstructableData;)Ljava/lang/Iterable;"),
        require = 1)
    private Iterable<ItemStack> oth$indexBlackSunBlueprints(Object machine, IStructureElement<?> element,
        ConstructableData data, Operation<Iterable<ItemStack>> original) {
        Iterable<ItemStack> stacks = original.call(machine, element, data);
        if (!(machine instanceof BlackSunBlueprintHost frame) || data.hasTierData()) return stacks;
        List<ItemStack> upgrades = new ArrayList<>();
        int max = frame.describeBlueprints((stack, tier) -> {
            data.addItemTier(stack, Collections.emptySet(), tier);
            upgrades.add(stack);
        });
        data.setMaxTier(max, Collections.emptySet());
        return stacks == null ? upgrades : Iterables.concat(stacks, upgrades);
    }
}
