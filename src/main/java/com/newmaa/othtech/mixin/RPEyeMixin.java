package com.newmaa.othtech.mixin;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.newmaa.othtech.common.machine.machineclass.hyperology.ProbabilityInterference;
import com.newmaa.othtech.common.machine.machineclass.hyperology.RPPort;
import com.newmaa.othtech.common.world.RPData;

import gregtech.api.util.shutdown.ShutDownReason;
import tectech.thing.metaTileEntity.multi.MTEEyeOfHarmony;

@Mixin(value = MTEEyeOfHarmony.class, remap = false)
public abstract class RPEyeMixin {

    @Shadow
    private double successChance;
    @Shadow
    private double pityChance;
    @Shadow
    private boolean recipeRunning;

    @Unique
    private long oth$pendingRP;
    @Unique
    private UUID oth$rpTeam;
    @Unique
    private int oth$lockedChance;

    public int oth$currentChance() {
        return recipeRunning ? oth$lockedChance : -1;
    }

    // Input, EU, stability, overflow, pity and yield are resolved by the Eye before its single batch roll.
    @ModifyArg(
        method = "processRecipe",
        at = @At(
            value = "INVOKE",
            target = "Lgregtech/api/util/ParallelHelper;calculateIntegralChancedOutputMultiplier(II)J"),
        index = 0,
        require = 1)
    private int oth$roll(int chance, int parallels) {
        oth$lockedChance = chance;
        var hatch = RPPort.hatch(this);
        if (hatch == null || MTEEyeOfHarmony.EOH_DEBUG_MODE || parallels <= 0) return chance;
        UUID team = RPData.team(((MTEEyeOfHarmony) (Object) this).getBaseMetaTileEntity());
        var result = hatch.interfere(team, chance, parallels, ProbabilityInterference.EYE_WEIGHT);
        if (result == null || result.delta == 0) return chance;
        oth$lockedChance = result.after;
        successChance = result.after / 10000.0;
        if (result.delta > 0) {
            oth$pendingRP = result.delta;
            oth$rpTeam = team;
        }
        return result.after;
    }

    // One callback per completed batch, independent of how many outputs the AE loop writes.
    @Inject(method = "outputAfterRecipe_EM", at = @At("RETURN"), require = 1)
    private void oth$settle(CallbackInfo ci) {
        if (oth$pendingRP <= 0) return;
        var tile = ((MTEEyeOfHarmony) (Object) this).getBaseMetaTileEntity();
        RPData.get(tile.getWorld())
            .credit(oth$rpTeam, oth$pendingRP);
        // Selling success probability cannot also advance the single-parallel pity counter.
        pityChance = Double.MIN_VALUE;
        oth$clear();
        tile.markDirty();
    }

    @Unique
    private void oth$clear() {
        oth$pendingRP = 0;
        oth$rpTeam = null;
    }

    @Inject(method = "stopMachine(Lgregtech/api/util/shutdown/ShutDownReason;)V", at = @At("HEAD"), require = 1)
    private void oth$abort(ShutDownReason reason, CallbackInfo ci) {
        oth$clear();
    }

    @Inject(method = "saveNBTData", at = @At("RETURN"), require = 1)
    private void oth$save(NBTTagCompound tag, CallbackInfo ci) {
        if (recipeRunning && RPPort.hatch(this) != null) tag.setInteger("othRPLockedChance", oth$lockedChance);
        else tag.removeTag("othRPLockedChance");
        if (oth$pendingRP > 0 && recipeRunning) {
            tag.setLong("othRP", oth$pendingRP);
            tag.setLong("othRPTeamM", oth$rpTeam.getMostSignificantBits());
            tag.setLong("othRPTeamL", oth$rpTeam.getLeastSignificantBits());
        } else {
            tag.removeTag("othRP");
            tag.removeTag("othRPTeamM");
            tag.removeTag("othRPTeamL");
        }
    }

    @Inject(method = "loadNBTData", at = @At("RETURN"), require = 1)
    private void oth$load(NBTTagCompound tag, CallbackInfo ci) {
        oth$clear();
        oth$lockedChance = tag.hasKey("othRPLockedChance") ? tag.getInteger("othRPLockedChance")
            : (int) Math.round(successChance * 10000);
        if (recipeRunning && tag.getLong("othRP") > 0 && tag.hasKey("othRPTeamM") && tag.hasKey("othRPTeamL")) {
            oth$pendingRP = tag.getLong("othRP");
            oth$rpTeam = new UUID(tag.getLong("othRPTeamM"), tag.getLong("othRPTeamL"));
        }
    }
}
