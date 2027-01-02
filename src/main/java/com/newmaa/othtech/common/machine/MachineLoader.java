package com.newmaa.othtech.common.machine;

import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static net.minecraft.util.StatCollector.translateToLocal;

import com.gtnewhorizon.gtnhlib.util.AnimatedTooltipHandler;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.machine.hatch.OTEAntimonyFieldReceiverHatch;
import com.newmaa.othtech.common.machine.hatch.OTEAntimonyFieldTransmitterHatch;
import com.newmaa.othtech.common.machine.hatch.OTEEssentiaStockingInputBusME;
import com.newmaa.othtech.common.machine.hatch.OTEGiantInputHatch;
import com.newmaa.othtech.common.machine.hatch.OTEHatchRack;
import com.newmaa.othtech.common.machine.hatch.OTEManaHatch;
import com.newmaa.othtech.common.machine.hatch.OTEMicrocosmCellBus;
import com.newmaa.othtech.common.machine.hatch.OTEMicrocosmInputHatch;
import com.newmaa.othtech.common.machine.hatch.OTEProbabilityInterferenceHatch;
import com.newmaa.othtech.common.machine.hatch.OTERocketSchematicHatch;
import com.newmaa.othtech.common.machine.hatch.OTEWTFHatch;
import com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmBreakGuard;
import com.newmaa.othtech.common.machine.single.HyperologyTier;
import com.newmaa.othtech.common.machine.single.OTERedstoneMusicPlayer;
import com.newmaa.othtech.common.machine.single.OTESmallHyperologyReactor;
import com.newmaa.othtech.common.machine.single.OTESpeakingStone;
import com.newmaa.othtech.common.machine.single.OTEWarpGenerator;
import com.newmaa.othtech.common.materials.AxoniumMaterials;
import com.newmaa.othtech.utils.AuthorAnimation;
import com.newmaa.othtech.utils.ModsEnum;

import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.enums.TierEU;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.base.MTEHatchCustomFluidBase;
import tectech.thing.metaTileEntity.hatch.MTEHatchDynamoMulti;
import tectech.thing.metaTileEntity.hatch.MTEHatchDynamoTunnel;
import tectech.thing.metaTileEntity.hatch.MTEHatchEnergyMulti;
import tectech.thing.metaTileEntity.hatch.MTEHatchEnergyTunnel;
import tectech.thing.metaTileEntity.hatch.MTEHatchWirelessMulti;

public class MachineLoader {

    public static void loadMachines() {
        final int IDs = 23520;

        OTHItemList.NineInOne.set(new OTEMegaNineInOne(IDs, "Mega9in1", translateToLocal("ote.tn.mnio")));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.NineInOne.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.MegaIsaForge.set(new OTEMegaIsaForge(IDs + 1, "MegaISAForge", translateToLocal("ote.tn.mifo")));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.MegaIsaForge.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.MegaIsaForge.get(1), AuthorAnimation.getStructureTT("JulianChum"));

        OTHItemList.inf_WirelessHatch.set(
            new MTEHatchWirelessMulti(
                IDs + 2,
                "infWirelessEnergyHatch",
                translateToLocal("ote.tn.inf"),
                14,
                2147483647));

        OTHItemList.LargeSteamHatch.set(
            new MTEHatchCustomFluidBase(
                Materials.Steam.getGas(1)
                    .getFluid(), // Fluid to restrict hatch to
                123123123, // Capacity
                IDs + 63, // ID
                "LargeSteamHatch",
                translateToLocal("ote.tm.largesteamhatch.name"),
                0 // Casing texture
            ).getStackForm(1L));

        OTHItemList.legendary_WirelessHatch.set(
            new MTEHatchWirelessMulti(
                IDs + 3,
                "legendaryWirelessEnergyHatch",
                translateToLocal("ote.tn.leg"),
                13,
                (int) TierEU.UXV));

        OTHItemList.WirelessMAX
            .set(new MTEHatchWirelessMulti(IDs + 4, "MAX1048576Hatch", translateToLocal("ote.tn.max"), 14, 1048576));

        OTHItemList.inf_infWirelessHatch
            .set(new OTEWTFHatch(IDs + 5, "longlongHatch", translateToLocal("ote.tn.long"), 14));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.inf_infWirelessHatch.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.Mega_QFT.set(new OTEMegaQFT(IDs + 6, "OTEMegaQFT", translateToLocal("ote.tn.mqft")));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.Mega_QFT.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.Mega_QFT.get(1), AuthorAnimation.getStructureTT("LyeeR , ShangLu"));

        OTHItemList.MEBFpp.set(new OTEMegaEBFGTpp(IDs + 7, "MegaEBFGTPP", translateToLocal("ote.tn.mebf")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.MEBFpp.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.MFREpp.set(new OTEMegaFreezerGTpp(IDs + 8, "MegaFreezerGTPP", translateToLocal("ote.tn.fz")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.MFREpp.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.SINOPECd.set(new OTESINOPEC(IDs + 13, "SINOPEC", translateToLocal("ote.tn.sinopec")));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.SINOPECd.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.SINOPECd.get(1), AuthorAnimation.getStructureTT("LyeeR"));

        OTHItemList.Chem.set(new OTELaoBaChemicalReactor(IDs + 14, "CHEMOTH", translateToLocal("ote.tn.chem")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.Chem.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.Chem.get(1), AuthorAnimation.getStructureTT("LyeeR"));

        OTHItemList.SF
            .set(new OTETangShanSteelFactory(IDs + 15, "TangshanSteelFactory", translateToLocal("ote.tn.ts")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.SF.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.SF.get(1), AuthorAnimation.getStructureTT("LyeeR"));

        OTHItemList.MegaEEC.set(new OTEMegaEEC(IDs + 16, "MegaEEC", translateToLocal("ote.tn.eec")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.MegaEEC.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.MegaEEC.get(1), AuthorAnimation.getStructureTT("JulianChum"));

        OTHItemList.Sun.set(new OTESunFactory(IDs + 17, "SunFactory", translateToLocal("ote.tn.sf")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.Sun.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.Sun.get(1), AuthorAnimation.getStructureTT("JulianChum"));

        OTHItemList.LCA.set(new OTELargeCircuitAssembler(IDs + 18, "LCA", translateToLocal("ote.tn.lca")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.LCA.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.CoccOven.set(new OTEEpicCokeOven(IDs + 19, "CoccOven", translateToLocal("ote.tn.cocc")));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.CoccOven.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.WoodFusion
            .set(new OTEWoodenFusionReactor(IDs + 20, "WoodFusionReactor", translateToLocal("ote.tn.wfr")));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.WoodFusion.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.GTTEEnergyULV
            .set(new MTEHatchEnergyMulti(IDs + 21, "HVEnergy", translateToLocal("ote.en.hv"), 3, 1073741824));

        OTHItemList.GTTEDynamoULV
            .set(new MTEHatchDynamoMulti(IDs + 22, "HVDynamo", translateToLocal("ote.dy.hv"), 3, 2147483647));

        OTHItemList.ImbaBlastFurnace.set(new OTEIMBABlastFurnace(IDs + 23, "IMBABlastFurnace"));
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.ImbaBlastFurnace.get(1),
            AuthorAnimation.getTooltipSupplierNormal(
                DARK_RED + BOLD + STRIKETHROUGH + "勃艮第大公,疯狂的富婆" + DARK_RED + BOLD + "---" + RED + BOLD + "SafariXiu☆"));

        OTHItemList.MISA.set(new OTEMegaIsaFactory(IDs + 24, "MISA", translateToLocal("ote.tn.misa")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.MISA.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.FooD.set(new OTEFoodGenerator(IDs + 25, "FOOD", translateToLocal("ote.tn.food")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.FooD.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.NQF
            .set(new OTENQFuelGeneratorUniversal(IDs + 26, "NaquadahFuelGenerator", translateToLocal("ote.tn.nfg")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.NQF.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.AF
            .set(new OTEMiniActiveTransformer(IDs + 27, "MiniActiveTransformer", translateToLocal("ote.tn.mat")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.AF.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.NQFF.set(new OTEMegaNQFuelFactory(IDs + 28, "MegaNQFuelFactory", translateToLocal("ote.tn.mnf")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.NQFF.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.MCA.set(new OTEMegaCircuitAssLine(IDs + 29, "MegaCircuitAssLine", translateToLocal("ote.tn.mca")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.MCA.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.TP.set(new OTELargeBin(IDs - 1, "LargeBin", translateToLocal("ote.tn.lb")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.TP.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.EIO.set(new OTEEIO(IDs - 2, "EIOM", translateToLocal("ote.tn.eio")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.EIO.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.EXH.set(new OTEHeatExchanger(IDs - 3, "EXchanger", translateToLocal("ote.tn.exc")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.EXH.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.OTEGraveDragon.set(new OTEGraveDragon(IDs - 4, "GraveDragon", translateToLocal("ote.tn.gd")));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.OTEGraveDragon.get(1), AuthorAnimation.getTooltipSupplier("HuimaoX"));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.OTEGraveDragon.get(1), AuthorAnimation.getStructureTT("NewMaa"));

        OTHItemList.FISH.set(new OTEFishtorio(IDs - 5, "Fishtorio", translateToLocal("ote.tn.ft")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.FISH.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        // Lasers

        final int AMPS = 1073741824;

        OTHItemList.LVA
            .set(new MTEHatchDynamoTunnel(IDs + 30, "LV Laser 1073DY", translateToLocal("ote.la.lva"), 1, AMPS));
        OTHItemList.LVB
            .set(new MTEHatchEnergyTunnel(IDs + 31, "LV Laser 1073EN", translateToLocal("ote.la.lvb"), 1, AMPS));

        OTHItemList.MVA
            .set(new MTEHatchDynamoTunnel(IDs + 32, "MV Laser 1073DY", translateToLocal("ote.la.mva"), 2, AMPS));
        OTHItemList.MVB
            .set(new MTEHatchEnergyTunnel(IDs + 33, "MV Laser 1073EN", translateToLocal("ote.la.mvb"), 2, AMPS));

        OTHItemList.HVA
            .set(new MTEHatchDynamoTunnel(IDs + 34, "HV Laser 1073DY", translateToLocal("ote.la.hva"), 3, AMPS));
        OTHItemList.HVB
            .set(new MTEHatchEnergyTunnel(IDs + 35, "HV Laser 1073EN", translateToLocal("ote.la.hvb"), 3, AMPS));

        OTHItemList.EVA
            .set(new MTEHatchDynamoTunnel(IDs + 36, "EV Laser 1073DY", translateToLocal("ote.la.eva"), 4, AMPS));
        OTHItemList.EVB
            .set(new MTEHatchEnergyTunnel(IDs + 37, "EV Laser 1073EN", translateToLocal("ote.la.evb"), 4, AMPS));

        OTHItemList.IVA
            .set(new MTEHatchDynamoTunnel(IDs + 38, "IV Laser 1073DY", translateToLocal("ote.la.iva"), 5, AMPS));
        OTHItemList.IVB
            .set(new MTEHatchEnergyTunnel(IDs + 39, "IV Laser 1073EN", translateToLocal("ote.la.ivb"), 5, AMPS));

        OTHItemList.LUVA
            .set(new MTEHatchDynamoTunnel(IDs + 40, "LUV Laser 1073DY", translateToLocal("ote.la.luv"), 6, AMPS));
        OTHItemList.LUVB
            .set(new MTEHatchEnergyTunnel(IDs + 41, "LUV Laser 1073EN", translateToLocal("ote.la.luvb"), 6, AMPS));

        OTHItemList.ZPMA
            .set(new MTEHatchDynamoTunnel(IDs + 42, "ZPM Laser 1073DY", translateToLocal("ote.la.zpm"), 7, AMPS));
        OTHItemList.ZPMB
            .set(new MTEHatchEnergyTunnel(IDs + 43, "ZPM Laser 1073EN", translateToLocal("ote.la.zpmb"), 7, AMPS));

        OTHItemList.UVA
            .set(new MTEHatchDynamoTunnel(IDs + 44, "UV Laser 1073DY", translateToLocal("ote.la.uv"), 8, AMPS));
        OTHItemList.UVB
            .set(new MTEHatchEnergyTunnel(IDs + 45, "UV Laser 1073EN", translateToLocal("ote.la.uvb"), 8, AMPS));

        OTHItemList.UHVA
            .set(new MTEHatchDynamoTunnel(IDs + 46, "UHV Laser 1073DY", translateToLocal("ote.la.uhv"), 9, AMPS));
        OTHItemList.UHVB
            .set(new MTEHatchEnergyTunnel(IDs + 47, "UHV Laser 1073EN", translateToLocal("ote.la.uhvb"), 9, AMPS));

        OTHItemList.UEVA
            .set(new MTEHatchDynamoTunnel(IDs + 48, "UEV Laser 1073DY", translateToLocal("ote.la.uev"), 10, AMPS));
        OTHItemList.UEVB
            .set(new MTEHatchEnergyTunnel(IDs + 49, "UEV Laser 1073EN", translateToLocal("ote.la.uevb"), 10, AMPS));

        OTHItemList.UIVA
            .set(new MTEHatchDynamoTunnel(IDs + 50, "UIV Laser 1073DY", translateToLocal("ote.la.uiv"), 11, AMPS));
        OTHItemList.UIVB
            .set(new MTEHatchEnergyTunnel(IDs + 51, "UIV Laser 1073EN", translateToLocal("ote.la.uivb"), 11, AMPS));

        OTHItemList.UMVA
            .set(new MTEHatchDynamoTunnel(IDs + 52, "UMV Laser 1073DY", translateToLocal("ote.la.umv"), 12, AMPS));
        OTHItemList.UMVB
            .set(new MTEHatchEnergyTunnel(IDs + 53, "UMV Laser 1073EN", translateToLocal("ote.la.umvb"), 12, AMPS));

        OTHItemList.UXVA
            .set(new MTEHatchDynamoTunnel(IDs + 54, "UXV Laser 1073DY", translateToLocal("ote.la.uxv"), 13, AMPS));
        OTHItemList.UXVB
            .set(new MTEHatchEnergyTunnel(IDs + 55, "UXV Laser 1073EN", translateToLocal("ote.la.uxvb"), 13, AMPS));

        OTHItemList.SteamNeinInOne
            .set(new OTEMiniSteamNineInOne(IDs + 57, "SteamNineInOne", translateToLocal("ote.tn.s9in1")));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.SteamNeinInOne.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.Beeyonds.set(new OTEBeeyonds(IDs + 58, "IndustrialBeeHouse", translateToLocal("ote.tn.bee")));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.Beeyonds.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        // Deprecated
        OTHItemList.OTEBBPlasmaForge
            .set(new OTEBBPlasmaForge(IDs + 59, "OTEBBPlasmaForge", translateToLocal("ote.tn.bbpf")));

        OTHItemList.OTEComputer.set(
            new OTEComputer(IDs + 60, "OTEComputer", BOLD + EXTENDED_U + format("ote.computer.name", RED) + RESET));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.OTEComputer.get(1), AuthorAnimation.getTooltipSupplier("czqwq"));

        OTHItemList.OTEHatchRack
            .set(new OTEHatchRack(IDs + 61, "OTEHatchRack", translateToLocal("ote.calc.rank"), 11).getStackForm(1L));

        // bug的元凶:没有run()
        OTEHatchRack.run();
        OTHItemList.NASA
            .set(new OTEFireRocketAssembler(IDs + 62, "FireRocketAssembler", translateToLocal("ote.tn.nasa")));
        AnimatedTooltipHandler.addItemTooltip(OTHItemList.NASA.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.RocketSchematicHatch.set(
            new OTERocketSchematicHatch(
                IDs + 76,
                "RocketSchematicHatch",
                translateToLocal(OTERocketSchematicHatch.NAME_KEY)));

        OTHItemList.MegaThermalCentrifuge
            .set(new OTEMegaThermalCentrifuge(IDs + 64, "MegaThermalCentrifuge", translateToLocal("ote.tn.mtc")));
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.MegaThermalCentrifuge.get(1),
            AuthorAnimation.getTooltipSupplier("LuoYangYuLi"));

        OTHItemList.AbstractSanctum
            .set(new OTEAbstractSanctum(IDs + 65, "AbstractSanctum", translateToLocal("ote.tn.abstract_sanctum")));
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.AbstractSanctum.get(1),
            AuthorAnimation.getTooltipSupplierNormal(EXTENDED_Z + BOLD + AQUA + "NMC终焉的神秘使 - 0g123451"));

        if (!ModsEnum.TwistSpaceTechnology.isModLoaded()) {
            OTHItemList.ManaHatch.set(new OTEManaHatch(IDs + 84, "OTHManaHatch", translateToLocal("ote.tn.mnh")));
            AxoniumMaterials.registerForms(IDs + 85); // 23605-23610
        }

        OTHItemList.LargeQuHub.set(new OTELargeQuHub(IDs + 69, "LargeQuHub", translateToLocal("ote.tn.quhub")));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.LargeQuHub.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.DroneLaunchPlatform.set(
            new OTEDroneLaunchPlatform(
                IDs + 70,
                "OTEDroneLaunchPlatform",
                translateToLocal("ote.tn.drone_launch_platform")));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.DroneLaunchPlatform.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.VoidNexusMatrix
            .set(new OTEVoidNexusMatrix(IDs + 71, "VoidNexusMatrix", translateToLocal("ote.tn.vnm")));
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.VoidNexusMatrix.get(1),
            AuthorAnimation.getTooltipSupplierNormal(EXTENDED_Z + BOLD + AQUA + "NMC终焉的神秘使 - 0g123451"));

        OTHItemList.PsionicManifestationModule.set(
            new OTEPsionicManifestationModule(IDs + 72, "PsionicManifestationModule", translateToLocal("ote.tn.pmm")));
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.PsionicManifestationModule.get(1),
            AuthorAnimation.getTooltipSupplierNormal(EXTENDED_Z + BOLD + AQUA + "NMC终焉的神秘使 - 0g123451"));

        OTHItemList.VoidNexusEssentiaBus.set(
            new OTEEssentiaStockingInputBusME(IDs + 73, "VoidNexusEssentiaBusME", translateToLocal("ote.tn.esib")));
        if (!ModsEnum.GTNL.isModLoaded()) {
            OTHItemList.LargeEssentiaGenerator.set(
                new OTELargeEssentiaGenerator(
                    IDs + 74,
                    "OTHLargeEssentiaGenerator",
                    translateToLocal("ote.tn.essentia_generator")));
        }
        OTHItemList.RedstoneMusicPlayer.set(
            new OTERedstoneMusicPlayer(
                IDs + 92,
                "OTERedstoneMusicPlayer",
                translateToLocal("ote.tn.redstone_music_player")));
        OTHItemList.SpeakingStone
            .set(new OTESpeakingStone(IDs + 75, "OTESpeakingStone", translateToLocal("ote.tn.speaking_stone")));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.SpeakingStone.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.DeepSeiko.set(new OTEDeepSeiko(IDs + 9, "DeepSeiko", AQUA + BOLD + translateToLocal("ote.tn.ds")));
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.DeepSeiko.get(1),
            AuthorAnimation.getTooltipSupplierNormal(
                AQUA + "Lokisidus " + LIGHT_PURPLE + "&& " + BLUE + EXTENDED_Z + "DeepSeek 41F"));

        OTHItemList.BBPlasmaForgeModule.set(
            new OTEBBPlasmaForgeModule(IDs + 79, "OTEBBPlasmaForgeModule", BOLD + translateToLocal("ote.tn.bbpm")));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.BBPlasmaForgeModule.get(1), AuthorAnimation.getTooltipSupplier("czqwq"));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.BBPlasmaForgeModule.get(1), AuthorAnimation.getStructureTT("NewMaa"));

        OTHItemList.StellarSiphon
            .set(new OTEStellarSiphon(IDs + 80, "OTEStellarSiphon", translateToLocal("ote.tn.sdmsa")));
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.StellarSiphon.get(1),
            AuthorAnimation.getTooltipSupplierNormal(RAINBOW + BOLD + AQUA + "往来群星 - 0g123451"));

        OTHItemList.AntimatterBreeder
            .set(new OTEAntimatterBreeder(IDs + 81, "OTEAntimatterBreeder", translateToLocal("ote.tn.saba")));
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.AntimatterBreeder.get(1),
            AuthorAnimation.getTooltipSupplierNormal(RAINBOW + BOLD + AQUA + "往来群星 - 0g123451"));

        OTHItemList.LagrangeAnnihilator
            .set(new OTELagrangeAnnihilator(IDs + 82, "OTELagrangeAnnihilator", translateToLocal("ote.tn.sclac")));
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.LagrangeAnnihilator.get(1),
            AuthorAnimation.getTooltipSupplierNormal(RAINBOW + BOLD + AQUA + "往来群星 - 0g123451"));

        OTHItemList.VacuumPolarizer
            .set(new OTEVacuumPolarizer(IDs + 83, "OTEVacuumPolarizer", translateToLocal("ote.tn.vpr")));
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.VacuumPolarizer.get(1),
            AuthorAnimation.getTooltipSupplierNormal(RAINBOW + BOLD + AQUA + "往来群星 - 0g123451"));

        OTHItemList.WirelessCharger
            .set(new OTEWirelessCharger(IDs + 91, "OTEWirelessCharger", RED + translateToLocal("ote.tn.wlc")));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.WirelessCharger.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        for (HyperologyTier tier : HyperologyTier.values()) {
            tier.item.set(new OTESmallHyperologyReactor(tier));
            AnimatedTooltipHandler.addItemTooltip(tier.item.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));
        }

        OTHItemList.GiantInputHatch.set(new OTEGiantInputHatch(IDs + 100));
        OTHItemList.LargeHyperologyReactor
            .set(new OTELargeHyperologyReactor(IDs + 99, "LargeHyperologyReactor", translateToLocal("ote.tn.lhr")));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.LargeHyperologyReactor.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.SuperconductorWire
            .set(new OTESuperconductorWire(IDs + 101, "OTESuperconductorWire", translateToLocal("ote.tn.swc")));
        AnimatedTooltipHandler
            .addItemTooltip(OTHItemList.SuperconductorWire.get(1), AuthorAnimation.getTooltipSupplier("Lokisidus"));

        OTHItemList.ExtraLargeAntimonyFieldGenerator.set(
            new OTEExtraLargeAntimonyFieldGenerator(
                IDs + 104,
                "ExtraLargeAntimonyFieldGenerator",
                translateToLocal("ote.tn.xlafg")));
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.ExtraLargeAntimonyFieldGenerator.get(1),
            AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.AntimonyFieldTransmitterHatch.set(
            new OTEAntimonyFieldTransmitterHatch(
                IDs + 102,
                "AntimonyFieldTransmitterHatch",
                translateToLocal("ote.tn.waft")));
        OTHItemList.AntimonyFieldReceiverHatch.set(
            new OTEAntimonyFieldReceiverHatch(
                IDs + 103,
                "AntimonyFieldReceiverHatch",
                translateToLocal("ote.tn.wafr")));
        OTHItemList.ProbabilityInterferenceHatch.set(
            new OTEProbabilityInterferenceHatch(23637, "ProbabilityInterferenceHatch", translateToLocal("ote.tn.rph")));
        addHyperologyAuthor(
            OTHItemList.AntimonyFieldTransmitterHatch,
            OTHItemList.AntimonyFieldReceiverHatch,
            OTHItemList.ProbabilityInterferenceHatch);

        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new MicrocosmBreakGuard());
        OTHItemList.MicrocosmCabinet
            .set(new OTEMicrocosmCabinet(IDs + 105, "OTEMicrocosmCabinet", translateToLocal("ote.tn.mcc")));
        OTHItemList.MicrocosmCellBus
            .set(new OTEMicrocosmCellBus(IDs + 106, "OTEMicrocosmCellBus", translateToLocal("ote.tn.mcc.bus")));
        OTHItemList.MicrocosmInputHatch
            .set(new OTEMicrocosmInputHatch(IDs + 107, "OTEMicrocosmInputHatch", translateToLocal("ote.tn.mcc.input")));

        OTHItemList.HyperologyGodMachine
            .set(new OTEHyperologyGodMachine(23631, "HyperologyGodMachine", translateToLocal("ote.tn.hgm")));
        OTHItemList.AtomicSplitter.set(new OTEAtomicSplitter(23632, "AtomicSplitter", translateToLocal("ote.tn.hasp")));
        OTHItemList.AtomicConstructor
            .set(new OTEAtomicConstructor(23633, "AtomicConstructor", translateToLocal("ote.tn.haco")));
        OTHItemList.FinalHyperologyReactor
            .set(new OTEFinalHyperologyReactor(23628, "FinalHyperologyReactor", translateToLocal("ote.tn.hfhr")));
        OTHItemList.SupercriticalFieldEmitter
            .set(new OTESupercriticalFieldEmitter(23629, "SupercriticalFieldEmitter", translateToLocal("ote.tn.hscf")));
        OTHItemList.LogPolymerization
            .set(new OTELogPolymerization(23634, "LogPolymerization", translateToLocal("ote.tn.hpol")));
        OTHItemList.LogObservation.set(new OTELogObservation(23630, "LogObservation", translateToLocal("ote.tn.hlog")));
        OTHItemList.BeamlineBackflow
            .set(new OTEBeamlineBackflow(23635, "BeamlineBackflow", translateToLocal("ote.tn.hbbm")));
        OTHItemList.ParticleCollider
            .set(new OTEParticleCollider(23636, "ParticleCollider", translateToLocal("ote.tn.hpcm")));
        addHyperologyAuthor(
            OTHItemList.HyperologyGodMachine,
            OTHItemList.AtomicSplitter,
            OTHItemList.AtomicConstructor,
            OTHItemList.FinalHyperologyReactor,
            OTHItemList.SupercriticalFieldEmitter,
            OTHItemList.LogPolymerization,
            OTHItemList.LogObservation,
            OTHItemList.BeamlineBackflow,
            OTHItemList.ParticleCollider);

        OTHItemList.NuclearBlastGenerator
            .set(new OTENuclearBlastGenerator(23700, "OTENuclearBlastGenerator", translateToLocal("ote.tn.nbg")));
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.NuclearBlastGenerator.get(1),
            AuthorAnimation.getTooltipSupplierNormal(EXTENDED_Z + BOLD + AQUA + "NMC终焉的神秘使 - 0g123451"));

        if (Mods.Thaumcraft.isModLoaded()) {
            OTHItemList.WarpGenerator
                .set(new OTEWarpGenerator(23701, "OTEWarpGenerator", translateToLocal("ote.tn.wg")));
        }
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.WarpGenerator.get(1),
            AuthorAnimation.getTooltipSupplierNormal(EXTENDED_Z + BOLD + AQUA + "NMC终焉的神秘使 - 0g123451"));

        OTHItemList.EnvironmentalBureau
            .set(new OTEEnvironmentalBureau(23702, "OTEEnvironmentalBureau", translateToLocal("ote.tn.eb")));

        OTHItemList.IceCreamMachine
            .set(new OTEIceCreamMachine(23703, "OTEIceCreamMachine", translateToLocal("ote.tn.icm")));
        OTHItemList.CounterfeitMint
            .set(new OTECounterfeitMint(23704, "OTECounterfeitMint", translateToLocal("ote.tn.mint")));

        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.GiantInputHatch.get(1),
            AnimatedTooltipHandler.translatedAnimatedText(
                "ote.tm.giant_input_hatch.1",
                1,
                100,
                RED,
                GOLD,
                YELLOW,
                GREEN,
                AQUA,
                BLUE,
                LIGHT_PURPLE));
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.GiantInputHatch.get(1),
            AuthorAnimation.getTooltipSupplierNormal(AQUA + "Lokisidus"));
        addExternalMachineCredits();

    }

    private static void addHyperologyAuthor(OTHItemList... machines) {
        for (OTHItemList machine : machines) {
            AnimatedTooltipHandler.addItemTooltip(machine.get(1), AuthorAnimation.getTooltipSupplier("NewMaa"));
        }
    }

    private static void addExternalMachineCredits() {
        // These registrations reuse upstream classes, so brand only our own item stacks.
        addMachineCredits(
            OTHItemList.GiantInputHatch,
            OTHItemList.inf_WirelessHatch,
            OTHItemList.LargeSteamHatch,
            OTHItemList.legendary_WirelessHatch,
            OTHItemList.WirelessMAX,
            OTHItemList.GTTEEnergyULV,
            OTHItemList.GTTEDynamoULV,
            OTHItemList.LVA,
            OTHItemList.LVB,
            OTHItemList.MVA,
            OTHItemList.MVB,
            OTHItemList.HVA,
            OTHItemList.HVB,
            OTHItemList.EVA,
            OTHItemList.EVB,
            OTHItemList.IVA,
            OTHItemList.IVB,
            OTHItemList.LUVA,
            OTHItemList.LUVB,
            OTHItemList.ZPMA,
            OTHItemList.ZPMB,
            OTHItemList.UVA,
            OTHItemList.UVB,
            OTHItemList.UHVA,
            OTHItemList.UHVB,
            OTHItemList.UEVA,
            OTHItemList.UEVB,
            OTHItemList.UIVA,
            OTHItemList.UIVB,
            OTHItemList.UMVA,
            OTHItemList.UMVB,
            OTHItemList.UXVA,
            OTHItemList.UXVB);
    }

    private static void addMachineCredits(OTHItemList... items) {
        for (OTHItemList item : items) {
            AnimatedTooltipHandler.addItemTooltip(item.get(1), () -> YELLOW + "123Technology");
        }
    }

    public static void loadMachinePostInit() {
        final int IDs = 23520;

        OTHItemList.SpaceElevatorModulePumpT4
            .set(new OTETileEntityModulePumpT4.ModulePumpT4(IDs + 56, "ModulePumpT4", translateToLocal("ote.tn.pump")));
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.SpaceElevatorModulePumpT4.get(1),
            AuthorAnimation.getTooltipSupplierNormal(BOLD + "憋憋大师--HuimaoX"));

        OTHItemList.OrbitalEntanglementLaunchModule.set(
            new OTEOrbitalEntanglementLaunchModule(
                IDs + 77,
                "OrbitalEntanglementLaunchModule",
                translateToLocal("ote.entanglement.launcher")));
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.OrbitalEntanglementLaunchModule.get(1),
            AuthorAnimation.getTooltipSupplier("NewMaa"));

        OTHItemList.ExoticEntanglementResolverModule.set(
            new OTEExoticEntanglementResolverModule(
                IDs + 78,
                "ExoticEntanglementResolverModule",
                translateToLocal("ote.entanglement.resolver")));
        AnimatedTooltipHandler.addItemTooltip(
            OTHItemList.ExoticEntanglementResolverModule.get(1),
            AuthorAnimation.getTooltipSupplier("NewMaa"));

    }

}
