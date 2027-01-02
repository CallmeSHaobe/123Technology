package com.newmaa.othtech.common.machine;

import static com.newmaa.othtech.common.machine.machineclass.hyperology.BeamSettings.*;

import net.minecraft.nbt.NBTTagCompound;

import com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyLedger;
import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;

import gregtech.api.enums.GTValues;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gtnhlanth.common.beamline.BeamInformation;
import gtnhlanth.common.beamline.BeamLinePacket;
import gtnhlanth.common.beamline.Particle;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEBeamlineBackflow extends OTEStarSatellite<OTEBeamlineBackflow> {

    // Four settings per port in StructureLib scan order, then three reserves in billions.
    private final int[] settings = new int[RESERVES + 3];
    private final int[] cooldown = new int[HyperologyLedger.LANES];
    private final int[] status = new int[HyperologyLedger.LANES];
    {
        for (int i = 0; i < RESERVES; i += COLUMNS) {
            settings[i + 1] = 510;
            settings[i + 2] = 5;
            settings[i + 3] = 95;
        }
    }

    // ===================== Constructors =====================
    public OTEBeamlineBackflow(int id, String name, String local) {
        super(id, name, local, StarPart.BEAM, OTEBeamlineBackflow.class);
    }

    private OTEBeamlineBackflow(OTEBeamlineBackflow prototype) {
        super(prototype);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTEBeamlineBackflow(this);
    }

    // ===================== NBT =====================
    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        tag.setIntArray("beamSettings", settings.clone());
        tag.setIntArray("beamCooldown", cooldown.clone());
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        int[] values = tag.getIntArray("beamSettings");
        for (int i = 0; i < Math.min(values.length, settings.length); i++)
            if (valid(i, values[i])) settings[i] = values[i];
        int[] timers = tag.getIntArray("beamCooldown");
        for (int i = 0; i < Math.min(timers.length, cooldown.length); i++)
            cooldown[i] = Math.min(20, Math.max(0, timers[i]));
    }

    // ===================== GUI =====================
    private boolean valid(int i, int v) {
        return i >= 0 && i < settings.length && v >= (i >= RESERVES || i % COLUMNS == 0 ? 0 : 1) && v <= maximum(i);
    }

    @Override
    public int option(int i) {
        return settings[i];
    }

    @Override
    public void configure(int i, int value) {
        if (!valid(i, value) || settings[i] == value) return;
        settings[i] = value;
        if (hub != null) {
            for (int lane = 0; lane < cooldown.length; lane++)
                if (i >= RESERVES || lane == i / COLUMNS) hub.ledger.request(HyperologyLedger.laneAccount(lane), 0);
            hub.markDirty();
        }
        markDirty();
    }

    @Override
    public long metric(int i) {
        if (hub == null) return 0;
        if (i >= 7) return status[i - 7];
        return switch (i) {
            case 0, 1 -> hub.ledger.displayCharge(part.channel(), i == 1);
            case 2 -> hub.bs;
            case 6 -> 1;
            default -> 0;
        };
    }

    // ===================== Processing Logic =====================
    void emit() {
        int active = 0;
        for (int lane = 0; lane < cooldown.length; lane++) {
            if (cooldown[lane] > 0) cooldown[lane]--;
            status[lane] = send(lane);
            if (cooldown[lane] > 0) active = Math.max(active, cooldown[lane]);
        }
        mEfficiency = 10000;
        mMaxProgresstime = active == 0 ? 0 : 20;
        mProgresstime = active == 0 ? 0 : 20 - active;
    }

    private int send(int lane) {
        int account = HyperologyLedger.laneAccount(lane);
        int i = COLUMNS * lane, kind = settings[i], rate = settings[i + 1], mev = settings[i + 2],
            focus = settings[i + 3];
        int tier = tier(kind, rate, mev, focus);
        var ledger = hub.ledger;
        int blocked = 0;
        if (lane >= beamOutputs.size() || !beamOutputs.get(lane)
            .isValid()) blocked = 1;
        else if (kind == 0) blocked = 2;
        else if (tier == 0) blocked = 3;
        else if (hub.bs < HyperologyLedger.field(tier)) blocked = 4;
        else if (beamOutputs.get(lane).dataPacket != null) blocked = 5;
        if (blocked != 0) {
            ledger.request(account, 0);
            return blocked;
        }
        long reserve = RESERVE_UNIT * settings[RESERVES + kind - 1];
        long stock = kind == 1 ? ledger.protons : kind == 2 ? ledger.neutrons : ledger.electrons;
        if (stock - reserve < rate) {
            ledger.request(account, 0);
            return 6;
        }
        ledger.request(account, cost(tier, rate, GTValues.VP[tier]));
        if (cooldown[lane] > 0) return 8;
        if (!ledger.ready(account)) return 7;
        var hatch = beamOutputs.get(lane);
        Particle particle = kind == 1 ? Particle.PROTON : kind == 2 ? Particle.NEUTRON : Particle.ELECTRON;
        var packet = new BeamLinePacket(new BeamInformation(mev * 1000f, rate, particle.getId(), focus));
        if (!ledger.withdrawBeam(kind, rate, reserve)) return 6;
        ledger.commit(account);
        hatch.dataPacket = packet;
        cooldown[lane] = 20;
        hatch.markDirty();
        hub.markDirty();
        markDirty();
        return 8;
    }
}
