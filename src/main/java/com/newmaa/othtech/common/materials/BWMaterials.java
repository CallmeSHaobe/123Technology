package com.newmaa.othtech.common.materials;

import java.util.function.Supplier;

import net.minecraft.item.ItemStack;

import org.apache.commons.lang3.tuple.Pair;

import bartworks.API.WerkstoffAdderRegistry;
import bartworks.system.material.Werkstoff;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TextureSet;
import gregtech.api.util.GTOreDictUnificator;

public final class BWMaterials implements Runnable {

    public static final SolidMat IrOsSm = new SolidMat(() -> OTHMaterials.IrOsSm);
    public static final SolidMat Gunmu = new SolidMat(() -> OTHMaterials.Gunmu);
    public static final SolidMat deGunmu = new SolidMat(() -> OTHMaterials.DeGunmu);

    public static Werkstoff PlutoniumAntimonyAlloy;
    public static Werkstoff NiobiumTitaniumMagnesiumAlloy;
    public static Werkstoff AntimonyDiamond;
    public static Werkstoff AntimonousAntimonide;
    public static Werkstoff DiantimonyTriantimonide;
    public static Werkstoff AnhydrousAntimonySuperchloride;
    public static Werkstoff AmorphousAntimony;
    public static Werkstoff ExcitedAntimony;
    public static Werkstoff GadoliniumBerylliumAlloy;
    public static Werkstoff CrownAntimony;
    public static Werkstoff ElectricGold;

    private BWMaterials() {}

    public static void install() {
        WerkstoffAdderRegistry.addWerkstoffAdder(new BWMaterials());
    }

    @Override
    public void run() {
        // Fixed BartWorks metadata. Keep the names space-free for the molten fluid registry.
        PlutoniumAntimonyAlloy = new Werkstoff(
            new short[] { 146, 139, 166, 0 },
            "PlutoniumAntimonyAlloy",
            "PuSb₂₅₀",
            new Werkstoff.Stats().setMeltingPoint(1800),
            Werkstoff.Types.MIXTURE,
            alloyForms(),
            12340,
            TextureSet.SET_METALLIC,
            Pair.of(Materials.Plutonium, 1),
            Pair.of(Materials.Antimony, 250));
        NiobiumTitaniumMagnesiumAlloy = new Werkstoff(
            new short[] { 190, 207, 218, 0 },
            "NiobiumTitaniumMagnesiumAlloy",
            "NbTiMg",
            new Werkstoff.Stats(),
            Werkstoff.Types.MIXTURE,
            alloyForms(),
            12341,
            TextureSet.SET_SHINY,
            Pair.of(Materials.Niobium, 1),
            Pair.of(Materials.Titanium, 1),
            Pair.of(Materials.Magnesium, 1));
        // A single GT ingredient at ratio 1 marks a Werkstoff as an extension of that GT material.
        // Keep this allotrope independent from ordinary antimony.
        AntimonyDiamond = new Werkstoff(
            new short[] { 238, 242, 250, 0 },
            "AntimonyDiamond",
            "Sb",
            new Werkstoff.Stats().setMeltingPoint(3580)
                .setMass(Materials.Antimony.getMass())
                .setProtons(Materials.Antimony.getProtons()),
            Werkstoff.Types.MATERIAL,
            new Werkstoff.GenerationFeatures().onlyDust()
                .addGems(),
            12342,
            TextureSet.SET_DIAMOND);
        AntimonousAntimonide = new Werkstoff(
            new short[] { 174, 170, 204, 0 },
            "AntimonousAntimonide",
            "SbSb",
            antimonideStats(2),
            Werkstoff.Types.MATERIAL,
            new Werkstoff.GenerationFeatures().onlyDust(),
            12343,
            TextureSet.SET_DULL);
        DiantimonyTriantimonide = new Werkstoff(
            new short[] { 112, 199, 183, 0 },
            "DiantimonyTriantimonide",
            "Sb₂Sb₃",
            antimonideStats(5),
            Werkstoff.Types.MATERIAL,
            new Werkstoff.GenerationFeatures().onlyDust(),
            12344,
            TextureSet.SET_SHINY);
        // The antimony diamond process does not specify the salt's stoichiometry.
        AnhydrousAntimonySuperchloride = new Werkstoff(
            new short[] { 216, 236, 224, 0 },
            "AnhydrousAntimonySuperchloride",
            "Sb₁₀[(Cl)₁₀]₃",
            new Werkstoff.Stats(),
            Werkstoff.Types.MATERIAL,
            new Werkstoff.GenerationFeatures().onlyDust(),
            12345,
            TextureSet.SET_DULL);
        AmorphousAntimony = new Werkstoff(
            new short[] { 88, 85, 101, 0 },
            "AmorphousAntimony",
            "Sb?",
            antimonideStats(1),
            Werkstoff.Types.MATERIAL,
            new Werkstoff.GenerationFeatures().onlyDust(),
            12346,
            TextureSet.SET_DULL);
        // BartWorks creates the gas through the cell prefix and uses its boiling point for temperature.
        ExcitedAntimony = new Werkstoff(
            new short[] { 228, 220, 250, 0 },
            "ExcitedAntimony",
            "Sb*",
            antimonideStats(1).setGas(true)
                .setBoilingPoint(5100),
            Werkstoff.Types.MATERIAL,
            new Werkstoff.GenerationFeatures().disable()
                .addCells(),
            12347,
            TextureSet.SET_FLUID);
        GadoliniumBerylliumAlloy = new Werkstoff(
            new short[] { 164, 201, 188, 0 },
            "GadoliniumBerylliumAlloy",
            "GdBe",
            new Werkstoff.Stats(),
            Werkstoff.Types.MIXTURE,
            alloyForms(),
            12348,
            TextureSet.SET_METALLIC,
            Pair.of(Materials.Gadolinium, 1),
            Pair.of(Materials.Beryllium, 1));
        // The crown is a molecular crystal. Only the conducting allotrope has ingots and a melt.
        CrownAntimony = new Werkstoff(
            new short[] { 237, 170, 69, 0 },
            "CrownAntimony",
            "Sb₈",
            antimonideStats(8),
            Werkstoff.Types.MATERIAL,
            new Werkstoff.GenerationFeatures().onlyDust()
                .addGems(),
            12349,
            TextureSet.SET_GEM_VERTICAL);
        ElectricGold = new Werkstoff(
            new short[] { 237, 218, 117, 0 },
            "ElectricGold",
            "Sb (0007)",
            antimonideStats(1),
            Werkstoff.Types.MATERIAL,
            alloyForms(),
            12350,
            TextureSet.SET_SHINY);
    }

    private static Werkstoff.Stats antimonideStats(int atoms) {
        return new Werkstoff.Stats().setMass(Materials.Antimony.getMass() * atoms)
            .setProtons(Materials.Antimony.getProtons() * atoms);
    }

    private static Werkstoff.GenerationFeatures alloyForms() {
        return new Werkstoff.GenerationFeatures().onlyDust()
            .addMetalItems()
            .addCraftingMetalWorkingItems()
            .addDoubleAndDensePlates()
            .addMultiPlates()
            .addMolten()
            .addMetaSolidifierRecipes()
            .addMetalCraftingSolidifierRecipes();
    }

    public static final class SolidMat {

        private final Supplier<Materials> supplier;

        private SolidMat(Supplier<Materials> supplier) {
            this.supplier = supplier;
        }

        public Materials getMaterial() {
            return supplier.get();
        }

        public ItemStack get(OrePrefixes prefix, int amount) {
            final Materials material = supplier.get();
            return material == null ? null : GTOreDictUnificator.get(prefix, material, amount);
        }
    }
}
