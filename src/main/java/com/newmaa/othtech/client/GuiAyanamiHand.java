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
    private GuiButton nextPose;
    private GuiButton stopPose;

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
        nextPose = new GuiButton(
            ContainerAyanamiHand.NEXT_POSE,
            guiLeft + 7,
            guiTop + 22,
            36,
            20,
            StatCollector.translateToLocal("gui.oth.ayanami.hand.next_pose"));
        stopPose = new GuiButton(
            ContainerAyanamiHand.STOP_POSE,
            guiLeft + 45,
            guiTop + 22,
            30,
            20,
            StatCollector.translateToLocal("gui.oth.ayanami.hand.stop_pose"));
        updateButtons();
        buttonList.add(chat);
        buttonList.add(nextPose);
        buttonList.add(stopPose);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        updateButtons();
    }

    private void updateButtons() {
        chat.enabled = nextPose.enabled = mayRequest();
        stopPose.enabled = chat.enabled && npc.getAction()
            .isQuiet();
    }

    private boolean mayRequest() {
        EntityPlayer player = mc.thePlayer;
        return player != null && player.isEntityAlive()
            && npc.isEntityAlive()
            && player.worldObj == npc.worldObj
            && player.inventory.getItemStack() == null;
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (!button.enabled || !mayRequest()) return;
        if (button.id == CHAT) {
            // Keep the hand window open until the server authorizes the same-target chat transition.
            AyanamiDialogueNetwork.requestOpen(npc.getEntityId());
        } else if (button == nextPose || button == stopPose) {
            mc.playerController.sendEnchantPacket(inventorySlots.windowId, button.id);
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
        String pose = StatCollector.translateToLocal(
            "oth.ayanami.action." + npc.getAction()
                .getId());
        if (npc.getAction()
            .isQuiet()) {
            fontRendererObj.drawString(pose, xSize - 8 - fontRendererObj.getStringWidth(pose), 52, 0xBBE7F2);
        }
        fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), 8, 62, 0xD4DFE6);
    }
}
