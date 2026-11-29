package com.newmaa.othtech.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.util.StatCollector;

import com.newmaa.othtech.common.container.ContainerAyanamiHand;
import com.newmaa.othtech.common.dialogue.AyanamiDialogueNetwork;
import com.newmaa.othtech.common.entity.EntityAyanami;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Inventory view of Rei's held stack. Her personal storage is not part of this screen. */
@SideOnly(Side.CLIENT)
public final class GuiAyanamiHand extends GuiContainer {

    private static final int CHAT = 0;
    private final EntityAyanami npc;
    private GuiButton chat;

    public GuiAyanamiHand(EntityPlayer player, EntityAyanami npc) {
        super(new ContainerAyanamiHand(player, npc));
        this.npc = npc;
        this.xSize = 176;
        this.ySize = 156;
    }

    @Override
    public void initGui() {
        super.initGui();
        chat = new GuiButton(
            CHAT,
            guiLeft + 105,
            guiTop + 22,
            63,
            20,
            StatCollector.translateToLocal("gui.oth.ayanami.hand.chat"));
        chat.enabled = mayRequestChat();
        buttonList.add(chat);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        chat.enabled = mayRequestChat();
    }

    private boolean mayRequestChat() {
        EntityPlayer player = mc.thePlayer;
        return player != null && player.isEntityAlive()
            && npc.isEntityAlive()
            && player.worldObj == npc.worldObj
            && player.inventory.getItemStack() == null;
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == CHAT && button.enabled && mayRequestChat()) {
            // Keep the hand window open until the server authorizes the same-target chat transition.
            AyanamiDialogueNetwork.requestOpen(npc.getEntityId());
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        drawRect(guiLeft, guiTop, guiLeft + xSize, guiTop + ySize, 0xFF111820);
        drawRect(guiLeft + 1, guiTop + 1, guiLeft + xSize - 1, guiTop + ySize - 1, 0xFF687884);
        drawGradientRect(guiLeft + 2, guiTop + 2, guiLeft + xSize - 2, guiTop + ySize - 2, 0xFF2C3947, 0xFF202832);
        drawRect(guiLeft + 7, guiTop + 49, guiLeft + xSize - 7, guiTop + 50, 0xFF566674);
        for (Object entry : inventorySlots.inventorySlots) {
            if (!(entry instanceof Slot slot)) continue;
            int x = guiLeft + slot.xDisplayPosition, y = guiTop + slot.yDisplayPosition;
            drawRect(x - 1, y - 1, x + 17, y + 17, 0xFF10161C);
            drawRect(x, y, x + 17, y + 17, 0xFF657582);
            drawRect(x, y, x + 16, y + 16, 0xFF333E4A);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj.drawString(StatCollector.translateToLocal("gui.oth.ayanami.hand.title"), 8, 8, 0xE6ECF1);
        fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), 8, 62, 0xD4DFE6);
    }
}
