package com.newmaa.othtech.common.item.itemMisc;

import static com.newmaa.othtech.utils.OTHChatFormatting.*;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.storage.IPlayerFileData;
import net.minecraft.world.storage.MapStorage;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.ForgeChunkManager.Ticket;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.world.WorldEvent;

import com.brandon3055.draconicevolution.common.entity.ChaosImplosion;
import com.brandon3055.draconicevolution.common.entity.EntityChaosVortex;
import com.brandon3055.draconicevolution.common.utils.handlers.ProcessHandler;
import com.newmaa.othtech.Config;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;
import com.newmaa.othtech.common.materials.OTHMaterials;
import com.newmaa.othtech.utils.OTHLocalization;

import appeng.tile.storage.TileDrive;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.common.misc.GlobalEnergyWorldSavedData;
import gregtech.common.misc.WirelessNetworkManager;

public final class ItemTrueEndOfReincarnation extends Item {

    private static volatile int queueGeneration;

    public ItemTrueEndOfReincarnation() {
        setUnlocalizedName("TrueEndOfReincarnation");
        setTextureName("123technology:true_end_of_reincarnation");
        setCreativeTab(CreativeTabsLoader.tabothtech);
        setMaxStackSize(1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(DARK_PURPLE + ITALIC + OTHLocalization.text("tt.true_end_of_reincarnation.1"));
        tooltip.add(AQUA + OTHLocalization.format("tt.true_end_of_reincarnation.2", GRAY));
        tooltip.add(LIGHT_PURPLE + OTHLocalization.text("tt.true_end_of_reincarnation.3"));
        tooltip.add(DARK_GRAY + ITALIC + OTHLocalization.text("tt.true_end_of_reincarnation.4"));
    }

    public static boolean isFuel(ItemStack stack) {
        return Config.enableTrueEndOfReincarnation && stack != null
            && stack.getItem() instanceof ItemTrueEndOfReincarnation;
    }

    public void registerEvents() {
        if (Config.enableTrueEndOfReincarnation) FMLCommonHandler.instance()
            .bus()
            .register(this);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onVortexLoad(EntityJoinWorldEvent event) {
        // DE persists its own entity independently of our saved countdown. Leave unrelated chaos crystals alone.
        if (!Config.enableTrueEndOfReincarnation && !event.world.isRemote
            && event.entity instanceof EntityChaosVortex vortex
            && vortex.getEntityData()
                .getBoolean(Origin.TAG)) {
            vortex.setDead();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        WorldServer world = DimensionManager.getWorld(0);
        if (world != null) ReincarnationSavedData.tick(world);
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP player) ReincarnationSavedData.playerJoined(player);
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (!Config.enableTrueEndOfReincarnation) return;
        // DE clears its global server process queue even on an integrated client's dimension change.
        queueGeneration++;
        if (!event.world.isRemote) ReincarnationSavedData.worldUnloaded(event.world);
    }

    // ===================== Matrix Round =====================

    /** One matrix's share of the End of Reincarnation. Only the server's saved data advances the deadline. */
    public static final class Contract {

        public static final int MODULE_PARALLEL = 2_100_000_000;
        public static final int MODULE_TICKS = 1;
        public static final int MODULE_EUT = 0;
        public static final long REFILL_AMOUNT = 200L;
        private static final int REFILL_INTERVAL = 40;

        private int duration;
        private int refillTicks;

        public static ItemStack moduleOutput() {
            if (OTHMaterials.ManifestedPsionics == null) return null;
            ItemStack ingots = GTOreDictUnificator.get(OrePrefixes.ingot, OTHMaterials.ManifestedPsionics, 1);
            // One ingot per parallel. PsionicOutputQueue keeps the full count across partial inserts and saves.
            if (ingots != null) ingots.stackSize = MODULE_PARALLEL;
            return ingots;
        }

        public boolean active() {
            return duration > 0;
        }

        public boolean paused() {
            return active() && !Config.enableTrueEndOfReincarnation;
        }

        public int duration() {
            return duration;
        }

        public int refillTicks() {
            return refillTicks;
        }

        public void restore(int duration, int refillTicks) {
            this.duration = Math.max(0, duration);
            this.refillTicks = active() ? Math.floorMod(refillTicks, REFILL_INTERVAL) : 0;
        }

        /** Held withdrawals precede fresh bus offers. The first matching stack pays for the entire round. */
        public <T> T firstFuel(Iterable<T> inputs, Predicate<T> isFuel) {
            if (!Config.enableTrueEndOfReincarnation || active()) return null;
            for (T input : inputs) {
                if (isFuel.test(input)) return input;
            }
            return null;
        }

        /** A failed join leaves a reserved ME withdrawal in the matrix's input buffer for retry. */
        public boolean start(BooleanSupplier reserve, LongSupplier join, Runnable consume) {
            if (!Config.enableTrueEndOfReincarnation || active() || !reserve.getAsBoolean()) return false;
            long remaining = join.getAsLong();
            if (remaining <= 0L) return false;
            restore(Math.toIntExact(remaining), 0);
            consume.run();
            return true;
        }

        public int elapsed(long remaining) {
            return (int) Math.max(0L, duration - Math.max(0L, remaining));
        }

        public boolean tick() {
            if (!active() || paused() || ++refillTicks < REFILL_INTERVAL) return false;
            refillTicks = 0;
            return true;
        }
    }

    // ===================== Shared World Data =====================

    /** One contract per save. Neither a dimension clock nor a controller's progress owns the deadline. */
    public static final class ReincarnationSavedData extends WorldSavedData {

        public static final int DURATION = 50 * 365 * 24_000;
        private static final String KEY = "OTH_EndOfReincarnation";
        private static final BigInteger BALANCE = BigInteger.ONE.shiftLeft(1024);

        private final List<Origin> origins = new ArrayList<>();
        private final Set<UUID> pendingPlayers = new HashSet<>();
        private int remaining;

        public ReincarnationSavedData(String key) {
            super(key);
        }

        private static ReincarnationSavedData get(World world) {
            MapStorage storage = world.mapStorage;
            ReincarnationSavedData data = (ReincarnationSavedData) storage.loadData(ReincarnationSavedData.class, KEY);
            if (data == null) {
                data = new ReincarnationSavedData(KEY);
                storage.setData(KEY, data);
            }
            return data;
        }

        private boolean contains(IGregTechTileEntity tile) {
            for (Origin origin : origins) {
                if (origin.matches(tile)) return true;
            }
            return false;
        }

        public static boolean canStart(IGregTechTileEntity tile) {
            if (!Config.enableTrueEndOfReincarnation) return false;
            if (tile == null || tile.getWorld() == null || !tile.isServerSide() || tile.getOwnerUuid() == null)
                return false;
            ReincarnationSavedData data = get(tile.getWorld());
            // With zero time left, existing origins are still completing the previous implosion.
            return data.origins.isEmpty() || (data.remaining > 0 && !data.contains(tile));
        }

        public static boolean start(IGregTechTileEntity tile) {
            if (!canStart(tile)) return false;
            ReincarnationSavedData data = get(tile.getWorld());
            WirelessNetworkManager.setUserEU(tile.getOwnerUuid(), BALANCE);
            if (data.origins.isEmpty()) data.remaining = DURATION;
            data.origins.add(new Origin(tile));
            data.markDirty();
            return true;
        }

        public static long remaining(IGregTechTileEntity tile) {
            if (!Config.enableTrueEndOfReincarnation) return 0;
            if (tile == null || tile.getWorld() == null || !tile.isServerSide()) return 0;
            ReincarnationSavedData data = get(tile.getWorld());
            return data.remaining > 0 && data.contains(tile) ? data.remaining : 0;
        }

        public static void removed(IGregTechTileEntity tile) {
            if (!Config.enableTrueEndOfReincarnation) return;
            if (tile == null || !(tile.getWorld() instanceof WorldServer world)) return;
            ReincarnationSavedData data = get(world);
            if (data.remaining > 0 && data.contains(tile)) data.settle(world);
        }

        private static void tick(WorldServer overworld) {
            if (!Config.enableTrueEndOfReincarnation) return;
            ReincarnationSavedData data = get(overworld);
            if (data.origins.isEmpty()) return;
            if (data.remaining > 0) {
                if (--data.remaining == 0) data.settle(overworld);
            } else {
                data.origins.removeIf(Origin::finished);
            }
            data.markDirty();
        }

        private void settle(WorldServer world) {
            // Close the contract before any inventory callbacks or block removals can re-enter it.
            remaining = 0;
            markDirty();
            clear(world, pendingPlayers);
            for (Origin origin : origins) origin.begin();
        }

        private static void playerJoined(EntityPlayerMP player) {
            if (!Config.enableTrueEndOfReincarnation) return;
            ReincarnationSavedData data = get(player.worldObj);
            if (!(player instanceof FakePlayer) && data.pendingPlayers.contains(player.getUniqueID())
                && clearPlayer(player)) {
                data.pendingPlayers.remove(player.getUniqueID());
                data.markDirty();
            }
        }

        private static void worldUnloaded(World world) {
            if (world.mapStorage == null) return;
            ReincarnationSavedData data = (ReincarnationSavedData) world.mapStorage
                .loadData(ReincarnationSavedData.class, KEY);
            if (data != null && data.remaining == 0) {
                for (Origin origin : data.origins) origin.worldUnloaded(world);
            }
        }

        // ===================== NBT =====================

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            origins.clear();
            pendingPlayers.clear();
            NBTTagList sites = tag.getTagList("Origins", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < sites.tagCount(); ++i) {
                origins.add(new Origin(sites.getCompoundTagAt(i)));
            }
            remaining = origins.isEmpty() ? 0 : Math.max(0, Math.min(DURATION, tag.getInteger("Remaining")));
            NBTTagList players = tag.getTagList("PendingPlayers", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < players.tagCount(); ++i) {
                NBTTagCompound player = players.getCompoundTagAt(i);
                pendingPlayers.add(new UUID(player.getLong("Most"), player.getLong("Least")));
            }
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            tag.setInteger("Remaining", remaining);
            NBTTagList sites = new NBTTagList();
            for (Origin origin : origins) sites.appendTag(origin.writeToNBT());
            tag.setTag("Origins", sites);
            NBTTagList players = new NBTTagList();
            for (UUID id : pendingPlayers) {
                NBTTagCompound player = new NBTTagCompound();
                player.setLong("Most", id.getMostSignificantBits());
                player.setLong("Least", id.getLeastSignificantBits());
                players.appendTag(player);
            }
            tag.setTag("PendingPlayers", players);
        }
    }

    // ===================== Settlement =====================

    private static void clear(WorldServer world, Set<UUID> pendingPlayers) {
        // Forge returns an immutable snapshot. Capture every dimension before loading any explosion site.
        Map<WorldServer, Set<ChunkCoordIntPair>> forced = new LinkedHashMap<>();
        for (WorldServer dimension : DimensionManager.getWorlds()) {
            forced.put(
                dimension,
                dimension.getPersistentChunks()
                    .keySet());
        }
        WirelessNetworkManager.clearGlobalEnergyInformationMaps();
        if (GlobalEnergyWorldSavedData.INSTANCE != null) GlobalEnergyWorldSavedData.INSTANCE.markDirty();

        WorldServer overworld = DimensionManager.getWorld(0);
        IPlayerFileData players = (overworld == null ? world : overworld).getSaveHandler()
            .getSaveHandler();
        if (players != null) {
            String[] files;
            try {
                files = players.getAvailablePlayerDat();
            } catch (RuntimeException e) {
                // Vanilla SaveHandler dereferences a null directory listing on an I/O error.
                OTHTechnology.LOG.error("Could not list offline players for the End of Reincarnation", e);
                files = new String[0];
            }
            for (String name : files) {
                try {
                    UUID id = UUID.fromString(name);
                    if (id.toString()
                        .equalsIgnoreCase(name)) pendingPlayers.add(id);
                } catch (IllegalArgumentException ignored) {
                    // The vanilla player directory can also contain backups and temporary files.
                }
            }
        }
        for (Object online : new ArrayList<>(
            MinecraftServer.getServer()
                .getConfigurationManager().playerEntityList)) {
            if (online instanceof EntityPlayerMP player && !(player instanceof FakePlayer)) {
                if (clearPlayer(player)) pendingPlayers.remove(player.getUniqueID());
                else pendingPlayers.add(player.getUniqueID());
            }
        }
        forced.forEach(ItemTrueEndOfReincarnation::clearDrives);
    }

    private static boolean clearPlayer(EntityPlayerMP player) {
        // Use the same inventory scope as the unfiltered 1.7.10 /clear command.
        try {
            player.inventory.clearInventory(null, -1);
        } catch (RuntimeException e) {
            OTHTechnology.LOG.error("Could not clear inventory of {}", player.getUniqueID(), e);
            return false;
        }
        // A failing container listener must not clear the player's new items on their next login.
        try {
            player.inventory.markDirty();
            player.inventoryContainer.detectAndSendChanges();
            if (!player.capabilities.isCreativeMode) player.updateHeldItem();
        } catch (RuntimeException e) {
            OTHTechnology.LOG.error("Could not sync inventory of {}", player.getUniqueID(), e);
        }
        return true;
    }

    private static void clearDrives(WorldServer world, Set<ChunkCoordIntPair> forced) {
        for (ChunkCoordIntPair pos : forced) {
            try {
                // A cell change may update the grid or invalidate another tile during iteration.
                for (TileEntity tile : new ArrayList<>(
                    world.getChunkFromChunkCoords(pos.chunkXPos, pos.chunkZPos).chunkTileEntityMap.values())) {
                    if (tile instanceof TileDrive drive && !drive.isInvalid()) {
                        IInventory cells = drive.getInternalInventory();
                        for (int slot = 0; slot < cells.getSizeInventory(); slot++) {
                            if (cells.getStackInSlot(slot) != null) cells.setInventorySlotContents(slot, null);
                        }
                        drive.markDirty();
                    }
                }
            } catch (RuntimeException e) {
                OTHTechnology.LOG
                    .error("Could not clear ME drives in dimension {} at {}", world.provider.dimensionId, pos, e);
            }
        }
    }

    // ===================== Chaos Crystal =====================

    /** One original matrix position, retained even when the controller is removed. */
    private static final class Origin {

        private static final String TAG = "OTH_EndOfReincarnation";
        private static final int IMPLOSION = 600;
        private static final int LAST_RING = 150;
        private final int dimension;
        private final int x;
        private final int y;
        private final int z;

        private int age;
        private Ticket ticket;
        private EntityChaosVortex vortex;
        // Persist actual completed rings separately. The native vortex fires exactly once at age 600.
        private int nextRing = 1;
        private int waitTicks;
        private volatile int generation = -1;
        private int retry;

        Origin(IGregTechTileEntity tile) {
            dimension = tile.getWorld().provider.dimensionId;
            x = tile.getXCoord();
            y = tile.getYCoord();
            z = tile.getZCoord();
        }

        Origin(NBTTagCompound tag) {
            dimension = tag.getInteger("Dimension");
            x = tag.getInteger("X");
            y = tag.getInteger("Y");
            z = tag.getInteger("Z");
            age = tag.getInteger("Age");
            nextRing = Math.max(1, tag.getInteger("NextRing"));
        }

        NBTTagCompound writeToNBT() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("Dimension", dimension);
            tag.setInteger("X", x);
            tag.setInteger("Y", y);
            tag.setInteger("Z", z);
            tag.setInteger("Age", age);
            tag.setInteger("NextRing", nextRing);
            return tag;
        }

        boolean matches(IGregTechTileEntity tile) {
            return dimension == tile.getWorld().provider.dimensionId && x == tile.getXCoord()
                && y == tile.getYCoord()
                && z == tile.getZCoord();
        }

        private EntityChaosVortex findVortex(Chunk chunk) {
            for (var section : chunk.entityLists) {
                for (Object entity : section) {
                    if (entity instanceof EntityChaosVortex candidate && !candidate.isDead
                        && candidate.getEntityData()
                            .getBoolean(TAG)
                        && candidate.posX == x
                        && candidate.posY == y
                        && candidate.posZ == z) return candidate;
                }
            }
            return null;
        }

        void begin() {
            if (retry > 0) {
                retry--;
                return;
            }
            retry = 20;
            if (!DimensionManager.isDimensionRegistered(dimension)) return;
            if (DimensionManager.getWorld(dimension) == null) DimensionManager.initDimension(dimension);
            WorldServer world = DimensionManager.getWorld(dimension);
            if (world == null) return;
            if (ticket == null) {
                ticket = ForgeChunkManager.requestTicket(OTHTechnology.instance, world, ForgeChunkManager.Type.NORMAL);
                if (ticket == null) return;
                ticket.getModData()
                    .setString("role", TAG);
                ForgeChunkManager.forceChunk(ticket, new ChunkCoordIntPair(x >> 4, z >> 4));
            }
            Chunk chunk = world.getChunkFromChunkCoords(x >> 4, z >> 4);
            vortex = findVortex(chunk);
            if (age >= IMPLOSION) {
                if (vortex != null) vortex.ticksExisted = IMPLOSION;
                resumeImplosion(world);
            } else if (vortex == null) {
                vortex = new EntityChaosVortex(world);
                // DE uses an integer cast for the centre, including at negative coordinates.
                vortex.setPosition(x, y, z);
                vortex.getEntityData()
                    .setBoolean(TAG, true);
                vortex.ticksExisted = age;
                if (!world.spawnEntityInWorld(vortex)) {
                    vortex = null;
                    return;
                }
            } else {
                vortex.ticksExisted = age;
            }
            generation = queueGeneration;
            retry = 0;
        }

        private void resumeImplosion(WorldServer world) {
            // DE 1.5.35 has no public resume hook. Preserve its own trace implementation and skip completed rings.
            ChaosImplosion process = new ChaosImplosion(world, x, y, z);
            ReflectionHelper.setPrivateValue(ChaosImplosion.class, process, (double) nextRing, "expansion");
            ProcessHandler.addProcess(process);
            waitTicks = 2;
        }

        void worldUnloaded(World world) {
            // A dimension can unload between the firing of the native vortex and the next server START.
            if (vortex != null && vortex.ticksExisted >= IMPLOSION) age = IMPLOSION;
            if (dimension == world.provider.dimensionId) {
                ticket = null;
                vortex = null;
            }
        }

        boolean finished() {
            if (age < IMPLOSION) {
                if (vortex == null || vortex.isDead) {
                    begin();
                    return false;
                }
                age = Math.min(IMPLOSION, vortex.ticksExisted);
                if (age < IMPLOSION) {
                    generation = queueGeneration;
                    return false;
                }
                // At LOWEST priority DE has moved the newly fired process into its active list.
                // The next two starts compute empty ring 0 and enqueue the first ring's traces.
                waitTicks = 2;
                if (generation == queueGeneration) return false;
            }
            if (ticket == null || generation != queueGeneration) {
                begin();
                return false;
            }
            if (waitTicks > 0) {
                waitTicks--;
                return false;
            }
            if (++nextRing <= LAST_RING) return false;
            ForgeChunkManager.releaseTicket(ticket);
            ticket = null;
            return true;
        }
    }
}
