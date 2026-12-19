package com.newmaa.othtech.common.machine.gui;

import com.cleanroommc.modularui.api.drawable.IDrawable;
import com.cleanroommc.modularui.drawable.UITexture;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.gtnewhorizons.modularui.api.math.Size;
import com.gtnewhorizons.modularui.api.screen.ModularWindow;
import com.gtnewhorizons.modularui.api.widget.Widget;
import com.gtnewhorizons.modularui.common.widget.DrawableWidget;
import com.gtnewhorizons.modularui.common.widget.DynamicPositionedColumn;
import com.gtnewhorizons.modularui.common.widget.TextWidget;

public final class OTHGuiBranding {

    private static final String DOMAIN = "123technology";
    private static final String LOGO_PATH = "items/MetaItem/0";
    private static final String GLYPH_PATH = "gui/drone/glyph_";
    private static final String[] GLYPHS = { "1", "2", "3", "", "t", "e", "c" };
    private static final UITexture LOGO = UITexture.fullImage(DOMAIN, LOGO_PATH);
    private static final IDrawable[] GLYPH_TEXTURES = new IDrawable[GLYPHS.length];

    static {
        for (int i = 0; i < GLYPHS.length; i++) {
            GLYPH_TEXTURES[i] = GLYPHS[i].isEmpty() ? IDrawable.EMPTY
                : UITexture.fullImage(DOMAIN, GLYPH_PATH + GLYPHS[i]);
        }
    }

    private OTHGuiBranding() {}

    public static IDrawable.DrawableWidget logo() {
        return new IDrawable.DrawableWidget(LOGO).size(18);
    }

    public static Flow glyphColumn(int glyphSize) {
        Flow column = Flow.column()
            .size(glyphSize, glyphSize * GLYPHS.length);
        for (IDrawable glyph : GLYPH_TEXTURES) {
            column.child(new IDrawable.DrawableWidget(glyph).size(glyphSize));
        }
        return column;
    }

    private static final int TT_GLYPH_SIZE = 10;
    private static final int TT_GLYPH_X = 6;
    private static final int TT_GLYPH_Y = 10;
    // TTMultiblockBase's legacy Scrollable starts at x=10 and is 182 pixels wide.
    private static final int TT_TEXT_INSET = TT_GLYPH_X + TT_GLYPH_SIZE + 2 - 10;
    private static final int TT_TEXT_WIDTH = 182 - 2;

    public static void insetLegacyTecTechText(DynamicPositionedColumn column) {
        for (Widget widget : column.getChildren()) {
            widget.setPos(
                widget.getPos()
                    .add(TT_TEXT_INSET, 0));
            // Auto-sized text already wraps within the space left after its x offset.
            if (widget instanceof TextWidget && !widget.isAutoSized()) {
                Size size = widget.getSize();
                int maxWidth = TT_TEXT_WIDTH - widget.getPos().x;
                if (size.width > maxWidth) widget.setSize(maxWidth, size.height);
            }
        }
    }

    public static void addLegacyTecTechBranding(ModularWindow.Builder builder) {
        for (int i = 0; i < GLYPHS.length; i++) {
            if (GLYPHS[i].isEmpty()) continue;
            builder.widget(
                new DrawableWidget()
                    .setDrawable(
                        com.gtnewhorizons.modularui.api.drawable.UITexture.fullImage(DOMAIN, GLYPH_PATH + GLYPHS[i]))
                    .setSize(TT_GLYPH_SIZE, TT_GLYPH_SIZE)
                    .setPos(TT_GLYPH_X, TT_GLYPH_Y + i * TT_GLYPH_SIZE));
        }
        builder.widget(
            new DrawableWidget()
                .setDrawable(com.gtnewhorizons.modularui.api.drawable.UITexture.fullImage(DOMAIN, LOGO_PATH))
                .setSize(18, 18)
                .setPos(173, 74));
    }
}
