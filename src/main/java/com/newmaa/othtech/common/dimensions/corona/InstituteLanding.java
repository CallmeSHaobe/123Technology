package com.newmaa.othtech.common.dimensions.corona;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.Teleporter;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;

import com.newmaa.othtech.common.dimensions.corona.CoronaSavedData.Door;
import com.newmaa.othtech.common.dimensions.corona.CoronaSavedData.Site;
import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;
import com.newmaa.othtech.common.dimensions.solar.SolarOres;

/** One platform per institute. Only the arrival chunk needs to be explicitly requested for travel. */
final class InstituteLanding {

    private static final int FLOOR = CoronaSites.FLOOR;
    private static final int HALF = 32;
    // One chunk inside the reserved void, outside the 65x65 institute platform. No site, ore or field.
    static final int CREATIVE_X = CoronaSites.landing(0) + 408;
    static final int CREATIVE_Z = CoronaSites.landing(0) + 8;
    private static final String CREATIVE_RETURN = "othCoronaCreativeReturn";

    private InstituteLanding() {}

    static void onLoad(World world, Chunk chunk) {
        int x = chunk.xPosition << 4;
        int z = chunk.zPosition << 4;
        int cx = CoronaSites.landing(x);
        int cz = CoronaSites.landing(z);
        int dx = x - cx;
        int dz = z - cz;
        if (Math.abs(dx) > HALF || Math.abs(dz) > HALF) return;
        CoronaSavedData data = CoronaSavedData.get(world);
        Site site = data.sites.get(CoronaSites.idAt(cx, cz));
        if (site == null || !site.opened) return;
        int index = ((dz + HALF) / 16) * 5 + (dx + HALF) / 16;
        boolean first = !site.landing.get(index);
        if (first) {
            site.landing.set(index);
            data.markDirty();
            for (int u = x; u < x + 16 && u <= cx + HALF; u++) {
                for (int v = z; v < z + 16 && v <= cz + HALF; v++) {
                    int a = Math.abs(u - cx);
                    int b = Math.abs(v - cz);
                    boolean border = Math.max(a, b) == HALF || a == 0 || b == 0;
                    put(world, u, FLOOR, v, SolarCoreLoader.ROCK, border ? SolarCoreLoader.BRICKS_META : 0);
                }
            }
            if (dx == 0 && dz == 0) put(world, cx, FLOOR + 1, cz, CoronaLoader.GATE, CoronaLoader.RETURN_GATE);
        }
        if ((dx != -32 && dx != 16) || (dz != -32 && dz != 16)) return;
        int quadrant = (dx > 0 ? 1 : 0) | (dz > 0 ? 2 : 0);
        if (first) site.remaining[quadrant] = 100;
        if (site.remaining[quadrant] == 0) return;
        int left = placeOutcrop(world, x, z, cx, cz, site.remaining[quadrant]);
        if (left != site.remaining[quadrant]) {
            site.remaining[quadrant] = left;
            data.markDirty();
        }
    }

    // Keep the four original 8x8 ore formations. If another team built there, try unused cells of the
    // same chunk. Even a completely filled chunk keeps only the unpaid suffix for its next visit.
    private static int placeOutcrop(World world, int x, int z, int cx, int cz, int left) {
        int fallback = 0;
        int sx = Integer.signum(x - cx);
        int sz = Integer.signum(z - cz);
        while (left > 0) {
            int n = 100 - left;
            ItemStack ore = n < 64 ? SolarCoreLoader.solaronOre(1) : n < 96 ? SolarCoreLoader.crystalOre(1) : null;
            if (n < 96 && ore == null) break;
            int a = n < 96 ? 19 + (n & 7) : 21 + 3 * (n & 1);
            int b = n < 64 ? 19 + n / 8 : n < 96 ? 23 + (n - 64) / 8 : n < 98 ? 24 : 20;
            int h = n < 64 ? 1 : n == 96 || n == 97 ? 3 : 2;
            boolean placed = putOutcrop(world, cx + a * sx, FLOOR + h, cz + b * sz, n, ore);
            while (!placed && fallback < 8 * 256) {
                int cell = fallback++;
                int u = x + (cell & 15);
                int v = z + ((cell >> 4) & 15);
                int y = FLOOR + 1 + (cell >> 8);
                int dx = Math.abs(u - cx);
                int dz = Math.abs(v - cz);
                if (y <= FLOOR + 3 && dx >= 19 && dx <= 26 && dz >= 19 && dz <= 26) continue;
                placed = putOutcrop(world, u, y, v, n, ore);
            }
            if (!placed) break;
            left--;
        }
        return left;
    }

    private static boolean putOutcrop(World world, int x, int y, int z, int n, ItemStack ore) {
        if (ore != null) return world.getBlock(x, y, z) == Blocks.air && SolarOres.setNatural(world, x, y, z, ore);
        if (n < 98) return put(world, x, y, z, SolarCoreLoader.ROCK, SolarCoreLoader.MOTHER_ROCK_META);
        return put(world, x, y, z, SolarCoreLoader.LARGE_CLUSTER, 0);
    }

    private static boolean put(World world, int x, int y, int z, Block block, int meta) {
        return world.getBlock(x, y, z) == Blocks.air && world.setBlock(x, y, z, block, meta, 2);
    }

    private static WorldServer destination(int id) {
        if (!DimensionManager.isDimensionRegistered(id)) return null;
        WorldServer world = MinecraftServer.getServer()
            .worldServerForDimension(id);
        return world != null && world.provider.dimensionId == id ? world : null;
    }

    private static WorldServer solarDestination(EntityPlayerMP player) {
        WorldServer world = destination(SolarCoreLoader.id());
        // Never initialize an arrival platform in a different provider reusing the configured ID.
        if (SolarCoreLoader.isCore(world)) return world;
        CoronaLoader.say(player, "offline");
        return null;
    }

    static void enterCreative(EntityPlayerMP player, Door door) {
        WorldServer world = solarDestination(player);
        if (world == null) return;
        world.theChunkProviderServer.loadChunk(CREATIVE_X >> 4, CREATIVE_Z >> 4);
        if (put(world, CREATIVE_X, FLOOR + 1, CREATIVE_Z, CoronaLoader.GATE, CoronaLoader.RETURN_GATE)) {
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    put(
                        world,
                        CREATIVE_X + dx,
                        FLOOR,
                        CREATIVE_Z + dz,
                        SolarCoreLoader.ROCK,
                        SolarCoreLoader.BRICKS_META);
                }
            }
        }
        arrive(player, world, CREATIVE_X, CREATIVE_Z, door);
    }

    static void enter(EntityPlayerMP player, Site site) {
        WorldServer world = solarDestination(player);
        if (world == null) return;
        int x = CoronaSites.landing(site.plan.x());
        int z = CoronaSites.landing(site.plan.z());
        Chunk center = world.theChunkProviderServer.loadChunk(x >> 4, z >> 4);
        boolean opening = !site.opened;
        if (opening) {
            if (world.getBlock(x, FLOOR + 1, z) != Blocks.air) {
                CoronaLoader.say(player, "blocked");
                return;
            }
            site.opened = true;
            CoronaSavedData.get(world)
                .markDirty();
        }
        boolean retry = false;
        for (int left : site.remaining) if (left > 0) retry = true;
        if (opening || retry) {
            // Late activation is possible if another team has already travelled this far.
            for (int cx = (x >> 4) - 2; cx <= (x >> 4) + 2; cx++) {
                for (int cz = (z >> 4) - 2; cz <= (z >> 4) + 2; cz++) {
                    if (world.theChunkProviderServer.chunkExists(cx, cz))
                        onLoad(world, world.getChunkFromChunkCoords(cx, cz));
                }
            }
        }
        onLoad(world, center);
        // A removed endpoint can be repaired, never its resources.
        put(world, x, FLOOR + 1, z, CoronaLoader.GATE, CoronaLoader.RETURN_GATE);
        arrive(player, world, x, z, null);
    }

    private static void arrive(EntityPlayerMP player, WorldServer world, int x, int z, Door creativeDoor) {
        ChunkCoordinates safe = safeSpot(world, x + 2, FLOOR + 1, z + 2);
        if (safe == null || world.getBlock(x, FLOOR + 1, z) != CoronaLoader.GATE
            || world.getBlockMetadata(x, FLOOR + 1, z) != CoronaLoader.RETURN_GATE) {
            CoronaLoader.say(player, "blocked");
            return;
        }
        NBTTagCompound state = player.getEntityData();
        if (creativeDoor == null) {
            SolarCoreLoader.setGate(world, x, FLOOR + 1, z, true);
            state.removeTag(CREATIVE_RETURN);
        } else {
            // Testers share the platform, never each other's return address.
            state.setIntArray(
                CREATIVE_RETURN,
                new int[] { creativeDoor.dim(), creativeDoor.x(), creativeDoor.y(), creativeDoor.z() });
        }
        travel(player, world, safe);
        CoronaLoader.say(player, creativeDoor == null ? "arrival" : "creative_arrival", x, FLOOR + 1, z);
    }

    static void leave(EntityPlayerMP player, int x, int z) {
        Door door;
        if (x == CREATIVE_X && z == CREATIVE_Z) {
            int[] from = player.getEntityData()
                .getIntArray(CREATIVE_RETURN);
            if (from.length != 4) return;
            door = new Door(from[0], from[1], from[2], from[3]);
        } else {
            Site site = CoronaSavedData.get(player.worldObj).sites.get(CoronaSites.idAt(x, z));
            if (site == null || !site.opened || x != CoronaSites.landing(x) || z != CoronaSites.landing(z)) return;
            door = site.door;
        }
        WorldServer world = door == null ? null : destination(door.dim());
        ChunkCoordinates safe = null;
        if (world != null && !SolarCoreLoader.isCore(world)) {
            world.theChunkProviderServer.loadChunk(door.x() >> 4, door.z() >> 4);
            safe = safeSpot(world, door.x(), door.y() + 1, door.z());
        }
        if (safe == null) {
            world = destination(0);
            if (world == null) {
                CoronaLoader.say(player, "offline");
                return;
            }
            ChunkCoordinates spawn = world.getSpawnPoint();
            world.theChunkProviderServer.loadChunk(spawn.posX >> 4, spawn.posZ >> 4);
            safe = safeSpot(world, spawn.posX, world.getTopSolidOrLiquidBlock(spawn.posX, spawn.posZ), spawn.posZ);
            if (safe == null) safe = safeSpot(world, spawn.posX, spawn.posY, spawn.posZ);
            if (safe == null) {
                CoronaLoader.say(player, "blocked");
                return;
            }
            CoronaLoader.say(player, "fallback");
        }
        player.getEntityData()
            .removeTag(CREATIVE_RETURN);
        travel(player, world, safe);
    }

    private static ChunkCoordinates safeSpot(WorldServer world, int x, int y, int z) {
        for (int r = 0; r <= 6; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int u = x + dx;
                    int v = z + dz;
                    if (!world.theChunkProviderServer.chunkExists(u >> 4, v >> 4)) continue;
                    for (int h = 0; h <= 8; h++) {
                        int feet = y + ((h & 1) == 0 ? h / 2 : -(h + 1) / 2);
                        if (feet <= 0 || feet >= 255) continue;
                        if (world.isAirBlock(u, feet, v) && world.isAirBlock(u, feet + 1, v)
                            && world.getBlock(u, feet - 1, v)
                                .isSideSolid(world, u, feet - 1, v, ForgeDirection.UP))
                            return new ChunkCoordinates(u, feet, v);
                    }
                }
            }
        }
        return null;
    }

    private static void travel(EntityPlayerMP player, WorldServer world, ChunkCoordinates to) {
        double x = to.posX + .5;
        double y = to.posY;
        double z = to.posZ + .5;
        Teleporter direct = new Teleporter(world) {

            @Override
            public void placeInPortal(Entity entity, double oldX, double oldY, double oldZ, float yaw) {
                entity.setLocationAndAngles(x, y, z, yaw, 0);
            }
        };
        player.motionX = player.motionY = player.motionZ = 0;
        player.fallDistance = 0;
        player.timeUntilPortal = 20;
        // Forge skips placeInPortal when leaving the End. Set the destination before it registers
        // the new chunk watchers. Removal from the old world uses chunkCoord and managedPos.
        if (player.dimension == 1) player.setLocationAndAngles(x, y, z, player.rotationYaw, 0);
        MinecraftServer.getServer()
            .getConfigurationManager()
            .transferPlayerToDimension(player, world.provider.dimensionId, direct);
        // Forge 1.7.10 also skips entity insertion for departures from the End.
        player.playerNetServerHandler.setPlayerLocation(x, y, z, player.rotationYaw, 0);
        if (!world.playerEntities.contains(player)) world.spawnEntityInWorld(player);
        player.fallDistance = 0;
        player.velocityChanged = true;
    }
}
