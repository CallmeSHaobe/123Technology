package com.newmaa.othtech.common.world;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.storage.MapStorage;
import net.minecraftforge.common.util.Constants.NBT;

/** Server-side entanglement ledger shared by all machines in a dimension. */
public final class EntanglementPointData extends WorldSavedData {

    private static final String DATA_NAME = "othtech_entanglement_points";
    private static final String BALANCE = "Balance";
    private static final String LAUNCHES = "Launches";
    private static final String ID_MOST = "IdMost";
    private static final String ID_LEAST = "IdLeast";
    private static final String POINTS = "Points";

    private final Map<UUID, Long> creditedLaunches = new HashMap<>();
    private long balance;

    /** Public constructor required by MapStorage when loading saved data. */
    public EntanglementPointData(String name) {
        super(name);
    }

    /** Call from the logical server thread, using the module's own world. */
    public static EntanglementPointData get(World world) {
        Objects.requireNonNull(world, "world");
        if (world.isRemote) throw new IllegalArgumentException("Entanglement points are server-side only");

        // World#mapStorage is shared among dimensions. Forge's per-world store is dimension-local.
        MapStorage storage = world.perWorldStorage;
        EntanglementPointData data = (EntanglementPointData) storage.loadData(EntanglementPointData.class, DATA_NAME);
        if (data == null) {
            data = new EntanglementPointData(DATA_NAME);
            storage.setData(DATA_NAME, data);
        }
        return data;
    }

    public synchronized long getBalance() {
        return balance;
    }

    /** Credit a positive amount. Returns false and changes nothing on overflow. Not idempotent. */
    public synchronized boolean credit(long points) {
        requirePositive(points);
        if (!canCredit(points)) return false;
        balance += points;
        markDirty();
        return true;
    }

    /** Debit a positive amount, or return false without changing the balance if funds are insufficient. */
    public synchronized boolean tryDebit(long points) {
        requirePositive(points);
        if (balance < points) return false;
        balance -= points;
        markDirty();
        return true;
    }

    public enum CreditResult {
        CREDITED,
        ALREADY_CREDITED,
        CONFLICTING_AMOUNT,
        OVERFLOW
    }

    /**
     * Credit a completed launch once. Generate the ID once per launch and reuse that ID and amount on retries.
     * CREDITED and ALREADY_CREDITED both mean this launch is settled. Overflow does not reserve an ID.
     * The receipts and balance are written together by the world's normal saved-data cycle.
     */
    public synchronized CreditResult creditLaunch(UUID launchId, long points) {
        Objects.requireNonNull(launchId, "launchId");
        requirePositive(points);
        Long previous = creditedLaunches.get(launchId);
        if (previous != null) {
            return previous == points ? CreditResult.ALREADY_CREDITED : CreditResult.CONFLICTING_AMOUNT;
        }
        if (!canCredit(points)) return CreditResult.OVERFLOW;
        creditedLaunches.put(launchId, points);
        balance += points;
        markDirty();
        return CreditResult.CREDITED;
    }

    private boolean canCredit(long points) {
        return points <= Long.MAX_VALUE - balance;
    }

    private static void requirePositive(long points) {
        if (points <= 0L) throw new IllegalArgumentException("Entanglement points must be positive");
    }

    @Override
    public synchronized void readFromNBT(NBTTagCompound tag) {
        balance = Math.max(0L, tag.getLong(BALANCE));
        creditedLaunches.clear();
        NBTTagList launches = tag.getTagList(LAUNCHES, NBT.TAG_COMPOUND);
        for (int i = 0; i < launches.tagCount(); i++) {
            NBTTagCompound launch = launches.getCompoundTagAt(i);
            if (!launch.hasKey(ID_MOST, NBT.TAG_LONG) || !launch.hasKey(ID_LEAST, NBT.TAG_LONG)
                || !launch.hasKey(POINTS, NBT.TAG_LONG)) {
                continue;
            }
            long points = launch.getLong(POINTS);
            if (points > 0L) {
                creditedLaunches.putIfAbsent(new UUID(launch.getLong(ID_MOST), launch.getLong(ID_LEAST)), points);
            }
        }
    }

    @Override
    public synchronized void writeToNBT(NBTTagCompound tag) {
        tag.setLong(BALANCE, balance);
        NBTTagList launches = new NBTTagList();
        for (Map.Entry<UUID, Long> entry : creditedLaunches.entrySet()) {
            NBTTagCompound launch = new NBTTagCompound();
            launch.setLong(
                ID_MOST,
                entry.getKey()
                    .getMostSignificantBits());
            launch.setLong(
                ID_LEAST,
                entry.getKey()
                    .getLeastSignificantBits());
            launch.setLong(POINTS, entry.getValue());
            launches.appendTag(launch);
        }
        tag.setTag(LAUNCHES, launches);
    }
}
