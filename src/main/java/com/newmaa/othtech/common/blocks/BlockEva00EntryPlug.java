package com.newmaa.othtech.common.blocks;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.blocks.te.OTEEva00EntryPlug;
import com.newmaa.othtech.common.entity.EntityAyanami;

/** A two-block-tall interaction column at the middle of the one-shot EVA-00 wreck. */
public final class BlockEva00EntryPlug extends BlockContainer {

    public static final String REGISTRY_NAME = "eva00_entry_plug";
    public static final int BASE_META = 0;
    public static final int HATCH_META = 1;
    public static final BlockEva00EntryPlug INSTANCE = new BlockEva00EntryPlug();
    private static final int EXIT_OFFSET = 2;
    private static final ForgeDirection[] YAW_DIRECTIONS = { ForgeDirection.SOUTH, ForgeDirection.WEST,
        ForgeDirection.NORTH, ForgeDirection.EAST };

    public BlockEva00EntryPlug() {
        super(Material.iron);
        setBlockName(REGISTRY_NAME);
        setBlockTextureName("minecraft:iron_block");
        setBlockUnbreakable();
        setResistance(6_000_000F);
        setStepSound(soundTypeMetal);
    }

    @Override
    public boolean hasTileEntity(int meta) {
        return meta == BASE_META;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return hasTileEntity(meta) ? new OTEEva00EntryPlug() : null;
    }

    @Override
    public boolean onBlockEventReceived(World world, int x, int y, int z, int eventId, int eventData) {
        return hasTileEntity(world.getBlockMetadata(x, y, z))
            && super.onBlockEventReceived(world, x, y, z, eventId, eventData);
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return -1;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        // The default selection box is a full block too, so both halves can be targeted independently.
        return AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1);
    }

    @Override
    public int getMobilityFlag() {
        return 2;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    public boolean canDropFromExplosion(Explosion explosion) {
        return false;
    }

    @Override
    public void onBlockExploded(World world, int x, int y, int z, Explosion explosion) {
        // Leave the permanent event marker and its tile in place even for explosions with a custom radius.
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block previous, int meta) {
        // Chunk has already installed the replacement; use the old metadata passed to this hook.
        if (meta != BASE_META) {
            if (!world.isRemote && meta == HATCH_META
                && y > 0
                && world.getBlock(x, y - 1, z) == this
                && world.getBlockMetadata(x, y - 1, z) == BASE_META
                && world.getTileEntity(x, y - 1, z) instanceof OTEEva00EntryPlug wreck) {
                // If an admin removes only the helper, leave the lower tile usable and don't retain ownership.
                wreck.detachUpperHatch();
            }
            return;
        }
        if (!world.isRemote && world.getTileEntity(x, y, z) instanceof OTEEva00EntryPlug wreck) {
            if (wreck.ownsUpperHatch() && world.getBlock(x, y + 1, z) == this
                && world.getBlockMetadata(x, y + 1, z) == HATCH_META) {
                world.setBlockToAir(x, y + 1, z);
            }
            wreck.clearSpill();
        }
        super.breakBlock(world, x, y, z, previous, meta);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (world.isRemote) return true;
        if (!(player instanceof EntityPlayerMP activator) || activator instanceof FakePlayer
            || !activator.isEntityAlive()
            || !mayOpenAt(world, activator, x, y, z, side)) return true;
        int clickedMeta = world.getBlockMetadata(x, y, z);
        boolean upper = clickedMeta == HATCH_META;
        if (upper) {
            y--;
            if (y < 0 || !mayOpenAt(world, activator, x, y, z, side)) return true;
        } else if (clickedMeta != BASE_META) return true;
        if (world.getBlock(x, y, z) != this || world.getBlockMetadata(x, y, z) != BASE_META
            || !(world.getTileEntity(x, y, z) instanceof OTEEva00EntryPlug wreck)
            || (upper && !wreck.ownsUpperHatch())) return true;
        if (wreck.isOpened()) {
            feedback(activator, "spent");
            return true;
        }
        if (!wreck.beginOpening()) return true;

        EntityAyanami npc = null;
        boolean spawned = false;
        boolean committed = false;
        try {
            npc = new EntityAyanami(world);
            ForgeDirection exit = findExit(
                world,
                x,
                y,
                z,
                wreck.getYaw(),
                ForgeDirection.getOrientation(side),
                activator,
                npc);
            if (exit == ForgeDirection.UNKNOWN) {
                feedback(activator, "blocked");
                return true;
            }
            npc.markEntryPlugOrigin();
            spawned = world.spawnEntityInWorld(npc);
            // EntityJoinWorldEvent can veto entry or replace the wreck. Never spend a vetoed hatch or leave a
            // duplicate.
            if (!spawned || !npc.isEntityAlive()
                || world.getBlock(x, y, z) != this
                || world.getTileEntity(x, y, z) != wreck
                || !wreck.finishOpening()) {
                feedback(activator, "failed");
                return true;
            }
            committed = true;
            world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, "random.door_open", 0.8F, 0.7F);
            npc.notifyEntryPlugAwakening(activator);
            wreck.releaseLcl(activator, exit);
        } catch (RuntimeException exception) {
            OTHTechnology.LOG.warn("EVA-00 wreck activation encountered a mod error", exception);
            if (!committed) feedback(activator, "failed");
        } finally {
            try {
                if (!committed && npc != null && (spawned || world.getEntityByID(npc.getEntityId()) == npc)) {
                    world.removeEntity(npc);
                }
            } finally {
                wreck.endOpening();
            }
        }
        return true;
    }

    private static boolean mayOpenAt(World world, EntityPlayerMP player, int x, int y, int z, int side) {
        return world.canMineBlock(player, x, y, z) && player.canPlayerEdit(x, y, z, side, player.getHeldItem());
    }

    private static ForgeDirection findExit(World world, int x, int y, int z, float direction, ForgeDirection clicked,
        EntityPlayerMP activator, EntityAyanami npc) {
        ForgeDirection left = leftExit(direction);
        ForgeDirection right = left.getOpposite();
        if (clicked == right) {
            left = right;
            right = clicked.getOpposite();
        }
        // The rest of the long mesh is visual-only. Place Rei beside the center hatch, not inside either end.
        for (ForgeDirection trial : new ForgeDirection[] { left, right }) {
            int exitX = x + trial.offsetX * EXIT_OFFSET;
            int exitZ = z + trial.offsetZ * EXIT_OFFSET;
            for (int dy : new int[] { 0, 1, -1 }) {
                if (tryExit(world, exitX, y + dy, exitZ, activator, npc)) return trial;
            }
        }
        return ForgeDirection.UNKNOWN;
    }

    private static ForgeDirection leftExit(float yaw) {
        int heading = MathHelper.floor_double(yaw * (4F / 360F) + 0.5D) & 3;
        return YAW_DIRECTIONS[(heading + 1) & 3];
    }

    /** Check the same two side exits before landing, without creating an NPC or reserving the space. */
    public static boolean hasExitTerrain(World world, EntityPlayerMP player, int x, int y, int z, float yaw) {
        ForgeDirection left = leftExit(yaw);
        for (ForgeDirection side : new ForgeDirection[] { left, left.getOpposite() }) {
            int exitX = x + side.offsetX * EXIT_OFFSET;
            int exitZ = z + side.offsetZ * EXIT_OFFSET;
            for (int dy = -1; dy <= 1; dy++) {
                if (isExitTerrain(world, exitX, y + dy, exitZ, player)) return true;
            }
        }
        return false;
    }

    private static boolean isExitTerrain(World world, int x, int y, int z, EntityPlayerMP player) {
        return y >= 1 && y + 1 < world.getActualHeight()
            && world.blockExists(x, y, z)
            && world.canMineBlock(player, x, y, z)
            && world.getBlock(x, y, z) == Blocks.air
            && world.getBlock(x, y + 1, z) == Blocks.air
            && World.doesBlockHaveSolidTopSurface(world, x, y - 1, z);
    }

    private static boolean tryExit(World world, int x, int y, int z, EntityPlayerMP activator, EntityAyanami npc) {
        if (!isExitTerrain(world, x, y, z, activator)) return false;
        double ex = x + 0.5D;
        double ez = z + 0.5D;
        float yaw = (float) Math.toDegrees(Math.atan2(activator.posZ - ez, activator.posX - ex)) - 90F;
        npc.setLocationAndAngles(ex, y, ez, yaw, 0F);
        return world.checkNoEntityCollision(npc.boundingBox, npc)
            && world.getCollidingBoundingBoxes(npc, npc.boundingBox)
                .isEmpty()
            && !world.isAnyLiquid(npc.boundingBox);
    }

    private static void feedback(EntityPlayerMP player, String status) {
        player.addChatMessage(new ChatComponentTranslation("oth.eva00.crash." + status));
    }
}
