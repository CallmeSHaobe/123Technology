package com.newmaa.othtech.common.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.machine.machineclass.WirelessAntimonyField;
import com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyLedger;
import com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyLedger.Pole;
import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;
import com.newmaa.othtech.common.materials.BWMaterials;

import gregtech.api.enums.Materials;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

@IMetaTileEntity.SkipGenerateDescription
public final class OTESupercriticalFieldEmitter extends OTEStarSatellite<OTESupercriticalFieldEmitter> {

    private final Pole[] poles = { new Pole(0), new Pole(0) };
    private boolean ignitionEnabled;
    private final boolean[] lit = new boolean[2];

    // ===================== Constructors =====================
    public OTESupercriticalFieldEmitter(int id, String name, String local) {
        super(id, name, local, StarPart.EMIT, OTESupercriticalFieldEmitter.class);
    }

    private OTESupercriticalFieldEmitter(OTESupercriticalFieldEmitter prototype) {
        super(prototype);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTESupercriticalFieldEmitter(this);
    }

    // ===================== NBT =====================
    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        tag.setBoolean("starIgnition", ignitionEnabled);
        for (int i = 0; i < 2; i++) {
            tag.setInteger("starPole" + i, poles[i].strength);
            tag.setBoolean("starLit" + i, lit[i]);
        }
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        ignitionEnabled = tag.hasKey("starIgnition") ? tag.getBoolean("starIgnition") : tag.hasKey("starPole0");
        for (int i = 0; i < 2; i++) {
            poles[i] = new Pole(tag.getInteger("starPole" + i));
            lit[i] = ignitionEnabled && poles[i].strength > 0 && tag.getBoolean("starLit" + i);
        }
    }

    public boolean isIgnitionEnabled() {
        return ignitionEnabled;
    }

    public void setIgnitionEnabled(boolean enabled) {
        if (ignitionEnabled == enabled) return;
        ignitionEnabled = enabled;
        if (!enabled) extinguish();
        markDirty();
    }

    void extinguish() {
        lit[0] = lit[1] = false;
        mMaxProgresstime = mProgresstime = 0;
        if (hub != null) {
            hub.ledger.request(account(0), 0);
            hub.ledger.request(account(1), 0);
            hub.markDirty();
        }
        for (var hatch : senders) hatch.disconnect();
        markDirty();
    }

    private int account(int i) {
        return i == 0 ? part.channel() : HyperologyLedger.NEGATIVE;
    }

    @Override
    public int option(int i) {
        return i < 2 ? poles[i].strength : 0;
    }

    @Override
    public void configure(int i, int value) {
        if (i < 0 || i >= 2 || value < 0 || value > HyperologyLedger.MAX_FIELD || poles[i].strength == value) return;
        poles[i] = new Pole(value);
        lit[i] = false;
        if (hub != null) hub.ledger.request(account(i), 0);
        for (var hatch : senders) if (hatch.negative() == (i == 1)) hatch.disconnect();
        markDirty();
    }

    @Override
    public long metric(int i) {
        if (i < 2) return hub != null && lit[i] ? poles[i].strength : 0;
        if (i < 4) return hub == null ? 0 : hub.ledger.balance(account(i - 2));
        if (i < 6) return poles[i - 4].ignition;
        if (i == 6) return hub == null ? 0 : 1;
        return 0;
    }

    // ===================== Independent field supplies =====================
    void supply(OTEHyperologyGodMachine core, long tick) {
        if (!(core.isIgnitionEnabled() && ignitionEnabled)) return;
        var ledger = core.ledger;
        long upkeep = 0;
        for (int i = 0; i < 2; i++) {
            if (!lit[i]) continue;
            if (core.maintain(poles[i].maintenance)) upkeep += poles[i].maintenance;
            else {
                lit[i] = false;
                markDirty();
            }
        }
        for (int i = 0; i < 2; i++) {
            int channel = account(i);
            Pole p = poles[i];
            ledger.request(channel, lit[i] ? 0 : p.ignition);
            if (!ledger.ready(channel) || tick % 20 != 0 || core.getMaxInputEu() - upkeep < p.maintenance) continue;
            if (transact((items, fluids) -> ignite(items, fluids, p))) {
                ledger.commit(channel);
                lit[i] = true;
                upkeep += p.maintenance;
                core.markDirty();
                markDirty();
            } else if (!online()) return;
        }
        core.bs = lit[0] ? poles[0].strength : 0;
        core.bn = lit[1] ? poles[1].strength : 0;
        mMaxProgresstime = lit[0] || lit[1] ? 1 : 0;
        for (var hatch : senders) {
            int strength = hatch.negative() ? -Math.min(core.bn, WirelessAntimonyField.MAX_STRENGTH_BS)
                : Math.min(core.bs, WirelessAntimonyField.MAX_STRENGTH_BS);
            hatch.broadcast(strength);
        }
    }

    private boolean ignite(ItemStack[] items, FluidStack[] fluids, Pole p) {
        FluidStack[] fuels = { Materials.Boron.getMolten(p.boron), Materials.Sulfur.getPlasma(p.sulfur),
            BWMaterials.ExcitedAntimony.getFluidOrGas(p.excited) };
        for (var fuel : fuels) {
            if (fuel == null) return false;
            long total = 0;
            for (var stack : fluids) if (fuel.isFluidEqual(stack)) total += stack.amount;
            if (total < fuel.amount) return false;
        }
        snapshot(items, fluids);
        for (var fuel : fuels) for (var stack : fluids) if (fuel.isFluidEqual(stack)) {
            int take = Math.min(fuel.amount, stack.amount);
            stack.amount -= take;
            fuel.amount -= take;
            if (fuel.amount == 0) break;
        }
        return true;
    }

    @Override
    void disconnect(OTEHyperologyGodMachine core) {
        if (hub == core) for (var hatch : senders) hatch.disconnect();
        super.disconnect(core);
    }

    @Override
    public void onDisableWorking() {
        extinguish();
        super.onDisableWorking();
    }
}
