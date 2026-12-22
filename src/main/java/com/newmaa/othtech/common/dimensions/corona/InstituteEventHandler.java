package com.newmaa.othtech.common.dimensions.corona;

import java.util.BitSet;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;

import com.newmaa.othtech.common.dimensions.corona.CoronaSavedData.Site;
import com.newmaa.othtech.common.dimensions.corona.CoronaSavedData.Work;
import com.newmaa.othtech.common.dimensions.ross123b.WorldProviderRoss123b;
import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public final class InstituteEventHandler {

    static final int END = 3600;
    private static final int WORK_LIMIT = 128;
    private static final long TIME_LIMIT_NS = 1_000_000L;

    static void activate(World world, Site site) {
        CoronaSavedData data = CoronaSavedData.get(world);
        data.relayRepairs.remove(site.plan.id());
        site.missingRelay = false;
        site.start = CoronaSavedData.now(world);
        data.markDirty();
        // Queue resident chunks only. Others resume on ChunkEvent.Load, including after restart.
        for (int i = 0; i < 224; i++) {
            if (world.getChunkProvider()
                .chunkExists(site.plan.chunkX(i), site.plan.chunkZ(i)) && InstituteTemplate.pending(site, i))
                data.queue.add(new Work(site.plan.id(), i));
        }
    }

    // Some block movers skip removedByPlayer. Only that player path issues a core and starts the
    // accident. An unclaimed tower with a missing relay must not advertise a usable destination.
    static void missingRelay(CoronaSavedData data, Site site) {
        if (site.retired || site.start >= 0) return;
        if (!site.missingRelay) {
            site.missingRelay = true;
            data.markDirty();
        }
        data.relayRepairs.add(site.plan.id());
    }

    private static boolean repairRelay(WorldServer world, CoronaSavedData data, Site site) {
        if (site == null || site.start >= 0 || site.retired) return true;
        int x = site.relayX();
        int y = CoronaSites.GROUND + 3;
        int z = site.relayZ();
        if (!world.theChunkProviderServer.chunkExists(x >> 4, z >> 4)) return true;
        if (world.getBlock(x, y, z) == Blocks.air) world.setBlock(x, y, z, CoronaLoader.GATE, CoronaLoader.RELAY, 2);
        if (!CoronaLoader.isRelay(world.getBlock(x, y, z), world.getBlockMetadata(x, y, z))) return false;
        site.missingRelay = false;
        data.markDirty();
        return true;
    }

    @SubscribeEvent
    public void onLoad(ChunkEvent.Load event) {
        if (event.world.isRemote) return;
        Chunk chunk = event.getChunk();
        if (SolarCoreLoader.isCore(event.world)) {
            InstituteLanding.onLoad(event.world, chunk);
            return;
        }
        if (!(event.world.provider instanceof WorldProviderRoss123b)) return;
        CoronaSavedData data = CoronaSavedData.get(event.world);
        long key = CoronaSites.idAt(chunk.xPosition << 4, chunk.zPosition << 4);
        Site site = data.sites.get(key);
        if (site == null || site.retired) return;
        if (site.start < 0) {
            if (chunk.xPosition == site.relayX() >> 4 && chunk.zPosition == site.relayZ() >> 4) {
                int x = site.relayX() & 15;
                int y = CoronaSites.GROUND + 3;
                int z = site.relayZ() & 15;
                if (site.missingRelay
                    || !CoronaLoader.isRelay(chunk.getBlock(x, y, z), chunk.getBlockMetadata(x, y, z))) {
                    missingRelay(data, site);
                }
            }
            return;
        }
        int slot = site.plan.slot(chunk.xPosition, chunk.zPosition);
        if (slot >= 0 && InstituteTemplate.pending(site, slot)) data.queue.add(new Work(key, slot));
    }

    @SubscribeEvent
    public void onUnload(WorldEvent.Unload event) {
        if (!event.world.isRemote && event.world.provider instanceof WorldProviderRoss123b) {
            CoronaSavedData data = CoronaSavedData.get(event.world);
            data.queue.clear();
            data.relayRepairs.clear();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void placed(BlockEvent.PlaceEvent event) {
        if (event.world.isRemote || !(event.world.provider instanceof WorldProviderRoss123b)) return;
        if (event instanceof BlockEvent.MultiPlaceEvent multi) {
            for (BlockSnapshot snapshot : multi.getReplacedBlockSnapshots()) {
                protect(event.world, snapshot.x, snapshot.y, snapshot.z);
            }
        } else protect(event.world, event.x, event.y, event.z);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void removed(BlockEvent.BreakEvent event) {
        if (!event.world.isRemote && event.world.provider instanceof WorldProviderRoss123b)
            protect(event.world, event.x, event.y, event.z);
    }

    private static void protect(World world, int x, int y, int z) {
        int height = y - CoronaSites.BASE;
        if (height < 0 || height >= 101) return;
        CoronaSavedData data = CoronaSavedData.get(world);
        Site site = data.sites.get(CoronaSites.idAt(x, z));
        if (site == null || site.retired) return;
        int slot = site.plan.slot(x >> 4, z >> 4);
        if (slot < 0 || !InstituteTemplate.pending(site, slot)) return;
        site.edits.computeIfAbsent(slot, ignored -> new BitSet())
            .set((x & 15) << 12 | (z & 15) << 8 | height);
        data.markDirty();
    }

    @SubscribeEvent
    public void tick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.world instanceof WorldServer world)
            || !(world.provider instanceof WorldProviderRoss123b)) return;
        CoronaSavedData data = CoronaSavedData.get(world);
        long now = CoronaSavedData.now(world);
        if (now % 20 == 0) {
            data.relayRepairs.removeIf(id -> repairRelay(world, data, data.sites.get(id)));
            for (Object entity : world.playerEntities) {
                if (entity instanceof EntityPlayerMP player) observe(player, data, now);
            }
        }
        if (!data.queue.isEmpty()) process(world, data, now);
    }

    private static void process(WorldServer world, CoronaSavedData data, long now) {
        long start = System.nanoTime();
        int budget = WORK_LIMIT;
        int remaining = data.queue.size();
        while (remaining-- > 0 && budget > 0) {
            var iterator = data.queue.iterator();
            Work work = iterator.next();
            iterator.remove();
            Site site = data.sites.get(work.id());
            int index = work.slot();
            int cx = site.plan.chunkX(index);
            int cz = site.plan.chunkZ(index);
            if (world.theChunkProviderServer.chunkExists(cx, cz)) {
                long age = site.age(now);
                if (InstituteTemplate.due(site, index, age)) {
                    Chunk chunk = world.getChunkFromChunkCoords(cx, cz);
                    // Round robin across loaded campuses. The global limit also covers skipped edits.
                    int quota = Math.min(budget, 16);
                    while (quota-- > 0 && InstituteTemplate.due(site, index, age)) {
                        InstituteTemplate.advance(world, chunk, site, index);
                        budget--;
                        if (System.nanoTime() - start >= TIME_LIMIT_NS) break;
                    }
                    data.markDirty();
                }
                if (InstituteTemplate.pending(site, index)) data.queue.add(work);
                else site.edits.remove(index);
            }
            if (System.nanoTime() - start >= TIME_LIMIT_NS) break;
        }
    }

    private static void observe(EntityPlayerMP player, CoronaSavedData data, long now) {
        long id = CoronaSites.idAt((int) Math.floor(player.posX), (int) Math.floor(player.posZ));
        Site site = data.sites.get(id);
        if (site == null || site.retired) return;
        int x = site.plan.x();
        int y = CoronaSites.GROUND + 4;
        int z = site.plan.z();
        double distanceSq = player.getDistanceSq(x + .5, y + .5, z + .5);
        if (distanceSq > 240 * 240) return;
        int age = (int) Math.min(END, site.age(now));
        CoronaSignalPacket.send(player, x, z, age);
        if (age < 300 || player.capabilities.isCreativeMode) return;
        double intensity = Math.min(1, (age - 300) / 2400D);
        double radius = 12 + intensity * 46;
        if (distanceSq >= radius * radius) return;
        double dose = intensity * (1 - Math.sqrt(distanceSq) / radius);
        if (dose > .02) player.attackEntityFrom(DamageSource.onFire, (float) (dose * 12));
        if (dose > .18) player.addPotionEffect(new PotionEffect(Potion.weakness.id, 80, 0));
        if (dose > .45) player.addPotionEffect(new PotionEffect(Potion.wither.id, 60, 0));
    }
}
