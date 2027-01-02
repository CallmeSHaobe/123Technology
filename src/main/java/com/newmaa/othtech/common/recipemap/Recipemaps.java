package com.newmaa.othtech.common.recipemap;

import java.util.Collections;
import java.util.Comparator;

import net.minecraft.item.ItemStack;

import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.blocks.deepseiko.DeepSeikoBlocks;
import com.newmaa.othtech.common.blocks.deepseiko.DeepSeikoCasingMeta;
import com.newmaa.othtech.common.item.itemMisc.ItemTrueEndOfReincarnation;
import com.newmaa.othtech.common.machine.icecream.IceMaterials;
import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;
import com.newmaa.othtech.common.recipemap.formatter.MISASpecialValueFormatter;
import com.newmaa.othtech.common.recipemap.formatter.VoidNexusHeatFormatter;
import com.newmaa.othtech.common.recipemap.recipeMapFrontends.AbstractSanctumFrontend;
import com.newmaa.othtech.common.recipemap.recipeMapFrontends.DeepSeikoBECFrontend;
import com.newmaa.othtech.common.recipemap.recipeMapFrontends.HyperologyFrontend;
import com.newmaa.othtech.common.recipemap.recipeMapFrontends.HyperologyStarFrontend;
import com.newmaa.othtech.common.recipemap.recipeMapFrontends.LargeHyperologyFrontend;
import com.newmaa.othtech.common.recipemap.recipeMapFrontends.OTH_GeneralFrontend;
import com.newmaa.othtech.common.recipemap.recipeMapFrontends.OTH_GeneralFrontendFireRocket;
import com.newmaa.othtech.common.recipemap.recipeMapFrontends.VoidNexusUpgradeFrontend;
import com.newmaa.othtech.recipe.blacksun.BlackSunPreview;

import goodgenerator.client.GUI.GGUITextures;
import goodgenerator.loader.Loaders;
import gregtech.api.enums.ItemList;
import gregtech.api.gui.modularui.GTUITextures;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapBackend;
import gregtech.api.recipe.RecipeMapBuilder;
import gregtech.api.recipe.maps.AssemblyLineFrontend;
import gregtech.api.recipe.maps.FluidOnlyFrontend;
import gregtech.api.recipe.maps.FuelBackend;
import gregtech.api.recipe.maps.LargeNEIFrontend;
import gregtech.api.recipe.maps.QuantumComputerFrontend;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.nei.formatter.HeatingCoilSpecialValueFormatter;
import gregtech.nei.formatter.SimpleSpecialValueFormatter;

public class Recipemaps {

    public static final RecipeMap<RecipeMapBackend> ATOMIC_SPLIT = starMap(StarPart.SPLIT, OTHItemList.AtomicSplitter);
    public static final RecipeMap<RecipeMapBackend> ATOMIC_BUILD = starMap(
        StarPart.BUILD,
        OTHItemList.AtomicConstructor);
    public static final RecipeMap<RecipeMapBackend> FINAL_HYPEROLOGY = starMap(
        StarPart.REACT,
        OTHItemList.FinalHyperologyReactor);
    public static final RecipeMap<RecipeMapBackend> LOG_POLYMERIZATION = starMap(
        StarPart.POLYMERIZE,
        OTHItemList.LogPolymerization);
    public static final RecipeMap<RecipeMapBackend> LOG_OBSERVATION = starMap(
        StarPart.OBSERVE,
        OTHItemList.LogObservation);
    public static final RecipeMap<RecipeMapBackend> RANDOMNESS_EXPERIMENT = starMap(
        StarPart.COLLIDE,
        OTHItemList.ParticleCollider);

    private static RecipeMap<RecipeMapBackend> starMap(StarPart part, OTHItemList controller) {
        return RecipeMapBuilder.of("otht.recipe." + part.key)
            .maxIO(4, 2, 4, 2)
            .neiTransferRect(3, 87, 140, 40)
            .frontend((ui, nei) -> new HyperologyStarFrontend(ui, nei, part))
            .neiSpecialInfoFormatter(info -> com.newmaa.othtech.recipe.RecipesHyperologyStar.describe(info.recipe))
            .neiHandlerInfo(
                builder -> builder.setDisplayStack(controller.get(1))
                    .setHeight(140)
                    .setMaxRecipesPerPage(1))
            .build();
    }

    public static final RecipeMap<RecipeMapBackend> FAST_SUPERCONDUCTOR = RecipeMapBuilder
        .of("otht.recipe.fast_superconductor")
        .maxIO(4, 1, 1, 0)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(builder -> builder.setDisplayStack(OTHItemList.SuperconductorWire.get(1)))
        .build();

    public static final RecipeMap<RecipeMapBackend> LARGE_HYPEROLOGY_REACTOR = RecipeMapBuilder
        .of("otht.recipe.large_hyperology")
        .maxIO(4, 2, 2, 2)
        .neiTransferRect(57, 4, 56, 56)
        .frontend(LargeHyperologyFrontend::new)
        .neiSpecialInfoFormatter(new SimpleSpecialValueFormatter("ote.hyperology.required"))
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.LargeHyperologyReactor.get(1))
                .setMaxRecipesPerPage(1))
        .build();

    public static final RecipeMap<RecipeMapBackend> HYPEROLOGY_REACTOR = RecipeMapBuilder.of("otht.recipe.hyperology")
        .maxIO(4, 2, 2, 2)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .progressBarPos(73, 37)
        .neiTransferRect(68, 5, 36, 50)
        .frontend(HyperologyFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.HyperologyMV.get(1))
                .setMaxRecipesPerPage(1))
        .build();

    private static final int ENTANGLEMENT_MAX_ITEM_INPUTS = 4;

    public static final RecipeMap<RecipeMapBackend> SIPHON_PREVIEW = blackSunPreview(
        NEIRecipeMaps.SIPHON,
        OTHItemList.StellarSiphon);
    public static final RecipeMap<RecipeMapBackend> BREEDER_PREVIEW = blackSunPreview(
        NEIRecipeMaps.BREEDER,
        OTHItemList.AntimatterBreeder);
    public static final RecipeMap<RecipeMapBackend> ANNIHILATOR_PREVIEW = blackSunPreview(
        NEIRecipeMaps.ANNIHILATOR,
        OTHItemList.LagrangeAnnihilator);
    public static final RecipeMap<RecipeMapBackend> POLARIZER_PREVIEW = blackSunPreview(
        NEIRecipeMaps.POLARIZER,
        OTHItemList.VacuumPolarizer);

    // Reuse the description-only preview layout. No machine or hatch is assigned these maps.
    private static RecipeMap<RecipeMapBackend> blackSunPreview(String name, OTHItemList controller) {
        return RecipeMapBuilder.of(name)
            .maxIO(0, 0, 2, 1)
            .minInputs(0, 0)
            .dontUseProgressBar()
            .frontend(VoidNexusUpgradeFrontend::new)
            .neiSpecialInfoFormatter(info -> BlackSunPreview.description(info.recipe))
            .neiRecipeComparator(Comparator.comparingInt(recipe -> recipe.mSpecialValue))
            .neiHandlerInfo(
                builder -> builder.setDisplayStack(controller.get(1))
                    .setMaxRecipesPerPage(1))
            .build();
    }

    public static final RecipeMap<RecipeMapBackend> ExoticEntanglementResolver = RecipeMapBuilder
        .of("oth.recipe.entanglement_resolver")
        .maxIO(ENTANGLEMENT_MAX_ITEM_INPUTS, 1, 0, 0)
        .minInputs(1, 0)
        .recipeEmitter(
            builder -> builder.copy()
                .validateInputCount(1, ENTANGLEMENT_MAX_ITEM_INPUTS)
                .validateOutputCount(1, 1)
                .validateNoInputFluid()
                .validateNoOutputFluid()
                .build()
                .filter(recipe -> {
                    if (recipe.getMetadataOrDefault(EntanglementPointCostKey.INSTANCE, 0L) <= 0L
                        || recipe.mDuration <= 0
                        || recipe.mEUt <= 0
                        || recipe.mInputs.length == 0
                        || recipe.mInputs.length > ENTANGLEMENT_MAX_ITEM_INPUTS
                        || recipe.mOutputs.length != 1
                        || recipe.mOutputs[0] == null
                        || recipe.mOutputs[0].stackSize <= 0
                        || recipe.getOutputChance(0) != 10000) return false;
                    boolean aleph = recipe.mOutputs[0].isItemEqual(OTHItemList.AlephExoticResolverCore.get(1));
                    if (aleph && recipe.mInputs.length != 4) return false;
                    for (int i = 0; i < recipe.mInputs.length; i++) {
                        ItemStack input = recipe.mInputs[i];
                        if (input == null || recipe.getInputChance(i) != 10000) return false;
                        if (aleph && i == 3) {
                            if (input.stackSize != 0
                                || !input.isItemEqual(OTHItemList.AlephExoticComputationMatrix.get(1))) return false;
                        } else if (input.stackSize <= 0) return false;
                    }
                    return true;
                })
                .map(Collections::singletonList)
                .orElseGet(Collections::emptyList))
        .neiHandlerInfo(builder -> builder.setMaxRecipesPerPage(1))
        .build();

    public static final RecipeMap<OTH_RecipeMapBackend> MegaIsaForge = RecipeMapBuilder
        .of("otht.recipe.MegaIsaForge", OTH_RecipeMapBackend::new)
        .maxIO(16, 16, 16, 16)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(ItemList.Electric_Motor_MAX.get(1))
                .setMaxRecipesPerPage(1))
        .build();
    public static final RecipeMap<OTH_RecipeMapBackend> QFTMega = RecipeMapBuilder
        .of("otht.recipe.OTEMegaQFT", OTH_RecipeMapBackend::new)
        .maxIO(8, 8, 8, 8)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(ItemList.Field_Generator_MAX.get(1))
                .setMaxRecipesPerPage(2))
        .build();

    public static final RecipeMap<OTH_RecipeMapBackend> SINOPEC = RecipeMapBuilder
        .of("otht.recipe.SINOPEC", OTH_RecipeMapBackend::new)
        .maxIO(8, 8, 16, 16)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.Zhangww.get(1))
                .setMaxRecipesPerPage(1))
        .build();

    public static final RecipeMap<OTH_RecipeMapBackend> TSSF = RecipeMapBuilder
        .of("otht.recipe.TSSF", OTH_RecipeMapBackend::new)
        .maxIO(24, 24, 4, 4)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .neiSpecialInfoFormatter(HeatingCoilSpecialValueFormatter.INSTANCE)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.Dasima.get(1))
                .setMaxRecipesPerPage(1))
        .build();

    public static final RecipeMap<OTH_RecipeMapBackend> SF1 = RecipeMapBuilder
        .of("otht.recipe.MegaPCB", OTH_RecipeMapBackend::new)
        .maxIO(16, 16, 16, 16)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.itemEnqingM.get(1))
                .setMaxRecipesPerPage(1))
        .build();

    public static final RecipeMap<OTH_RecipeMapBackend> SF2 = RecipeMapBuilder
        .of("otht.recipe.MegaPCB_A", OTH_RecipeMapBackend::new)
        .maxIO(16, 16, 16, 16)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.itemEnqingM.get(1))
                .setMaxRecipesPerPage(1))
        .build();

    public static final RecipeMap<OTH_RecipeMapBackend> SF3 = RecipeMapBuilder
        .of("otht.recipe.MegaPCB_B", OTH_RecipeMapBackend::new)
        .maxIO(16, 16, 16, 16)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.itemEnqingM.get(1))
                .setMaxRecipesPerPage(1))
        .build();

    public static final RecipeMap<OTH_RecipeMapBackend> SF4 = RecipeMapBuilder
        .of("otht.recipe.MegaPCB_C", OTH_RecipeMapBackend::new)
        .maxIO(16, 16, 16, 16)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.itemEnqingM.get(1))
                .setMaxRecipesPerPage(1))
        .build();
    public static final RecipeMap<OTH_RecipeMapBackend> COC = RecipeMapBuilder
        .of("otht.recipe.COC", OTH_RecipeMapBackend::new)
        .maxIO(1, 1, 0, 0)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.CoccOven.get(1))
                .setMaxRecipesPerPage(1))
        .build();

    public static final RecipeMap<RecipeMapBackend> WFR = RecipeMapBuilder.of("otht.recipe.WoodenFusionReactor")
        .maxIO(0, 0, 1, 1)
        .useCustomFilterForNEI()
        .frontend(FluidOnlyFrontend::new)
        .build();

    public static final RecipeMap<OTH_RecipeMapBackend> MISA = RecipeMapBuilder
        .of("otht.recipe.MISA", OTH_RecipeMapBackend::new)
        .maxIO(16, 16, 4, 4)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .neiSpecialInfoFormatter(MISASpecialValueFormatter.INSTANCE)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.MISA.get(1))
                .setMaxRecipesPerPage(1))
        .build();
    public static final RecipeMap<RecipeMapBackend> NQF = RecipeMapBuilder.of("otht.recipe.NQF", RecipeMapBackend::new)
        .maxIO(10, 0, 10, 1)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(Loaders.FRF.copy())
                .setMaxRecipesPerPage(1))
        .build();
    public static final RecipeMap<FuelBackend> NaquadahFuelFakeRecipes = RecipeMapBuilder
        .of("otht.recipe.fuel.nq", FuelBackend::new)
        .maxIO(0, 0, 1, 1)
        .minInputs(0, 1)
        .neiSpecialInfoFormatter(new SimpleSpecialValueFormatter("value.naquadah_reactor"))
        .neiRecipeComparator(Comparator.comparing(recipe -> recipe.mSpecialValue))
        .dontUseProgressBar()
        .addSpecialTexture(59, 20, 58, 42, GGUITextures.PICTURE_NAQUADAH_REACTOR)
        .build();
    public static final RecipeMap<RecipeMapBackend> VOID_NEXUS = RecipeMapBuilder
        .<RecipeMapBackend>of("otht.recipe.void_nexus", properties -> new RecipeMapBackend(properties) {

            @Override
            public boolean containsInput(ItemStack item) {
                // Standard GT input buses filter automation through this map, including fuels without a heat entry.
                if (item == null) return false;
                if (item.getItem() instanceof ItemTrueEndOfReincarnation)
                    return ItemTrueEndOfReincarnation.isFuel(item);
                return super.containsInput(item);
            }
        })
        .maxIO(1, 0, 0, 0)
        .minInputs(1, 0)
        .dontUseProgressBar()
        .frontend(OTH_GeneralFrontend::new)
        .neiSpecialInfoFormatter(VoidNexusHeatFormatter.INSTANCE)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.VoidNexusMatrix.get(1))
                .setMaxRecipesPerPage(3))
        .build();
    public static final RecipeMap<RecipeMapBackend> VOID_NEXUS_UPGRADES = RecipeMapBuilder
        .of("otht.recipe.void_nexus_upgrades")
        .maxIO(16, 1, 1, 0)
        .minInputs(1, 0)
        .dontUseProgressBar()
        .frontend(VoidNexusUpgradeFrontend::new)
        .neiRecipeComparator(Comparator.comparingInt(recipe -> recipe.mSpecialValue))
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.VoidNexusMatrix.get(1))
                .setMaxRecipesPerPage(1))
        .build();
    /** Preview only. The shop accepts coins and materials through the same bus. */
    public static final RecipeMap<RecipeMapBackend> ICE_CREAM_UPGRADES = RecipeMapBuilder
        .of(NEIRecipeMaps.ICE_CREAM_UPGRADES)
        .maxIO(5, 0, 0, 0)
        .minInputs(1, 0)
        .dontUseProgressBar()
        .frontend(IceMaterials.UpgradeFrontend::new)
        .neiSpecialInfoFormatter(info -> IceMaterials.describe(info.recipe.mSpecialValue))
        .neiRecipeComparator(Comparator.comparingInt(recipe -> recipe.mSpecialValue))
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.IceCreamMachine.get(1))
                .setMultipleWidgetsAllowed(false))
        .build();
    public static final RecipeMap<RecipeMapBackend> PSIONIC_MANIFESTATION = RecipeMapBuilder
        .of("otht.recipe.psionic_manifestation")
        .maxIO(4, 1, 1, 0)
        .minInputs(1, 0)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.PsionicManifestationModule.get(1))
                .setMaxRecipesPerPage(1))
        .build();
    public static final RecipeMap<RecipeMapBackend> MegaCAL = RecipeMapBuilder.of("otht.recipe.MCA")
        .maxIO(6, 1, 1, 0)
        .progressBar(GTUITextures.PROGRESSBAR_CIRCUIT_ASSEMBLER)
        .build();
    public static final RecipeMap<OTH_RecipeMapBackend> AE2 = RecipeMapBuilder
        .of("otht.recipe.AE2", OTH_RecipeMapBackend::new)
        .maxIO(1, 1, 0, 0)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.TP.get(1))
                .setMaxRecipesPerPage(1))
        .build();
    public static final RecipeMap<OTH_RecipeMapBackend> BIN = RecipeMapBuilder
        .of("otht.recipe.BIN", OTH_RecipeMapBackend::new)
        .maxIO(1, 1, 0, 0)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.TP.get(1))
                .setMaxRecipesPerPage(1))
        .build();
    public static final RecipeMap<OTH_RecipeMapBackend> RCY = RecipeMapBuilder
        .of("otht.recipe.RCY", OTH_RecipeMapBackend::new)
        .maxIO(1, 1, 0, 0)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.TP.get(1))
                .setMaxRecipesPerPage(1))
        .build();
    public static final RecipeMap<OTH_RecipeMapBackend> EIO = RecipeMapBuilder
        .of("otht.recipe.EIO", OTH_RecipeMapBackend::new)
        .maxIO(8, 8, 4, 0)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.EIO.get(1))
                .setMaxRecipesPerPage(1))
        .build();
    public static final RecipeMap<OTH_RecipeMapBackend> EXH = RecipeMapBuilder
        .of("otht.recipe.EXH", OTH_RecipeMapBackend::new)
        .maxIO(4, 4, 4, 4)
        .dontUseProgressBar()
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.EXH.get(1))
                .setMaxRecipesPerPage(4))
        .build();
    public static final RecipeMap<OTH_RecipeMapBackend> STEAM_PUMP = RecipeMapBuilder
        .of("otht.recipe.steam.pump", OTH_RecipeMapBackend::new)
        .maxIO(1, 0, 0, 1)
        .dontUseProgressBar()
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.SteamNeinInOne.get(1))
                .setMaxRecipesPerPage(4))
        .build();
    public static final RecipeMap<OTH_RecipeMapBackend> BBPF = RecipeMapBuilder
        .of("otht.recipe.bbpf", OTH_RecipeMapBackend::new)
        .maxIO(9, 9, 9, 9)
        .dontUseProgressBar()
        .frontend(LargeNEIFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.BBPlasmaForgeModule.get(1))
                .setMaxRecipesPerPage(4))
        .build();
    public static final RecipeMap<OTH_RecipeMapBackend> NASA = RecipeMapBuilder
        .of("otht.recipe.nasa", OTH_RecipeMapBackend::new)
        .maxIO(OTH_GeneralFrontendFireRocket.MAX_ITEM_INPUTS, 1, OTH_GeneralFrontendFireRocket.MAX_FLUID_INPUTS, 0)
        .recipeEmitter(builder -> {
            GTRecipeBuilder copy = builder.copy();
            return (copy.getItemInputsOreDict() == null ? copy.build() : copy.buildWithAlt())
                .map(Collections::singletonList)
                .orElseGet(Collections::emptyList);
        })
        .useSpecialSlot()
        .dontUseProgressBar()
        .frontend(OTH_GeneralFrontendFireRocket::new)
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.NASA.get(1))
                .setMaxRecipesPerPage(1))
        .build();

    public static final RecipeMap<RecipeMapBackend> OTEquantumComputerFakeRecipes = RecipeMapBuilder
        .of("ote.computer.recipe")
        .maxIO(1, 0, 0, 0)
        .minInputs(1, 0)
        .dontUseProgressBar()
        .frontend(QuantumComputerFrontend::new)
        .neiHandlerInfo(
            builder -> builder.setMaxRecipesPerPage(4)
                .setDisplayStack(OTHItemList.OTEComputer.get(1)))
        .build();

    public static final RecipeMap<OTH_RecipeMapBackend> ABSTRACT_SANCTUM_CRAFT = RecipeMapBuilder
        .of("otht.recipe.AbstractSanctumCraft", OTH_RecipeMapBackend::new)
        .maxIO(32, 1, 3, 0)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend((ui, nei) -> new AbstractSanctumFrontend(ui, nei, false))
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.AbstractSanctum.get(1))
                .setMaxRecipesPerPage(1))
        .build();

    public static final RecipeMap<OTH_RecipeMapBackend> ABSTRACT_SANCTUM_DUPLICATE = RecipeMapBuilder
        .of("otht.recipe.AbstractSanctumDuplicate", OTH_RecipeMapBackend::new)
        .maxIO(32, 1, 3, 0)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend((ui, nei) -> new AbstractSanctumFrontend(ui, nei, true))
        .neiHandlerInfo(
            builder -> builder.setDisplayStack(OTHItemList.AbstractSanctum.get(1))
                .setMaxRecipesPerPage(1))
        .build();

    public static final RecipeMap<OTH_RecipeMapBackend> DeepSeikoBEC = RecipeMapBuilder
        .of("otht.recipe.DeepSeikoBEC", OTH_RecipeMapBackend::new)
        .maxIO(16, 1, 4, 0)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend(DeepSeikoBECFrontend::new)
        .neiHandlerInfo(b -> b.setDisplayStack(OTHItemList.DeepSeikoToken.get(1)))
        .build();

    public static final RecipeMap<DeepSeikoAssemblyBackend> DeepSeikoAL = RecipeMapBuilder
        .of("otht.recipe.DeepSeikoAL", DeepSeikoAssemblyBackend::new)
        .maxIO(16, 1, 4, 0)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .frontend(AssemblyLineFrontend::new)
        .neiHandlerInfo(b -> b.setDisplayStack(OTHItemList.DeepSeikoTokenSilver.get(1)))
        .build();

    public static final RecipeMap<OTH_RecipeMapBackend> DeepSeikoUpgrade = RecipeMapBuilder
        .of("otht.recipe.DeepSeikoUpgrade", OTH_RecipeMapBackend::new)
        .maxIO(9, 1, 0, 0)
        .dontUseProgressBar()
        .frontend(OTH_GeneralFrontend::new)
        .neiHandlerInfo(
            b -> b.setDisplayStack(new ItemStack(DeepSeikoBlocks.dsCasing, 1, DeepSeikoCasingMeta.CONDENSATE_ADAPTER)))
        .build();
}
