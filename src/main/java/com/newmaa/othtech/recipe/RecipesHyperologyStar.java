package com.newmaa.othtech.recipe;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.newmaa.othtech.common.OTHItemList.*;
import static com.newmaa.othtech.common.recipemap.Recipemaps.*;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static gregtech.api.enums.OrePrefixes.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.blocks.fluids.BlackSunFluids;
import com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyLedger;
import com.newmaa.othtech.common.machine.machineclass.hyperology.ProbabilityInterference;
import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;
import com.newmaa.othtech.common.materials.BWMaterials;
import com.newmaa.othtech.common.materials.OTHMaterials;
import com.newmaa.othtech.recipe.hyperology.HyperologyCollision;
import com.newmaa.othtech.recipe.hyperology.HyperologyElement;

import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.api.util.GTUtility;
import gtPlusPlus.core.material.MaterialsElements;

public final class RecipesHyperologyStar {

    private RecipesHyperologyStar() {}

    public static final int BUFFER = HyperologyLedger.LOG_BATCH;
    private static final Map<StarPart, List<Process>> PROCESSES = new EnumMap<>(StarPart.class);
    private static final Map<GTRecipe, Process> DETAILS = new IdentityHashMap<>();

    public static final class Process {

        public final GTRecipe recipe;
        public final String key;
        public final int bs, bn, tier, amps;
        // The GT index holds one amp's voltage. Only the star bills the full multi-amp rate.
        public final long euPerTick;
        public final long pairs, neutrons, rp;
        public final HyperologyCollision experiment;

        private Process(StarPart part, String key, GTRecipe recipe, int tier, int bs, int bn, long pairs, long neutrons,
            int amps) {
            rp = part == StarPart.OBSERVE ? ProbabilityInterference.OBSERVATION : 0;
            experiment = part == StarPart.COLLIDE ? HyperologyCollision.valueOf(key) : null;
            this.recipe = recipe;
            this.amps = amps;
            this.euPerTick = Math.multiplyExact((long) recipe.mEUt, amps);
            this.key = key;
            this.tier = tier;
            this.bs = bs;
            this.bn = bn;
            this.pairs = pairs;
            this.neutrons = neutrons;
        }
    }

    public static List<Process> processes(StarPart part) {
        return PROCESSES.getOrDefault(part, java.util.Collections.emptyList());
    }

    public static RecipeMap<?> map(StarPart part) {
        if (part == null) return null;
        return switch (part) {
            case SPLIT -> ATOMIC_SPLIT;
            case BUILD -> ATOMIC_BUILD;
            case REACT -> FINAL_HYPEROLOGY;
            case POLYMERIZE -> LOG_POLYMERIZATION;
            case OBSERVE -> LOG_OBSERVATION;
            case COLLIDE -> RANDOMNESS_EXPERIMENT;
            default -> null;
        };
    }

    public static Process details(GTRecipe recipe) {
        return DETAILS.get(recipe);
    }

    public static List<String> describe(GTRecipe recipe) {
        List<String> lines = new ArrayList<>();
        Process p = details(recipe);
        if (p != null) {
            if (p.experiment != null) {
                lines.add(format("otht.nei.hpcm.fields", formatNumber(p.bs)));
                lines.add(format("otht.nei.hpcm.trials", formatNumber(p.experiment.trials)));
                return lines;
            }
            if (p.bs > 0) lines.add(format("otht.nei.hgm.bs", formatNumber(p.bs)));
            if (p.bn > 0) lines.add(format("otht.nei.hgm.bn", formatNumber(p.bn)));
            if (p.rp > 0) lines.add(format("otht.nei.hgm.rp", formatNumber(p.rp)));
        }
        return lines;
    }

    private static void publish(StarPart part, Process process) {
        GTRecipe recipe = process.recipe;
        RecipeMap<?> pool = map(part);
        recipe.setRecipeCategory(pool.getDefaultRecipeCategory());
        // The maps are NEI indexes only. Only the star's transaction may execute them.
        if (pool.addRecipe(recipe, false, true, false) == null)
            throw new IllegalStateException("Rejected hyperology recipe " + process.key);
        PROCESSES.computeIfAbsent(part, k -> new ArrayList<>())
            .add(process);
        DETAILS.put(recipe, process);
    }

    private static void add(StarPart part, String key, int tier, int ticks, int bs, int bn, long p, long n,
        ItemStack[] inputs, ItemStack[] outputs, FluidStack[] fluids, FluidStack[] products) {
        add(
            part,
            key,
            tier,
            ticks,
            bs,
            bn,
            p,
            n,
            inputs,
            outputs,
            fluids,
            products,
            Math.toIntExact(GTValues.VP[tier]),
            1);
    }

    private static void add(StarPart part, String key, int tier, int ticks, int bs, int bn, long p, long n,
        ItemStack[] inputs, ItemStack[] outputs, FluidStack[] fluids, FluidStack[] products, int voltage, int amps) {
        if (Arrays.stream(inputs)
            .anyMatch(Objects::isNull)
            || Arrays.stream(outputs)
                .anyMatch(Objects::isNull)
            || Arrays.stream(fluids)
                .anyMatch(Objects::isNull)
            || Arrays.stream(products)
                .anyMatch(Objects::isNull)) {
            throw new IllegalStateException("Missing input or product for star recipe " + key);
        }
        GTRecipe recipe = new GTRecipe(
            false,
            inputs,
            outputs,
            null,
            null,
            null,
            null,
            null,
            fluids,
            products,
            ticks,
            voltage,
            bs);
        publish(
            part,
            new Process(
                part,
                key,
                recipe,
                tier,
                bs,
                bn,
                Math.multiplyExact(p, HyperologyLedger.UNIT),
                Math.multiplyExact(n, HyperologyLedger.UNIT),
                amps));
    }

    private static ItemStack[] items(ItemStack... stacks) {
        return stacks;
    }

    private static FluidStack[] fluids(FluidStack... stacks) {
        return stacks;
    }

    private static FluidStack excited(int amount) {
        return BWMaterials.ExcitedAntimony.getFluidOrGas(amount);
    }

    private static FluidStack acid(int amount) {
        return OTHMaterials.HCl100000.getFluid(amount);
    }

    private static FluidStack polymer(int amount) {
        return OTHMaterials.Polymethane.getMolten(amount);
    }

    // ===================== Atomic modules =====================
    private static void registerElements() {
        List<String> missing = new ArrayList<>();
        int count = 0;
        for (HyperologyElement atom : HyperologyElement.values()) {
            if (registerForm(atom)) count++;
            else missing.add(atom.name());
        }
        OTHTechnology.LOG.info("Atomic modules registered {} pairs. No elemental form for {}", count, missing);
    }

    private static boolean registerForm(HyperologyElement atom) {
        // Require the canonical material as well as the element. Do not accept alloys or fictional lookalikes.
        String name = atom.materialName();
        Materials material = Materials.get(name);
        if (atom.matches(material)) {
            ItemStack dust = material.getDust(1);
            if (dust != null) {
                registerAtom(atom, dust, null);
                return true;
            }
            FluidStack fluid = material.getGas(1000);
            if (fluid == null) fluid = material.getFluid(1000);
            if (fluid != null) {
                registerAtom(atom, null, fluid);
                return true;
            }
        }
        // GT++ and BartWorks can register a pure dust without a linked GT material. Do not create empty ores.
        for (ItemStack dust : OreDictionary.getOres("dust" + name, false)) {
            if (dust.getItem() == null || dust.getItemDamage() == OreDictionary.WILDCARD_VALUE) continue;
            ItemStack unit = dust.copy();
            unit.stackSize = 1;
            registerAtom(atom, unit, null);
            return true;
        }
        // GT++ Bromine is a pure liquid despite its registry prefix.
        if (atom == HyperologyElement.Br) {
            FluidStack fluid = FluidRegistry.getFluidStack("molten.bromine", 1000);
            if (fluid != null) {
                registerAtom(atom, null, fluid);
                return true;
            }
        }
        return false;
    }

    private static void registerAtom(HyperologyElement atom, ItemStack dust, FluidStack fluid) {
        ItemStack[] solid = dust == null ? items() : items(dust);
        FluidStack[] liquid = fluid == null ? fluids() : fluids(fluid);
        add(
            StarPart.SPLIT,
            atom.name(),
            9,
            HyperologyElement.SPLIT_TICKS,
            5100,
            0,
            atom.protons,
            atom.neutrons,
            solid,
            items(),
            liquid,
            fluids(),
            atom.splitPower(),
            1);
        add(
            StarPart.BUILD,
            atom.name(),
            atom.tier,
            40,
            HyperologyLedger.field(atom.tier),
            0,
            -atom.protons,
            -atom.neutrons,
            items(),
            dust == null ? items() : items(dust.copy()),
            fluids(),
            fluid == null ? fluids() : fluids(fluid.copy()));
    }

    static void register() {
        hardware();
        registerElements();
        add(StarPart.BUILD, "p+e→n", 9, 20, 5100, 0, -1, 1, items(), items(), fluids(), fluids());
        add(StarPart.BUILD, "n→p+e", 9, 20, 5100, 0, 1, -1, items(), items(), fluids(), fluids());
        finale();
        observation();
        // Beam packets and team RP have no item form. The NEI panel draws both from the live collision table.
        for (HyperologyCollision mode : HyperologyCollision.ALL) {
            if (mode.rp > 0) add(
                StarPart.COLLIDE,
                mode.name(),
                mode.tier,
                HyperologyCollision.TICKS,
                mode.bs,
                mode.bn,
                0,
                0,
                items(),
                items(),
                fluids(),
                fluids(),
                Math.toIntExact(GTValues.VP[mode.tier]),
                mode.amps);
        }
        int i = 0;
        for (GTRecipe legacy : LARGE_HYPEROLOGY_REACTOR.getAllRecipes()) {
            if (!legacy.mEnabled || legacy.mFakeRecipe) continue;
            publish(
                StarPart.REACT,
                new Process(StarPart.REACT, "legacy" + i++, legacy.copy(), 11, legacy.mSpecialValue, 0, 0, 0, 1));
        }
    }

    // ===================== Final reactions =====================
    private static void finale() {
        var tier = 11;
        int bs = HyperologyLedger.field(tier);
        add(
            StarPart.REACT,
            "infinity",
            tier,
            200,
            bs,
            0,
            -5100,
            -5100,
            items(BWMaterials.AntimonyDiamond.get(gem, 51)),
            items(),
            fluids(excited(5100), acid(51)),
            fluids(Materials.Infinity.getMolten(2304)));
        add(
            StarPart.REACT,
            "hypogen",
            tier,
            200,
            bs,
            0,
            0,
            0,
            items(
                BWMaterials.GadoliniumBerylliumAlloy.get(ingot, 16),
                BWMaterials.DiantimonyTriantimonide.get(dust, 51)),
            items(),
            fluids(excited(5100)),
            fluids(MaterialsElements.STANDALONE.HYPOGEN.getFluidStack(2304)));
        Materials[] bases = { Materials.SuperconductorMVBase, Materials.SuperconductorHVBase,
            Materials.SuperconductorEVBase, Materials.SuperconductorIVBase, Materials.SuperconductorLuVBase,
            Materials.SuperconductorZPMBase, Materials.SuperconductorUVBase, Materials.SuperconductorUHVBase,
            Materials.SuperconductorUEVBase, Materials.SuperconductorUIVBase, Materials.SuperconductorUMVBase };
        for (int i = 1; i <= bases.length; i++) {
            int particles = 51 * i * i;
            add(
                StarPart.REACT,
                "sc" + i,
                tier,
                100,
                bs,
                0,
                -particles,
                -particles,
                items(GTUtility.getIntegratedCircuit(i), BWMaterials.NiobiumTitaniumMagnesiumAlloy.get(ingot, 4 * i)),
                items(),
                fluids(excited(i * 510)),
                fluids(bases[i - 1].getMolten(9216)));
        }
        FluidStack[] organics = { Materials.Benzene.getFluid(64000), Materials.Toluene.getFluid(64000),
            Materials.Phenol.getFluid(64000), Materials.Ethylene.getGas(64000),
            Materials.Epichlorohydrin.getFluid(64000), Materials.Polyethylene.getMolten(9216),
            Materials.Polytetrafluoroethylene.getMolten(9216), Materials.PolyphenyleneSulfide.getMolten(9216),
            Materials.Polybenzimidazole.getMolten(9216), Materials.Kevlar.getMolten(9216),
            Materials.RadoxPolymer.getMolten(9216) };
        for (int i = 0; i < organics.length; i++) {
            int price = (i + 1) * 510;
            add(
                StarPart.REACT,
                "organic" + i,
                12,
                200,
                5100000,
                0,
                -price,
                -price,
                items(GTUtility.getIntegratedCircuit(i + 12)),
                items(),
                fluids(polymer(9216), acid(51)),
                fluids(organics[i]));
        }
        add(
            StarPart.REACT,
            "spacetime",
            13,
            400,
            51000000,
            51000000,
            0,
            0,
            items(GTUtility.getIntegratedCircuit(23)),
            items(),
            fluids(
                Materials.Infinity.getMolten(9216),
                MaterialsElements.STANDALONE.HYPOGEN.getFluidStack(9216),
                acid(510)),
            fluids(Materials.SpaceTime.getMolten(2304)));
        add(
            StarPart.REACT,
            "precursor",
            13,
            200,
            51000000,
            0,
            -5100,
            -5100,
            items(GTUtility.getIntegratedCircuit(24), BWMaterials.AntimonyDiamond.get(gem, 51)),
            items(LogPrecursor.get(16)),
            fluids(polymer(9216), Materials.RadoxPolymer.getMolten(2304), excited(5100)),
            fluids());
    }

    private static void observation() {
        add(
            StarPart.POLYMERIZE,
            "polymerize",
            13,
            200,
            0,
            51000000,
            0,
            0,
            items(
                new ItemStack(Blocks.log, 64, OreDictionary.WILDCARD_VALUE),
                new ItemStack(Items.stick, 64),
                LogPrecursor.get(4),
                BWMaterials.ElectricGold.get(ingot, 64)),
            items(),
            fluids(
                polymer(147456),
                excited(51000),
                new FluidStack(BlackSunFluids.voidFluid(), 73728),
                Materials.QuarkGluonPlasma.getFluid(1000)),
            fluids(OTHMaterials.DeGunmu.getFluid(BUFFER)),
            Math.toIntExact(GTValues.VP[13]),
            16);
        add(
            StarPart.OBSERVE,
            "observe",
            13,
            100,
            51000000,
            0,
            0,
            0,
            items(),
            items(),
            fluids(
                OTHMaterials.DeGunmu.getFluid(BUFFER),
                Materials.SpaceTime.getMolten(2304),
                Materials.Eternity.getMolten(1152)),
            fluids(OTHMaterials.Gunmu.getMolten(BUFFER)),
            Math.toIntExact(GTValues.VP[13]),
            64);
    }

    // ===================== Construction =====================
    private static void hardware() {
        // Casing batches remain on the ordinary assembler.
        assemble(
            DivineAntimonyCrownCasing,
            32,
            9,
            Materials.UHV,
            Casings.LaserContainmentCasing.toStack(32),
            BWMaterials.CrownAntimony.get(gem, 8));
        assemble(RodinCoilUHV, 16, 9, Materials.UHV, RodinCoilZPM.get(16), ItemList.Emitter_UHV.get(1));
        assemble(
            HyperologyParticlePipe,
            32,
            9,
            Materials.UHV,
            PlutoniumAntimonyPipeCasing.get(32),
            AntimonyFieldCollimator.get(4));
        assemble(RodinCoilUIV, 16, 11, Materials.UIV, RodinCoilUHV.get(16), ItemList.Field_Generator_UHV.get(4));
        assemble(
            CriticalRestraint,
            16,
            11,
            Materials.UIV,
            HyperologyExcitationCasing.get(16),
            IndustrialFieldConcentrator.get(8));
        assemble(RodinCoilUXV, 16, 13, Materials.UXV, RodinCoilUIV.get(16), ItemList.Emitter_UMV.get(1));
        assemble(ObservationCasing, 16, 13, Materials.UXV, CriticalRestraint.get(16), ItemList.Sensor_UMV.get(1));
    }

    private static void assemble(OTHItemList output, int count, int tier, Materials circuitTier, ItemStack... parts) {
        Object[] inputs = Arrays.copyOf(parts, parts.length + 2, Object[].class);
        inputs[parts.length] = GadoliniumBerylliumCasing.get(4);
        inputs[parts.length + 1] = new Object[] { circuit.get(circuitTier), 1 };
        GTRecipeBuilder.builder()
            .itemInputs(inputs)
            .fluidInputs(excited(510))
            .itemOutputs(output.get(count))
            .duration(100)
            .eut(GTValues.VP[tier])
            .addTo(RecipeMaps.assemblerRecipes);
    }
}
