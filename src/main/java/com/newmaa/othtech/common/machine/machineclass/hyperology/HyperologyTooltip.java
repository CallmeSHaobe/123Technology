package com.newmaa.othtech.common.machine.machineclass.hyperology;

import static com.newmaa.othtech.common.blocks.hyperology.BlockCasingsHypero.GADOLINIUM_BERYLLIUM;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import com.newmaa.othtech.utils.ShapeLoader;

import gregtech.api.casing.Casings;
import gregtech.api.util.MultiblockTooltipBuilder;

public final class HyperologyTooltip {

    private HyperologyTooltip() {}

    /** Signatures use the full English display names, independently of the active language and registry IDs. */
    public static String signature(String machineName) {
        return GREEN + "123Technology - " + AQUA + "Hyperology - " + machineName;
    }

    public static String signature(StarPart part) {
        return signature(switch (part) {
            case CORE -> "HyperologyGodMachine";
            case SPLIT -> "AtomicDisassemblyModule";
            case BUILD -> "AtomicConstructionModule";
            case REACT -> "FinalHyperologyReactionModule";
            case EMIT -> "SupercriticalAntimonyFieldEmitter";
            case POLYMERIZE -> "Log0PolymerizationModule";
            case OBSERVE -> "ForcedLog0ObservationModule";
            case BEAM -> "HyperologicalBeamlineBackflowModule";
            case COLLIDE -> "HyperologicalParticleColliderModule";
        });
    }

    public static String casing(int meta) {
        return text("tile.hyperologyCasings." + meta + ".name");
    }

    public static void addStarStructure(MultiblockTooltipBuilder tt, StarPart part) {
        boolean core = part == StarPart.CORE;
        String title = core ? text("ote.cm.hgm.temple") : text("ote.tn." + part.key);
        tt.addStructureInfo(AQUA + text("ote.tn.hgm") + " - " + title)
            .beginStructureBlock(part.width, part.height, part.depth, false)
            .addController(RED + text(core ? "ote.cm.hgm.center" : "ote.cm.hgm.dock"));
        // A fluid-capable crafting input can serve as both the input bus and the input hatch.
        int minimumHatches = switch (part) {
            case REACT, COLLIDE -> 3;
            case POLYMERIZE, OBSERVE -> 2;
            default -> 1;
        };
        int slots = addStarCasings(tt, part, minimumHatches);
        String range = "1-" + (slots - minimumHatches + 1);
        String rows = text("ote.cm.hgm.rows");
        switch (part) {
            case CORE -> tt.addEnergyHatch(range, text("ote.cm.hgm.power"), 1)
                .addOtherStructurePart(text("ote.tn.wafr"), text("ote.cm.hgm.manual"), 1)
                .addStructureInfoSeparator()
                .addStructureInfo(AQUA + text("ote.cm.hgm.towers"))
                .addStructureInfo(text("ote.cm.hgm.1"))
                .addStructureInfo(text("ote.cm.hgm.limit"));
            case SPLIT, BUILD -> tt
                .addOtherStructurePart(text("ote.cm." + part.key + ".0"), text("ote.cm.hgm.mixed"), 1);
            case REACT, POLYMERIZE, OBSERVE -> {
                if (part != StarPart.OBSERVE) tt.addInputBus(range, rows, 1);
                tt.addInputHatch(range, rows, 1);
                if (part == StarPart.REACT) tt.addOutputBus(range, rows, 1);
                tt.addOutputHatch(range, rows, 1);
                if (part != StarPart.OBSERVE) tt.addStructureInfo(GRAY + text("oth.hint.dual_input"));
            }
            case EMIT -> tt.addInputHatch(range, rows, 1)
                .addOtherStructurePart(text("ote.tn.waft"), text("ote.cm.hgm.manual"), 1);
            case BEAM -> tt.addOtherStructurePart(text("ote.cm.hbbm.output"), text("ote.cm.hbbm.order"), 1);
            case COLLIDE -> tt.addOtherStructurePart(text("ote.cm.hpcm.input"), text("ote.cm.hpcm.pair"), 1)
                .addOutputHatch("0-" + (slots - 2), rows, 1)
                .addOtherStructurePart(text("ote.cm.hbbm.output"), text("ote.cm.hpcm.output"), 1)
                .addStructureInfo(text("ote.cm.hpcm.products"));
        }
    }

    private static int addStarCasings(MultiblockTooltipBuilder tt, StarPart part, int minimumHatches) {
        // Count each blueprint on its own. Only H accepts hatches, even when the frame uses the same casing (9).
        int[] counts = new int[128];
        for (String[] layer : ShapeLoader.loadCompressed(part.resource())) {
            for (String row : layer) {
                for (int i = 0; i < row.length(); i++) counts[row.charAt(i)]++;
            }
        }
        boolean core = part == StarPart.CORE;
        int stabilizers = counts['I'] + counts['P'];
        String sockets = core ? (stabilizers - StarPart.DOCKS) + "-" + stabilizers : Integer.toString(stabilizers);
        tt.addCasing(sockets, Casings.NeutroniumStabilizationCasing.getLocalizedName(), false)
            .addCasing(Integer.toString(counts['K']), Casings.ActiveNeutroniumCasing.getLocalizedName(), false)
            .addCasing(Integer.toString(counts['J']), text("tile.divineAntimonyCrownCasing.name"), false);
        if (core) {
            int lamps = counts['L'] + counts['M'] + counts['N'] + counts['O'];
            tt.addCasing(Integer.toString(lamps), text("tile.lightgem.name"), false);
        }
        for (int meta = 0; meta < 16; meta++) {
            int count = counts["0123456789ABCDEF".charAt(meta)];
            if (meta != GADOLINIUM_BERYLLIUM && count > 0) tt.addCasing(Integer.toString(count), casing(meta), false);
        }
        int total = counts['9'] + counts['H'];
        int remaining = part == StarPart.BEAM ? total - 8 : counts['9'];
        tt.addCasing(remaining + "-" + (total - minimumHatches), casing(GADOLINIUM_BERYLLIUM), false);
        return counts['H'];
    }
}
