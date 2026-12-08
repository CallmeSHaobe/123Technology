package com.newmaa.othtech.common.entity;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import com.newmaa.othtech.event.EventEvaPlugCrash;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Scripted descent over a pre-checked site. Never deals damage or breaks blocks. */
public final class EntityEva00EntryPlug extends Entity {

    public static final int FLIGHT_TICKS = 56;
    public static final int FLIGHT_HEIGHT = 36;
    private UUID eventId;
    private UUID manualSummoner;
    private int groundY;
    private int flightTick;
    private float landingPitch;
    private double targetX, targetY, targetZ;
    private float targetYaw, targetPitch;
    private int interpolationTicks;

    public EntityEva00EntryPlug(World world) {
        super(world);
        setSize(1.8F, 1.8F);
        noClip = true;
        ignoreFrustumCheck = true; // The nose can already be visible while the small center box is off-screen.
    }

    public EntityEva00EntryPlug(WorldServer world, UUID id, int x, int y, int z, float yaw, float pitch) {
        this(world);
        eventId = id;
        groundY = y;
        landingPitch = pitch;
        setPositionAndRotation(x + 0.5, y + FLIGHT_HEIGHT, z + 0.5, yaw, 74F);
    }

    @Override
    protected void entityInit() {}

    public UUID getCrashEventId() {
        return eventId;
    }

    public void markManualCrash(UUID summoner) {
        manualSummoner = summoner;
    }

    public boolean isManualCrash() {
        return manualSummoner != null;
    }

    public UUID getManualSummoner() {
        return manualSummoner;
    }

    public int getGroundY() {
        return groundY;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean isInRangeToRenderDist(double distanceSq) {
        // The long mesh is wider than the center tracking box.
        return distanceSq < 112D * 112D;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!(worldObj instanceof WorldServer world)) {
            if (interpolationTicks > 0) {
                double step = 1D / interpolationTicks--;
                setPosition(
                    posX + (targetX - posX) * step,
                    posY + (targetY - posY) * step,
                    posZ + (targetZ - posZ) * step);
                rotationYaw += MathHelper.wrapAngleTo180_float(targetYaw - rotationYaw) * step;
                rotationPitch += MathHelper.wrapAngleTo180_float(targetPitch - rotationPitch) * step;
            }
            return;
        }
        if (eventId == null || !EventEvaPlugCrash.isPending(world, this)) {
            setDead();
            return;
        }
        if (flightTick < FLIGHT_TICKS) flightTick++;
        double progress = (double) flightTick / FLIGHT_TICKS;
        double fall = progress * progress;
        // Pull the nose around during the last part of the descent; the landed TE takes over at rest.
        double blend = Math.max(0D, Math.min(1D, (progress - 0.72D) / 0.28D));
        blend *= blend * (3D - 2D * blend);
        rotationPitch = (float) (74D + (landingPitch - 74D) * blend);
        setPosition(
            posX,
            groundY + EventEvaPlugCrash.LANDING_LIFT + (FLIGHT_HEIGHT - EventEvaPlugCrash.LANDING_LIFT) * (1D - fall),
            posZ);
        if (flightTick == FLIGHT_TICKS) EventEvaPlugCrash.land(world, this);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int ticks) {
        targetX = x;
        targetY = y;
        targetZ = z;
        targetYaw = yaw;
        targetPitch = pitch;
        interpolationTicks = Math.max(1, ticks);
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        if (eventId != null) {
            tag.setLong("CrashMost", eventId.getMostSignificantBits());
            tag.setLong("CrashLeast", eventId.getLeastSignificantBits());
        }
        if (manualSummoner != null) {
            tag.setLong("ManualMost", manualSummoner.getMostSignificantBits());
            tag.setLong("ManualLeast", manualSummoner.getLeastSignificantBits());
        }
        tag.setInteger("GroundY", groundY);
        tag.setInteger("FlightTick", flightTick);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        eventId = tag.hasKey("CrashMost", 99) && tag.hasKey("CrashLeast", 99)
            ? new UUID(tag.getLong("CrashMost"), tag.getLong("CrashLeast"))
            : null;
        manualSummoner = tag.hasKey("ManualMost", 99) && tag.hasKey("ManualLeast", 99)
            ? new UUID(tag.getLong("ManualMost"), tag.getLong("ManualLeast"))
            : null;
        groundY = tag.getInteger("GroundY");
        flightTick = Math.max(0, Math.min(FLIGHT_TICKS, tag.getInteger("FlightTick")));
        landingPitch = EventEvaPlugCrash.LANDING_PITCH;
    }
}
