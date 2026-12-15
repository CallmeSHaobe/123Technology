package com.newmaa.othtech.machine.machineclass.blacksun;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import net.minecraft.nbt.NBTTagCompound;

import com.newmaa.othtech.machine.gui.blacksun.BlackSunGui;
import com.newmaa.othtech.machine.machineclass.OTHMultiMachineBase;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import mcp.mobius.waila.api.IWailaDataAccessor;

/** Per-controller paid-cycle state and shared readout. No machine is registered through this component. */
public final class BlackSunRuntime {

    private static final String KEY = "oth.blackSun.process";
    final OTHMultiMachineBase<?> machine;
    final int kind;
    private final BlackSunFrame<?> frame;
    private final int interval;
    boolean effects = true;
    final BlackSunProcess process;
    private final BlackSunMath.CycleClock clock = new BlackSunMath.CycleClock();
    private BigInteger batchPower = BigInteger.ZERO;
    private int batchParallel;
    // Unknown until the initial custom-data packet arrives. An unsynced tile is not an unlit reactor.
    private double visualMass = -1;

    public BlackSunRuntime(BlackSunFrame<?> frame, int interval,
        Function<BlackSunRuntime, BlackSunProcess> createProcess) {
        machine = frame.machine;
        this.frame = frame;
        kind = frame.kind();
        this.interval = interval;
        process = createProcess.apply(this);
    }

    public int kind() {
        return kind;
    }

    public int tier() {
        return frame.tier;
    }

    public boolean effectsEnabled() {
        return effects;
    }

    boolean hasDebugPower() {
        return frame.hasDebugPower();
    }

    Runnable ignitionSeed() {
        return frame.ignitionSeed();
    }

    public int maxParallel() {
        return Math.max(1, process.lastParallel);
    }

    @SideOnly(Side.CLIENT)
    public void registerClientEffects(IGregTechTileEntity base) {
        com.newmaa.othtech.client.effects.BlackSunClientEffects.track(machine, this, base);
    }

    public void tick(IGregTechTileEntity base) {
        if (!base.isServerSide() || machine.mStartUpCheck >= 0) return;
        boolean enabled = machine.mMachine && base.isAllowedToWork();
        if (enabled && process.io.hasPending()) process.io.flush();
        if (enabled && clock.remaining > 0) process.duringPaidCycle();
        if (clock.ready(enabled)) {
            boolean started = process.cycle(true);
            clock.start(started, interval);
            if (started) {
                batchPower = process.io.power;
                batchParallel = process.lastParallel;
                if (process.io.hasPending()) process.io.flush();
            }
            base.markDirty();
        }
        boolean running = enabled && clock.remaining > 0;
        if (running) {
            process.io.status = "running";
            process.io.power = batchPower;
            process.lastParallel = batchParallel;
        } else if (!enabled) {
            process.io.power = BigInteger.ZERO;
            process.io.status = clock.remaining > 0 ? "paused" : "idle";
        }
        machine.setCheckRecipeResult(running ? CheckRecipeResultRegistry.SUCCESSFUL : CheckRecipeResultRegistry.NONE);
        machine.mEfficiency = 10000;
        machine.mProgresstime = running ? interval - clock.remaining : 0;
        machine.mMaxProgresstime = running ? interval : 0;
        base.setActive(running);
        if (clock.advance(enabled, interval)) {
            // Stopping holds the paid cycle, but the restraint and black hole still age.
            process.cycle(false);
            base.markDirty();
        }
    }

    NBTTagCompound readout() {
        NBTTagCompound data = BlackSunReadout.snapshot(this, clock.remaining > 0);
        if (clock.remaining > 0) data.setInteger("parallel", batchParallel);
        return data;
    }

    public String[] appendInfo(String machineName) {
        List<String> lines = new ArrayList<>();
        lines.add(machineName);
        BlackSunReadout.append(lines, readout(), true);
        return lines.toArray(new String[0]);
    }

    public void writeWailaData(NBTTagCompound tag) {
        // GT's generic energyUsage is a long with an inverted sign. Use our exact signed value instead.
        tag.removeTag("energyUsage");
        tag.removeTag("maxParallelRecipes");
        tag.removeTag("powerPanelMaxParallel");
        tag.setTag(BlackSunReadout.KEY, readout());
    }

    public static void appendWailaBody(List<String> tip, IWailaDataAccessor accessor) {
        BlackSunReadout.append(
            tip,
            accessor.getNBTData()
                .getCompoundTag(BlackSunReadout.KEY),
            accessor.getPlayer() != null && accessor.getPlayer()
                .isSneaking());
    }

    public void saveItem(NBTTagCompound t) {
        // BlockRenderer collects block drops as NEI ingredients. Its controller must match the
        // unplaced item, without the preview's settings, clock and empty fluid buffers.
        IGregTechTileEntity base = machine.getBaseMetaTileEntity();
        if (base != null && base.getWorld() != null && GregTechAPI.isDummyWorld(base.getWorld())) return;
        saveProcess(t);
    }

    public void saveProcess(NBTTagCompound t) {
        NBTTagCompound data = new NBTTagCompound();
        process.save(data);
        data.setInteger("tier", frame.tier);
        data.setInteger("remaining", clock.remaining);
        data.setInteger("retry", clock.retry);
        data.setInteger("paused", clock.paused);
        data.setString("batchPower", batchPower.toString());
        data.setInteger("batchParallel", batchParallel);
        data.setBoolean("effects", effects);
        t.setTag(KEY, data);
    }

    public void loadProcess(NBTTagCompound t) {
        if (!t.hasKey(KEY)) return;
        NBTTagCompound data = t.getCompoundTag(KEY);
        frame.tier = Math.max(0, Math.min(frame.highestTier(), data.getInteger("tier")));
        int left = Math.max(0, Math.min(interval, data.getInteger("remaining")));
        // Older snapshots used one countdown for both failed and successful attempts.
        clock.remaining = data.hasKey("batchPower") ? left : 0;
        clock.retry = clock.remaining > 0 ? 0
            : Math.max(0, Math.min(interval, data.hasKey("retry") ? data.getInteger("retry") : left));
        clock.paused = Math.max(0, Math.min(interval - 1, data.getInteger("paused")));
        batchParallel = Math.max(0, data.getInteger("batchParallel"));
        String rate = data.getString("batchPower");
        batchPower = rate.matches("-?[0-9]{1,64}") ? new BigInteger(rate) : BigInteger.ZERO;
        effects = !data.hasKey("effects") || data.getBoolean("effects");
        process.load(data);
    }

    public double displayedMass() {
        return visualMass;
    }

    public byte getUpdateData() {
        // CHANGE_CUSTOM_DATA reserves the high bit. Only the visual radius is quantized.
        int scale = process.mass <= 0 ? 0 : Math.max(1, (int) Math.round(15 * Math.cbrt(process.mass / 1600)));
        return (byte) ((scale << 3) | (effects ? 4 : 0) | frame.tier);
    }

    public void onValueUpdate(byte value) {
        effects = (value & 4) != 0;
        frame.tier = value & 3;
        visualMass = 1600 * Math.pow(((value & 127) >>> 3) / 15D, 3);
        IGregTechTileEntity base = machine.getBaseMetaTileEntity();
        if (base != null && base.isClientSide()) registerClientEffects(base);
    }

    public MTEMultiBlockBaseGui<?> createGui() {
        return new BlackSunGui(machine, this);
    }
}
