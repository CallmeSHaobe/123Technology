package com.newmaa.othtech.common.machine.single;

import static com.newmaa.othtech.common.machine.single.WarpTaintArea.RADIUS;
import static net.minecraft.world.ChunkCoordIntPair.chunkXZ2Int;

import java.util.BitSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.ChunkEvent;

import com.falsepattern.endlessids.mixin.helpers.ChunkBiomeHook;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import thaumcraft.common.lib.world.ThaumcraftWorldGenerator;

/** Pending biome changes survive the explosion, dimension unloads and server restarts. */
public final class WarpTaintSavedData extends WorldSavedData {

    private static final String KEY = "oth_warp_taint";
    private static final int CHUNKS_PER_TICK = 8;
    private final Map<Long, BitSet> pending = new HashMap<>();
    private final Set<Long> ready = new LinkedHashSet<>();

    public WarpTaintSavedData(String name) {
        super(name);
    }

    public static void register() {
        WarpTaintPacket.register();
        Events events = new Events();
        MinecraftForge.EVENT_BUS.register(events);
        FMLCommonHandler.instance()
            .bus()
            .register(events);
    }

    private static WarpTaintSavedData get(WorldServer world) {
        WarpTaintSavedData data = (WarpTaintSavedData) world.perWorldStorage.loadData(WarpTaintSavedData.class, KEY);
        if (data == null) {
            data = new WarpTaintSavedData(KEY);
            world.perWorldStorage.setData(KEY, data);
        }
        return data;
    }

    static void spread(WorldServer world, int x, int z) {
        WarpTaintSavedData data = get(world);
        // Process the blast site before the outer ring even when the whole disk is resident.
        data.ready.add(chunkXZ2Int(x >> 4, z >> 4));
        for (int cx = (x - RADIUS) >> 4; cx <= (x + RADIUS) >> 4; cx++) {
            for (int cz = (z - RADIUS) >> 4; cz <= (z + RADIUS) >> 4; cz++) {
                BitSet columns = WarpTaintArea.columns(x, z, cx, cz);
                if (columns.isEmpty()) continue;
                long key = chunkXZ2Int(cx, cz);
                BitSet previous = data.pending.putIfAbsent(key, columns);
                if (previous != null) previous.or(columns);
                if (world.theChunkProviderServer.chunkExists(cx, cz)) data.ready.add(key);
            }
        }
        data.markDirty();
    }

    public static final class Events {

        @SubscribeEvent
        public void onChunkLoad(ChunkEvent.Load event) {
            if (!(event.world instanceof WorldServer world)) return;
            WarpTaintSavedData data = get(world);
            if (data.pending.isEmpty()) return;
            Chunk chunk = event.getChunk();
            long key = chunkXZ2Int(chunk.xPosition, chunk.zPosition);
            if (data.pending.containsKey(key)) data.ready.add(key);
        }

        @SubscribeEvent
        public void onWorldTick(TickEvent.WorldTickEvent event) {
            if (event.phase == TickEvent.Phase.END && event.world instanceof WorldServer world) get(world).apply(world);
        }
    }

    private void apply(WorldServer world) {
        if (ready.isEmpty() || ThaumcraftWorldGenerator.biomeTaint == null) return;
        Iterator<Long> chunks = ready.iterator();
        for (int i = 0; i < CHUNKS_PER_TICK && chunks.hasNext(); i++) {
            long key = chunks.next();
            chunks.remove();
            // Fetch only a resident chunk. If it unloaded after being queued, its next Load event retries it.
            Chunk chunk = (Chunk) world.theChunkProviderServer.loadedChunkHashMap.getValueByKey(key);
            if (chunk == null || !chunk.isChunkLoaded) continue;
            BitSet columns = pending.get(key);
            if (columns == null) continue;
            if (!paint(chunk, columns)) {
                ready.add(key);
                break;
            }
            chunk.setChunkModified();
            WarpTaintPacket.send(world, chunk, columns);
            pending.remove(key);
            markDirty();
        }
    }

    static boolean paint(Chunk chunk, BitSet columns) {
        if (ThaumcraftWorldGenerator.biomeTaint == null) return false;
        int biome = ThaumcraftWorldGenerator.biomeTaint.biomeID;
        // EndlessIDs replaces the vanilla byte array. Never call getBiomeArray on a patched chunk.
        if (chunk instanceof ChunkBiomeHook hook) {
            short[] ids = hook.getBiomeShortArray();
            if (ids == null || ids.length != 256) return false;
            for (int i = columns.nextSetBit(0); i >= 0; i = columns.nextSetBit(i + 1)) ids[i] = (short) biome;
        } else {
            byte[] ids = chunk.getBiomeArray();
            for (int i = columns.nextSetBit(0); i >= 0; i = columns.nextSetBit(i + 1)) ids[i] = (byte) biome;
        }
        return true;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        pending.clear();
        ready.clear();
        NBTTagList list = tag.getTagList("chunks", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            byte[] bits = entry.getByteArray("columns");
            if (bits.length > 0 && bits.length <= 32) pending.put(entry.getLong("pos"), BitSet.valueOf(bits));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        pending.forEach((pos, columns) -> {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong("pos", pos);
            entry.setByteArray("columns", columns.toByteArray());
            list.appendTag(entry);
        });
        tag.setTag("chunks", list);
    }
}
