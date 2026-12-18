package com.newmaa.othtech.common.dimensions.solar;

import java.lang.reflect.Field;
import java.math.BigInteger;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.newmaa.othtech.OTHTechnology;

import advsolar.common.tiles.TileEntitySolarPanel;
import galaxyspace.core.tile.machine.TileEntitySolarWind;
import gregtech.common.misc.WirelessNetworkManager;
import ic2.core.block.generator.tileentity.TileEntitySolarGenerator;
import micdoodle8.mods.galacticraft.core.energy.EnergyConfigHandler;
import micdoodle8.mods.galacticraft.core.tile.TileEntitySolar;

/** Settle the production premium, never the local buffer or its output packet. */
public final class SolarPower {

    private static final long BONUS = (1L << 20) - 1;
    private static final String OWNER = "othSolarOwner";
    private static final String FRACTION = "othSolarFraction";

    private static final String EMT_PANEL = "emt.tile.solar.TileEntitySolarBase";

    // These panels do not expose a GregTech team owner.
    // Only placed panels are tracked, and unloaded TileEntities must be free to disappear.
    private static final Map<TileEntity, Account> PANELS = new WeakHashMap<>();

    private static final class Account {

        final UUID owner;
        double remainder;
        long lastTick = Long.MIN_VALUE;

        Account(UUID owner) {
            this.owner = owner;
        }
    }

    private SolarPower() {}

    private static boolean panel(TileEntity tile) {
        return tile instanceof TileEntitySolarPanel || tile instanceof TileEntitySolarGenerator
            || tile instanceof TileEntitySolar
            || tile instanceof galaxyspace.core.tile.machine.TileEntitySolarPanel
            || tile instanceof TileEntitySolarWind
            || (tile != null && EMT_PANEL.equals(
                tile.getClass()
                    .getName()));
    }

    static synchronized void bind(TileEntity tile, UUID owner) {
        if (!panel(tile)) return;
        if (owner == null) PANELS.remove(tile);
        else PANELS.put(tile, new Account(owner));
        tile.markDirty();
    }

    public static synchronized void readOwner(TileEntity tile, NBTTagCompound tag) {
        if (!panel(tile)) return;
        PANELS.remove(tile);
        if (tag.hasKey(OWNER + "Hi", 4) && tag.hasKey(OWNER + "Lo", 4)) {
            Account account = new Account(new UUID(tag.getLong(OWNER + "Hi"), tag.getLong(OWNER + "Lo")));
            double fraction = tag.getDouble(FRACTION);
            if (fraction > 0 && fraction < 1) account.remainder = fraction;
            PANELS.put(tile, account);
        }
    }

    public static synchronized void writeOwner(TileEntity tile, NBTTagCompound tag) {
        if (!panel(tile)) return;
        Account account = PANELS.get(tile);
        if (account == null) return;
        tag.setLong(OWNER + "Hi", account.owner.getMostSignificantBits());
        tag.setLong(OWNER + "Lo", account.owner.getLeastSignificantBits());
        tag.setDouble(FRACTION, account.remainder);
    }

    public static void credit(UUID owner, long localEU) {
        if (owner != null && localEU > 0) {
            WirelessNetworkManager.addEUToGlobalEnergyMap(
                owner,
                BigInteger.valueOf(localEU)
                    .multiply(BigInteger.valueOf(BONUS)));
        }
    }

    static synchronized void settle(World world) {
        if (world.isRemote || !SolarCoreLoader.isCore(world)) return;
        long tick = world.getTotalWorldTime();
        for (Map.Entry<TileEntity, Account> entry : PANELS.entrySet()) {
            TileEntity tile = entry.getKey();
            if (tile == null || tile.isInvalid()
                || tile.getWorldObj() != world
                || !world.blockExists(tile.xCoord, tile.yCoord, tile.zCoord)
                || world.getTileEntity(tile.xCoord, tile.yCoord, tile.zCoord) != tile) continue;
            Account account = entry.getValue();
            if (account.lastTick == tick) continue;
            account.lastTick = tick;
            double eu = production(world, tile);
            if (!(eu > 0) || !Double.isFinite(eu) || eu >= (double) Long.MAX_VALUE / BONUS) continue;
            double total = eu * BONUS + account.remainder;
            long whole = (long) total;
            account.remainder = total - whole;
            if (whole > 0) WirelessNetworkManager.addEUToGlobalEnergyMap(account.owner, BigInteger.valueOf(whole));
        }
    }

    private static double production(World world, TileEntity tile) {
        // GC and GalaxySpace use multiple collector cells. Their computed gJ/t already includes
        // angle, per-cell obstructions and each model's generation limit.
        int watts;
        if (tile instanceof TileEntitySolar gc) {
            watts = gc.disabled ? 0 : Math.min(gc.generateWatts, TileEntitySolar.MAX_GENERATE_WATTS);
        } else if (tile instanceof galaxyspace.core.tile.machine.TileEntitySolarPanel gs) {
            // Both GalaxySpace machines set generateWatts to zero while disabled.
            watts = Math.min(gs.generateWatts, galaxyspace.core.tile.machine.TileEntitySolarPanel.MAX_GENERATE_WATTS);
        } else if (tile instanceof TileEntitySolarWind wind) {
            watts = Math.min(wind.generateWatts, TileEntitySolarWind.MAX_GENERATE_WATTS);
        } else {
            if (!world.canBlockSeeTheSky(tile.xCoord, tile.yCoord + 1, tile.zCoord)) return 0;
            if (tile instanceof TileEntitySolarPanel panel) {
                return panel.skyIsVisible && panel.sunIsUp ? panel.generating : 0;
            }
            if (tile instanceof TileEntitySolarGenerator ic2) {
                return ic2.sunIsVisible
                    ? ic2.solarbasevalue * (world.getBlockLightValue(tile.xCoord, 255, tile.zCoord) / 15F)
                    : 0;
            }
            return Emt.production(tile);
        }
        return watts * (double) EnergyConfigHandler.TO_IC2_RATIO;
    }

    // EMT is runtime-only. Resolve its public per-tick production once, only for an actual EMT panel.
    private static final class Emt {

        private static Field active, generating;
        private static boolean unavailable;

        static double production(TileEntity tile) {
            if (unavailable || !EMT_PANEL.equals(
                tile.getClass()
                    .getName()))
                return 0;
            try {
                if (generating == null) {
                    active = tile.getClass()
                        .getField("isActive");
                    generating = tile.getClass()
                        .getField("generating");
                }
                return active.getBoolean(tile) ? generating.getDouble(tile) : 0;
            } catch (ReflectiveOperationException | IllegalArgumentException ex) {
                unavailable = true;
                OTHTechnology.LOG.warn("Cannot read EMT solar production, skipping its wireless supplement", ex);
                return 0;
            }
        }
    }
}
