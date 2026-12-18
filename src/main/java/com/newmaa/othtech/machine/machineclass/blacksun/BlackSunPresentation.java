package com.newmaa.othtech.machine.machineclass.blacksun;

import static com.newmaa.othtech.utils.OTHLocalization.text;
import static net.minecraft.util.StatCollector.canTranslate;

import java.util.ArrayList;
import java.util.List;

import net.minecraftforge.common.util.ForgeDirection;

import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunStructure.Layout;
import com.newmaa.othtech.utils.OTHLocalization;

import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.client.iconContainers.blocks.GTCustomAlphaBlockIconContainer;

public final class BlackSunPresentation {

    private BlackSunPresentation() {}

    private static final OTHLocalization.Scope SUN = OTHLocalization.scope("oth.blacksun");

    public static MultiblockTooltipBuilder tooltip(Layout layout, int minWidth, int width, int height, int depth) {
        String key = "oth.blacksun.tip." + layout.index() + ".";
        var t = new MultiblockTooltipBuilder().addMachineType(text(key + "type"))
            .addInfo(text(key + "quote"));
        // Each page has its own contiguous, one-based list of translated lines.
        for (int i = 1; canTranslate(key + i); i++) {
            String line = text(key + i);
            if ("---".equals(line)) t.addSeparator();
            else t.addInfo(line);
        }
        t.addSeparator()
            .addInfo(SUN.text("wireless"))
            .addInfo("§a123Technology - Project Black Sun");
        if (minWidth != width) t.beginVariableStructureBlock(minWidth, width, height, height, depth, depth, false);
        else t.beginStructureBlock(width, height, depth, false);
        t.addController(SUN.text("panel." + layout.index()));
        for (String line : buildHints(layout)) t.addStructureInfo(line);
        t.addInputHatch(SUN.text(layout.requiresInput() ? "input" : "optional"), 1)
            .addOutputHatch(SUN.text("output"), 1);
        if (layout.acceptsSeedBus()) t.addInputBus(SUN.text("seedBus"), 1);
        t.addStructureInfo(SUN.text("debug"));
        t.toolTipFinisher();
        return t;
    }

    private static List<String> buildHints(Layout layout) {
        List<String> lines = new ArrayList<>();
        String key = "oth.blacksun.tip." + layout.index() + ".structure.";
        for (int i = 1; canTranslate(key + i); i++) lines.add(text(key + i));
        lines.add(SUN.text("tierLock"));
        lines.add(SUN.text("ports"));
        return lines;
    }

    public static String[] structureDescription(Layout layout) {
        List<String> lines = new ArrayList<>();
        lines.add("§b" + text("otht.con") + ": " + SUN.text("panel." + layout.index()));
        lines.addAll(buildHints(layout));
        lines.add(SUN.text(layout.requiresInput() ? "build.required" : "build.optional"));
        if (layout.acceptsSeedBus()) lines.add(SUN.text("seedBus"));
        return lines.toArray(new String[0]);
    }

    public static void registerFronts() {
        Fronts.init();
    }

    private static final class Fronts {

        static final ITexture[][] FACES = new ITexture[4][2];

        static void init() {
            for (int i = 0; i < 4; i++) for (int j = 0; j < 2; j++) {
                var tex = TextureFactory.builder()
                    .addIcon(GTCustomAlphaBlockIconContainer.create("123technology", "blacksun/front" + i + "_" + j))
                    .extFacing();
                FACES[i][j] = (j == 1 ? tex.glow() : tex).build();
            }
        }
    }

    public static ITexture[] texture(int kind, ForgeDirection side, ForgeDirection facing, boolean active) {
        ITexture shell = Textures.BlockIcons.getCasingTextureForId(BlackSunStructure.controllerTexture());
        if (side != facing) return new ITexture[] { shell };
        return new ITexture[] { shell, Fronts.FACES[kind][active ? 1 : 0] };
    }
}
