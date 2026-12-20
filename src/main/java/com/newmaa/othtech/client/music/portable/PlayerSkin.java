package com.newmaa.othtech.client.music.portable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.ResourceLocation;

import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.utils.GlStateManager;
import com.newmaa.othtech.OTHTechnology;

/** Native GUI pixels. The atlas contains only icons; all labels use the current game font. */
final class PlayerSkin {

    static final int BASE = 0xa3abc6, LIGHT = 0xd2dcff, DIM = 0x72788b, INK = 0x2d2f37, SHADOW = 0x464955,
        WHITE = 0xffffff, GOLD = 0xffde54, GREEN = 0x55ff55, BLUE = 0x55caff, MUTED = 0xa9b1cd, RED = 0xff7373;
    static final int BOLT = 4, PLAY = 5, PREV = 6, PAUSE = 7, STOP = 8, NEXT = 9, HEART = 10, EMPTY_HEART = 11,
        LOOP = 12, SPEAKER = 13, NOTE = 14, IDLE = 15;
    private static final ResourceLocation ICONS = new ResourceLocation(
        OTHTechnology.MODID,
        "textures/gui/portable_player.png");
    private static final int[] BANDS = { 0x264dbe, 0x326ce3, 0x4290fe, 0x48b8ff, 0x56eaff, 0x7cf9ff, 0x81f8ec, 0xffdd55,
        0xff9346 };

    private PlayerSkin() {}

    static void icon(int index, int cx, int cy) {
        GlStateManager.color(1, 1, 1, 1);
        GuiDraw.drawTexture(ICONS, cx - 7, cy - 7, 16, 16, index % 4 * 16, index / 4 * 16, 64, 64);
    }

    static void rect(int x, int y, int w, int h, int color) {
        if (w > 0 && h > 0) GuiDraw.drawRect(x, y, w, h, color | 0xff000000);
    }

    static void bevel(int x, int y, int w, int h, int face, int hi, int lo, int edge) {
        rect(x, y, w, h, lo);
        rect(x, y, w - edge, h - edge, hi);
        rect(x + edge, y + edge, w - 2 * edge, h - 2 * edge, face);
        for (int i = 0; edge > 1 && i < edge; i++) {
            rect(x, y + h - 1 - i, edge - i, 1, face);
            rect(x + w - edge + i, y, edge - i, i + 1, face);
        }
    }

    static void well(int x, int y, int w, int h) {
        bevel(x, y, w, h, 0, INK, LIGHT, 1);
        rect(x + 1, y + 1, w - 2, 1, 0x585c6a);
        rect(x + 1, y + 1, 1, h - 2, 0x585c6a);
    }

    static void key(int x, int y, int w, int h, boolean down) {
        bevel(x, y, w, h, down ? 0x565c70 : DIM, down ? INK : LIGHT, down ? LIGHT : INK, 1);
        rect(x + 1, y + 1, w - 2, 1, down ? 0x424655 : 0x868ea7);
        rect(x + 1, y + 1, 1, h - 2, down ? 0x424655 : 0x868ea7);
    }

    static void text(String value, int x, int y, int width, int color) {
        label(value, x, y, width, color, 1, false);
    }

    static void center(String value, int x, int y, int width, int color) {
        label(value, x, y, width, color, 1, true);
    }

    static void label(String value, int x, int y, int width, int color, float scale, boolean centered) {
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        int space = (int) (width / scale);
        if (font.getStringWidth(value) > space)
            value = font.trimStringToWidth(value, space - font.getStringWidth("...")) + "...";
        if (centered) x += (width - Math.round(font.getStringWidth(value) * scale)) / 2;
        GuiDraw.drawText(value, x, y, scale, color | 0xff000000, false);
        GlStateManager.color(1, 1, 1, 1);
    }

    static void spectrum(float[] levels) {
        if (levels == null) return;
        for (int i = 0; i < levels.length; i++) {
            int x = 24 + i * 214 / levels.length;
            int height = Math.min(BANDS.length, Math.round(levels[i] * BANDS.length));
            for (int j = 0; j < height; j++) rect(x, 115 - 3 * j, 5, 2, BANDS[j]);
            if (height > 0) rect(x, 115 - 3 * height, 5, 1, height > 6 ? GOLD : 0xabd5ff);
        }
    }
}
