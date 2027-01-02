package com.newmaa.othtech.common.machine.gui;

import static com.newmaa.othtech.common.machine.gui.IceWorkbenchWidget.BAR_Y;
import static com.newmaa.othtech.common.machine.gui.IceWorkbenchWidget.EMPTY;
import static com.newmaa.othtech.common.machine.gui.IceWorkbenchWidget.MODEL_HEIGHT;
import static com.newmaa.othtech.common.machine.gui.IceWorkbenchWidget.WIDTH;
import static gregtech.api.modularui2.GTGuiTextures.SLOT_ITEM_STANDARD;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

import com.cleanroommc.modularui.core.mixins.early.minecraft.GuiScreenAccessor;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.newmaa.othtech.client.effects.IceServiceTextures;
import com.newmaa.othtech.client.effects.IceServiceView;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Owned by a single open workbench. No dynamic texture is registered in the global texture manager. */
@SideOnly(Side.CLIENT)
final class IceWorkbenchFrame implements IceWorkbenchWidget.Frame {

    private static final int SCALE = 3, W = WIDTH * SCALE, H = MODEL_HEIGHT * SCALE;
    private static final int AMBER = 0xFFFFBC73, MINT = 0xFF99E6BC, PALE = 0xFFDAE6EE;
    private static final int ATTRIBUTES = GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT
        | GL11.GL_TEXTURE_BIT
        | GL11.GL_COLOR_BUFFER_BIT
        | GL11.GL_DEPTH_BUFFER_BIT;
    private static int generation;
    private static boolean listening;
    private int version;
    private final IceServiceView model = new IceServiceView(W, H);
    private int texture = -1;

    IceWorkbenchFrame() {
        if (!listening) {
            IResourceManager manager = Minecraft.getMinecraft()
                .getResourceManager();
            if (manager instanceof IReloadableResourceManager) {
                ((IReloadableResourceManager) manager).registerReloadListener(IceWorkbenchFrame::reload);
            } else reload(manager);
            listening = true;
        }
    }

    private static void reload(IResourceManager manager) {
        IceServiceTextures.reload(path -> {
            IResource resource = manager.getResource(new ResourceLocation("gregtech", path));
            // In 1.7.10 the PNG and its .mcmeta have separate streams. SimpleResource closes the latter on read.
            if (resource.hasMetadata()) {
                try {
                    resource.getMetadata("animation");
                } catch (RuntimeException ignored) {
                    // The workbench only needs the first frame, even if the pack's animation is malformed.
                }
            }
            return resource.getInputStream();
        });
        generation++;
    }

    @Override
    public int pick(int x, int y) {
        if (x < 0 || y < 0 || x >= WIDTH || y >= MODEL_HEIGHT) return EMPTY;
        // Sample the centre of exactly the same GUI pixel as the texture quad.
        return model.pick(x * SCALE + SCALE / 2, y * SCALE + SCALE / 2);
    }

    @Override
    public void draw(IceWorkbenchWidget.State state, EntityPlayer player, int x, int y, int slot, ItemStack tool,
        int z) {
        GL11.glPushAttrib(ATTRIBUTES);
        try {
            drawModel(state);
            int part = pick(x, y);
            // The model already draws its own lift chevrons over closed covers.
            if (part >= 0) marker(part, x, y, tool != null);
            hotbar(player, y >= BAR_Y ? x / 18 : EMPTY, slot, z);
            if (tool != null && x >= 0 && y >= 0) ghost(tool, x, y, part, z);
        } finally {
            GL11.glPopAttrib();
        }
    }

    // ===================== Model texture =====================

    private void drawModel(IceWorkbenchWidget.State state) {
        if (version != generation) {
            version = generation;
            model.invalidate();
        }
        boolean changed = model.render(
            state.layer(),
            state.upgrades(),
            state.yaw(),
            state.pitch(),
            state.selected(),
            state.fault(),
            state.available());
        if (texture < 0) {
            texture = TextureUtil.glGenTextures();
            TextureUtil.allocateTexture(texture, W, H);
            changed = true;
        }
        if (changed) TextureUtil.uploadTexture(texture, model.pixels(), W, H);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1, 1, 1, 1);
        GuiDraw.drawTexture(0F, 0F, (float) WIDTH, (float) MODEL_HEIGHT, 0F, 0F, 1F, 1F);
    }

    @Override
    public void release() {
        if (texture >= 0 && Display.isCreated()) TextureUtil.deleteTexture(texture);
        texture = -1;
    }

    // ===================== Tool preview and visible anchors =====================

    private void marker(int part, int mouseX, int mouseY, boolean dragging) {
        // A projected edge can be narrower than a GUI pixel. Never mark a neighbour after rounding.
        int[] point = dragging ? null : model.marker(part);
        boolean anchored = point != null && pick(point[0] / SCALE, point[1] / SCALE) == part;
        int x = Math.max(0, Math.min(WIDTH - 9, (anchored ? point[0] / SCALE : mouseX) - 4));
        int y = Math.max(0, Math.min(MODEL_HEIGHT - 9, (anchored ? point[1] / SCALE : mouseY) - 4));
        int color = dragging ? MINT : PALE;
        for (int i = 0; i < 4; i++) {
            int dx = (i & 1) == 0 ? 0 : 6;
            int dy = (i & 2) == 0 ? 0 : 6;
            GuiDraw.drawRect(x + dx, y + (dy == 0 ? 0 : 8), 3, 1, color);
            GuiDraw.drawRect(x + (dx == 0 ? 0 : 8), y + dy, 1, 3, color);
        }
    }

    private static void hotbar(EntityPlayer player, int hover, int slot, int z) {
        Minecraft mc = Minecraft.getMinecraft();
        GuiDraw.drawRect(0, BAR_Y - 4, WIDTH, 1, 0xFF535460);
        // The held tool stays marked even while a different slot is being dragged.
        int held = player.inventory.currentItem;
        if (held >= 0 && held < 9) GuiDraw.drawRect(held * 18 + 3, BAR_Y - 4, 12, 2, MINT);
        for (int i = 0; i < 9; i++) {
            int x = i * 18;
            SLOT_ITEM_STANDARD.draw(x, BAR_Y, 18, 18);
            ItemStack stack = player.inventory.getStackInSlot(i);
            if (stack != null && stack.stackSize > 0) {
                GuiDraw.drawItem(stack, x + 1, BAR_Y + 1, 16, 16, z);
                GuiScreenAccessor.getItemRender()
                    .renderItemOverlayIntoGUI(mc.fontRenderer, mc.getTextureManager(), stack, x + 1, BAR_Y + 1, null);
                GL11.glDisable(GL11.GL_DEPTH_TEST);
            }
            if (i == slot || i == hover) GuiDraw.drawBorderInsideXYWH(x, BAR_Y, 18, 18, i == slot ? AMBER : PALE);
        }
    }

    private static void ghost(ItemStack tool, int x, int y, int part, int z) {
        // Leave the point under the cursor visible, even near the right and bottom edges.
        int left = x + 23 <= WIDTH ? x + 5 : x - 22;
        int top = Math.min(MODEL_HEIGHT - 18, y + 23 <= MODEL_HEIGHT ? y + 5 : y - 22);
        int color = part < 0 ? AMBER : MINT;
        GuiDraw.drawRect(left, top, 18, 18, 0xCE11151E);
        GuiDraw.drawBorderInsideXYWH(left, top, 18, 18, color);
        GuiDraw.drawItem(tool, left + 1, top + 1, 16, 16, z + 1);
    }
}
