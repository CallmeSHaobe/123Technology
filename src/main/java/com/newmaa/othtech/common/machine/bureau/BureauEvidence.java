package com.newmaa.othtech.common.machine.bureau;

import static net.minecraft.world.ChunkCoordIntPair.chunkXZ2Int;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;

import net.minecraft.world.ChunkPosition;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.ChunkProviderServer;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicGenerator;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.metatileentity.implementations.MTEHatchMuffler;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.common.tileentities.boilers.MTEBoiler;
import gregtech.common.tileentities.machines.multi.MTEBrickedBlastFurnace;

/** Transient, server-thread only. An unloaded/replaced chunk cannot pass evidence on to its successor. */
public final class BureauEvidence {

    private static final Map<Chunk, BureauEmissions<IMetaTileEntity>> EMISSIONS = new WeakHashMap<>();

    private BureauEvidence() {}

    /** Called after GT has actually increased pollution. A direct emitter is its own outlet. */
    public static void record(IMetaTileEntity machine, IMetaTileEntity outlet) {
        if (!productionMachine(machine) || outlet == null) return;
        IGregTechTileEntity source = machine.getBaseMetaTileEntity();
        IGregTechTileEntity port = outlet.getBaseMetaTileEntity();
        if (source == null || port == null || !(port.getWorld() instanceof WorldServer)) return;
        WorldServer world = (WorldServer) port.getWorld();
        if (source.getWorld() != world || source.getMetaTileEntity() != machine || port.getMetaTileEntity() != outlet) {
            return;
        }
        Chunk chunk = loaded(world.theChunkProviderServer, port.getXCoord() >> 4, port.getZCoord() >> 4);
        if (chunk != null) {
            EMISSIONS.computeIfAbsent(chunk, key -> new BureauEmissions<>(BureauEvidence::position))
                .record(machine, outlet, world.getTotalWorldTime());
        }
    }

    public static Snapshot inspect(IGregTechTileEntity bureau, int tier) {
        Snapshot snapshot = new Snapshot(bureau, tier);
        if (EMISSIONS.isEmpty()) return snapshot;
        snapshot.visitChunks(chunk -> {
            BureauEmissions<IMetaTileEntity> log = EMISSIONS.get(chunk);
            if (log != null) log.collect(snapshot.tick, snapshot::include);
        });
        return snapshot;
    }

    /** 0 disabled, 1 work permitted, 2 unavailable, 3 missing or wrong machine. Never load a chunk for a review. */
    public static int check(IGregTechTileEntity bureau, BureauTarget target) {
        if (!(bureau.getWorld() instanceof WorldServer world)) return 2;
        Chunk chunk = loaded(world.theChunkProviderServer, target.x >> 4, target.z >> 4);
        if (chunk == null) return 2;
        Object value = chunk.chunkTileEntityMap.get(new ChunkPosition(target.x & 15, target.y, target.z & 15));
        if (!(value instanceof IGregTechTileEntity tile) || tile.getMetaTileID() != target.meta) return 3;
        if (tile.getWorld() != world || tile.getXCoord() != target.x
            || tile.getYCoord() != target.y
            || tile.getZCoord() != target.z
            || !tile.canAccessData()) return 2;
        IMetaTileEntity meta = tile.getMetaTileEntity();
        if (!productionMachine(meta) || meta.getBaseMetaTileEntity() != tile) return 3;
        // The current batch may finish after shutdown. An idle machine can still be permitted to start another.
        return tile.isAllowedToWork() ? 1 : 0;
    }

    private static ChunkPosition position(IMetaTileEntity meta) {
        IGregTechTileEntity tile = meta.getBaseMetaTileEntity();
        return tile == null ? null : new ChunkPosition(tile.getXCoord(), tile.getYCoord(), tile.getZCoord());
    }

    private static boolean productionMachine(IMetaTileEntity meta) {
        // Exclude hatches, cables, covers, storage, transformers and other non-producing GT parts.
        return meta instanceof MTEMultiBlockBase || meta instanceof MTEBasicMachine
            || meta instanceof MTEBasicGenerator
            || meta instanceof MTEBoiler
            || meta instanceof MTEBrickedBlastFurnace;
    }

    private static Chunk loaded(ChunkProviderServer provider, int x, int z) {
        Chunk chunk = (Chunk) provider.loadedChunkHashMap.getValueByKey(chunkXZ2Int(x, z));
        return chunk != null && chunk.isChunkLoaded ? chunk : null;
    }

    /** Inspect the smaller of the district and the server's loaded set without requesting a chunk. */
    static void visitLoaded(ChunkProviderServer provider, int x, int z, int tier, Consumer<Chunk> visit) {
        int span = BureauDistrict.span(tier);
        List<Chunk> chunks = provider.loadedChunks;
        if (chunks.size() < span * span && chunks.size() == provider.loadedChunkHashMap.getNumHashElements()) {
            for (Chunk chunk : chunks) {
                if (BureauDistrict.contains(tier, chunk.xPosition - x, chunk.zPosition - z)
                    && loaded(provider, chunk.xPosition, chunk.zPosition) == chunk) visit.accept(chunk);
            }
            return;
        }
        int radius = BureauDistrict.radius(tier);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                Chunk chunk = loaded(provider, x + dx, z + dz);
                if (chunk != null) visit.accept(chunk);
            }
        }
    }

    /** A single-tick list. Capture it before shutting anything down, since shutdown can change active flags. */
    public static final class Snapshot {

        private final IGregTechTileEntity bureau;
        private final WorldServer world;
        private final int tier;
        private final long tick;
        private final Map<IMetaTileEntity, IGregTechTileEntity> machines = new LinkedHashMap<>();
        private final Map<IMetaTileEntity, IGregTechTileEntity> ports = new LinkedHashMap<>();

        private Snapshot(IGregTechTileEntity bureau, int tier) {
            this.bureau = bureau;
            this.tier = tier;
            world = bureau.getWorld() instanceof WorldServer ? (WorldServer) bureau.getWorld() : null;
            tick = world == null ? 0 : world.getTotalWorldTime();
        }

        int tier() {
            return tier;
        }

        public int machineCount() {
            return machines.size();
        }

        public List<IGregTechTileEntity> mufflers() {
            if (world == null || world.getTotalWorldTime() != tick) return Collections.emptyList();
            // Recheck the original hatch and its host tile, but not the active flag after a shutdown.
            List<IGregTechTileEntity> result = new ArrayList<>(ports.size());
            ports.forEach((meta, tile) -> { if (current(meta, tile)) result.add(tile); });
            return Collections.unmodifiableList(result);
        }

        private void visitChunks(Consumer<Chunk> visit) {
            if (world == null || world.getTotalWorldTime() != tick) return;
            visitLoaded(world.theChunkProviderServer, bureau.getXCoord() >> 4, bureau.getZCoord() >> 4, tier, visit);
        }

        private boolean current(IMetaTileEntity meta, IGregTechTileEntity tile) {
            if (tile == null || tile.getWorld() != world
                || !tile.canAccessData()
                || tile.getMetaTileEntity() != meta
                || meta.getBaseMetaTileEntity() != tile) return false;
            int x = tile.getXCoord(), z = tile.getZCoord();
            Chunk chunk = loaded(world.theChunkProviderServer, x >> 4, z >> 4);
            return chunk != null
                && chunk.chunkTileEntityMap.get(new ChunkPosition(x & 15, tile.getYCoord(), z & 15)) == tile;
        }

        private boolean running(IMetaTileEntity meta, IGregTechTileEntity tile) {
            if (!productionMachine(meta) || tile == bureau
                || bureau.getMetaTileEntity() == null
                || bureau.getMetaTileEntity()
                    .getClass()
                    .isInstance(meta)
                || !current(meta, tile)
                || !tile.isActive()) return false;
            if (meta instanceof MTEMultiBlockBase) return ((MTEMultiBlockBase) meta).mMachine;
            return !(meta instanceof MTEBrickedBlastFurnace) || ((MTEBrickedBlastFurnace) meta).mMachine;
        }

        private void include(IMetaTileEntity machine, IMetaTileEntity outlet) {
            IGregTechTileEntity controller = machine.getBaseMetaTileEntity();
            if (!running(machine, controller)) return;
            if (outlet != machine) {
                if (!(outlet instanceof MTEHatchMuffler) || !(machine instanceof MTEMultiBlockBase)
                    || !((MTEMultiBlockBase) machine).mMufflerHatches.contains(outlet)) return;
                IGregTechTileEntity port = outlet.getBaseMetaTileEntity();
                if (!current(outlet, port)) return;
                ports.put(outlet, port);
            }
            machines.put(machine, controller);
        }

        /** Only recent emitters. Disable the next recipe without aborting or consuming the current batch. */
        public int halt() {
            return disable(machines);
        }

        private void collectLocalProducers(Map<IMetaTileEntity, IGregTechTileEntity> district) {
            visitChunks(chunk -> {
                for (Object value : chunk.chunkTileEntityMap.values()) {
                    if (!(value instanceof IGregTechTileEntity)) continue;
                    IGregTechTileEntity tile = (IGregTechTileEntity) value;
                    IMetaTileEntity meta = tile.getMetaTileEntity();
                    if (running(meta, tile)) district.put(meta, tile);
                }
            });
        }

        /** Notices name local controllers only. A recent outlet in the district gives its controller priority. */
        public List<BureauTarget> candidates() {
            Map<IMetaTileEntity, IGregTechTileEntity> local = new LinkedHashMap<>();
            collectLocalProducers(local);
            List<BureauTarget> emitters = new ArrayList<>();
            List<BureauTarget> others = new ArrayList<>();
            local.forEach((meta, tile) -> {
                if (!tile.isAllowedToWork()) return;
                List<BureauTarget> group = machines.containsKey(meta) ? emitters : others;
                group.add(new BureauTarget(tile.getXCoord(), tile.getYCoord(), tile.getZCoord(), tile.getMetaTileID()));
            });
            Collections.shuffle(emitters);
            Collections.shuffle(others);
            emitters.addAll(others);
            return emitters;
        }

        /** Special inspection also trips running local producers, but never adds extra demolition targets. */
        public int shutdownDistrict() {
            Map<IMetaTileEntity, IGregTechTileEntity> district = new LinkedHashMap<>(machines);
            collectLocalProducers(district);
            return disable(district);
        }

        private int disable(Map<IMetaTileEntity, IGregTechTileEntity> targets) {
            if (world == null || world.getTotalWorldTime() != tick) return 0;
            int count = 0;
            for (Map.Entry<IMetaTileEntity, IGregTechTileEntity> target : targets.entrySet()) {
                IGregTechTileEntity tile = target.getValue();
                if (!current(target.getKey(), tile) || !tile.isAllowedToWork()) continue;
                tile.disableWorking();
                count++;
            }
            return count;
        }
    }
}
