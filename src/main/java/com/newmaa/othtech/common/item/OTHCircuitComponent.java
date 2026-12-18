package com.newmaa.othtech.common.item;

import java.util.function.Supplier;

import net.minecraft.item.ItemStack;

import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.utils.ModsEnum;

import goodgenerator.items.GGMaterial;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.common.tileentities.machines.multi.nanochip.util.CircuitCalibration;
import gregtech.common.tileentities.machines.multi.nanochip.util.CircuitComponent;
import gtPlusPlus.core.material.MaterialsElements;

public enum OTHCircuitComponent {

    AF("OTHMiniActiveTransformer", 23547, "ote.tn.mat", () -> OTHItemList.AF.get(1)),
    UNIVERSAL_SOC("OTHUniversalSoC", 23548, "MetaItemOTH.22.name", () -> OTHItemList.socNorM.get(1)),
    PLASTIC_BOARD("OTHPlasticBoard", 23549, "oth.nac.board.plastic", () -> ItemList.Circuit_Board_Plastic.get(1)),
    ADVANCED_PLASTIC_BOARD("OTHAdvancedPlasticBoard", 23550, "oth.nac.board.advanced_plastic",
        () -> ItemList.Circuit_Board_Plastic_Advanced.get(1)),
    ADVANCED_BOARD("OTHAdvancedBoard", 23551, "oth.nac.board.advanced", () -> ItemList.Circuit_Board_Advanced.get(1)),
    EXOTIC_BOARD("OTHExoticBoard", 23552, "gt.item.circuit_board.exotic.name",
        () -> ItemList.Circuit_Board_Exotic.get(1)),
    EXOTIC_PROCESSOR("OTHExoticProcessor", 23553, "gt.item.circuit.exotic_processor.name",
        () -> ItemList.Circuit_ExoticProcessor.get(1), 0.125f),
    EXOTIC_ASSEMBLY("OTHExoticAssembly", 23554, "gt.item.circuit.exotic_assembly.name",
        () -> ItemList.Circuit_ExoticAssembly.get(1), 0.25f),
    EXOTIC_COMPUTER("OTHExoticComputer", 23555, "gt.item.circuit.exotic_computer.name",
        () -> ItemList.Circuit_ExoticComputer.get(1), 0.5f),
    EXOTIC_MAINFRAME("OTHExoticMainframe", 23556, "gt.item.circuit.exotic_mainframe.name",
        () -> ItemList.Circuit_ExoticMainframe.get(1), 1.0f),
    EXOTIC_RESOLVER_ARRAY("OTHExoticResolverArray", 23557, "oth.nac.exotic.resolver_array",
        () -> OTHItemList.ExoticEntanglementResolverArray.get(1)),
    METASTABLE_OGANESSON_BOLT("OTHMetastableOganessonBolt", 23558, "oth.nac.exotic.oganesson_bolt",
        () -> GGMaterial.metastableOganesson.get(OrePrefixes.bolt, 1)),
    INFINITY_FINE_WIRE("OTHInfinityFineWire", 23559, "oth.nac.exotic.infinity_fine_wire",
        () -> GTOreDictUnificator.get(OrePrefixes.wireFine, Materials.Infinity, 1)),
    KEVLAR_FOIL("OTHKevlarFoil", 23560, "oth.nac.exotic.kevlar_foil",
        () -> GTOreDictUnificator.get(OrePrefixes.foil, Materials.Kevlar, 1)),
    ASTRAL_TITANIUM_BOLT("OTHAstralTitaniumBolt", 23561, "oth.nac.exotic.astral_titanium_bolt",
        () -> MaterialsElements.STANDALONE.ASTRAL_TITANIUM.getBolt(1)),
    PROCESSED_EXOTIC_BOARD("OTHProcessedExoticBoard", 23562, "oth.nac.exotic.processed_board", EXOTIC_BOARD),
    EXOTIC_MAINFRAME_CASING("OTHExoticMainframeCasing", 23567, "oth.nac.exotic.mainframe_casing", null, true),
    SILICON_NEURON("OTHSiliconNeuron", 23568, "oth.nac.silicon_neuron",
        () -> ModsEnum.TwistSpaceTechnology.isModLoaded()
            ? GTModHandler.getModItem(ModsEnum.TwistSpaceTechnology.ID, "MetaItem01", 1, 26)
            : OTHItemList.dustLookNEIM.get(1)),
    ALEPH_RESOLVER_CORE("OTHAlephResolverCore", 23569, "MetaItemOTH.33.name",
        () -> OTHItemList.AlephExoticResolverCore.get(1)),
    ALEPH_COMPUTATION_MATRIX("OTHAlephComputationMatrix", 23570, "MetaItemOTH.32.name",
        () -> OTHItemList.AlephExoticComputationMatrix.get(1));

    public static final int EXOTIC_BOARD_FLUID_MODE = 6;

    public final String nacName;
    public final int metaId;
    public final String nameKey;
    public final Supplier<ItemStack> realStack;
    public final Supplier<CircuitComponent> unprocessed;
    public final boolean processed;
    public final float calibrationWeight;

    OTHCircuitComponent(String nacName, int metaId, String nameKey, Supplier<ItemStack> realStack) {
        this(nacName, metaId, nameKey, realStack, null, false, 0);
    }

    OTHCircuitComponent(String nacName, int metaId, String nameKey, Supplier<ItemStack> realStack,
        float calibrationWeight) {
        this(nacName, metaId, nameKey, realStack, null, false, calibrationWeight);
    }

    OTHCircuitComponent(String nacName, int metaId, String nameKey, OTHCircuitComponent unprocessed) {
        this(nacName, metaId, nameKey, unprocessed::component, true);
    }

    OTHCircuitComponent(String nacName, int metaId, String nameKey, Supplier<CircuitComponent> unprocessed,
        boolean processed) {
        this(nacName, metaId, nameKey, null, unprocessed, processed, 0);
    }

    OTHCircuitComponent(String nacName, int metaId, String nameKey, Supplier<ItemStack> realStack,
        Supplier<CircuitComponent> unprocessed, boolean processed, float calibrationWeight) {
        this.nacName = nacName;
        this.metaId = metaId;
        this.nameKey = nameKey;
        this.realStack = realStack;
        this.unprocessed = unprocessed;
        this.processed = processed;
        this.calibrationWeight = calibrationWeight;
    }

    public CircuitCalibration calibration() {
        return calibrationWeight > 0 ? CircuitCalibration.EXOTIC : CircuitCalibration.NONE;
    }

    public CircuitComponent component() {
        return CircuitComponent.valueOf(nacName);
    }

    public ItemStack getFakeStack(int amount) {
        return CircuitComponent.valueOf(nacName)
            .getFakeStack(amount);
    }
}
