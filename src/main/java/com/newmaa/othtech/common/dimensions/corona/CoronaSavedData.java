package com.newmaa.othtech.common.dimensions.corona;

import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.Constants.NBT;

/** Shared by Ross, Solar Core and the dimension where the entrance currently stands. */
public final class CoronaSavedData extends WorldSavedData {

    private static final String KEY = "oth_corona_sites_v1";
    final Map<Long, Site> sites = new HashMap<>();
    final Map<Long, CoronaSites.Plan> plans = new HashMap<>();
    final Map<Door, Site> doors = new HashMap<>();
    final Set<Work> queue = new LinkedHashSet<>();
    final Set<Long> relayRepairs = new LinkedHashSet<>();

    public CoronaSavedData(String name) {
        super(name);
    }

    static CoronaSavedData get(World world) {
        if (world.isRemote) throw new IllegalArgumentException("Server-side ledger");
        var storage = world.mapStorage;
        CoronaSavedData data = (CoronaSavedData) storage.loadData(CoronaSavedData.class, KEY);
        if (data == null) {
            data = new CoronaSavedData(KEY);
            storage.setData(KEY, data);
        }
        return data;
    }

    static long now(World world) {
        World primary = DimensionManager.getWorld(0);
        return (primary == null ? world : primary).getTotalWorldTime();
    }

    /** The return anchor survives disconnection. Its field follows the entrance in the shared world ledger. */
    public static boolean powersAnchor(World world, int x, int y, int z) {
        if (y != CoronaSites.FLOOR + 1 || x != CoronaSites.landing(x) || z != CoronaSites.landing(z)) return false;
        Site site = get(world).sites.get(CoronaSites.idAt(x, z));
        return site != null && site.opened && site.linked;
    }

    static final class Door {

        private final int dim;
        private final int x;
        private final int y;
        private final int z;

        Door(int dim, int x, int y, int z) {
            this.dim = dim;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        int dim() {
            return dim;
        }

        int x() {
            return x;
        }

        int y() {
            return y;
        }

        int z() {
            return z;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Door door && dim == door.dim && x == door.x && y == door.y && z == door.z;
        }

        @Override
        public int hashCode() {
            return ((dim * 31 + x) * 31 + y) * 31 + z;
        }

        static Door at(World world, int x, int y, int z) {
            return new Door(world.provider.dimensionId, x, y, z);
        }
    }

    static final class Work {

        private final long id;
        private final int slot;

        Work(long id, int slot) {
            this.id = id;
            this.slot = slot;
        }

        long id() {
            return id;
        }

        int slot() {
            return slot;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Work work && id == work.id && slot == work.slot;
        }

        @Override
        public int hashCode() {
            return Long.hashCode(id) * 31 + slot;
        }
    }

    static final class Site {

        final CoronaSites.Plan plan;
        final int[] cursor = new int[224];
        final Map<Integer, BitSet> edits = new HashMap<>();
        final BitSet landing = new BitSet(25);
        // Only partially obstructed outcrops have a balance. Old completed platforms have no balance.
        final int[] remaining = new int[4];
        // Each saved cursor indexes the ordered changes of the original site template.
        boolean splitStairs = true;
        boolean retired;
        long start = -1;
        Door door;
        boolean linked;
        boolean opened;
        boolean recoverableDoor;
        boolean missingRelay;

        Site(CoronaSites.Plan plan) {
            this.plan = plan;
        }

        long age(long now) {
            return start < 0 ? -1 : Math.max(0L, now - start);
        }

        boolean available() {
            return !retired && !missingRelay && start < 0;
        }

        int relayX() {
            return plan.x() - 5;
        }

        int relayZ() {
            return plan.z() + 33;
        }

        boolean isRelay(int x, int y, int z) {
            return x == relayX() && y == CoronaSites.GROUND + 3 && z == relayZ();
        }

        NBTTagCompound save() {
            NBTTagCompound t = new NBTTagCompound();
            t.setInteger("X", plan.x());
            t.setInteger("Z", plan.z());
            t.setBoolean("Retired", retired);
            t.setLong("Start", start);
            t.setBoolean("SplitStairs", splitStairs);
            t.setIntArray("Cursor", cursor.clone());
            NBTTagList modified = new NBTTagList();
            edits.forEach((index, bits) -> {
                NBTTagCompound chunk = new NBTTagCompound();
                chunk.setInteger("Slot", index);
                chunk.setByteArray("Edits", bits.toByteArray());
                modified.appendTag(chunk);
            });
            t.setTag("Protected", modified);
            t.setByteArray("Platform", landing.toByteArray());
            t.setIntArray("RemainingOre", remaining.clone());
            t.setBoolean("Opened", opened);
            if (missingRelay) t.setBoolean("MissingRelay", true);
            if (door != null) {
                t.setBoolean("Linked", linked);
                if (recoverableDoor) t.setBoolean("RecoverableDoor", true);
                t.setInteger("Dimension", door.dim);
                t.setInteger("DoorX", door.x);
                t.setInteger("DoorY", door.y);
                t.setInteger("DoorZ", door.z);
            }
            return t;
        }

        static Site load(NBTTagCompound t) {
            Site site = new Site(new CoronaSites.Plan(t.getInteger("X"), t.getInteger("Z")));
            site.retired = t.getBoolean("Retired");
            site.start = t.getLong("Start");
            site.splitStairs = t.getBoolean("SplitStairs");
            int[] cursor = t.getIntArray("Cursor");
            System.arraycopy(cursor, 0, site.cursor, 0, Math.min(cursor.length, site.cursor.length));
            NBTTagList list = t.getTagList("Protected", NBT.TAG_COMPOUND);
            for (int n = 0; n < list.tagCount(); n++) {
                NBTTagCompound c = list.getCompoundTagAt(n);
                site.edits.put(c.getInteger("Slot"), BitSet.valueOf(c.getByteArray("Edits")));
            }
            site.landing.or(BitSet.valueOf(t.getByteArray("Platform")));
            int[] remaining = t.getIntArray("RemainingOre");
            for (int i = 0; i < Math.min(remaining.length, site.remaining.length); i++)
                site.remaining[i] = Math.max(0, Math.min(100, remaining[i]));
            site.opened = t.getBoolean("Opened");
            site.missingRelay = t.getBoolean("MissingRelay");
            if (t.hasKey("Dimension")) {
                site.door = new Door(
                    t.getInteger("Dimension"),
                    t.getInteger("DoorX"),
                    t.getInteger("DoorY"),
                    t.getInteger("DoorZ"));
                site.linked = t.getBoolean("Linked");
                site.recoverableDoor = !site.linked && t.getBoolean("RecoverableDoor");
            }
            return site;
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        sites.clear();
        doors.clear();
        plans.clear();
        queue.clear();
        relayRepairs.clear();
        NBTTagList list = nbt.getTagList("Sites", NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            Site site = Site.load(list.getCompoundTagAt(i));
            sites.put(site.plan.id(), site);
            if ((site.linked || site.recoverableDoor) && site.door != null) doors.put(site.door, site);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        NBTTagList list = new NBTTagList();
        for (Site site : sites.values()) list.appendTag(site.save());
        nbt.setTag("Sites", list);
    }
}
