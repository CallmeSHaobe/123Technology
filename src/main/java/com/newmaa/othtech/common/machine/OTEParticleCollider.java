package com.newmaa.othtech.common.machine;

import static com.newmaa.othtech.recipe.hyperology.HyperologyCollision.*;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;
import com.newmaa.othtech.recipe.hyperology.HyperologyCollision;

import gregtech.api.enums.Materials;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.util.VoidProtectionHelper;
import gtnhlanth.common.beamline.BeamInformation;
import gtnhlanth.common.beamline.BeamLinePacket;
import gtnhlanth.common.beamline.Particle;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEParticleCollider extends OTEStarSatellite<OTEParticleCollider> {

    private HyperologyCollision selected = PLASMA, batch;
    private int elapsed, remainingFluid, status;

    // ===================== Constructors =====================
    public OTEParticleCollider(int id, String name, String local) {
        super(id, name, local, StarPart.COLLIDE, OTEParticleCollider.class);
    }

    private OTEParticleCollider(OTEParticleCollider prototype) {
        super(prototype);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTEParticleCollider(this);
    }

    // ===================== NBT =====================
    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        tag.setString("collisionRecipe", selected.name());
        tag.setString("collisionBatch", batch == null ? "" : batch.name());
        tag.setInteger("collisionTicks", elapsed);
        tag.setInteger("collisionFluid", remainingFluid);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        selected = saved(tag.getString("collisionRecipe"));
        if (selected == null) selected = PLASMA;
        batch = saved(tag.getString("collisionBatch"));
        elapsed = batch == null ? 0 : Math.min(TICKS, Math.max(0, tag.getInteger("collisionTicks")));
        remainingFluid = batch == PLASMA ? Math.min(PLASMA.amount, Math.max(0, tag.getInteger("collisionFluid"))) : 0;
    }

    // ===================== GUI =====================
    @Override
    public int option(int i) {
        return i == 0 ? selected.ordinal() : 0;
    }

    @Override
    public void configure(int i, int value) {
        if (i != 0 || value < 0 || value >= ALL.length || selected == ALL[value]) return;
        selected = ALL[value];
        if (hub != null) {
            hub.ledger.request(part.channel(), 0);
            hub.markDirty();
        }
        markDirty();
    }

    @Override
    public long metric(int i) {
        return switch (i) {
            case 0 -> hub == null ? 0 : hub.ledger.balance(part.channel());
            case 1 -> hub == null ? 0 : hub.ledger.target(part.channel());
            case 2 -> status;
            case 3 -> elapsed;
            case 4 -> batch == null ? -1 : batch.ordinal();
            case 5 -> remainingFluid;
            case 6 -> hub == null ? 0 : 1;
            default -> 0;
        };
    }

    // ===================== Processing Logic =====================
    private boolean fields(HyperologyCollision mode) {
        return hub.bs >= BS && hub.bn >= mode.bn;
    }

    private boolean outputsFree(HyperologyCollision mode) {
        if (mode == PLASMA) return !mOutputHatches.isEmpty() && new VoidProtectionHelper().setMachine(this)
            .setFluidOutputs(new FluidStack[] { Materials.QuarkGluonPlasma.getFluid(mode.amount) })
            .setMaxParallel(1)
            .build()
            .getMaxParallel() == 1;
        int n = mode.second == null ? 1 : 2;
        if (beamOutputs.size() < n) return false;
        for (int i = 0; i < n; i++) if (!beamOutputs.get(i)
            .isValid() || beamOutputs.get(i).dataPacket != null) return false;
        return true;
    }

    // A native Beam Crafter accumulates the particle count, irrespective of the carrier energy.
    private void output(int port, Particle particle, int count) {
        var hatch = beamOutputs.get(port);
        hatch.dataPacket = new BeamLinePacket(new BeamInformation(1000f, count, particle.getId(), FOCUS));
        hatch.markDirty();
    }

    private boolean deliver() {
        if (batch == PLASMA) {
            if (remainingFluid > 0) {
                var fluid = Materials.QuarkGluonPlasma.getFluid(remainingFluid);
                addOutputPartial(fluid);
                remainingFluid = fluid.amount;
            }
            return remainingFluid == 0;
        }
        if (!outputsFree(batch)) return false;
        output(0, batch.first, batch.amount);
        if (batch.second != null) output(1, batch.second, batch.secondAmount);
        return true;
    }

    void collide() {
        int account = part.channel();
        var ledger = hub.ledger;
        mMaxProgresstime = mProgresstime = 0;
        if (batch != null) {
            if (!fields(batch)) {
                status = 1;
                return;
            }
            mEfficiency = 10000;
            mMaxProgresstime = TICKS;
            mProgresstime = elapsed = Math.min(elapsed + 1, TICKS);
            markDirty();
            if (elapsed < TICKS) {
                status = 5;
                return;
            }
            if (!deliver()) {
                status = 2;
                return;
            }
            batch = null;
            elapsed = mMaxProgresstime = mProgresstime = 0;
        }
        if (!fields(selected)) {
            status = 1;
            return;
        }
        if (beamInputs.size() != 2 || beamInputs.get(0) == beamInputs.get(1)) {
            status = 4;
            return;
        }
        for (var input : beamInputs) {
            if (!input.isValid() || input.dataPacket == null || !selected.accepts(input.dataPacket.getContent())) {
                status = 4;
                return;
            }
        }
        if (ledger.target(account) == 0) {
            if (!outputsFree(selected)) {
                status = 2;
                return;
            }
            ledger.request(account, selected.eu);
        }
        if (!ledger.ready(account)) {
            status = 3;
            return;
        }
        if (!outputsFree(selected)) {
            status = 2;
            return;
        }
        // Native beam inputs are pulses. Consume both whole packets only on the server's commit tick.
        for (var input : beamInputs) {
            input.setContents(null);
            input.markDirty();
        }
        ledger.commit(account);
        batch = selected;
        remainingFluid = batch == PLASMA ? batch.amount : 0;
        mMaxProgresstime = TICKS;
        mEfficiency = 10000;
        status = 5;
        hub.markDirty();
        markDirty();
    }
}
