package com.newmaa.othtech.common.container;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import com.newmaa.othtech.common.entity.EntityAyanami;

/** The only NPC slot is Rei's actual equipped hand. Her private pockets are not exposed. */
public final class ContainerAyanamiHand extends Container {

    public static final int NEXT_POSE = 1;
    public static final int STOP_POSE = 2;
    private final EntityPlayer viewer;
    private final EntityAyanami npc;

    public ContainerAyanamiHand(EntityPlayer player, EntityAyanami npc) {
        this.viewer = player;
        this.npc = npc;
        addSlotToContainer(new Slot(new InventoryBasic("ayanami_hand", false, 1), 0, 80, 24) {

            @Override
            public ItemStack getStack() {
                return npc.worldObj.isRemote ? super.getStack() : npc.getPersonalItem(0);
            }

            // Disable vanilla drag, collect-all, number-key swaps, and creative cloning of the NPC slot.
            @Override
            public boolean isItemValid(ItemStack stack) {
                return false;
            }

            @Override
            public boolean canTakeStack(EntityPlayer player) {
                return false;
            }

            @Override
            public int getSlotStackLimit() {
                return 1;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(player.inventory, 9 + row * 9 + col, 8 + col * 18, 74 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlotToContainer(new Slot(player.inventory, col, 8 + col * 18, 132));
    }

    public boolean isFor(EntityAyanami target) {
        return npc == target;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return player == viewer && npc.canOpenHandMenu(player);
    }

    @Override
    public boolean enchantItem(EntityPlayer player, int button) {
        // Vanilla's window-button packet includes the open container ID; never trust a client-supplied entity ID.
        return (button == NEXT_POSE || button == STOP_POSE) && player instanceof EntityPlayerMP server
            && server.openContainer == this
            && canInteractWith(server)
            && npc.selectQuietPose(server, button == STOP_POSE);
    }

    @Override
    public ItemStack slotClick(int slot, int button, int mode, EntityPlayer player) {
        if (slot != 0 && mode != 1) return super.slotClick(slot, button, mode, player);
        // Do not predict these clicks on the client: ownership and AI state live on the server.
        if (!(player instanceof EntityPlayerMP server) || server.openContainer != this || !canInteractWith(server)) {
            return null;
        }
        boolean changed = false;
        if (mode == 0 && (button == 0 || button == 1)) {
            ItemStack cursor = server.inventory.getItemStack();
            ItemStack held = npc.getPersonalItem(0);
            if (cursor == null && held != null && npc.mayTakeHandItem(server)) {
                server.inventory.setItemStack(held);
                npc.finishHandTake(server, null);
                changed = true;
            } else if (held == null && cursor != null && placeOne(server, cursor)) {
                if (cursor.stackSize == 0) server.inventory.setItemStack(null);
                changed = true;
            }
        } else if (mode == 1 && (button == 0 || button == 1) && server.inventory.getItemStack() == null) {
            if (slot == 0) {
                ItemStack held = npc.getPersonalItem(0);
                if (held != null && npc.mayTakeHandItem(server)
                    && mergeItemStack(held, 1, inventorySlots.size(), true)) {
                    npc.finishHandTake(server, held.stackSize == 0 ? null : held);
                    changed = true;
                }
            } else if (slot > 0 && slot < inventorySlots.size()) {
                Slot source = getSlot(slot);
                ItemStack offered = source.getStack();
                if (offered != null && placeOne(server, offered)) {
                    if (offered.stackSize == 0) source.putStack(null);
                    else source.onSlotChanged();
                    changed = true;
                }
            }
        }
        if (changed) {
            server.inventory.markDirty();
            detectAndSendChanges();
            // This action is server-only, so send the resulting cursor as well as the changed slots.
            server.updateHeldItem();
        }
        return null;
    }

    private boolean placeOne(EntityPlayerMP player, ItemStack source) {
        if (source.stackSize <= 0) return false;
        ItemStack offered = source.copy();
        offered.stackSize = 1;
        if (!npc.placeHandItem(player, offered)) return false;
        source.stackSize--;
        npc.notifyHandItemPlaced(player, offered);
        return true;
    }
}
