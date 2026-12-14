package com.newmaa.othtech.common.entity;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

import com.cleanroommc.modularui.api.IGuiHolder;
import com.cleanroommc.modularui.factory.EntityGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.newmaa.othtech.common.dialogue.AyanamiChatGui;
import com.newmaa.othtech.common.dialogue.AyanamiDialogue;
import com.newmaa.othtech.common.dialogue.AyanamiDialogueNetwork.LocalLine;
import com.newmaa.othtech.common.dialogue.AyanamiEventSpeech;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiAction;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiBlink;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiBounds;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiFollow;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiHostileTargeting;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiIdlePose;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiItemClick;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiItemUse;
import com.newmaa.othtech.common.item.itemWeapons.ItemLonginus;
import com.newmaa.othtech.common.render.eva.AyanamiWalk;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Persistent, passive NPC using vanilla creature movement. */
public class EntityAyanami extends EntityCreature implements IGuiHolder<EntityGuiData> {

    private static final int ACTION_WATCHER = 20;
    // Forge 1.7.10 DataWatcher has no long type; sync the full world tick as two ints.
    private static final int ACTION_TICK_LOW_WATCHER = 21;
    private static final int ACTION_TICK_HIGH_WATCHER = 22;
    private static final int FOCUSED_PLAYER_WATCHER = 23;
    private static final int DIALOGUE_PLAYER_WATCHER = 24;
    private static final int BLOCK_LOOK_WATCHER = 26;
    private static final int DOWNED_WATCHER = 27;
    private static final String DOWNED_TAG = "AyanamiDownedTicks";
    public static final float BODY_SCALE = 1F; // The shipped OBJ and rig already use final game-block units.
    public static final float STANDING_HEIGHT = AyanamiBounds.STANDING_HEIGHT * BODY_SCALE;
    private static final float STANDING_WIDTH = AyanamiBounds.STANDING_WIDTH * BODY_SCALE;
    public static final int DOWNED_TICKS = AyanamiBounds.DOWNED_TICKS;
    public static final int FALL_TICKS = AyanamiBounds.FALL_TICKS;
    public static final int RISE_TICKS = AyanamiBounds.RISE_TICKS;
    public static final int RISE_START_TICK = AyanamiBounds.RISE_START_TICK;
    private static final float SEATED_HEIGHT = 1.08F * BODY_SCALE;
    private static final float SEATED_EYE_HEIGHT = 0.78F * BODY_SCALE;
    private static final String STAND_PENDING_TAG = "AyanamiStandPending";
    private boolean standPending;
    private int revivalProtection;
    private static final int NO_FOCUSED_PLAYER = -1;
    private static final int AWAKENING_TICKS = 84;
    private static final int STRIKE_TICKS = 10;
    private static final int THRUST_TICKS = 14;
    public static final int INSPECT_MACHINE_TICKS = 68;
    public static final int EXAMINE_ITEM_TICKS = 52;
    public static final int PERSONAL_SLOTS = 8;
    private static final double GAZE_RANGE_SQUARED = 8.0D * 8.0D;
    private static final String ACTION_TAG = "AyanamiAction";
    private static final String ACTION_START_TICK_TAG = "AyanamiActionStartTick";

    private final AyanamiBlink blink = new AyanamiBlink();
    private final AyanamiWalk.Clock walkClock = new AyanamiWalk.Clock();
    private final AyanamiEventSpeech eventSpeech = new AyanamiEventSpeech(this);
    private final AyanamiIdlePose idlePose = new AyanamiIdlePose();
    private final AyanamiFollow following = new AyanamiFollow();
    private long dialogueGestureUntil;
    private long examineItemRevision;
    private long awakeningUntil;
    private long awakeningLineAt;
    private EntityPlayerMP awakeningRecipient;
    private EntityPlayerMP arrivalWakeRecipient;
    private long arrivalWakeLineAt;
    private long nextAmbientCheck;
    private long nextPickupCheck;
    private long blockLookUntil;
    private int lookBlockX;
    private int lookBlockY;
    private int lookBlockZ;
    private static final byte ORIGIN_ENTRY_PLUG = 1;
    private static final byte ORIGIN_LEGACY_UNSPECIFIED = 2;
    private byte arrivalOrigin;
    private boolean longinusAwakened;
    private UUID itemCustodian;
    private final ItemStack[] pockets = new ItemStack[PERSONAL_SLOTS];
    private final UUID[] pocketCustodians = new UUID[PERSONAL_SLOTS];
    private long personalInventoryRevision;
    private long nextPersonalAction;
    private boolean applyingPersonalAction;
    private AyanamiItemClick.Hold pendingItemHold;
    private BooleanSupplier pendingItemValidity;
    private Consumer<String> pendingItemCompletion;
    private UUID pendingItemGiver;
    private long dialogueHoldUntil;
    private EntityPlayerMP dialoguePlayer;
    private Object dialogueSession;
    private EntityLiving assignedAttacker;
    private long nextAttackPath;
    private long strikeUntil;
    private long strikeAt;
    private boolean thrusting;

    public EntityAyanami(World world) {
        super(world);
        // 1.7.10 setSize anchors the minima, not the centre. A width change after spawning can
        // also invoke moveEntity. Keep the core width fixed; projected hands/feet are not a square.
        setSize(STANDING_WIDTH, STANDING_HEIGHT);
        setPosition(posX, posY, posZ);
        setEquipmentDropChance(0, 2F); // Preserve the exact loaned stack when the NPC drops equipment.
        func_110163_bv(); // Enable persistence and keep vanilla's wandering age counter from expiring.
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new EntityAIWander(this, 0.8D) {

            @Override
            public boolean shouldExecute() {
                return following.target() == null && activeDialoguePlayer() == null
                    && awakeningUntil == 0
                    && getAction() != AyanamiAction.EXAMINE_ITEM
                    && !retaliating()
                    && super.shouldExecute();
            }

            @Override
            public boolean continueExecuting() {
                return following.target() == null && activeDialoguePlayer() == null
                    && awakeningUntil == 0
                    && getAction() != AyanamiAction.EXAMINE_ITEM
                    && !retaliating()
                    && super.continueExecuting();
            }
        });
        tasks.addTask(2, new LookAtNearestPlayer());
        tasks.addTask(3, new EntityAILookIdle(this));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(ACTION_WATCHER, AyanamiAction.STANDING.getId());
        dataWatcher.addObject(ACTION_TICK_LOW_WATCHER, 0);
        dataWatcher.addObject(ACTION_TICK_HIGH_WATCHER, 0);
        dataWatcher.addObject(FOCUSED_PLAYER_WATCHER, NO_FOCUSED_PLAYER);
        dataWatcher.addObject(DIALOGUE_PLAYER_WATCHER, NO_FOCUSED_PLAYER);
        dataWatcher.addObject(BLOCK_LOOK_WATCHER, (byte) 0);
        dataWatcher.addObject(DOWNED_WATCHER, -1);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.25D);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2D);
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected boolean isMovementBlocked() {
        // Pause voluntary wandering and idle turns, not gravity, pushes or other external movement.
        return super.isMovementBlocked() || getAction().isQuiet();
    }

    @Override
    public float getEyeHeight() {
        if (getAction() == AyanamiAction.HUG_KNEES) return SEATED_EYE_HEIGHT;
        return AyanamiBounds.eyeHeight(getDownedTicksElapsed()) * BODY_SCALE;
    }

    @Override
    public void func_145781_i(int watcher) {
        super.func_145781_i(watcher);
        // Called after both server-side updates (including NBT restore) and client metadata packets.
        if (watcher != DOWNED_WATCHER && watcher != ACTION_WATCHER) return;
        float target = getAction() == AyanamiAction.HUG_KNEES ? SEATED_HEIGHT
            : AyanamiBounds.height(getDownedTicksElapsed()) * BODY_SCALE;
        if (height == target) return;
        setSize(width, target);
        setPosition(posX, posY, posZ);
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public void onUpdate() {
        if (!worldObj.isRemote) {
            if (revivalProtection > 0) revivalProtection--;
            if (getDownedTicksElapsed() >= 0 && getHealth() > 0F) setHealth(0F);
        }
        super.onUpdate();
        if (!isEntityAlive()) return;
        if (worldObj.isRemote) {
            blink.tick(rand);
            walkClock.tick(limbSwingAmount);
            return;
        }
        long now = worldObj.getTotalWorldTime();
        // Quiet poses block movement, so vanilla can skip updateAITick. Release focus here even while seated.
        if (dialoguePlayer != null && activeDialoguePlayer() == null) {
            dialoguePlayer = null;
            dialogueSession = null;
            dialogueHoldUntil = 0;
            dataWatcher.updateObject(DIALOGUE_PLAYER_WATCHER, NO_FOCUSED_PLAYER);
        }
        if (getAction().isQuiet() && (standPending || getHeldItem() != null
            || !onGround
            || isRiding()
            || isInWater()
            || hurtTime > 0
            || isBurning()
            || (dialogueGestureUntil == 0 && ticksExisted % 20 == 0 && !hasDrySeat())
            || getDistanceSq(prevPosX, prevPosY, prevPosZ) > 1.0E-6D)) {
            setAction(AyanamiAction.STANDING, now);
        }
        tickPersonalItemHold();
        if (arrivalWakeLineAt != 0 && now >= arrivalWakeLineAt) {
            if (nearby(arrivalWakeRecipient)) eventSpeech.privateLine(arrivalWakeRecipient, LocalLine.ARRIVAL_WAKE);
            arrivalWakeLineAt = 0;
            arrivalWakeRecipient = null;
        }
        if (awakeningLineAt != 0 && now >= awakeningLineAt) {
            if (nearby(awakeningRecipient)) eventSpeech.privateLine(awakeningRecipient, LocalLine.AWAKENING);
            awakeningLineAt = 0;
            awakeningRecipient = null;
        }
        if (awakeningUntil != 0 && now >= awakeningUntil) {
            awakeningUntil = 0;
            setAction(AyanamiAction.STANDING, now);
        }
        if (dialogueGestureUntil != 0) {
            AyanamiAction action = getAction();
            // A pose already accepted while the panel was open owns one cycle, not a dialogue lock.
            if (now >= dialogueGestureUntil
                || (action == AyanamiAction.INSPECT_MACHINE && (blockLookUntil == 0 || activeDialoguePlayer() == null))
                || (action == AyanamiAction.EXAMINE_ITEM && examineItemRevision != personalInventoryRevision)) {
                dialogueGestureUntil = 0;
                if (action == AyanamiAction.INSPECT_MACHINE) clearBlockLook();
                setAction(AyanamiAction.STANDING, now);
            }
        }
        if (blockLookUntil != 0 && (now >= blockLookUntil || activeDialoguePlayer() == null)) clearBlockLook();
        if (strikeUntil != 0 && now >= strikeUntil) {
            strikeUntil = 0;
            setAction(AyanamiAction.STANDING, now);
        }
        if (activeDialoguePlayer() != null || awakeningUntil != 0 || retaliating()) eventSpeech.cancelAmbient();
        eventSpeech.tick(now);
        boolean approaching = updateFollowing(now);
        if (following.target() == null) updateWanderEvents(now);
        updateIdlePose(now, approaching);
    }

    public boolean isFollowingPlayer(EntityPlayerMP player) {
        return player != null && player.getUniqueID()
            .equals(following.target());
    }

    /** Only a live, nearby conversation can bind its own speaker. Never accept an ID from model output. */
    public boolean setDialogueFollowing(Object session, EntityPlayerMP player, boolean follow) {
        if (!hasDialogueItemLease(session, player) || player instanceof FakePlayer
            || !nearby(player)
            || worldObj.getEntityByID(player.getEntityId()) != player
            || !following.request(player.getUniqueID(), follow)) return false;
        getNavigator().clearPathEntity();
        idlePose.reset();
        return true;
    }

    // A seated NPC skips normal movement AI. Check the target here too so walking away wakes her.
    private boolean updateFollowing(long now) {
        if (following.target() == null) return false;
        if (activeDialoguePlayer() != null || retaliating()
            || strikeUntil != 0
            || awakeningUntil != 0
            || dialogueGestureUntil != 0
            || pendingItemHold != null
            || isRiding()
            || hurtTime > 0) {
            following.pause();
            return false;
        }
        EntityPlayer target = worldObj.func_152378_a(following.target());
        boolean available = target instanceof EntityPlayerMP && !(target instanceof FakePlayer)
            && target.worldObj == worldObj
            && target.isEntityAlive()
            && worldObj.getEntityByID(target.getEntityId()) == target;
        if (!following.approach(available ? getDistanceSqToEntity(target) : Double.POSITIVE_INFINITY)) {
            if (!getNavigator().noPath()) getNavigator().clearPathEntity();
            return false;
        }
        if (getAction() == AyanamiAction.HUG_KNEES && !standPending) setAction(AyanamiAction.STANDING, now);
        if (getAction() == AyanamiAction.STANDING && following.pathDue(now) && !pathToPlayer(target)) {
            getNavigator().clearPathEntity();
        }
        return true;
    }

    private boolean pathToPlayer(EntityPlayer target) {
        // 1.7.10 builds a ChunkCache around the walker before searching. Do not load terrain to follow.
        double range = getNavigator().getPathSearchRange();
        int radius = (int) range + 16;
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ);
        if (!worldObj.checkChunksExist(x - radius, 0, z - radius, x + radius, 0, z + radius)) return false;
        // Vanilla rejects even the first step if the goal is beyond its search range. Aim part-way
        // there instead of changing the entity's shared followRange attribute or teleporting it.
        double distance = getDistanceToEntity(target);
        if (distance <= range - 2) return getNavigator().tryMoveToEntityLiving(target, 1.12D);
        if (range <= 2) return false;
        double step = (range - 2) / distance;
        return getNavigator().tryMoveToXYZ(
            posX + (target.posX - posX) * step,
            posY + (target.posY - posY) * step,
            posZ + (target.posZ - posZ) * step,
            1.12D);
    }

    private void updateIdlePose(long now, boolean approaching) {
        boolean busy = approaching || getAction() != AyanamiAction.STANDING
            || dialogueGestureUntil != 0
            || activeDialoguePlayer() != null
            || getHeldItem() != null
            || pendingItemHold != null
            || applyingPersonalAction
            || blockLookUntil != 0
            || awakeningUntil != 0
            || arrivalWakeLineAt != 0
            || retaliating()
            || strikeUntil != 0
            || revivalProtection > 0
            || getHealth() <= 0
            || isRiding()
            || isInWater()
            || isBurning()
            || hurtTime > 0;
        boolean still = !busy && onGround
            && getNavigator().noPath()
            && getDistanceSq(prevPosX, prevPosY, prevPosZ) <= 1.0E-6D;
        if (!idlePose.ready(busy, still) || !hasDrySeat() || !hasRecoverySpace()) return;
        // No gesture deadline: loop the breathing/blink animation until an interaction wakes her.
        getNavigator().clearPathEntity();
        eventSpeech.cancelAmbient();
        setAction(AyanamiAction.HUG_KNEES, now);
    }

    private boolean hasDrySeat() {
        boolean exposed = worldObj.isRaining() && worldObj.canBlockSeeTheSky(
            MathHelper.floor_double(posX),
            MathHelper.floor_double(posY),
            MathHelper.floor_double(posZ));
        return !exposed && worldObj.isSideSolid(
            MathHelper.floor_double(posX),
            MathHelper.floor_double(boundingBox.minY - .01D),
            MathHelper.floor_double(posZ),
            net.minecraftforge.common.util.ForgeDirection.UP);
    }

    public float getWalkPhase(float partialTick) {
        return walkClock.at(partialTick);
    }

    public float getEyeClosure(float partialTick) {
        return isEntityAlive() ? blink.closure(partialTick) : 0;
    }

    public AyanamiAction getAction() {
        int elapsed = getDownedTicksElapsed();
        if (elapsed >= 0) return elapsed < RISE_START_TICK ? AyanamiAction.DOWNED : AyanamiAction.RISE;
        String id = dataWatcher.getWatchableObjectString(ACTION_WATCHER);
        if (AyanamiAction.AWAKENING.getId()
            .equals(id)) return AyanamiAction.AWAKENING;
        if (AyanamiAction.STRIKE.getId()
            .equals(id)) return AyanamiAction.STRIKE;
        if (AyanamiAction.THRUST.getId()
            .equals(id)) return AyanamiAction.THRUST;
        if (AyanamiAction.INSPECT_MACHINE.getId()
            .equals(id)) return AyanamiAction.INSPECT_MACHINE;
        if (AyanamiAction.EXAMINE_ITEM.getId()
            .equals(id)) return AyanamiAction.EXAMINE_ITEM;
        return AyanamiAction.fromId(id);
    }

    /** Total world time when the server selected the current animation preset. */
    public long getActionStartTick() {
        long high = dataWatcher.getWatchableObjectInt(ACTION_TICK_HIGH_WATCHER);
        long low = dataWatcher.getWatchableObjectInt(ACTION_TICK_LOW_WATCHER) & 0xFFFFFFFFL;
        return (high << 32) | low;
    }

    /** Resolves the server-selected gaze target on either side, when present in this world. */
    public EntityPlayer getFocusedPlayer() {
        AyanamiAction action = getAction();
        if (dataWatcher.getWatchableObjectByte(BLOCK_LOOK_WATCHER) != 0 || action == AyanamiAction.AWAKENING
            || action == AyanamiAction.EXAMINE_ITEM) return null;
        int id = dataWatcher.getWatchableObjectInt(DIALOGUE_PLAYER_WATCHER);
        if (id == NO_FOCUSED_PLAYER) id = dataWatcher.getWatchableObjectInt(FOCUSED_PLAYER_WATCHER);
        if (worldObj == null || id == NO_FOCUSED_PLAYER || !isEntityAlive()) return null;

        Entity entity = worldObj.getEntityByID(id);
        if (entity instanceof EntityPlayer player && player.isEntityAlive() && !player.isInvisible()) return player;
        return null;
    }

    private boolean nearby(EntityPlayer player) {
        return player != null && player.isEntityAlive()
            && player.worldObj == worldObj
            && getDistanceSqToEntity(player) <= GAZE_RANGE_SQUARED;
    }

    @Override
    protected boolean interact(EntityPlayer player) {
        if (worldObj.isRemote) return true;
        if (!(player instanceof EntityPlayerMP opener) || !canOpenHandMenu(opener)) return true;
        opener.openGui(
            com.newmaa.othtech.OTHTechnology.instance,
            com.newmaa.othtech.common.container.AyanamiHandGuiHandler.GUI_ID,
            worldObj,
            getEntityId(),
            0,
            0);
        return true;
    }

    public boolean canOpenHandMenu(EntityPlayer player) {
        return !(player instanceof FakePlayer) && isEntityAlive() && getHealth() > 0F && nearby(player);
    }

    private boolean canEditHand(EntityPlayerMP player) {
        if (worldObj.isRemote || !canOpenHandMenu(player)) return false;
        EntityPlayerMP partner = activeDialoguePlayer();
        if (awakeningUntil != 0 || retaliating()
            || applyingPersonalAction
            || pendingItemHold != null
            || (partner != null && partner != player)) {
            tell(player, "handoff_busy");
            return false;
        }
        return true;
    }

    public boolean placeHandItem(EntityPlayerMP giver, ItemStack offered) {
        if (!canEditHand(giver) || getHeldItem() != null || offered == null || offered.stackSize != 1) return false;
        if (getAction().isQuiet()) {
            setAction(AyanamiAction.STANDING, worldObj.getTotalWorldTime());
            if (standPending) {
                tell(giver, "pose_ceiling");
                return false;
            }
        }
        setPersonalItem(0, offered.copy(), giver.getUniqueID());
        return true;
    }

    public boolean mayTakeHandItem(EntityPlayerMP player) {
        if (!canEditHand(player) || getHeldItem() == null) return false;
        if (itemCustodian == null || itemCustodian.equals(player.getUniqueID())) return true;
        tell(player, "not_custodian");
        return false;
    }

    public void finishHandTake(EntityPlayerMP player, ItemStack remainder) {
        ItemStack prior = getHeldItem();
        ItemStack taken = null;
        // The container calls us after placing the copy on the cursor or successfully merging it.
        if (prior != null) {
            int count = prior.stackSize - (remainder == null ? 0 : remainder.stackSize);
            if (count > 0) {
                taken = prior.copy();
                taken.stackSize = count;
            }
        }
        setPersonalItem(0, remainder, itemCustodian);
        if (taken != null) AyanamiDialogue.recordHandoff(player, this, taken, false, false);
        if (remainder == null) eventSpeech.privateLine(player, LocalLine.RETURNED);
    }

    public void notifyHandItemPlaced(EntityPlayerMP giver, ItemStack accepted) {
        // The container has already decremented the player's stack; placeHandItem alone is not a commit.
        if (worldObj.isRemote || accepted == null
            || !giver.getUniqueID()
                .equals(itemCustodian)
            || !ItemStack.areItemStacksEqual(accepted, getHeldItem())) return;
        boolean spear = accepted.getItem() instanceof ItemLonginus;
        boolean firstAwakening = spear && !longinusAwakened;
        AyanamiDialogue.recordHandoff(giver, this, accepted, true, firstAwakening);
        if (getAction() == AyanamiAction.WAVE) {
            dialogueGestureUntil = 0;
            setAction(AyanamiAction.STANDING, worldObj.getTotalWorldTime());
        }
        if (spear) {
            if (firstAwakening) {
                longinusAwakened = true;
                long now = worldObj.getTotalWorldTime();
                awakeningUntil = now + AWAKENING_TICKS;
                awakeningLineAt = now + 47;
                awakeningRecipient = giver;
                dialogueGestureUntil = 0;
                getNavigator().clearPathEntity();
                clearBlockLook();
                eventSpeech.cancelAmbient();
                setAction(AyanamiAction.AWAKENING, now);
            } else {
                examineHandItem(giver, accepted);
                eventSpeech.privateLine(giver, LocalLine.LONGINUS_AGAIN);
            }
        } else {
            examineHandItem(giver, accepted);
            eventSpeech.privateLine(giver, LocalLine.RECEIVED);
        }
    }

    private void examineHandItem(EntityPlayerMP giver, ItemStack accepted) {
        if (worldObj.isRemote || !canOpenHandMenu(giver)
            || awakeningUntil != 0
            || retaliating()
            || !ItemStack.areItemStacksEqual(accepted, getHeldItem())) return;
        long now = worldObj.getTotalWorldTime();
        dialogueGestureUntil = now + EXAMINE_ITEM_TICKS;
        examineItemRevision = personalInventoryRevision;
        clearBlockLook();
        getNavigator().clearPathEntity();
        if (onGround) motionX = motionZ = 0D;
        eventSpeech.cancelAmbient();
        setAction(AyanamiAction.EXAMINE_ITEM, now);
    }

    public ItemStack getPersonalItem(int slot) {
        ItemStack stack = personalItem(slot);
        return stack == null || stack.stackSize <= 0 ? null : stack.copy();
    }

    public long getPersonalInventoryRevision() {
        return personalInventoryRevision;
    }

    public boolean hasDialogueItemLease(Object session, EntityPlayerMP player) {
        return !worldObj.isRemote && isEntityAlive()
            && session != null
            && player != null
            && dialogueSession == session
            && activeDialoguePlayer() == player
            && awakeningUntil == 0
            && !retaliating();
    }

    private ItemStack personalItem(int slot) {
        return slot == 0 ? getHeldItem() : slot > 0 && slot <= PERSONAL_SLOTS ? pockets[slot - 1] : null;
    }

    private UUID personalCustodian(int slot) {
        return slot == 0 ? itemCustodian : pocketCustodians[slot - 1];
    }

    private int firstEmptyPocket() {
        for (int i = 1; i <= PERSONAL_SLOTS; i++) if (personalItem(i) == null) return i;
        return -1;
    }

    @Override
    public void setCurrentItemOrArmor(int slot, ItemStack stack) {
        super.setCurrentItemOrArmor(slot, stack);
        if (slot == 0) {
            itemCustodian = null;
            personalInventoryRevision++;
        }
    }

    private void setPersonalItem(int slot, ItemStack stack, UUID giver) {
        if (slot == 0) {
            setCurrentItemOrArmor(0, stack);
            itemCustodian = stack == null ? null : giver;
        } else {
            pockets[slot - 1] = stack;
            pocketCustodians[slot - 1] = stack == null ? null : giver;
            personalInventoryRevision++;
        }
    }

    /** Only a live dialogue result may request one exact operation on Rei's own unchanged slot. */
    public String applyPersonalItemAction(String verb, int slot, ItemStack expected, long revision,
        BooleanSupplier stillValid, Consumer<String> completion) {
        if (worldObj.isRemote || !isEntityAlive() || activeDialoguePlayer() == null) return "item_session";
        long now = worldObj.getTotalWorldTime();
        if (awakeningUntil != 0 || retaliating()
            || applyingPersonalAction
            || pendingItemHold != null
            || now < nextPersonalAction) return "item_busy";
        ItemStack stack = personalItem(slot);
        if (verb == null || revision != personalInventoryRevision
            || expected == null
            || stack == null
            || stack.stackSize <= 0
            || !ItemStack.areItemStacksEqual(stack, expected)) return "item_changed";
        UUID giver = personalCustodian(slot);
        applyingPersonalAction = true;
        try {
            switch (verb) {
                case "hold":
                    if (slot == 0 || (getHeldItem() != null && getHeldItem().stackSize != 1)) return "item_unsupported";
                    if (getAction().isQuiet()) {
                        setAction(AyanamiAction.STANDING, now);
                        if (standPending) return "item_busy";
                    }
                    setPersonalItem(slot, getHeldItem(), itemCustodian);
                    setPersonalItem(0, stack, giver);
                    break;
                case "drop":
                    if (!dropPersonalItem(slot, stack, giver)) return "item_unsupported";
                    break;
                case "left_click":
                    if (slot != 0) return "item_unsupported";
                    if (getAction() == AyanamiAction.INSPECT_MACHINE) clearBlockLook();
                    dialogueGestureUntil = 0;
                    strikeUntil = now + STRIKE_TICKS;
                    setAction(AyanamiAction.STRIKE, now);
                    // The rig handles the visible swing; trusted items can also receive Forge's swing hook.
                    if (AyanamiDialogue.allowsNativeItemClick(Item.itemRegistry.getNameForObject(stack.getItem()))) {
                        nextPersonalAction = now + 20;
                        personalInventoryRevision++;
                        swingItem();
                        if (stack == getHeldItem() && stack.stackSize <= 0) setPersonalItem(0, null, null);
                    }
                    break;
                case "right_click":
                case "hold_right":
                    if (slot != 0 || stack.stackSize != 1) return "item_unsupported";
                    if (AyanamiItemUse.canConsume(stack, "eat")) consumePersonalItem(slot, stack, giver, "eat");
                    else if (AyanamiItemUse.canConsume(stack, "use")) consumePersonalItem(slot, stack, giver, "use");
                    else {
                        String id = Item.itemRegistry.getNameForObject(stack.getItem());
                        if (!AyanamiDialogue.allowsNativeItemClick(id)) return "item_not_allowed";
                        nextPersonalAction = now + 20;
                        // Remove the unit before a mod hook can re-enter entity events (e.g. death/drop callbacks).
                        setPersonalItem(slot, null, null);
                        AyanamiItemClick.Result result = AyanamiItemClick
                            .rightClick(this, stack.copy(), "hold_right".equals(verb));
                        if (result.hold != null) {
                            pendingItemHold = result.hold;
                            pendingItemValidity = stillValid;
                            pendingItemCompletion = completion;
                            pendingItemGiver = giver;
                            return null;
                        }
                        if (!isDead && personalItem(slot) == null) {
                            setPersonalItem(slot, result.replacement, giver);
                        }
                        if (!result.success) return result.reason;
                    }
                    break;
                case "eat":
                case "use":
                    if (stack.stackSize != 1 || !AyanamiItemUse.canConsume(stack, verb)) return "item_unsupported";
                    consumePersonalItem(slot, stack, giver, verb);
                    break;
                default:
                    return "item_unsupported";
            }
            nextPersonalAction = now + 20;
            return "";
        } finally {
            applyingPersonalAction = false;
        }
    }

    private void tickPersonalItemHold() {
        if (pendingItemHold == null) return;
        if (awakeningUntil != 0 || retaliating() || getHeldItem() != null || !pendingItemValidity.getAsBoolean()) {
            settlePersonalItemHold(pendingItemHold.cancel(), "item_interrupted");
            return;
        }
        applyingPersonalAction = true;
        try {
            AyanamiItemClick.Result result = pendingItemHold.tick(this);
            if (result != null) settlePersonalItemHold(
                result,
                isEntityAlive() ? (result.success ? "" : result.reason) : "item_interrupted",
                !isDead);
        } finally {
            applyingPersonalAction = false;
        }
    }

    private void settlePersonalItemHold(AyanamiItemClick.Result result, String status) {
        settlePersonalItemHold(result, status, true);
    }

    private void settlePersonalItemHold(AyanamiItemClick.Result result, String status, boolean restore) {
        UUID giver = pendingItemGiver;
        Consumer<String> completion = pendingItemCompletion;
        pendingItemHold = null;
        pendingItemGiver = null;
        pendingItemValidity = null;
        pendingItemCompletion = null;
        if (restore && getHeldItem() == null) setPersonalItem(0, result.replacement, giver);
        else if (restore && result.replacement != null) {
            int pocket = firstEmptyPocket();
            if (pocket >= 0) setPersonalItem(pocket, result.replacement, giver);
        }
        if (completion != null) completion.accept(status);
    }

    private void consumePersonalItem(int slot, ItemStack stack, UUID giver, String verb) {
        setPersonalItem(slot, null, null);
        ItemStack container = AyanamiItemUse.consume(this, stack, verb);
        if (container != null && isEntityAlive() && personalItem(slot) == null) {
            setPersonalItem(slot, container, giver);
        }
        worldObj.playSoundAtEntity(this, "eat".equals(verb) ? "random.eat" : "random.drink", 0.6F, 1F);
    }

    private boolean dropPersonalItem(int slot, ItemStack stack, UUID giver) {
        if (stack.getItem() == null || !usesVanillaDropEntity(stack.getItem())) return false;
        ItemStack unit = stack.copy();
        unit.stackSize = 1;
        EntityItem drop = new EntityItem(worldObj, posX, posY + 0.2D, posZ, unit);
        drop.motionX = 0D;
        drop.motionY = 0.08D;
        drop.motionZ = 0D;
        drop.delayBeforeCanPickup = 30;
        drop.func_145799_b("Ayanami"); // Do not re-collect this as a naturally abandoned item.
        // Keep the slot untouched if another mod vetoes spawning an item entity.
        if (!worldObj.spawnEntityInWorld(drop)) return false;
        if (!isEntityAlive() || personalItem(slot) != stack) {
            drop.setDead();
            return false;
        }
        if (stack.stackSize == 1) setPersonalItem(slot, null, null);
        else {
            ItemStack remainder = stack.copy();
            remainder.stackSize--;
            setPersonalItem(slot, remainder, giver);
        }
        return true;
    }

    private static boolean usesVanillaDropEntity(Item item) {
        try {
            return item.getClass()
                .getMethod("hasCustomEntity", ItemStack.class)
                .getDeclaringClass() == Item.class;
        } catch (ReflectiveOperationException | SecurityException e) {
            return false;
        }
    }

    private static void tell(EntityPlayerMP player, String key) {
        player.addChatMessage(new ChatComponentTranslation("oth.ayanami.interact." + key));
    }

    public void markEntryPlugOrigin() {
        if (!worldObj.isRemote) arrivalOrigin = ORIGIN_ENTRY_PLUG;
    }

    public String getArrivalOrigin() {
        return arrivalOrigin == ORIGIN_ENTRY_PLUG ? "entry_plug"
            : arrivalOrigin == ORIGIN_LEGACY_UNSPECIFIED ? "legacy_unspecified" : "unknown";
    }

    public void notifyEntryPlugAwakening(EntityPlayerMP player) {
        if (!worldObj.isRemote && arrivalOrigin == ORIGIN_ENTRY_PLUG && nearby(player)) {
            arrivalWakeRecipient = player;
            arrivalWakeLineAt = worldObj.getTotalWorldTime() + 4;
        }
    }

    public void lookAtDialogueBlock(int x, int y, int z) {
        if (worldObj.isRemote || activeDialoguePlayer() == null
            || awakeningUntil != 0
            || retaliating()
            || getAction().isQuiet()
            || getAction() == AyanamiAction.INSPECT_MACHINE
            || getAction() == AyanamiAction.EXAMINE_ITEM
            || !canLookAtDialogueBlock(x, y, z)) return;
        beginBlockLook(x, y, z, worldObj.getTotalWorldTime() + 30);
    }

    /** Starts presentation only; the observation layer validates the loaded TE and line of sight first. */
    public void inspectDialogueBlock(Object session, EntityPlayerMP player, int x, int y, int z) {
        if (!hasDialogueItemLease(session, player) || getAction() != AyanamiAction.STANDING
            || dialogueGestureUntil != 0
            || applyingPersonalAction
            || pendingItemHold != null
            || !canLookAtDialogueBlock(x, y, z)) return;
        long now = worldObj.getTotalWorldTime();
        dialogueGestureUntil = now + INSPECT_MACHINE_TICKS;
        beginBlockLook(x, y, z, dialogueGestureUntil);
        setAction(AyanamiAction.INSPECT_MACHINE, now);
    }

    private boolean canLookAtDialogueBlock(int x, int y, int z) {
        return getDistanceSq(x + 0.5D, y + 0.5D, z + 0.5D) <= GAZE_RANGE_SQUARED && worldObj.blockExists(x, y, z);
    }

    private void beginBlockLook(int x, int y, int z, long until) {
        lookBlockX = x;
        lookBlockY = y;
        lookBlockZ = z;
        blockLookUntil = until;
        dataWatcher.updateObject(BLOCK_LOOK_WATCHER, (byte) 1);
    }

    private void clearBlockLook() {
        blockLookUntil = 0;
        dataWatcher.updateObject(BLOCK_LOOK_WATCHER, (byte) 0);
    }

    private void updateWanderEvents(long now) {
        if (activeDialoguePlayer() != null || awakeningUntil != 0
            || getAction() == AyanamiAction.EXAMINE_ITEM
            || retaliating()
            || getNavigator().noPath()
            || !onGround) return;
        if (now >= nextAmbientCheck && worldObj.getClosestPlayerToEntity(this, 12D) != null) {
            nextAmbientCheck = now + 900 + rand.nextInt(600);
            if (rand.nextInt(3) == 0) {
                int x = MathHelper.floor_double(posX);
                int y = MathHelper.floor_double(posY);
                int z = MathHelper.floor_double(posZ);
                byte line = (byte) (worldObj.isRaining() && worldObj.canBlockSeeTheSky(x, y, z) ? 1
                    : !worldObj.isDaytime() ? 2 : 3 + rand.nextInt(2));
                eventSpeech.selfTalk(line);
            }
        }
        if (getHeldItem() == null && now >= nextPickupCheck) {
            nextPickupCheck = now + 100;
            if (rand.nextInt(200) == 0) tryPickUpOwnerlessDrop();
        }
    }

    private void tryPickUpOwnerlessDrop() {
        // No general Forge 1.7.10 claim/pickup permission API for NPCs. Fail closed on public servers.
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || !server.isSinglePlayer() || server.getConfigurationManager().playerEntityList.size() != 1)
            return;
        EntityPlayer player = worldObj.getClosestPlayerToEntity(this, 12D);
        if (player == null || player != server.getConfigurationManager().playerEntityList.get(0)) return;
        for (EntityItem item : worldObj
            .getEntitiesWithinAABB(EntityItem.class, boundingBox.expand(0.55D, 0.3D, 0.55D))) {
            if (item.isDead || item.ticksExisted < 200
                || item.delayBeforeCanPickup > 0
                || item.func_145798_i() != null
                || item.func_145800_j() != null) continue;
            ItemStack stack = item.getEntityItem();
            if (stack.stackSize < 1 || stack.getItem() == null || !getEntitySenses().canSee(item)) continue;
            int x = MathHelper.floor_double(item.posX);
            int y = MathHelper.floor_double(item.posY);
            int z = MathHelper.floor_double(item.posZ);
            if (!worldObj.blockExists(x, y, z) || !worldObj.canMineBlock(player, x, y, z)) continue;
            ItemStack taken = stack.splitStack(1);
            if (stack.stackSize == 0) item.setDead();
            else item.setEntityItemStack(stack);
            setPersonalItem(0, taken, player.getUniqueID());
            return;
        }
    }

    @Override
    public ModularPanel buildUI(EntityGuiData data, PanelSyncManager syncManager, UISettings settings) {
        return AyanamiChatGui.build(this, data, syncManager, settings);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModularScreen createScreen(EntityGuiData data, ModularPanel panel) {
        return new ModularScreen("123technology", panel).pausesGame(false)
            .drawDarkBackground(false);
    }

    public boolean isInDialogue() {
        return dataWatcher.getWatchableObjectInt(DIALOGUE_PLAYER_WATCHER) != NO_FOCUSED_PLAYER;
    }

    /** Server-tick lease: whichever open conversation claims this NPC first owns its attention. */
    public boolean holdForConversation(Object session, EntityPlayerMP player) {
        if (worldObj.isRemote || !isEntityAlive()
            || retaliating()
            || player.worldObj != worldObj
            || !player.isEntityAlive()
            || player.getDistanceSqToEntity(this) > GAZE_RANGE_SQUARED) return false;
        EntityPlayerMP current = activeDialoguePlayer();
        if (current != null && dialogueSession != session && current != player) return false;
        // The same panel renews its focus every tick. Only a new conversation interrupts a pose.
        if (getAction().isQuiet() && !standPending && (current == null || dialogueSession != session)) {
            setAction(AyanamiAction.STANDING, worldObj.getTotalWorldTime());
        }
        if (current == null && !getNavigator().noPath() && onGround) {
            motionX = 0;
            motionZ = 0;
        }
        if (dialogueSession != session) clearBlockLook();
        eventSpeech.cancelAmbient();
        dialogueSession = session;
        dialoguePlayer = player;
        dialogueHoldUntil = worldObj.getTotalWorldTime() + 5;
        dataWatcher.updateObject(DIALOGUE_PLAYER_WATCHER, player.getEntityId());
        getNavigator().clearPathEntity();
        return true;
    }

    private EntityPlayerMP activeDialoguePlayer() {
        EntityPlayerMP player = dialoguePlayer;
        return player != null && worldObj.getTotalWorldTime() < dialogueHoldUntil
            && player.worldObj == worldObj
            && player.isEntityAlive()
            && player.getDistanceSqToEntity(this) <= GAZE_RANGE_SQUARED ? player : null;
    }

    @Override
    protected void updateAITick() {
        super.updateAITick();
        if (retaliating()) {
            updateRetaliation();
            return;
        }
        EntityPlayerMP player = activeDialoguePlayer();
        if (awakeningUntil != 0) {
            getNavigator().clearPathEntity();
            setAIMoveSpeed(0F);
            return;
        }
        if (getAction() == AyanamiAction.EXAMINE_ITEM) {
            getNavigator().clearPathEntity();
            setAIMoveSpeed(0F);
            if (player != null) return;
        }
        if (player == null) return;
        getNavigator().clearPathEntity();
        setAIMoveSpeed(0F);
        double dx = (blockLookUntil != 0 ? lookBlockX + 0.5D : player.posX) - posX;
        double dz = (blockLookUntil != 0 ? lookBlockZ + 0.5D : player.posZ) - posZ;
        if (dx * dx + dz * dz > 0.0001) {
            float desiredYaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90F;
            rotationYaw += MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(desiredYaw - rotationYaw), -18F, 18F);
        }
        if (blockLookUntil != 0) getLookHelper()
            .setLookPosition(lookBlockX + 0.5D, lookBlockY + 0.5D, lookBlockZ + 0.5D, 30F, getVerticalFaceSpeed());
        else getLookHelper().setLookPositionWithEntity(player, 24F, getVerticalFaceSpeed());
    }

    /** Snapshot before the HTTP request; re-evaluate on the server when the reply arrives. */
    public EnumSet<AyanamiAction> dialogueGestures(Object session, EntityPlayerMP player, boolean enabled) {
        EnumSet<AyanamiAction> allowed = EnumSet.noneOf(AyanamiAction.class);
        if (!enabled || !hasDialogueItemLease(session, player)
            || dialogueGestureUntil != 0
            || getAction() != AyanamiAction.STANDING
            || pendingItemHold != null
            || applyingPersonalAction
            || blockLookUntil != 0
            || getHealth() <= 0) return allowed;
        allowed.add(AyanamiAction.NOD);
        allowed.add(AyanamiAction.LOOK_AROUND);
        if (getHeldItem() != null) return allowed;
        allowed.add(AyanamiAction.WAVE);
        if (onGround && !isInWater() && !isRiding()) {
            allowed.add(AyanamiAction.LOOK_AT_PALM);
            allowed.add(AyanamiAction.TURN_TO_SOUND);
            if (hasRecoverySpace()) allowed.add(AyanamiAction.HUG_KNEES);
        }
        return allowed;
    }

    public boolean playDialogueGesture(Object session, EntityPlayerMP player, AyanamiAction action) {
        if (!dialogueGestures(session, player, true).contains(action) || action.dialogueTicks() <= 0) return false;
        startGesture(action, worldObj.getTotalWorldTime());
        return true;
    }

    private void startGesture(AyanamiAction action, long now) {
        dialogueGestureUntil = now + action.dialogueTicks();
        if (action.isQuiet()) {
            getNavigator().clearPathEntity();
            motionX = motionZ = 0D;
        }
        setAction(action, now);
    }

    public int getDownedTicksElapsed() {
        return dataWatcher.getWatchableObjectInt(DOWNED_WATCHER);
    }

    @Override
    public void onDeath(DamageSource source) {
        // This is a temporary knockdown, not a vanilla kill: keep the entity, its name, and all equipment.
        if (!worldObj.isRemote && getHealth() <= 0F) startKnockdown();
    }

    @Override
    protected void onDeathUpdate() {
        if (worldObj.isRemote) return;
        if (getDownedTicksElapsed() < 0) startKnockdown(); // Also handles mods that set health directly.
        if (pendingItemHold != null && !applyingPersonalAction) {
            settlePersonalItemHold(pendingItemHold.cancel(), "item_interrupted");
        }
        int elapsed = getDownedTicksElapsed() + 1;
        motionX = motionZ = 0D;
        // Recheck throughout the rise, including the revival tick. A closing trapdoor or a new
        // ceiling sends her back to the seated hold; removing it resumes without a teleport.
        if (elapsed >= RISE_START_TICK && !hasRecoverySpace()) elapsed = RISE_START_TICK - 1;
        if (elapsed < DOWNED_TICKS) {
            dataWatcher.updateObject(DOWNED_WATCHER, elapsed);
            return;
        }
        deathTime = 0;
        setHealth(getMaxHealth());
        extinguish();
        setAir(300);
        revivalProtection = 20;
        dataWatcher.updateObject(DOWNED_WATCHER, -1);
    }

    private boolean hasRecoverySpace() {
        double foot = boundingBox.minY;
        double half = STANDING_WIDTH * 0.5D;
        // Ignore only contact-rounding at the floor. Use block shapes, not nearby entities or drops.
        AxisAlignedBB target = AxisAlignedBB.getBoundingBox(
            posX - half,
            foot + 1.0E-6D,
            posZ - half,
            posX + half,
            foot + AyanamiBounds.MAX_HEIGHT * BODY_SCALE,
            posZ + half);
        return worldObj.func_147461_a(target)
            .isEmpty();
    }

    private void startKnockdown() {
        if (getDownedTicksElapsed() >= 0) return;
        dataWatcher.updateObject(DOWNED_WATCHER, 0);
        deathTime = 0;
        getNavigator().clearPathEntity();
        setAttackTarget(null);
        setRevengeTarget(null);
        assignedAttacker = null;
        strikeUntil = dialogueGestureUntil = awakeningUntil = 0;
        awakeningLineAt = arrivalWakeLineAt = 0;
        awakeningRecipient = arrivalWakeRecipient = null;
        dialoguePlayer = null;
        dialogueSession = null;
        dialogueHoldUntil = 0;
        dataWatcher.updateObject(DIALOGUE_PLAYER_WATCHER, NO_FOCUSED_PLAYER);
        dataWatcher.updateObject(FOCUSED_PLAYER_WATCHER, NO_FOCUSED_PLAYER);
        clearBlockLook();
        eventSpeech.cancelAll();
        motionX = motionZ = 0D;
        setAction(AyanamiAction.STANDING, worldObj.getTotalWorldTime());
        if (pendingItemHold != null && !applyingPersonalAction) {
            settlePersonalItemHold(pendingItemHold.cancel(), "item_interrupted");
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (getDownedTicksElapsed() >= 0 || (revivalProtection > 0 && source != DamageSource.outOfWorld)) return false;
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && amount > 0F
            && !worldObj.isRemote
            && isEntityAlive()
            && source.getEntity() instanceof EntityLiving attacker
            && validCombatTarget(attacker)
            && AyanamiHostileTargeting.isNaturalAttacker(attacker)
            && !validCombatTarget(assignedAttacker)) {
            startRetaliation(attacker);
        }
        return hurt;
    }

    private boolean validCombatTarget(EntityLiving target) {
        return target != null && target.worldObj == worldObj
            && target.isEntityAlive()
            && worldObj.difficultySetting != EnumDifficulty.PEACEFUL
            && worldObj.getEntityByID(target.getEntityId()) == target;
    }

    private boolean retaliating() {
        return assignedAttacker != null || strikeUntil != 0;
    }

    private void startRetaliation(EntityLiving attacker) {
        long now = worldObj.getTotalWorldTime();
        assignedAttacker = attacker;
        strikeAt = 0;
        nextAttackPath = now;
        // Finish a first-time awakening even if an enemy interrupts the conversation.
        dialoguePlayer = null;
        dialogueSession = null;
        dialogueHoldUntil = 0;
        dataWatcher.updateObject(DIALOGUE_PLAYER_WATCHER, NO_FOCUSED_PLAYER);
        dataWatcher.updateObject(FOCUSED_PLAYER_WATCHER, NO_FOCUSED_PLAYER);
        dialogueGestureUntil = 0;
        clearBlockLook();
        eventSpeech.cancelAmbient();
        getNavigator().clearPathEntity();
        if (awakeningUntil == 0 && strikeUntil == 0) setAction(AyanamiAction.STANDING, now);
    }

    private void updateRetaliation() {
        EntityLiving target = assignedAttacker;
        if (!validCombatTarget(target)) {
            assignedAttacker = null;
            strikeAt = 0;
            getNavigator().clearPathEntity();
            return;
        }
        if (awakeningUntil != 0) return;
        long now = worldObj.getTotalWorldTime();
        getLookHelper().setLookPositionWithEntity(target, 30F, getVerticalFaceSpeed());
        if (strikeUntil != 0) {
            if (strikeAt != 0 && now >= strikeAt) {
                strikeAt = 0;
                if (withinMeleeReach(target, thrusting)) strike(target, thrusting);
            }
            return;
        }
        boolean spear = hasLonginus();
        if (withinMeleeReach(target, spear)) {
            getNavigator().clearPathEntity();
            if (onGround) {
                motionX = 0D;
                motionZ = 0D;
            }
            rotationYaw = (float) Math.toDegrees(Math.atan2(target.posZ - posZ, target.posX - posX)) - 90F;
            renderYawOffset = rotationYaw;
            thrusting = spear;
            strikeAt = now + (spear ? 3 : 4);
            strikeUntil = now + (spear ? THRUST_TICKS : STRIKE_TICKS);
            setAction(spear ? AyanamiAction.THRUST : AyanamiAction.STRIKE, now);
            swingItem();
        } else if (now >= nextAttackPath) {
            nextAttackPath = now + (spear ? 5 : 10);
            // Navigator respects blocks; never teleport, cross unloaded chunks or damage through walls.
            getNavigator().tryMoveToEntityLiving(target, spear ? 1.85D : 1.15D);
        }
    }

    private boolean hasLonginus() {
        ItemStack held = getHeldItem();
        return held != null && held.getItem() instanceof ItemLonginus;
    }

    private boolean withinMeleeReach(EntityLiving target, boolean spear) {
        double reach = (spear ? 2.2D : width * 2D) + target.width * 0.5D;
        return getDistanceSqToEntity(target) <= reach * reach && getEntitySenses().canSee(target);
    }

    private void strike(EntityLiving target, boolean spear) {
        ItemStack held = getHeldItem();
        DamageSource source = DamageSource.causeMobDamage(this);
        // A Longinus thrust deals lethal damage to ordinary mobs, but still goes through Forge's damage hooks,
        // enemy immunities and the normal death/loot path. Protected targets are never force-removed.
        double damage = spear && hasLonginus() ? Math.max(40D, (target.getHealth() + target.getAbsorptionAmount()) * 4D)
            : getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue()
                + EnchantmentHelper.getEnchantmentModifierLiving(this, target);
        if (!Double.isFinite(damage) || damage <= 0D) return;
        if (spear && hasLonginus()) source.setDamageBypassesArmor();
        if (target.attackEntityFrom(source, (float) Math.min(damage, spear ? Float.MAX_VALUE : 40D)) && held != null
            && held == getHeldItem()
            && held.isItemStackDamageable()) {
            held.damageItem(1, this);
            personalInventoryRevision++;
            if (held.stackSize <= 0) setPersonalItem(0, null, null);
        }
    }

    @Override
    protected void dropEquipment(boolean recentlyHit, int looting) {
        if (pendingItemHold != null && !applyingPersonalAction) {
            settlePersonalItemHold(pendingItemHold.cancel(), "item_interrupted");
        }
        super.dropEquipment(recentlyHit, looting);
        // Vanilla has queued the drop but leaves equipment on a dying entity until it is removed.
        setPersonalItem(0, null, null);
        // Forge captures these together with vanilla equipment before firing LivingDropsEvent.
        for (int i = 1; i <= PERSONAL_SLOTS; i++) {
            ItemStack stack = personalItem(i);
            if (stack == null) continue;
            setPersonalItem(i, null, null);
            entityDropItem(stack, 0.5F);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        if (pendingItemHold != null && !applyingPersonalAction) {
            settlePersonalItemHold(pendingItemHold.cancel(), "item_interrupted");
        }
        super.writeEntityToNBT(nbt);
        int downed = getDownedTicksElapsed();
        nbt.setInteger(DOWNED_TAG, downed);
        // Recovery is derived only from the saved elapsed tick, never persisted as an idle action.
        boolean temporary = downed >= 0 || dialogueGestureUntil != 0 || awakeningUntil != 0 || strikeUntil != 0;
        // A temporary seated gesture may be saved under a newly placed ceiling. Check space on load.
        boolean resumeSeated = temporary && getAction() == AyanamiAction.HUG_KNEES;
        nbt.setString(ACTION_TAG, (temporary && !resumeSeated ? AyanamiAction.STANDING : getAction()).getId());
        nbt.setLong(ACTION_START_TICK_TAG, temporary && !resumeSeated ? 0 : getActionStartTick());
        if (resumeSeated || (standPending && !temporary)) nbt.setBoolean(STAND_PENDING_TAG, true);
        UUID followId = following.target();
        if (followId != null) {
            nbt.setLong("AyanamiFollowMost", followId.getMostSignificantBits());
            nbt.setLong("AyanamiFollowLeast", followId.getLeastSignificantBits());
        }
        nbt.setByte("AyanamiArrivalOrigin", arrivalOrigin);
        nbt.setBoolean("AyanamiLonginusAwakened", longinusAwakened);
        if (itemCustodian != null && getHeldItem() != null) {
            nbt.setLong("AyanamiItemCustodianMost", itemCustodian.getMostSignificantBits());
            nbt.setLong("AyanamiItemCustodianLeast", itemCustodian.getLeastSignificantBits());
        }
        NBTTagList savedPockets = new NBTTagList();
        for (int i = 1; i <= PERSONAL_SLOTS; i++) {
            ItemStack stack = personalItem(i);
            if (stack == null) continue;
            NBTTagCompound entry = new NBTTagCompound();
            entry.setByte("Slot", (byte) i);
            NBTTagCompound content = new NBTTagCompound();
            stack.writeToNBT(content);
            entry.setTag("Stack", content);
            UUID giver = personalCustodian(i);
            if (giver != null) {
                entry.setLong("GiverMost", giver.getMostSignificantBits());
                entry.setLong("GiverLeast", giver.getLeastSignificantBits());
            }
            savedPockets.appendTag(entry);
        }
        nbt.setTag("AyanamiPockets", savedPockets);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        deathTime = 0;
        following.restore(
            nbt.hasKey("AyanamiFollowMost", 4) && nbt.hasKey("AyanamiFollowLeast", 4)
                ? new UUID(nbt.getLong("AyanamiFollowMost"), nbt.getLong("AyanamiFollowLeast"))
                : null);
        idlePose.reset();
        int downed = nbt.hasKey(DOWNED_TAG) ? nbt.getInteger(DOWNED_TAG) : -1;
        dataWatcher.updateObject(DOWNED_WATCHER, Math.max(-1, Math.min(DOWNED_TICKS - 1, downed)));
        if (downed >= 0) setHealth(0F);
        setEquipmentDropChance(0, 2F);
        // Both the former clone pod and older entry plugs used the same origin flag.
        arrivalOrigin = nbt.hasKey("AyanamiArrivalOrigin", 99) ? nbt.getByte("AyanamiArrivalOrigin")
            : (nbt.getBoolean("AyanamiClonePodAwakened") ? ORIGIN_LEGACY_UNSPECIFIED : 0);
        longinusAwakened = nbt.getBoolean("AyanamiLonginusAwakened");
        itemCustodian = getHeldItem() != null && nbt.hasKey("AyanamiItemCustodianMost", 4)
            && nbt.hasKey("AyanamiItemCustodianLeast", 4)
                ? new UUID(nbt.getLong("AyanamiItemCustodianMost"), nbt.getLong("AyanamiItemCustodianLeast"))
                : null;
        Arrays.fill(pockets, null);
        Arrays.fill(pocketCustodians, null);
        NBTTagList savedPockets = nbt.getTagList("AyanamiPockets", 10);
        for (int i = 0; i < Math.min(savedPockets.tagCount(), PERSONAL_SLOTS); i++) {
            NBTTagCompound entry = savedPockets.getCompoundTagAt(i);
            int slot = entry.getByte("Slot");
            if (slot < 1 || slot > PERSONAL_SLOTS || personalItem(slot) != null || !entry.hasKey("Stack", 10)) continue;
            ItemStack stack = ItemStack.loadItemStackFromNBT(entry.getCompoundTag("Stack"));
            if (stack == null || stack.getItem() == null || stack.stackSize != 1) continue;
            UUID giver = entry.hasKey("GiverMost", 4) && entry.hasKey("GiverLeast", 4)
                ? new UUID(entry.getLong("GiverMost"), entry.getLong("GiverLeast"))
                : null;
            setPersonalItem(slot, stack, giver);
        }
        personalInventoryRevision++;
        func_110163_bv(); // Also persist when loaded from command NBT without a PersistenceRequired tag.
        // Old hand-panel loops have no stop button any more. Only sitting can persist on the NPC.
        AyanamiAction savedAction = downed < 0
            && AyanamiAction.fromId(nbt.getString(ACTION_TAG)) == AyanamiAction.HUG_KNEES ? AyanamiAction.HUG_KNEES
                : AyanamiAction.STANDING;
        setAction(savedAction, Math.max(0L, nbt.getLong(ACTION_START_TICK_TAG)));
        standPending = savedAction == AyanamiAction.HUG_KNEES
            && (nbt.getBoolean(STAND_PENDING_TAG) || getHeldItem() != null);
    }

    private void setAction(AyanamiAction action, long startTick) {
        // A block may have been placed overhead since sitting down. Retry from onUpdate when it clears.
        if (getAction().isQuiet() && action == AyanamiAction.STANDING) dialogueGestureUntil = 0;
        standPending = action != AyanamiAction.HUG_KNEES && getAction() == AyanamiAction.HUG_KNEES
            && !hasRecoverySpace();
        if (standPending) return;
        dataWatcher.updateObject(ACTION_TICK_LOW_WATCHER, (int) startTick);
        dataWatcher.updateObject(ACTION_TICK_HIGH_WATCHER, (int) (startTick >>> 32));
        dataWatcher.updateObject(ACTION_WATCHER, action.getId());
    }

    /** The normal creature AI scheduler runs this task server-side only. */
    private final class LookAtNearestPlayer extends EntityAIBase {

        private EntityPlayer target;

        private LookAtNearestPlayer() {
            setMutexBits(2); // Own the look control, without blocking the wander task's movement control.
        }

        @Override
        public boolean shouldExecute() {
            return selectTarget();
        }

        @Override
        public boolean continueExecuting() {
            return selectTarget();
        }

        private boolean selectTarget() {
            if (retaliating()) return false;
            target = activeDialoguePlayer();
            if (target != null) return true;
            double bestDistance = GAZE_RANGE_SQUARED;
            for (EntityPlayer player : worldObj.playerEntities) {
                if (!player.isEntityAlive() || player.isInvisible() || player.isPlayerSleeping()) continue;
                double distance = getDistanceSqToEntity(player);
                if (distance > bestDistance
                    || (distance == bestDistance && target != null && player.getEntityId() >= target.getEntityId()))
                    continue;
                if (!getEntitySenses().canSee(player)) continue;
                target = player;
                bestDistance = distance;
            }
            return target != null;
        }

        @Override
        public void updateTask() {
            getLookHelper().setLookPositionWithEntity(target, 10.0F, getVerticalFaceSpeed());
            dataWatcher.updateObject(FOCUSED_PLAYER_WATCHER, target.getEntityId());
        }

        @Override
        public void resetTask() {
            target = null;
            dataWatcher.updateObject(FOCUSED_PLAYER_WATCHER, NO_FOCUSED_PLAYER);
        }
    }
}
