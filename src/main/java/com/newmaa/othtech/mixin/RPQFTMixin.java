package com.newmaa.othtech.mixin;

import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.newmaa.othtech.common.machine.machineclass.hyperology.ProbabilityInterference;
import com.newmaa.othtech.common.machine.machineclass.hyperology.RPPort;
import com.newmaa.othtech.common.world.RPData;

import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.util.shutdown.ShutDownReason;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.MTEQuantumForceTransformer;

@Mixin(value = MTEQuantumForceTransformer.class, remap = false)
public abstract class RPQFTMixin extends MTEExtendedPowerMultiBlockBase<MTEQuantumForceTransformer>
    implements RPPort.Quantum {

    @Unique
    private int oth$lockedChance = -1;
    @Unique
    private long oth$pendingRP;
    @Unique
    private UUID oth$rpTeam;

    protected RPQFTMixin(String name) {
        super(name);
    }

    public int oth$currentChance() {
        return mMaxProgresstime > 0 ? oth$lockedChance : -1;
    }

    @Override
    public int oth$lockOutput(int chance, int parallels) {
        var hatch = RPPort.hatch(this);
        if (hatch == null) return chance;
        UUID team = RPData.team(getBaseMetaTileEntity());
        var result = hatch.interfere(team, chance, parallels, ProbabilityInterference.QFT_WEIGHT);
        if (result == null) return chance;
        oth$lockedChance = result.after;
        oth$pendingRP = result.delta;
        oth$rpTeam = team;
        return result.after;
    }

    @Override
    public void endRecipeProcessing() {
        // A stocking bus can reject extraction and stop the machine after the output rolls.
        // Only a failed start refunds the withdrawal. Later plasma checks must not refund it.
        long reserved = Math.max(0, -oth$pendingRP);
        UUID team = oth$rpTeam;
        if (reserved > 0) oth$pendingRP = 0;
        super.endRecipeProcessing();
        if (reserved > 0 && mMaxProgresstime <= 0) RPData.get(getBaseMetaTileEntity().getWorld())
            .credit(team, reserved);
    }

    // On plasma starvation GT discards both outputs and forces completion instead of calling stopMachine.
    @Inject(method = "onRunningTick", at = @At("RETURN"), require = 1)
    private void oth$checkPlasma(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (mProgresstime >= mMaxProgresstime && mOutputItems == null && mOutputFluids == null) oth$clear();
    }

    @Override
    protected void outputAfterRecipe() {
        super.outputAfterRecipe();
        if (oth$pendingRP > 0) RPData.get(getBaseMetaTileEntity().getWorld())
            .credit(oth$rpTeam, oth$pendingRP);
        oth$clear();
    }

    @Override
    public void stopMachine(ShutDownReason reason) {
        oth$clear();
        super.stopMachine(reason);
    }

    @Unique
    private void oth$clear() {
        oth$lockedChance = -1;
        oth$pendingRP = 0;
        oth$rpTeam = null;
    }

    @Inject(method = "saveNBTData", at = @At("RETURN"), require = 1)
    private void oth$save(NBTTagCompound tag, CallbackInfo ci) {
        if (mMaxProgresstime <= 0 || oth$lockedChance < 0) {
            tag.removeTag("othQFTRP");
            return;
        }
        NBTTagCompound batch = new NBTTagCompound();
        batch.setInteger("Chance", oth$lockedChance);
        if (oth$pendingRP > 0) {
            batch.setLong("Income", oth$pendingRP);
            batch.setLong("TeamM", oth$rpTeam.getMostSignificantBits());
            batch.setLong("TeamL", oth$rpTeam.getLeastSignificantBits());
        }
        tag.setTag("othQFTRP", batch);
    }

    @Inject(method = "loadNBTData", at = @At("RETURN"), require = 1)
    private void oth$load(NBTTagCompound tag, CallbackInfo ci) {
        oth$clear();
        NBTTagCompound batch = tag.getCompoundTag("othQFTRP");
        if (mMaxProgresstime <= 0 || !batch.hasKey("Chance")) return;
        oth$lockedChance = batch.getInteger("Chance");
        if (batch.getLong("Income") > 0 && batch.hasKey("TeamM") && batch.hasKey("TeamL")) {
            oth$pendingRP = batch.getLong("Income");
            oth$rpTeam = new UUID(batch.getLong("TeamM"), batch.getLong("TeamL"));
        }
    }
}
