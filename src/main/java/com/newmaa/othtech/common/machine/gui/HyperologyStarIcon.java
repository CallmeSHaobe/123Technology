package com.newmaa.othtech.common.machine.gui;

import java.util.function.BooleanSupplier;

import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.init.Blocks;

import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.screen.viewport.GuiContext;
import com.cleanroommc.modularui.theme.WidgetTheme;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

final class HyperologyStarIcon implements IDrawable {

    static final int SIZE = 24;
    private static final int FRAMES = 48;
    private static final UITexture HALO = UITexture.fullImage("123technology", "gui/hyperology/halo");
    private static final UITexture FACE = UITexture.fullImage("123technology", "items/MetaItem/0");
    private final BooleanSupplier unstable;

    HyperologyStarIcon(BooleanSupplier unstable) {
        this.unstable = unstable;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void draw(GuiContext context, int x, int y, int width, int height, WidgetTheme theme) {
        boolean burning = unstable.getAsBoolean();
        if (burning) {
            applyColor(theme.getColor());
            fire(0, x + 1, y, 22, 23);
        } else {
            long frame = Math.floorMod(System.nanoTime() / 70_000_000L, FRAMES);
            HALO.drawSubArea(x, y, width, height, 0, (float) frame / FRAMES, 1, (float) (frame + 1) / FRAMES, theme);
        }
        // The 12x11 face starts at (2, 3) in the item texture. Leave the eyes above the foreground fire.
        FACE.draw(context, x + 4, y + 3, 16, 16, theme);
        if (burning) fire(1, x + 3, y + 13, 18, 10);
    }

    @SideOnly(Side.CLIENT)
    private static void fire(int layer, int x, int y, int width, int height) {
        // Use the live atlas so the flame follows Minecraft's animation and resource pack reloads.
        var sprite = Blocks.fire.getFireIcon(layer);
        GuiDraw.drawTexture(
            TextureMap.locationBlocksTexture,
            x,
            y,
            x + width,
            y + height,
            sprite.getMinU(),
            sprite.getMinV(),
            sprite.getMaxU(),
            sprite.getMaxV(),
            true);
    }
}
