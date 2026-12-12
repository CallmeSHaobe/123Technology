package com.newmaa.othtech.event;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.blocks.BlockEva00EntryPlug;
import com.newmaa.othtech.common.blocks.te.OTEEva00EntryPlug;
import com.newmaa.othtech.common.entity.EntityEva00EntryPlug;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** One shared crash per overworld, including existing saves. Only checks already loaded terrain. */
public final class EventEvaPlugCrash {

    public static final float MODEL_SCALE = 2.5F;
    public static final float LANDING_PITCH = 2F;
    // Measured support at 2 degrees for the uniformly scaled OBJ, plus the renderer's 0.045-block margin.
    public static final double LANDING_LIFT = 1.05659D;
    private static final int SEARCH_PERIOD = 100;
    private static final int FOOTPRINT = 9;
    private static final double HALF_LENGTH = 7.75D;
    private static final double HALF_WIDTH = 1.70D;
    private static final String DATA_KEY = "oth_eva00_crash";
    private static final String ANNOUNCEMENT = "oth.eva00.crash.landed";

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.world instanceof WorldServer world)
            || world.provider.dimensionId != 0
            || world.playerEntities.isEmpty()) return;
        long now = world.getTotalWorldTime();
        if (now % SEARCH_PERIOD != 0) return;
        State state = state(world);
        if (now < state.retryAt) return;
        if (state.phase == State.LANDED) {
            upgradeExistingHatch(world, state);
            return;
        }
        if (state.phase == State.WAITING) {
            // Integrated server and dedicated server use the same first eligible overworld player rule.
            for (Object entry : world.playerEntities) {
                if (entry instanceof EntityPlayerMP trigger && !(trigger instanceof FakePlayer)
                    && trigger.isEntityAlive()
                    && trigger.ticksExisted >= 60
                    && findSite(world, state, trigger)) {
                    launch(world, state);
                    return;
                }
            }
            return;
        }
        if (!loadedAround(world, state.x, state.z)) return;
        if (world.getTileEntity(state.x, state.y, state.z) instanceof OTEEva00EntryPlug plug
            && state.id.equals(plug.getEventId())) {
            finish(world, state);
            return;
        }
        for (Object entity : world.loadedEntityList) {
            if (entity instanceof EntityEva00EntryPlug plug && !plug.isDead && state.id.equals(plug.getCrashEventId()))
                return;
        }
        EntityPlayerMP witness = witness(world, state);
        if (witness == null) return;
        if (!siteSafe(world, witness, state.x, state.y, state.z, state.yaw)) {
            retry(world, state);
            return;
        }
        launch(world, state);
    }

    private static boolean findSite(WorldServer world, State state, EntityPlayerMP trigger) {
        for (int i = 0; i < 48; i++) {
            // Favor the player's view while still allowing alternatives when standing near buildings.
            double angle = Math.toRadians(trigger.rotationYaw)
                + (world.rand.nextDouble() - .5D) * (i < 16 ? 1.9D : 6.28D);
            int distance = 14 + world.rand.nextInt(42);
            int x = MathHelper.floor_double(trigger.posX - Math.sin(angle) * distance);
            int z = MathHelper.floor_double(trigger.posZ + Math.cos(angle) * distance);
            if (!loadedAround(world, x, z) || descentNearby(world, x, z)) continue;
            int y = world.getTopSolidOrLiquidBlock(x, z);
            if (Math.abs(y - trigger.posY) > 24D || !anchorSafe(world, trigger, x, y, z)) continue;
            int firstHeading = world.rand.nextInt(8);
            for (int turn = 0; turn < 8; turn++) {
                float yaw = ((firstHeading + turn) & 7) * 45F;
                if (!approachClear(world, trigger, x, y, z, yaw)) continue;
                state.id = UUID.randomUUID();
                state.player = trigger.getUniqueID();
                state.x = x;
                state.y = y;
                state.z = z;
                state.yaw = yaw;
                state.phase = State.FALLING;
                state.markDirty();
                return true;
            }
        }
        return false;
    }

    private static boolean descentNearby(WorldServer world, int x, int z) {
        for (Object entry : world.loadedEntityList) {
            if (entry instanceof EntityEva00EntryPlug plug && !plug.isDead
                && Math.abs(plug.posX - (x + .5D)) < 8D
                && Math.abs(plug.posZ - (z + .5D)) < 8D) return true;
        }
        return false;
    }

    private static boolean siteSafe(WorldServer world, EntityPlayerMP player, int x, int y, int z, float yaw) {
        return loadedAround(world, x, z) && anchorSafe(world, player, x, y, z)
            && approachClear(world, player, x, y, z, yaw);
    }

    private static boolean anchorSafe(WorldServer world, EntityPlayerMP player, int x, int y, int z) {
        if (y < 3 || y + EntityEva00EntryPlug.FLIGHT_HEIGHT + 4 >= world.getActualHeight()
            || !world.canBlockSeeTheSky(x, y + 2, z)
            || !World.doesBlockHaveSolidTopSurface(world, x, y - 1, z)) return false;
        for (int dy = 0; dy <= 1; dy++) {
            if (world.getBlock(x, y + dy, z) != Blocks.air || !world.canMineBlock(player, x, y + dy, z)
                || !player.canPlayerEdit(x, y + dy, z, 1, null)) return false;
        }
        return true;
    }

    private static boolean approachClear(WorldServer world, EntityPlayerMP player, int x, int y, int z, float yaw) {
        if (!BlockEva00EntryPlug.hasExitTerrain(world, player, x, y, z, yaw)) return false;
        double angle = Math.toRadians(yaw);
        double sin = Math.sin(angle), cos = Math.cos(angle);
        for (int dx = -FOOTPRINT; dx <= FOOTPRINT; dx++) {
            for (int dz = -FOOTPRINT; dz <= FOOTPRINT; dz++) {
                double along = -dx * sin + dz * cos;
                double across = dx * cos + dz * sin;
                if (Math.abs(along) > HALF_LENGTH || Math.abs(across) > HALF_WIDTH) continue;
                int px = x + dx, pz = z + dz;
                // The outer hull is visual only. Allow hollows and harmless foliage below/around it;
                // reject solid obstacles in the hull volume, without touching the surrounding blocks.
                for (int dy = 0; dy <= 2; dy++) {
                    Block block = world.getBlock(px, y + dy, pz);
                    if (block.getMaterial()
                        .isLiquid()
                        || block.getMaterial()
                            .blocksMovement()
                        || block.getCollisionBoundingBoxFromPool(world, px, y + dy, pz) != null) return false;
                }
            }
        }
        return true;
    }

    private static boolean loadedAround(WorldServer world, int x, int z) {
        IChunkProvider provider = world.getChunkProvider();
        for (int cx = (x - FOOTPRINT) >> 4; cx <= (x + FOOTPRINT) >> 4; cx++) {
            for (int cz = (z - FOOTPRINT) >> 4; cz <= (z + FOOTPRINT) >> 4; cz++) {
                if (!provider.chunkExists(cx, cz)) return false;
            }
        }
        return true;
    }

    private static EntityPlayerMP witness(WorldServer world, State state) {
        EntityPlayerMP nearby = null;
        for (Object entry : world.playerEntities) {
            if (!(entry instanceof EntityPlayerMP player) || player instanceof FakePlayer
                || !player.isEntityAlive()
                || player.getDistanceSq(state.x + .5, state.y, state.z + .5) > 96D * 96D) continue;
            if (player.getUniqueID()
                .equals(state.player)) return player;
            if (nearby == null) nearby = player;
        }
        return nearby;
    }

    private static boolean launch(WorldServer world, State state) {
        if (world.spawnEntityInWorld(
            new EntityEva00EntryPlug(world, state.id, state.x, state.y, state.z, state.yaw, LANDING_PITCH)))
            return true;
        retry(world, state);
        return false;
    }

    public static boolean isPending(WorldServer world, EntityEva00EntryPlug entity) {
        if (world.provider.dimensionId != 0) return false;
        if (entity.isManualCrash()) return true;
        State state = state(world);
        return state.phase == State.FALLING && state.id.equals(entity.getCrashEventId())
            && Math.abs(entity.posX - (state.x + .5D)) < .05D
            && Math.abs(entity.posZ - (state.z + .5D)) < .05D;
    }

    public static void land(WorldServer world, EntityEva00EntryPlug entity) {
        if (!isPending(world, entity)) {
            entity.setDead();
            return;
        }
        boolean manual = entity.isManualCrash();
        State state = manual ? manualLanding(entity) : state(world);
        if (!loadedAround(world, state.x, state.z)) return;
        int x = state.x, y = state.y, z = state.z;
        if (world.getTileEntity(x, y, z) instanceof OTEEva00EntryPlug plug && state.id.equals(plug.getEventId())) {
            if (!manual) finish(world, state);
            entity.setDead();
            return;
        }
        EntityPlayerMP player = witness(world, state);
        if (player == null) return;
        if (!siteSafe(world, player, x, y, z, state.yaw)
            || !world.checkNoEntityCollision(AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 2, z + 1), entity)) {
            landingFailed(world, state, manual, player);
            entity.setDead();
            return;
        }
        BlockSnapshot baseBefore = BlockSnapshot.getBlockSnapshot(world, x, y, z);
        BlockSnapshot hatchBefore = BlockSnapshot.getBlockSnapshot(world, x, y + 1, z);
        BlockEva00EntryPlug block = BlockEva00EntryPlug.INSTANCE;
        boolean committed = false;
        try {
            committed = world.setBlock(x, y, z, block, BlockEva00EntryPlug.BASE_META, 2)
                && world.setBlock(x, y + 1, z, block, BlockEva00EntryPlug.HATCH_META, 2)
                && world.getTileEntity(x, y, z) instanceof OTEEva00EntryPlug plug
                && !ForgeEventFactory
                    .onPlayerMultiBlockPlace(player, Arrays.asList(baseBefore, hatchBefore), ForgeDirection.UP)
                    .isCanceled()
                && world.getTileEntity(x, y, z) == plug
                && isHatch(world, x, y + 1, z)
                && plug.initialize(state.id, state.yaw, LANDING_PITCH);
        } catch (RuntimeException error) {
            OTHTechnology.LOG.warn("EVA-00 landing was interrupted by a block placement hook", error);
        } finally {
            if (!committed) {
                if (isHatch(world, x, y + 1, z)) hatchBefore.restore(true, false);
                if (world.getBlock(x, y, z) == block
                    && world.getBlockMetadata(x, y, z) == BlockEva00EntryPlug.BASE_META) {
                    baseBefore.restore(true, false);
                }
            }
        }
        if (!committed) landingFailed(world, state, manual, player);
        else if (manual) announce(world, state);
        else finish(world, state);
        entity.setDead();
    }

    /** Manual descent persists only on its entity, never in the automatic event's WorldSavedData. */
    private static State manualLanding(EntityEva00EntryPlug entity) {
        State landing = new State(DATA_KEY);
        landing.id = entity.getCrashEventId();
        landing.player = entity.getManualSummoner();
        landing.x = MathHelper.floor_double(entity.posX);
        landing.y = entity.getGroundY();
        landing.z = MathHelper.floor_double(entity.posZ);
        landing.yaw = entity.rotationYaw;
        return landing;
    }

    private static void landingFailed(WorldServer world, State state, boolean manual, EntityPlayerMP player) {
        if (manual) player.addChatMessage(new ChatComponentTranslation("oth.eva00.crash.summon.landing_failed"));
        else retry(world, state);
    }

    private static boolean isHatch(WorldServer world, int x, int y, int z) {
        return world.getBlock(x, y, z) == BlockEva00EntryPlug.INSTANCE
            && world.getBlockMetadata(x, y, z) == BlockEva00EntryPlug.HATCH_META;
    }

    /** Add the upper interaction cell to an old wreck without moving it or replaying the crash. */
    private static void upgradeExistingHatch(WorldServer world, State state) {
        if (!world.getChunkProvider()
            .chunkExists(state.x >> 4, state.z >> 4)) return;
        int x = state.x, y = state.y + 1, z = state.z;
        if (!(world.getTileEntity(x, y - 1, z) instanceof OTEEva00EntryPlug plug) || !state.id.equals(plug.getEventId())
            || world.getBlock(x, y, z) != Blocks.air) return;
        EntityPlayerMP player = witness(world, state);
        if (player == null || !world.canMineBlock(player, x, y, z)
            || !player.canPlayerEdit(x, y, z, 1, null)
            || !world.checkNoEntityCollision(AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1))) return;
        state.retryAt = world.getTotalWorldTime() + 600;
        BlockSnapshot before = BlockSnapshot.getBlockSnapshot(world, x, y, z);
        boolean accepted = false;
        try {
            accepted = world.setBlock(x, y, z, BlockEva00EntryPlug.INSTANCE, BlockEva00EntryPlug.HATCH_META, 2)
                && !ForgeEventFactory.onPlayerBlockPlace(player, before, ForgeDirection.UP)
                    .isCanceled()
                && world.getTileEntity(x, y - 1, z) == plug
                && plug.attachUpperHatch();
        } catch (RuntimeException error) {
            OTHTechnology.LOG.warn("EVA-00 legacy hatch placement was interrupted", error);
        } finally {
            if (!accepted && isHatch(world, x, y, z)) before.restore(true, false);
        }
    }

    private static void retry(WorldServer world, State state) {
        state.phase = State.WAITING;
        state.retryAt = world.getTotalWorldTime() + 400;
        state.markDirty();
    }

    private static void finish(WorldServer world, State state) {
        state.phase = State.LANDED;
        state.markDirty();
        announce(world, state);
    }

    private static void announce(WorldServer world, State state) {
        MinecraftServer server = world.func_73046_m();
        if (server != null) server.getConfigurationManager()
            .sendChatMsg(new ChatComponentTranslation(ANNOUNCEMENT, state.x, state.z, state.y));
    }

    private static State state(WorldServer world) {
        State state = (State) world.loadItemData(State.class, DATA_KEY);
        if (state == null) {
            state = new State(DATA_KEY);
            world.setItemData(DATA_KEY, state);
        }
        return state;
    }

    /** Public automatic-crash lookup and repeatable operator-only summons. */
    public static final class Command extends CommandBase {

        @Override
        public String getCommandName() {
            return "longinus";
        }

        @Override
        public String getCommandUsage(ICommandSender sender) {
            return maySummon(sender) ? "/longinus crash [summon]" : "/longinus crash";
        }

        private boolean maySummon(ICommandSender sender) {
            return sender.canCommandSenderUseCommand(2, getCommandName());
        }

        @Override
        public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
            if (args.length == 1) return getListOfStringsMatchingLastWord(args, "crash");
            if (args.length == 2 && "crash".equalsIgnoreCase(args[0]) && maySummon(sender)) {
                return getListOfStringsMatchingLastWord(args, "summon");
            }
            return null;
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 0;
        }

        @Override
        public void processCommand(ICommandSender sender, String[] args) {
            if (args.length == 2 && "crash".equalsIgnoreCase(args[0]) && "summon".equalsIgnoreCase(args[1])) {
                summon(sender);
                return;
            }
            if (args.length != 1 || !"crash".equalsIgnoreCase(args[0])) {
                throw new WrongUsageException(getCommandUsage(sender));
            }
            WorldServer overworld = MinecraftServer.getServer()
                .worldServerForDimension(0);
            State state = overworld == null ? null : state(overworld);
            sender.addChatMessage(
                state == null || state.phase != State.LANDED ? new ChatComponentTranslation("oth.eva00.crash.waiting")
                    : new ChatComponentTranslation(ANNOUNCEMENT, state.x, state.z, state.y));
        }

        private void summon(ICommandSender sender) {
            if (!maySummon(sender)) throw new CommandException("commands.generic.permission");
            if (!(sender instanceof EntityPlayerMP player) || !player.isEntityAlive()
                || !(player.worldObj instanceof WorldServer world)
                || world.provider.dimensionId != 0) {
                throw new CommandException("oth.eva00.crash.summon.overworld_player");
            }
            State landing = new State(DATA_KEY);
            if (!findSite(world, landing, player)) throw new CommandException("oth.eva00.crash.summon.no_site");
            EntityEva00EntryPlug plug = new EntityEva00EntryPlug(
                world,
                landing.id,
                landing.x,
                landing.y,
                landing.z,
                landing.yaw,
                LANDING_PITCH);
            plug.markManualCrash(player.getUniqueID());
            if (!world.spawnEntityInWorld(plug)) throw new CommandException("oth.eva00.crash.summon.failed");
            sender.addChatMessage(new ChatComponentTranslation("oth.eva00.crash.summon.started"));
        }
    }

    public static final class State extends WorldSavedData {

        private static final int WAITING = 0, FALLING = 1, LANDED = 2;
        private int phase;
        private UUID id, player;
        private int x, y, z;
        private float yaw;
        private long retryAt;

        public State(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            phase = tag.getInteger("Phase");
            id = readId(tag, "Crash");
            player = readId(tag, "Trigger");
            x = tag.getInteger("X");
            y = tag.getInteger("Y");
            z = tag.getInteger("Z");
            yaw = tag.getFloat("Yaw");
            retryAt = tag.getLong("RetryAt");
            if (id == null || y < 0 || y >= 256 || phase < WAITING || phase > LANDED) phase = WAITING;
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            tag.setInteger("Phase", phase);
            writeId(tag, "Crash", id);
            writeId(tag, "Trigger", player);
            tag.setInteger("X", x);
            tag.setInteger("Y", y);
            tag.setInteger("Z", z);
            tag.setFloat("Yaw", yaw);
            tag.setLong("RetryAt", retryAt);
        }

        private static UUID readId(NBTTagCompound tag, String prefix) {
            return tag.hasKey(prefix + "Most", 99) && tag.hasKey(prefix + "Least", 99)
                ? new UUID(tag.getLong(prefix + "Most"), tag.getLong(prefix + "Least"))
                : null;
        }

        private static void writeId(NBTTagCompound tag, String prefix, UUID value) {
            if (value == null) return;
            tag.setLong(prefix + "Most", value.getMostSignificantBits());
            tag.setLong(prefix + "Least", value.getLeastSignificantBits());
        }
    }
}
