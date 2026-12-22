package com.newmaa.othtech.common.dimensions.solar;

import java.util.ArrayList;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityFlying;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

import com.kuba6000.mobsinfo.api.IMobInfoProvider;
import com.kuba6000.mobsinfo.api.MobDrop;
import com.newmaa.othtech.common.OTHItemList;

public final class EntitySolarWisp extends EntityFlying implements IMob, IMobInfoProvider {

    private static final int CHARGE_START = 16;
    private static final int CHARGE_TICKS = 3 * 20;
    private static final int COOLDOWN_TICKS = 15 * 20;
    private static final double ALERT_RANGE_SQ = 4D * 4D;
    private static final double CORE_RANGE_SQ = 2D * 2D;

    private int watchedPlayer = -1;
    private double lastX, lastY, lastZ;
    private int chargeTicks;

    public EntitySolarWisp(World world) {
        super(world);
        setSize(1.25F, 1.5F);
        isImmuneToFire = true;
        experienceValue = 5;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(CHARGE_START, -1);
    }

    // Only the start and end need synchronizing. Damage uses consecutive server ticks.
    public float charge(float partialTicks) {
        int start = dataWatcher.getWatchableObjectInt(CHARGE_START);
        if (start == -1) return 0F;
        int elapsed = (int) worldObj.getTotalWorldTime() - start;
        return MathHelper.clamp_float((elapsed + partialTicks) / CHARGE_TICKS, 0F, 1F);
    }

    @Override
    public float getEyeHeight() {
        return height * 0.5F;
    }

    @Override
    public boolean shouldRenderInPass(int pass) {
        return pass == 1;
    }

    // Do not play the inherited generic living, hurt or death sounds.
    @Override
    public void playSound(String name, float volume, float pitch) {}

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(1_230D);
    }

    @Override
    public boolean getCanSpawnHere() {
        // Ender IO also calls getCanSpawnHere for a captured mob. Habitat belongs to the natural spawn table.
        return worldObj.difficultySetting != EnumDifficulty.PEACEFUL && super.getCanSpawnHere();
    }

    static boolean nearCrystal(World worldObj, int x, int y, int z) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (!worldObj.blockExists(x + dx, y, z + dz)) continue;
                for (int dy = -3; dy <= 1; dy++) {
                    Block block = worldObj.getBlock(x + dx, y + dy, z + dz);
                    int meta = worldObj.getBlockMetadata(x + dx, y + dy, z + dz);
                    if (block == SolarCoreLoader.LARGE_CLUSTER
                        || (block == SolarCoreLoader.ROCK && meta == SolarCoreLoader.MOTHER_ROCK_META)
                        || SolarOres.isCrystal(block, meta)) return true;
                }
            }
        }
        return false;
    }

    @Override
    protected void updateEntityActionState() {
        if (worldObj.difficultySetting == EnumDifficulty.PEACEFUL) {
            setDead();
            return;
        }
        entityAge++;
        despawnEntity();
        if (isDead) return;

        EntityPlayer target = null;
        double distanceSq = ALERT_RANGE_SQ;
        for (EntityPlayer player : worldObj.playerEntities) {
            if (player.capabilities.disableDamage || player instanceof FakePlayer || !player.isEntityAlive()) continue;
            double d = getDistanceSq(player.posX, relativeCenterY(player), player.posZ);
            if (d <= distanceSq && canEntityBeSeen(player)) {
                target = player;
                distanceSq = d;
            }
        }

        if (target == null || target.getEntityId() != watchedPlayer || distanceSq > CORE_RANGE_SQ) {
            stopCharging();
        }
        if (target == null) {
            watchedPlayer = -1;
            double angle = ticksExisted * 0.025D + getEntityId();
            motionX += 0.008D * Math.cos(angle);
            motionY += 0.005D * Math.sin(angle * 1.7D);
            motionZ += 0.008D * Math.sin(angle);
            rotationYaw = (float) Math.toDegrees(Math.atan2(motionZ, motionX)) - 90F;
            rotationPitch *= 0.9F;
        } else {
            faceEntity(target, 15F, 10F);
            // Compare both player positions against the current core. Drifting over a bystander must not arm it.
            boolean approaching = target.getEntityId() == watchedPlayer
                && distanceSq + 1E-4D < getDistanceSq(lastX, lastY, lastZ);
            watchedPlayer = target.getEntityId();
            lastX = target.posX;
            lastY = relativeCenterY(target);
            lastZ = target.posZ;
            if (attackTime <= 0 && distanceSq <= CORE_RANGE_SQ && (chargeTicks > 0 || approaching)) {
                motionX = motionY = motionZ = 0D;
                if (chargeTicks == 0) dataWatcher.updateObject(CHARGE_START, (int) worldObj.getTotalWorldTime());
                if (++chargeTicks > CHARGE_TICKS) {
                    stopCharging();
                    attackTime = COOLDOWN_TICKS;
                    target.attackEntityFrom(DamageSource.causeMobDamage(this), 123_000_000F);
                }
                return;
            }
            double retreat = 0.006D / Math.max(1D, Math.sqrt(distanceSq));
            motionX += (posX - lastX) * retreat;
            motionY += (posY - lastY) * retreat;
            motionZ += (posZ - lastZ) * retreat;
        }
        if (onGround || !worldObj.isAirBlock(
            MathHelper.floor_double(posX),
            MathHelper.floor_double(posY - 1.25D),
            MathHelper.floor_double(posZ))) motionY = Math.max(motionY, 0.06D);
    }

    private double relativeCenterY(EntityPlayer player) {
        return player.boundingBox.minY + player.height * 0.5D - getEyeHeight();
    }

    private void stopCharging() {
        if (chargeTicks == 0) return;
        chargeTicks = 0;
        dataWatcher.updateObject(CHARGE_START, -1);
    }

    @Override
    protected void dropFewItems(boolean playerKill, int looting) {
        entityDropItem(OTHItemList.SolarCrystalMote.get(1 + rand.nextInt(Math.max(0, looting) + 1)), 0F);
    }

    @Override
    public void provideDropsInformation(ArrayList<MobDrop> drops) {
        drops.add(
            MobDrop.create(OTHItemList.SolarCrystalMote.get(1))
                .withChance(10000)
                .withLooting());
    }
}
