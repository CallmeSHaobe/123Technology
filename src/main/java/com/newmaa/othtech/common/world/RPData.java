package com.newmaa.othtech.common.world;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.util.Constants.NBT;

import com.newmaa.othtech.common.machine.machineclass.hyperology.ProbabilityInterference;
import com.newmaa.othtech.common.machine.machineclass.hyperology.ProbabilityInterference.Result;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.common.misc.spaceprojects.SpaceProjectManager;

/** Shared overworld MapStorage, accessed on the logical server thread. Keys are already resolved GT teams. */
public final class RPData extends WorldSavedData {

    private static final String KEY = "oth_hyperology_rp";
    private final Map<UUID, BigInteger> balances = new HashMap<>();

    public RPData(String name) {
        super(name);
    }

    public static RPData get(World world) {
        if (world.isRemote) throw new IllegalArgumentException("RP accounts are server-side only");
        RPData data = (RPData) world.mapStorage.loadData(RPData.class, KEY);
        if (data == null) {
            data = new RPData(KEY);
            world.mapStorage.setData(KEY, data);
        }
        return data;
    }

    public static UUID team(IGregTechTileEntity tile) {
        if (tile == null || !tile.isServerSide() || tile.getOwnerUuid() == null) return null;
        return SpaceProjectManager.getLeader(tile.getOwnerUuid());
    }

    public static BigInteger balanceOf(IGregTechTileEntity tile) {
        UUID team = team(tile);
        return team == null ? BigInteger.ZERO : get(tile.getWorld()).balance(team);
    }

    public BigInteger balance(UUID team) {
        return balances.getOrDefault(team, BigInteger.ZERO);
    }

    public boolean debit(UUID team, long eighths) {
        if (team == null || eighths <= 0) return false;
        BigInteger next = balance(team).subtract(BigInteger.valueOf(eighths));
        if (next.signum() < 0) return false;
        if (next.signum() == 0) balances.remove(team);
        else balances.put(team, next);
        markDirty();
        return true;
    }

    public void credit(UUID team, long eighths) {
        if (team == null || eighths <= 0) throw new IllegalArgumentException();
        balances.merge(team, BigInteger.valueOf(eighths), BigInteger::add);
        markDirty();
    }

    /** Reserve before entering GT's hatch transaction, including endRecipeProcessing and its ME callbacks. */
    public boolean payIfAccepted(UUID team, long eighths, BooleanSupplier transaction) {
        if (!debit(team, eighths)) return false;
        boolean accepted = false;
        try {
            accepted = transaction.getAsBoolean();
            return accepted;
        } finally {
            if (!accepted) credit(team, eighths);
        }
    }

    /** Withdraw immediately. The caller must settle a positive delta only on normal completion. */
    public Result interfere(UUID team, int chance, int parallels, int weight, int mode, int target) {
        if (team == null) throw new IllegalArgumentException();
        Result result = ProbabilityInterference.calculate(chance, parallels, weight, mode, target, balance(team));
        if (result.delta < 0 && !debit(team, -result.delta)) throw new IllegalStateException("RP debit changed");
        return result;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        NBTTagList accounts = new NBTTagList();
        balances.forEach((team, value) -> {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong("M", team.getMostSignificantBits());
            entry.setLong("L", team.getLeastSignificantBits());
            entry.setByteArray("Eighths", value.toByteArray());
            accounts.appendTag(entry);
        });
        tag.setTag("Accounts", accounts);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        balances.clear();
        NBTTagList accounts = tag.getTagList("Accounts", NBT.TAG_COMPOUND);
        for (int i = 0; i < accounts.tagCount(); i++) {
            NBTTagCompound entry = accounts.getCompoundTagAt(i);
            byte[] raw = entry.getByteArray("Eighths");
            if (raw.length == 0 || !entry.hasKey("M") || !entry.hasKey("L")) continue;
            BigInteger amount = new BigInteger(raw);
            if (amount.signum() > 0) balances.put(new UUID(entry.getLong("M"), entry.getLong("L")), amount);
        }
    }
}
