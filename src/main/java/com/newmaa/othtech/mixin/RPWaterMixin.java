package com.newmaa.othtech.mixin;

import net.minecraft.nbt.NBTTagCompound;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.newmaa.othtech.common.machine.machineclass.hyperology.ProbabilityInterference;
import com.newmaa.othtech.common.machine.machineclass.hyperology.RPPort;
import com.newmaa.othtech.common.world.RPData;

import gregtech.common.tileentities.machines.multi.purification.MTEPurificationUnitBase;

@Mixin(value = MTEPurificationUnitBase.class, remap = false)
public abstract class RPWaterMixin {

    @Shadow
    protected int effectiveParallel;

    @Unique
    private boolean oth$paidCycle;

    @Unique
    private boolean oth$canInterfere() {
        return oth$paidCycle && !(this instanceof RPPort.CycleFailure cycle && cycle.oth$cycleFailed());
    }

    public int oth$currentChance() {
        var unit = (MTEPurificationUnitBase<?>) (Object) this;
        if (unit.mMaxProgresstime <= 0 || effectiveParallel <= 0) return -1;
        var plant = unit.getController();
        if (plant == null || plant.debugModeOn()) return -1;
        int chance = oth$basisPoints(unit.calculateFinalSuccessChance());
        var hatch = RPPort.hatch(this);
        if (!oth$canInterfere() || hatch == null || chance < 0) return chance;
        return hatch.preview(
            RPData.team(unit.getBaseMetaTileEntity()),
            chance,
            effectiveParallel,
            ProbabilityInterference.waterWeight(unit.getWaterTier()));
    }

    @Unique
    private static int oth$basisPoints(float chance) {
        return Float.isFinite(chance) ? Math.max(0, Math.min(10000, Math.round(chance * 100))) : -1;
    }

    @Inject(method = "startCycle", at = @At("HEAD"), require = 1)
    private void oth$start(int duration, int progress, CallbackInfo ci) {
        oth$paidCycle = false;
    }

    // Debug cycles skip this call, even if debug mode is switched off before the final roll.
    @Inject(
        method = "startCycle",
        at = @At(
            value = "INVOKE",
            target = "Lgregtech/common/tileentities/machines/multi/purification/MTEPurificationUnitBase;depleteRecipeInputs()V",
            shift = At.Shift.AFTER),
        require = 1)
    private void oth$consumed(int duration, int progress, CallbackInfo ci) {
        oth$paidCycle = RPPort.hatch(this) != null;
    }

    @ModifyExpressionValue(
        method = "endCycle",
        at = @At(
            value = "INVOKE",
            target = "Lgregtech/common/tileentities/machines/multi/purification/MTEPurificationUnitBase;calculateFinalSuccessChance()F"),
        require = 1)
    private float oth$resolve(float original) {
        if (!oth$canInterfere()) return original;
        oth$paidCycle = false;
        var hatch = RPPort.hatch(this);
        int chance = oth$basisPoints(original);
        if (hatch == null || effectiveParallel <= 0 || chance < 0) return original;
        var unit = (MTEPurificationUnitBase<?>) (Object) this;
        if (unit.mMaxProgresstime <= 0) return original;
        var tile = unit.getBaseMetaTileEntity();
        var team = RPData.team(tile);
        var result = hatch
            .interfere(team, chance, effectiveParallel, ProbabilityInterference.waterWeight(unit.getWaterTier()));
        if (result == null || result.delta == 0) return original;
        if (result.delta > 0) RPData.get(tile.getWorld())
            .credit(team, result.delta);
        return ProbabilityInterference.waterThreshold(result.after);
    }

    @Inject(method = "endCycle", at = @At("RETURN"), require = 1)
    private void oth$end(CallbackInfo ci) {
        oth$paidCycle = false;
    }

    @Inject(method = "saveNBTData", at = @At("RETURN"), require = 1)
    private void oth$save(NBTTagCompound tag, CallbackInfo ci) {
        if (oth$paidCycle) tag.setBoolean("othRPCycle", true);
        else tag.removeTag("othRPCycle");
    }

    @Inject(method = "loadNBTData", at = @At("RETURN"), require = 1)
    private void oth$load(NBTTagCompound tag, CallbackInfo ci) {
        oth$paidCycle = tag.getBoolean("othRPCycle");
    }
}
