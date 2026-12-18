package com.newmaa.othtech.common.dimensions.dogma;

import static com.newmaa.othtech.common.dimensions.RegisterDimensions.GEOFRONT_ID;
import static com.newmaa.othtech.common.dimensions.dogma.RegisterCentralDogma.ID;
import static com.newmaa.othtech.common.dimensions.dogma.RegisterCentralDogma.ROSS;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraft.world.Teleporter;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import com.newmaa.othtech.common.dimensions.geofront.WorldProviderGeoFront;
import com.newmaa.othtech.common.dimensions.ross123b.WorldProviderRoss123b;

/** Shared server-only checks. Never build a portal or repair player-modified landings. */
public final class PassageTravel {

    private PassageTravel() {}

    static boolean owns(World world, int id) {
        return world != null && !world.isRemote && world.provider.dimensionId == id && matches(world.provider, id);
    }

    private static boolean matches(WorldProvider provider, int id) {
        if (id == ROSS) return provider instanceof WorldProviderRoss123b;
        if (id == GEOFRONT_ID) return provider instanceof WorldProviderGeoFront;
        return id == ID && provider instanceof WorldProviderCentralDogma;
    }

    private static boolean registered(int id) {
        return DimensionManager.isDimensionRegistered(id) && (id == ROSS || DimensionManager.getProviderType(id) == id);
    }

    public static WorldServer destination(EntityPlayerMP player, int id, String prefix) {
        if (!registered(id) || !registered(player.dimension)) {
            tell(player, prefix + "unavailable");
            return null;
        }
        if (DimensionManager.getWorld(id) == null) {
            // Equal numeric provider IDs are not proof that this mod registered the provider class.
            if (!matches(DimensionManager.createProviderFor(id), id)) {
                tell(player, prefix + "conflict");
                return null;
            }
            DimensionManager.initDimension(id);
        }
        WorldServer target = DimensionManager.getWorld(id);
        if (!owns(target, id)) {
            tell(player, prefix + "conflict");
            return null;
        }
        return target;
    }

    public static void transfer(MinecraftServer server, EntityPlayerMP player, WorldServer target, double x, double y,
        double z) {
        server.getConfigurationManager()
            .transferPlayerToDimension(player, target.provider.dimensionId, new Landing(target, x, y, z));
    }

    public static void load(World world, int minX, int maxX, int minZ, int maxZ) {
        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                world.getChunkProvider()
                    .loadChunk(cx, cz);
            }
        }
    }

    // No template or material matching: only the blocks occupied by the arriving player matter.
    public static boolean safe(World world, EntityPlayerMP player, double x, double y, double z, int floor) {
        AxisAlignedBB box = player.boundingBox.getOffsetBoundingBox(x - player.posX, y - player.posY, z - player.posZ);
        int minX = MathHelper.floor_double(box.minX), minZ = MathHelper.floor_double(box.minZ);
        load(world, minX, MathHelper.floor_double(box.maxX), minZ, MathHelper.floor_double(box.maxZ));
        for (int bx = minX; bx < box.maxX; bx++) {
            for (int bz = minZ; bz < box.maxZ; bz++) {
                Block support = world.getBlock(bx, floor, bz);
                if (!World.doesBlockHaveSolidTopSurface(world, bx, floor, bz) || support == Blocks.cactus
                    || support.getMaterial()
                        .isLiquid())
                    return false;
                for (int by = floor + 1; by < box.maxY; by++) {
                    if (world.getBlock(bx, by, bz)
                        .getMaterial()
                        .isLiquid()) return false;
                }
            }
        }
        return world.checkNoEntityCollision(box, player) && world.getCollidingBoundingBoxes(player, box)
            .isEmpty();
    }

    public static void tell(EntityPlayerMP player, String key) {
        player.addChatMessage(new ChatComponentTranslation(key));
    }

    private static final class Landing extends Teleporter {

        private final double x, y, z;

        Landing(WorldServer target, double x, double y, double z) {
            super(target);
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public void placeInPortal(Entity entity, double oldX, double oldY, double oldZ, float yaw) {
            entity.motionX = entity.motionY = entity.motionZ = 0;
            entity.fallDistance = 0;
            entity.setPositionAndRotation(x, y, z, yaw, entity.rotationPitch);
        }
    }
}
