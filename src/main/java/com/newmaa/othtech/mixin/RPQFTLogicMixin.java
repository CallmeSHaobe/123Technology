package com.newmaa.othtech.mixin;

import java.util.function.Function;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.newmaa.othtech.common.machine.machineclass.hyperology.RPPort;

import gregtech.api.enums.GTValues;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.ParallelHelper;

/** Targets the QFT's anonymous ProcessingLogic in GT5U 5.09.54.265. */
@Mixin(
    targets = "gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.MTEQuantumForceTransformer$3",
    remap = false)
public abstract class RPQFTLogicMixin extends ProcessingLogic {

    @Shadow
    private int[] chances;
    @Unique
    private int oth$output = -1;
    @Unique
    private Function<Integer, ItemStack[]> oth$items;
    @Unique
    private Function<Integer, FluidStack[]> oth$fluids;

    // Capture GT's actual circuit, including separated buses, before the neptunium check masks it.
    @ModifyExpressionValue(
        method = "validateRecipe",
        at = @At(
            value = "INVOKE",
            target = "LgtPlusPlus/xmod/gregtech/common/tileentities/machines/multi/production/MTEQuantumForceTransformer$3;findProgrammedCircuitNumber()I"),
        require = 1)
    private int oth$select(int index, GTRecipe recipe) {
        oth$output = -1;
        if (index < 0 || RPPort.hatch(machine) == null) return index;
        int fluid = index - recipe.mOutputs.length;
        if (fluid < 0) {
            ItemStack item = recipe.mOutputs[index];
            if (item != null && item.stackSize > 0) oth$output = index;
        } else if (fluid < recipe.mFluidOutputs.length && recipe.mFluidOutputs[fluid] != null
            && recipe.mFluidOutputs[fluid].amount > 0) {
                oth$output = index;
            }
        return index;
    }

    // ParallelHelper normally rolls before checking overclock overflow. Defer both native callbacks
    // together so a rejected candidate never touches the account, even in fluid mode.
    @ModifyArg(
        method = "createParallelHelper",
        at = @At(
            value = "INVOKE",
            target = "Lgregtech/api/util/ParallelHelper;setCustomItemOutputCalculation(Ljava/util/function/Function;)Lgregtech/api/util/ParallelHelper;"),
        require = 1)
    private Function<Integer, ItemStack[]> oth$deferItems(Function<Integer, ItemStack[]> roll) {
        if (oth$output < 0) return roll;
        oth$items = roll;
        return count -> GTValues.emptyItemStackArray;
    }

    @ModifyArg(
        method = "createParallelHelper",
        at = @At(
            value = "INVOKE",
            target = "Lgregtech/api/util/ParallelHelper;setCustomFluidOutputCalculation(Ljava/util/function/Function;)Lgregtech/api/util/ParallelHelper;"),
        require = 1)
    private Function<Integer, FluidStack[]> oth$deferFluids(Function<Integer, FluidStack[]> roll) {
        if (oth$output < 0) return roll;
        oth$fluids = roll;
        return count -> GTValues.emptyFluidStackArray;
    }

    @Override
    protected CheckRecipeResult applyRecipe(GTRecipe recipe, ParallelHelper helper, OverclockCalculator calculator,
        CheckRecipeResult result) {
        CheckRecipeResult accepted = super.applyRecipe(recipe, helper, calculator, result);
        if (oth$output >= 0 && accepted.wasSuccessful()) {
            chances[oth$output] = ((RPPort.Quantum) machine).oth$lockOutput(chances[oth$output], calculatedParallels);
            outputItems = oth$items.apply(calculatedParallels);
            outputFluids = oth$fluids.apply(calculatedParallels);
        }
        return accepted;
    }
}
