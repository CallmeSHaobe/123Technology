package com.newmaa.othtech.common.item.itemMisc;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

import baubles.api.BaublesApi;
import baubles.common.container.InventoryBaubles;
import cpw.mods.fml.common.Loader;

/** Both sides search equipped players first, then hotbar and backpack. */
public final class PortablePlayerInventory {

    private static final boolean EXPANDED = Loader.isModLoaded("Baubles|Expanded");
    private final InventoryPlayer inventory;
    private final IInventory baubles;
    private final int worn;

    public PortablePlayerInventory(EntityPlayer player) {
        inventory = player.inventory;
        baubles = EXPANDED ? BaublesApi.getBaubles(player) : null;
        worn = baubles == null ? 0 : baubles.getSizeInventory();
    }

    public int size() {
        return worn + inventory.mainInventory.length;
    }

    public boolean worn(int slot) {
        return slot < worn;
    }

    public ItemStack get(int slot) {
        return worn(slot) ? baubles.getStackInSlot(slot) : inventory.mainInventory[slot - worn];
    }

    public ItemStack find(UUID id) {
        for (int slot = 0; slot < size(); slot++) {
            ItemStack stack = get(slot);
            UUID candidate = ItemPortableMusicPlayer.id(stack);
            if (candidate != null && (id == null || candidate.equals(id))) return stack;
        }
        return dragged(id);
    }

    // An existing session may follow a drag, but the cursor is not a new playback source.
    public ItemStack dragged(UUID id) {
        ItemStack stack = inventory.getItemStack();
        return id != null && id.equals(ItemPortableMusicPlayer.id(stack)) ? stack : null;
    }

    public void syncWorn(int slot) {
        if (worn(slot)) Expanded.sync(baubles, slot);
    }

    private static final class Expanded {

        static void sync(IInventory inventory, int slot) {
            // markDirty alone does not send in-place NBT changes to the wearer.
            if (inventory instanceof InventoryBaubles) ((InventoryBaubles) inventory).syncSlotToClients(slot);
        }
    }
}
