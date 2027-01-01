package com.newmaa.othtech.common.machine.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;

import com.cleanroommc.modularui.api.UpOrDown;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.widget.Widget;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** One pointer surface. The hotbar is a view of the player's inventory, never a second set of container slots. */
public final class IceWorkbenchWidget extends Widget<IceWorkbenchWidget> implements Interactable {

    static final int WIDTH = 162, HEIGHT = 163, MODEL_HEIGHT = 139, BAR_Y = HEIGHT - 18;
    static final int COVER = -2, EMPTY = -1;

    public interface State {

        int layer();

        long upgrades();

        float yaw();

        float pitch();

        int selected();

        int fault();

        long available();

        int revision();

        void rotate(float yaw, float pitch);

        void selectPart(int part);

        void openLayer();

        void dropTool(int part, int slot, ItemStack expected, int revision);
    }

    // Keep both the client model and the GL texture out of dedicated-server class signatures.
    interface Frame {

        void draw(State state, EntityPlayer player, int x, int y, int slot, ItemStack tool, int z);

        int pick(int x, int y);

        void release();
    }

    private final EntityPlayer player;
    private final State state;
    private Frame frame;
    private int startX, startY, startLayer, startPart, revision;
    private float startYaw, startPitch;
    private boolean pressed, rotating;
    private int slot = EMPTY;
    private ItemStack tool;
    private int hoveredPart = EMPTY;
    private String hoveredItem = "";

    public IceWorkbenchWidget(EntityPlayer player, State state) {
        this.player = player;
        this.state = state;
        size(WIDTH, HEIGHT);
        tooltipDynamic(t -> {
            if (!hoveredItem.isEmpty()) t.addLine(IKey.str(hoveredItem));
            else if (hoveredPart == COVER && state.layer() < 2) t.addLine(IKey.lang("ote.icm.ui.bench.open"));
            else if (hoveredPart >= 0) {
                t.addLine(IKey.lang("ote.icm.ui.bench.part." + hoveredPart));
                t.addLine(
                    IKey.lang("ote.icm.node." + hoveredPart)
                        .color(0xFFBABEC8));
            }
        });
    }

    // ===================== Pointer capture and tool requests =====================

    @Override
    @SideOnly(Side.CLIENT)
    public Result onMousePressed(int button) {
        cancelDrag();
        if (button != 0 || frame == null || !canInteract()) return Result.STOP;
        int x = getContext().getMouseX(), y = getContext().getMouseY();
        if (!inside(x, y)) return Result.STOP;
        if (y >= BAR_Y) {
            ItemStack stack = player.inventory.getStackInSlot(x / 18);
            if (stack == null || stack.stackSize <= 0) return Result.STOP;
            slot = x / 18;
            tool = stack.copy();
            revision = state.revision();
        } else if (y < MODEL_HEIGHT) {
            startPart = frame.pick(x, y);
            startYaw = state.yaw();
            startPitch = state.pitch();
        } else return Result.STOP;
        startLayer = state.layer();
        startX = x;
        startY = y;
        pressed = true;
        return Result.SUCCESS;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void onMouseDrag(int button, long time) {
        if (button == 0 && pressed) move(getContext().getMouseX(), getContext().getMouseY());
    }

    @SideOnly(Side.CLIENT)
    private void move(int x, int y) {
        if (!canInteract() || !inside(x, y)
            || state.layer() != startLayer
            || (tool != null && !ItemStack.areItemStacksEqual(tool, player.inventory.getStackInSlot(slot)))) {
            cancelDrag();
            return;
        }
        if (tool != null) return;
        if (y >= MODEL_HEIGHT) {
            cancelDrag();
            return;
        }
        int dx = x - startX, dy = y - startY;
        if (!rotating && dx * dx + dy * dy < 9) return;
        rotating = true;
        float yaw = (startYaw - dx * 1.8F) % 360F;
        if (yaw > 180F) yaw -= 360F;
        if (yaw < -180F) yaw += 360F;
        state.rotate(yaw, Math.max(-35F, Math.min(48F, startPitch + dy)));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean onMouseRelease(int button) {
        if (!pressed || button != 0) {
            cancelDrag();
            return true;
        }
        int x = getContext().getMouseX(), y = getContext().getMouseY();
        move(x, y);
        try {
            if (!pressed || rotating || y >= MODEL_HEIGHT || frame == null) return true;
            int part = frame.pick(x, y);
            if (tool != null) {
                // A cover gets the "open first" hint. A miss never becomes a request for the selected part.
                if (part != EMPTY) state.dropTool(part, slot, tool, revision);
            } else if (part == startPart) {
                if (part == COVER && state.layer() < 2) state.openLayer();
                else if (part >= 0) state.selectPart(part);
            }
            return true;
        } finally {
            cancelDrag();
        }
    }

    private static boolean inside(int x, int y) {
        return x >= 0 && y >= 0 && x < WIDTH && y < HEIGHT;
    }

    @SideOnly(Side.CLIENT)
    private boolean canInteract() {
        return areAncestorsEnabled() && getPanel().isOpen()
            && !getPanel().isClosing()
            && Display.isActive()
            && Mouse.isInsideWindow()
            && getContext().isMouseItemEmpty();
    }

    @Override
    public boolean onMouseScroll(UpOrDown direction, int amount) {
        return true;
    }

    @SideOnly(Side.CLIENT)
    public static boolean blocksKey(int keyCode) {
        if (keyCode <= 0) return false;
        if (keyCode >= Keyboard.KEY_1 && keyCode <= Keyboard.KEY_9) return true;
        for (KeyBinding key : Minecraft.getMinecraft().gameSettings.keyBindsHotbar) {
            if (key.getKeyCode() == keyCode) return true;
        }
        return Minecraft.getMinecraft().gameSettings.keyBindDrop.getKeyCode() == keyCode;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Result onKeyPressed(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE && pressed) {
            cancelDrag();
            return Result.STOP;
        }
        if (!blocksKey(keyCode)) return Result.IGNORE;
        cancelDrag();
        return Result.STOP;
    }

    // ===================== Focus, drawing and lifetime =====================

    @Override
    public void onMouseLeaveArea() {
        // MUI dispatches releases to hovered widgets only.
        cancelDrag();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void onUpdate() {
        super.onUpdate();
        if (frame != null && !areAncestorsEnabled()) releaseView();
        if (pressed && (!canInteract() || !Mouse.isButtonDown(0))) cancelDrag();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> theme) {
        if (getPanel().isClosing()) return;
        if (frame == null) frame = new IceWorkbenchFrame();
        int x = context.getMouseX(), y = context.getMouseY();
        if (pressed && (!canInteract() || !Mouse.isButtonDown(0) || !inside(x, y))) cancelDrag();
        boolean hover = isHovering() && !rotating && inside(x, y);
        frame.draw(state, player, hover ? x : EMPTY, hover ? y : EMPTY, slot, tool, context.getCurrentDrawingZ());
        int part = hover && !pressed && y < MODEL_HEIGHT ? frame.pick(x, y) : EMPTY;
        ItemStack item = hover && !pressed && y >= BAR_Y ? player.inventory.getStackInSlot(x / 18) : null;
        String name = item == null ? "" : item.getDisplayName();
        if (part != hoveredPart || !name.equals(hoveredItem)) {
            hoveredPart = part;
            hoveredItem = name;
            markTooltipDirty();
        }
    }

    public void cancelDrag() {
        pressed = rotating = false;
        slot = EMPTY;
        tool = null;
    }

    public void releaseView() {
        cancelDrag();
        if (frame != null) {
            frame.release();
            frame = null;
        }
    }

    @Override
    public void dispose() {
        releaseView();
        super.dispose();
    }
}
