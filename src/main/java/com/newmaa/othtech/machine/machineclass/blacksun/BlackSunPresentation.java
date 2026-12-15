package com.newmaa.othtech.machine.machineclass.blacksun;

import static net.minecraft.util.StatCollector.canTranslate;
import static net.minecraft.util.StatCollector.translateToLocal;

import net.minecraftforge.common.util.ForgeDirection;

import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.client.iconContainers.blocks.GTCustomAlphaBlockIconContainer;

public final class BlackSunPresentation {

    private BlackSunPresentation() {}

    public static MultiblockTooltipBuilder tooltip(int kind, int minWidth, int width, int height, int depth,
        boolean optionalInput, boolean seedBus) {
        String key = "oth.blacksun.tip." + kind + ".";
        var t = new MultiblockTooltipBuilder().addMachineType(translateToLocal(key + "type"))
            .addInfo(translateToLocal(key + "quote"));
        // Each page has its own contiguous, one-based list of translated lines.
        for (int i = 1; canTranslate(key + i); i++) {
            String line = translateToLocal(key + i);
            if ("---".equals(line)) t.addSeparator();
            else t.addInfo(line);
        }
        t.addSeparator()
            .addInfo(translateToLocal("oth.blacksun.wireless"))
            .addInfo("§a123Technology - Project Black Sun");
        if (minWidth != width) t.beginVariableStructureBlock(minWidth, width, height, height, depth, depth, false);
        else t.beginStructureBlock(width, height, depth, false);
        t.addController(translateToLocal("oth.blacksun.panel." + kind));
        String structureKey = key + "structure.";
        for (int i = 1; canTranslate(structureKey + i); i++) t.addStructureInfo(translateToLocal(structureKey + i));
        t.addStructureInfo(translateToLocal("oth.blacksun.tierLock"))
            .addStructureInfo(translateToLocal("oth.blacksun.ports"))
            .addInputHatch(translateToLocal(optionalInput ? "oth.blacksun.optional" : "oth.blacksun.input"), 1)
            .addOutputHatch(translateToLocal("oth.blacksun.output"), 1);
        if (seedBus) t.addInputBus(translateToLocal("oth.blacksun.seedBus"), 1);
        t.addStructureInfo(translateToLocal("oth.blacksun.debug"));
        t.toolTipFinisher();
        return t;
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
