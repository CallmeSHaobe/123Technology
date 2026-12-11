package com.newmaa.othtech.common.blocks.te;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.blocks.BlockEva00EntryPlug;
import com.newmaa.othtech.common.blocks.fluids.RossFluids;
import com.newmaa.othtech.event.EventEvaPlugCrash;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Permanent wreck state and ownership of at most three temporary, non-source LCL cells. */
public final class OTEEva00EntryPlug extends TileEntity {

    public static final String REGISTRY_NAME = "oth.eva00_entry_plug";
    private static final int MAX_SPILL = 3;
    private static final int SPILL_TICKS = 100;
    private static final int SMOKE_TICKS = 180;
    private static final float LEGACY_LANDING_PITCH = 2F;
    private static final int FIRST_SPILL_META = 4; // Existing LCL is non-flowing; metadata 0 alone is drainable.
    private UUID eventId;
    private float yaw;
    private float pitch;
    private boolean opened;
    private boolean opening;
    private boolean pairedHatch;
    private long landingTick = -1L;
    private final int[][] spill = new int[MAX_SPILL][];
    private long spillUntil;

    /** Server-only: only a placed, still-blank event tile can be assigned an identity and pose. */
    public boolean initialize(UUID eventId, float yaw, float pitch) {
        if (worldObj == null || worldObj.isRemote || isInvalid() || this.eventId != null || eventId == null)
            return false;
        this.eventId = eventId;
        this.yaw = sanitizeYaw(yaw);
        this.pitch = sanitizePitch(pitch);
        pairedHatch = hasHelperBlock();
        landingTick = worldObj.getTotalWorldTime();
        syncVisualState();
        return true;
    }

    public boolean ownsUpperHatch() {
        return eventId != null && pairedHatch;
    }

    /** Adopt an already-placed helper during a safe legacy migration, without restarting the smoke. */
    public boolean attachUpperHatch() {
        BlockEva00EntryPlug block = BlockEva00EntryPlug.INSTANCE;
        if (worldObj == null || worldObj.isRemote
            || isInvalid()
            || eventId == null
            || !hasHelperBlock()
            || worldObj.getBlock(xCoord, yCoord, zCoord) != block
            || worldObj.getBlockMetadata(xCoord, yCoord, zCoord) != BlockEva00EntryPlug.BASE_META
            || worldObj.getTileEntity(xCoord, yCoord, zCoord) != this) return false;
        if (!pairedHatch) {
            pairedHatch = true;
            syncVisualState();
        }
        return true;
    }

    public void detachUpperHatch() {
        if (!pairedHatch) return;
        pairedHatch = false;
        syncVisualState();
    }

    private boolean hasHelperBlock() {
        return worldObj.getBlock(xCoord, yCoord + 1, zCoord) == BlockEva00EntryPlug.INSTANCE
            && worldObj.getBlockMetadata(xCoord, yCoord + 1, zCoord) == BlockEva00EntryPlug.HATCH_META;
    }

    public UUID getEventId() {
        return eventId;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public boolean isOpened() {
        return opened;
    }

    public boolean beginOpening() {
        if (worldObj == null || worldObj.isRemote || isInvalid() || opened || opening || eventId == null) return false;
        opening = true;
        return true;
    }

    public boolean finishOpening() {
        if (isInvalid() || !opening || opened) return false;
        opened = true;
        syncVisualState();
        return true;
    }

    public void endOpening() {
        opening = false;
    }

    private void syncVisualState() {
        markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    public void releaseLcl(EntityPlayerMP player, ForgeDirection exit) {
        Block lcl = RossFluids.BlockLCL;
        if (worldObj == null || worldObj.isRemote || !opened || lcl == null) return;
        ForgeDirection leak = exit.getOpposite();
        int lx = leak.offsetX;
        int lz = leak.offsetZ;
        int count = 0;
        for (int[] offset : new int[][] { { lx, lz }, { lx - lz, lz + lx }, { lx + lz, lz - lx },
            { lx * 2, lz * 2 } }) {
            for (int dy = 0; dy >= -1; dy--) {
                if (!placeSpill(player, lcl, offset[0], dy, offset[1], FIRST_SPILL_META + count)) continue;
                spill[count++] = new int[] { offset[0], dy, offset[1] };
                spillUntil = worldObj.getTotalWorldTime() + SPILL_TICKS;
                markDirty();
                break;
            }
            if (count >= MAX_SPILL) break;
        }
    }

    private boolean placeSpill(EntityPlayerMP player, Block lcl, int dx, int dy, int dz, int meta) {
        int x = xCoord + dx;
        int y = yCoord + dy;
        int z = zCoord + dz;
        // Keep the spill in the same chunk as its owner, and never overwrite even a replaceable non-air block.
        if (isInvalid() || !sameChunk(x, z)
            || y <= 0
            || !worldObj.blockExists(x, y, z)
            || worldObj.getBlock(x, y, z) != Blocks.air
            || worldObj.getBlock(x, y + 1, z) != Blocks.air
            || !worldObj.canMineBlock(player, x, y, z)
            || !player.canPlayerEdit(x, y, z, ForgeDirection.UP.ordinal(), null)
            || !isNaturalGround(worldObj.getBlock(x, y - 1, z))
            || !World.doesBlockHaveSolidTopSurface(worldObj, x, y - 1, z)) return false;
        BlockSnapshot previous = BlockSnapshot.getBlockSnapshot(worldObj, x, y, z, 2);
        boolean allowed = false;
        try {
            if (!worldObj.setBlock(x, y, z, lcl, meta, 2)) return false;
            allowed = !ForgeEventFactory.onPlayerBlockPlace(player, previous, ForgeDirection.UP)
                .isCanceled() && !isInvalid() && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this;
            return allowed && worldObj.getBlock(x, y, z) == lcl && worldObj.getBlockMetadata(x, y, z) == meta;
        } finally {
            if (!allowed) removeSpillCell(x, y, z, meta);
        }
    }

    private boolean sameChunk(int x, int z) {
        return (x >> 4) == (xCoord >> 4) && (z >> 4) == (zCoord >> 4);
    }

    private static boolean isNaturalGround(Block b) {
        return b == Blocks.grass || b == Blocks.dirt
            || b == Blocks.stone
            || b == Blocks.sand
            || b == Blocks.gravel
            || b == Blocks.clay
            || b == Blocks.hardened_clay
            || b == Blocks.mycelium
            || b == Blocks.sandstone;
    }

    @Override
    public void updateEntity() {
        if (worldObj == null) return;
        if (worldObj.isRemote) {
            spawnImpactSmoke();
        } else if (spillUntil != 0L && worldObj.getTotalWorldTime() >= spillUntil) {
            clearSpill();
        }
    }

    private void spawnImpactSmoke() {
        if (landingTick < 0L || eventId == null) return;
        long age = worldObj.getTotalWorldTime() - landingTick;
        if (age < 0L || age >= SMOKE_TICKS || age % (age < 45L ? 3 : 6) != 0L) return;
        double yawRadians = Math.toRadians(yaw);
        double pitchRadians = Math.toRadians(pitch);
        double sinYaw = Math.sin(yawRadians), cosYaw = Math.cos(yawRadians);
        double sinPitch = Math.sin(pitchRadians), cosPitch = Math.cos(pitchRadians);
        for (int i = 0; i < (age < 45L ? 2 : 1); i++) {
            // +Z is the nose. Work in model coordinates and match the rendered yaw/pitch/scale.
            double x = (worldObj.rand.nextDouble() - 0.5D) * 0.35D * EventEvaPlugCrash.MODEL_SCALE;
            double y = (0.22D + worldObj.rand.nextDouble() * 0.11D) * EventEvaPlugCrash.MODEL_SCALE;
            double z = (2.06D + worldObj.rand.nextDouble() * 0.52D) * EventEvaPlugCrash.MODEL_SCALE;
            double nose = y * sinPitch + z * cosPitch;
            OTHTechnology.proxy.spawnEva00Smoke(
                worldObj,
                age < 90L,
                xCoord + 0.5D + x * cosYaw - nose * sinYaw,
                yCoord + EventEvaPlugCrash.LANDING_LIFT + y * cosPitch - z * sinPitch,
                zCoord + 0.5D + x * sinYaw + nose * cosYaw,
                (worldObj.rand.nextDouble() - 0.5D) * 0.04D,
                0.04D + worldObj.rand.nextDouble() * 0.035D,
                (worldObj.rand.nextDouble() - 0.5D) * 0.04D);
        }
    }

    public void clearSpill() {
        if (spillUntil == 0L) return;
        spillUntil = 0L;
        for (int i = 0; i < spill.length; i++) {
            int[] cell = spill[i];
            spill[i] = null;
            if (cell != null) {
                removeSpillCell(xCoord + cell[0], yCoord + cell[1], zCoord + cell[2], FIRST_SPILL_META + i);
            }
        }
        markDirty();
    }

    private void removeSpillCell(int x, int y, int z, int meta) {
        Block lcl = RossFluids.BlockLCL;
        if (lcl != null && sameChunk(x, z)
            && worldObj.blockExists(x, y, z)
            && worldObj.getBlock(x, y, z) == lcl
            && worldObj.getBlockMetadata(x, y, z) == meta) {
            worldObj.setBlock(x, y, z, Blocks.air, 0, 2);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        writeVisualState(nbt);
        if (spillUntil == 0L) return;
        nbt.setLong("SpillUntil", spillUntil);
        for (int i = 0; i < spill.length; i++) {
            if (spill[i] != null) nbt.setIntArray("Spill" + i, spill[i]);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        readVisualState(nbt);
        spillUntil = opened ? Math.max(0L, nbt.getLong("SpillUntil")) : 0L;
        for (int i = 0; i < spill.length; i++) {
            int[] offset = nbt.getIntArray("Spill" + i);
            spill[i] = spillUntil != 0L && offset.length == 3
                && offset[0] >= -2
                && offset[0] <= 2
                && offset[1] >= -1
                && offset[1] <= 0
                && offset[2] >= -2
                && offset[2] <= 2
                && (offset[0] != 0 || offset[2] != 0) ? offset : null;
        }
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound nbt = new NBTTagCompound();
        writeVisualState(nbt);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, nbt);
    }

    @Override
    public void onDataPacket(NetworkManager manager, S35PacketUpdateTileEntity packet) {
        readVisualState(packet.func_148857_g());
    }

    private void writeVisualState(NBTTagCompound nbt) {
        if (eventId != null) {
            nbt.setLong("EventMost", eventId.getMostSignificantBits());
            nbt.setLong("EventLeast", eventId.getLeastSignificantBits());
        }
        nbt.setFloat("Yaw", yaw);
        nbt.setFloat("Pitch", pitch);
        nbt.setBoolean("Opened", opened);
        nbt.setBoolean("PairedHatch", pairedHatch);
        if (landingTick >= 0L) nbt.setLong("LandingTick", landingTick);
    }

    private void readVisualState(NBTTagCompound nbt) {
        eventId = nbt.hasKey("EventMost", 4) && nbt.hasKey("EventLeast", 4)
            ? new UUID(nbt.getLong("EventMost"), nbt.getLong("EventLeast"))
            : null;
        yaw = sanitizeYaw(nbt.getFloat("Yaw"));
        landingTick = nbt.hasKey("LandingTick", 4) ? Math.max(-1L, nbt.getLong("LandingTick")) : -1L;
        pitch = eventId != null && landingTick < 0L ? LEGACY_LANDING_PITCH : sanitizePitch(nbt.getFloat("Pitch"));
        opened = nbt.getBoolean("Opened");
        pairedHatch = eventId != null && nbt.getBoolean("PairedHatch");
    }

    private static float sanitizeYaw(float value) {
        return Float.isFinite(value) ? MathHelper.wrapAngleTo180_float(value) : 0F;
    }

    private static float sanitizePitch(float value) {
        return Float.isFinite(value) ? MathHelper.clamp_float(value, -35F, 35F) : 0F;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        double horizontal = 3.2D * EventEvaPlugCrash.MODEL_SCALE;
        return AxisAlignedBB.getBoundingBox(
            xCoord + 0.5D - horizontal,
            yCoord - 0.5D,
            zCoord + 0.5D - horizontal,
            xCoord + 0.5D + horizontal,
            yCoord + 3D,
            zCoord + 0.5D + horizontal);
    }
}
