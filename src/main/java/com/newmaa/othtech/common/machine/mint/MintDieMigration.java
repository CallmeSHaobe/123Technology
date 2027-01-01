package com.newmaa.othtech.common.machine.mint;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapStorage;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.world.WorldEvent;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLMissingMappingsEvent.MissingMapping;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameData;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Forge 1.7.10 remaps an ID to one item, never to a different damage value per old name. Preserve the
 * original numeric ID map in the save instead. The old names disappear from FML's list after the first save,
 * but their blocked IDs can still be present in unopened inventories, moved controllers and offline players.
 */
public final class MintDieMigration extends WorldSavedData {

    private static final String KEY = "oth_mint_legacy_dies";
    private static final Map<MinecraftServer, MintDieMigration> SERVERS = Collections
        .synchronizedMap(new WeakHashMap<>());
    private final Map<Integer, Integer> slots = new HashMap<>();
    private boolean attached;

    // MapStorage constructs this by name on subsequent world loads.
    public MintDieMigration(String key) {
        super(key);
    }

    /** Called before the overworld exists. Never accept an ID table supplied by a remote server. */
    public static boolean missing(MissingMapping mapping) {
        if (mapping.type != GameRegistry.Type.ITEM || mapping.id <= 0) return false;
        int slot = MintDieIds.legacySlot(mapping.name);
        if (slot == 0 || !FMLCommonHandler.instance()
            .getEffectiveSide()
            .isServer()) return false;
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) return false;
        MintDieMigration pending = SERVERS.computeIfAbsent(server, ignored -> new MintDieMigration(KEY));
        pending.slots.put(mapping.id, slot);
        // GameData.processIdRematches blocks ignored IDs, preventing reuse by another item.
        mapping.ignore();
        return true;
    }

    /** Resolve only unknown stacks. Vanilla has already loaded the count and the complete custom tag. */
    public static void restore(ItemStack stack, NBTTagCompound tag) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) return;
        MintDieMigration migration = SERVERS.get(server);
        // ForgeChunkManager may load ticketed entities before our WorldEvent.Load handler, even in another
        // dimension. The overworld has already been constructed by then. Never start disk I/O on a client.
        if ((migration == null || !migration.attached) && FMLCommonHandler.instance()
            .getEffectiveSide()
            .isServer()) {
            WorldServer overworld = DimensionManager.getWorld(0);
            if (overworld != null && overworld.func_73046_m() == server) migration = attach(overworld);
        }
        if (migration != null) migration.convert(stack, tag);
    }

    void convert(ItemStack stack, NBTTagCompound tag) {
        if (stack.getItem() != null) return;
        int slot = oldSlot(tag);
        if (slot == 0) return;
        ItemStack die = MintItems.die(slot);
        stack.func_150996_a(die.getItem());
        stack.setItemDamage(die.getItemDamage());
    }

    private int oldSlot(NBTTagCompound tag) {
        if (tag.getInteger("Damage") != 0) return 0;
        // EndlessIDs writes a zero short and the full ID in idExt when the ID exceeds 31999.
        int id = tag.hasKey("idExt", 3) ? tag.getInteger("idExt") : tag.getInteger("id");
        return slots.getOrDefault(id, 0);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        slots.clear();
        int[] pairs = tag.getIntArray("IdSlotPairs");
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            int id = pairs[i], slot = pairs[i + 1];
            if (id > 0 && MintDieIds.damage(slot) >= 0) slots.put(id, slot);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        int[] pairs = new int[slots.size() * 2];
        int i = 0;
        for (Map.Entry<Integer, Integer> entry : slots.entrySet()) {
            pairs[i++] = entry.getKey();
            pairs[i++] = entry.getValue();
        }
        tag.setIntArray("IdSlotPairs", pairs);
    }

    private static MintDieMigration attach(WorldServer overworld) {
        MinecraftServer server = overworld.func_73046_m();
        MintDieMigration pending = SERVERS.get(server);
        if (pending != null && pending.attached) return pending;
        MapStorage storage = overworld.mapStorage;
        MintDieMigration saved = (MintDieMigration) storage.loadData(MintDieMigration.class, KEY);
        if (saved == null) {
            saved = new MintDieMigration(KEY);
            // Cache a negative lookup only in memory. New saves need no data file.
            if (pending != null) storage.setData(KEY, saved);
        }
        if (pending != null) {
            saved.slots.putAll(pending.slots);
            saved.markDirty();
        }
        // Even a copied data file cannot redirect a live item or claim an unreserved numeric ID.
        saved.retainBlocked(GameData.getBlockedIds());
        saved.attached = true;
        SERVERS.put(server, saved);
        return saved;
    }

    public static final class Worlds {

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void load(WorldEvent.Load event) {
            if (event.world instanceof WorldServer && event.world.provider.dimensionId == 0) {
                attach((WorldServer) event.world);
            }
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void unload(WorldEvent.Unload event) {
            if (event.world instanceof WorldServer && event.world.provider.dimensionId == 0) {
                SERVERS.remove(((WorldServer) event.world).func_73046_m());
            }
        }
    }

    void retainBlocked(int[] blocked) {
        Map<Integer, Integer> valid = new HashMap<>();
        for (int id : blocked) {
            Integer slot = slots.get(id);
            if (slot != null) valid.put(id, slot);
        }
        slots.clear();
        slots.putAll(valid);
    }
}
