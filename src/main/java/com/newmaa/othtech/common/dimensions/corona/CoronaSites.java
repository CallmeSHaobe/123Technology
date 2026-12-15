package com.newmaa.othtech.common.dimensions.corona;

import java.io.File;
import java.util.Comparator;
import java.util.HashMap;
import java.util.PriorityQueue;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;

import com.newmaa.othtech.common.dimensions.corona.CoronaSavedData.Site;
import com.newmaa.othtech.common.dimensions.ross123b.WorldProviderRoss123b;
import com.newmaa.othtech.common.dimensions.structure.ross123b.RossCity;

/** Region arithmetic uses floor division, also west and north of the origin. */
public final class CoronaSites {

    static final int REGION = 8192;
    static final int GROUND = 70;
    static final int BASE = GROUND - 44;
    static final int FLOOR = 96;
    private static final int LIMIT = 29_998_000;

    private CoronaSites() {}

    static long idAt(int x, int z) {
        return key(Math.floorDiv(x, REGION), Math.floorDiv(z, REGION));
    }

    private static long key(int rx, int rz) {
        return ((long) rx << 32) | (rz & 0xffffffffL);
    }

    public static int landing(int coordinate) {
        return Math.floorDiv(coordinate, REGION) * REGION + REGION / 2;
    }

    /** Reserve overhead clearance for the separate creative test platform as well. */
    public static boolean nearCreativeLanding(int x, int z, int reach) {
        return Math.abs(x - InstituteLanding.CREATIVE_X) <= reach + 6
            && Math.abs(z - InstituteLanding.CREATIVE_Z) <= reach + 6;
    }

    /** The stillness biome and starter resources stay independent of the new scenery layer. */
    public static boolean reserved(int x, int z) {
        int dx = x - landing(x);
        int dz = z - landing(z);
        return dx * dx + dz * dz <= 512 * 512;
    }

    static final class Plan {

        private final int x;
        private final int z;

        Plan(int x, int z) {
            this.x = x;
            this.z = z;
        }

        int x() {
            return x;
        }

        int z() {
            return z;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Plan plan && x == plan.x && z == plan.z;
        }

        @Override
        public int hashCode() {
            return x * 31 + z;
        }

        long id() {
            return idAt(x, z);
        }

        int towerX() {
            return x - 105;
        }

        int towerZ() {
            return z - 44;
        }

        int slot(int cx, int cz) {
            int u = cx - (x >> 4) + 8;
            int v = cz - (z >> 4) + 7;
            return u >= 0 && u < 16 && v >= 0 && v < 14 ? v * 16 + u : -1;
        }

        int chunkX(int slot) {
            return (x >> 4) + slot % 16 - 8;
        }

        int chunkZ(int slot) {
            return (z >> 4) + slot / 16 - 7;
        }

        long distance(int px, int pz) {
            long dx = px - towerX();
            long dz = pz - towerZ();
            return dx * dx + dz * dz;
        }
    }

    private static final class Choice implements Comparable<Choice> {

        private final Plan plan;
        private final int score;

        Choice(Plan plan, int score) {
            this.plan = plan;
            this.score = score;
        }

        @Override
        public int compareTo(Choice other) {
            int order = Integer.compare(score, other.score);
            if (order == 0) order = Integer.compare(plan.x(), other.plan.x());
            return order == 0 ? Integer.compare(plan.z(), other.plan.z()) : order;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Choice choice && score == choice.score && plan.equals(choice.plan);
        }

        @Override
        public int hashCode() {
            return score * 31 + plan.hashCode();
        }
    }

    private static Plan candidate(long seed, int rx, int rz, WorldServer checkExisting) {
        Random rand = new Random(seed ^ 0x776969434f524f4eL ^ rx * 341873128712L ^ rz * 132897987541L);
        var choices = new PriorityQueue<Choice>();
        for (int i = 0; i < 48; i++) {
            // A 22-chunk margin minus the campus half-width leaves at least 14 chunks
            // to the region axes. NERV at the origin occupies only chunks -13 through 12.
            int cx = rx * 512 + 22 + rand.nextInt(468);
            int cz = rz * 512 + 22 + rand.nextInt(468);
            // Even a fallback must not replace a paired lift site. Persisted sites still take precedence.
            if (RossCity.overlapsDowntown(cx, cz)) continue;
            int score = 0;
            for (int x = -128; x <= 128; x += 128) {
                for (int z = -112; z <= 112; z += 112) {
                    int y = RossCity.instituteSurface(seed, cx * 16 + x, cz * 16 + z);
                    score = Math.max(score, Math.abs(GROUND - y));
                }
            }
            choices.add(new Choice(new Plan(cx * 16, cz * 16), score));
        }
        Plan fallback = null;
        while (!choices.isEmpty()) {
            Plan p = choices.remove().plan;
            if (checkExisting != null && occupied(checkExisting, p)) continue;
            if (fallback == null) fallback = p;
            if (RossCity.allowsInstitute(seed, p.x() >> 4, p.z() >> 4)) return p;
        }
        return fallback;
    }

    private static Plan plan(CoronaSavedData data, long seed, int rx, int rz) {
        long id = key(rx, rz);
        Site site = data.sites.get(id);
        if (site != null) return site.plan;
        if (data.plans.size() > 512) data.plans.clear();
        if (!data.plans.containsKey(id)) data.plans.put(id, candidate(seed, rx, rz, null));
        return data.plans.get(id);
    }

    // Legacy terrain is never retrofitted. Probe only existing Anvil headers, never load a chunk.
    private static boolean occupied(WorldServer world, Plan plan) {
        var provider = world.theChunkProviderServer;
        var regions = new HashMap<Long, Boolean>();
        for (int index = 0; index < 224; index++) {
            int x = plan.chunkX(index);
            int z = plan.chunkZ(index);
            if (provider.chunkExists(x, z)) return true;
            if (provider.currentChunkLoader instanceof AnvilChunkLoader loader && regions.computeIfAbsent(
                key(x >> 5, z >> 5),
                ignored -> new File(loader.chunkSaveLocation, "region/r." + (x >> 5) + "." + (z >> 5) + ".mca")
                    .isFile())
                && loader.chunkExists(world, x, z)) return true;
        }
        return false;
    }

    private static Site reserve(CoronaSavedData data, WorldServer world, Plan plan) {
        // Legacy terrain can cover part of the best campus. Try the rest of this same region
        // before retiring it. The locator and generator must commit to the very same alternate.
        Plan chosen = occupied(world, plan)
            ? candidate(world.getSeed(), Math.floorDiv(plan.x(), REGION), Math.floorDiv(plan.z(), REGION), world)
            : plan;
        Site site = new Site(chosen == null ? plan : chosen);
        site.retired = chosen == null;
        data.sites.put(plan.id(), site);
        data.markDirty();
        return site;
    }

    public static boolean stamp(World world, Block[] blocks, byte[] metadata, int chunkX, int chunkZ) {
        if (!(world instanceof WorldServer server) || world.isRemote) return false;
        CoronaSavedData data = CoronaSavedData.get(world);
        Plan plan = plan(data, world.getSeed(), Math.floorDiv(chunkX, 512), Math.floorDiv(chunkZ, 512));
        if (plan == null) return false;
        int slot = plan.slot(chunkX, chunkZ);
        if (slot < 0) return false;
        Site site = data.sites.get(plan.id());
        if (site == null) site = reserve(data, server, plan);
        if (site.retired) return false;
        slot = site.plan.slot(chunkX, chunkZ);
        if (slot < 0) return false;
        InstituteTemplate.stamp(blocks, metadata, site, slot, site.age(CoronaSavedData.now(world)));
        data.markDirty();
        return true;
    }

    static void locate(WorldServer world, EntityPlayer player, ItemStack item) {
        if (!(world.provider instanceof WorldProviderRoss123b)) {
            CoronaLoader.say(player, "ross_only");
            return;
        }
        int x = MathHelper.floor_double(player.posX);
        int z = MathHelper.floor_double(player.posZ);
        CoronaSavedData data = CoronaSavedData.get(world);
        NBTTagCompound tag = item.hasTagCompound() ? item.getTagCompound() : new NBTTagCompound();
        boolean next = player.isSneaking() && tag.hasKey("LastTower");
        Site previous = next ? data.sites.get(tag.getLong("LastTower")) : null;
        Plan after = previous != null && previous.available() ? previous.plan : null;
        Plan tower = nearestAfter(world, data, x, z, after);
        if (tower == null && after != null) tower = nearestAfter(world, data, x, z, null);
        if (tower == null) {
            CoronaLoader.say(player, "no_signal");
            return;
        }
        tag.setLong("LastTower", tower.id());
        tag.setInteger("SignalX", tower.towerX());
        tag.setInteger("SignalZ", tower.towerZ());
        item.setTagCompound(tag);
        player.inventory.markDirty();
        CoronaLoader.say(player, "signal", tower.towerX(), tower.towerZ(), (int) Math.sqrt(tower.distance(x, z)));
    }

    private static Plan nearestAfter(WorldServer world, CoronaSavedData data, int x, int z, Plan after) {
        int rx = Math.floorDiv(x, REGION);
        int rz = Math.floorDiv(z, REGION);
        Comparator<Plan> order = Comparator.comparingLong((Plan p) -> p.distance(x, z))
            .thenComparingLong(Plan::id);
        var candidates = new PriorityQueue<>(order);
        for (int radius = 0; radius <= 8; radius++) {
            for (int a = -radius; a <= radius; a++) {
                for (int b = -radius; b <= radius; b++) {
                    if (Math.max(Math.abs(a), Math.abs(b)) != radius) continue;
                    if (Math.abs((rx + a) * REGION + REGION / 2) > LIMIT
                        || Math.abs((rz + b) * REGION + REGION / 2) > LIMIT) continue;
                    Plan plan = plan(data, world.getSeed(), rx + a, rz + b);
                    if (plan == null) continue;
                    Site site = data.sites.get(plan.id());
                    if (site == null || site.available()) candidates.add(plan);
                }
            }
            long bound = (long) radius * REGION;
            while (!candidates.isEmpty() && (radius == 8 || candidates.peek()
                .distance(x, z) < bound * bound)) {
                Plan plan = candidates.remove();
                // Skip the whole prefix before reserving anything, including after a legacy site moves.
                if (after != null && order.compare(plan, after) <= 0) continue;
                Site known = data.sites.get(plan.id());
                if (known == null) known = reserve(data, world, plan);
                if (!known.available()) continue;
                if (!known.plan.equals(plan)) {
                    candidates.add(known.plan);
                    continue;
                }
                return plan;
            }
        }
        return null;
    }
}
