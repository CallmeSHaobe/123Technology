package com.newmaa.othtech.common.blocks.fluids;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;
import com.newmaa.othtech.common.materials.OTHMaterials;

import gregtech.GTMod;
import gregtech.api.enums.Materials;
import gregtech.api.objects.GTUODimension;
import gtPlusPlus.core.material.MaterialsElements;

/** Resolve identities from the loaded GT pack. A missing optional fluid never aliases a cheaper one. */
public final class BlackSunFluids {

    private BlackSunFluids() {}

    static Fluid own(String n) {
        return FluidRegistry.getFluid("oth.blacksun." + n);
    }

    public static Fluid half() {
        return Materials.Antimatter.mFluid;
    }

    public static Fluid full() {
        return own("superstable");
    }

    public static Fluid proto() {
        return Materials.Protomatter.mFluid;
    }

    public static Fluid prime() {
        return Materials.PrimordialMatter.mFluid;
    }

    public static Fluid spacetime() {
        return Materials.SpaceTime.mStandardMoltenFluid;
    }

    public static Fluid polar() {
        return own("polar");
    }

    public static Fluid voidFluid() {
        return own("void");
    }

    public static Fluid medium(int index) {
        return switch (index) {
            case 1 -> spacetime();
            case 2 -> prime();
            case 3 -> polar();
            default -> null;
        };
    }

    public static Fluid positive(int index) {
        return switch (index) {
            case 0 -> own("excited");
            case 1 -> own("degenerate");
            case 2 -> Materials.MHDCSM.mStandardMoltenFluid;
            case 3 -> Materials.Neutronium.mStandardMoltenFluid;
            case 4 -> Materials.CosmicNeutronium.mStandardMoltenFluid;
            case 5 -> own("condensate");
            case 6 -> OTHMaterials.LCL.mFluid;
            default -> null;
        };
    }

    public static Fluid regenerated(int index) {
        return switch (index) {
            case 0 -> polar();
            case 1 -> proto();
            case 2 -> Materials.Space.mStandardMoltenFluid;
            case 3 -> Materials.Time.mStandardMoltenFluid;
            case 4 -> spacetime();
            case 5 -> Materials.CosmicNeutronium.mStandardMoltenFluid;
            case 6 -> Materials.Neutronium.mStandardMoltenFluid;
            case 7 -> Materials.QuarkGluonPlasma.mFluid;
            case 8 -> prime();
            case 9 -> Materials.WhiteDwarfMatter.mStandardMoltenFluid;
            case 10 -> Materials.BlackDwarfMatter.mStandardMoltenFluid;
            case 11 -> half();
            default -> null;
        };
    }

    public static Map<Fluid, Integer> sources(int dimension, int tier) {
        var table = GTMod.proxy.mUndergroundOil.GetDimension(dimension);
        return sources(table == null ? Stream.empty() : Stream.of(table), dimension == SolarCoreLoader.id(), tier);
    }

    // NEI can enumerate configured deposits before there is a world or a dimension provider.
    public static Map<Fluid, Integer> sources(Stream<GTUODimension> deposits, boolean core, int tier) {
        Map<Fluid, Integer> rates = new LinkedHashMap<>();
        boolean high = tier > 0;
        deposits.flatMap(
            table -> table.getFluids()
                .values()
                .stream())
            .filter(f -> f.Chance > 0)
            .map(f -> f.getFluid())
            // Plasma comes from the Solar Core list, never from an underground deposit.
            .filter(
                f -> f != null && !f.getName()
                    .startsWith("plasma."))
            .sorted(java.util.Comparator.comparing(Fluid::getName))
            .forEach(f -> rates.put(f, high ? 32000000 : 8000000));
        for (Materials m : new Materials[] { Materials.Helium, Materials.Nitrogen, Materials.Hydrogen, Materials.Oxygen,
            Materials.Argon, Materials.Iron, Materials.Nickel }) {
            if (m.mPlasma == null) continue;
            if (core) rates.put(m.mPlasma, high ? 4000000 : 1000000);
            else rates.remove(m.mPlasma);
        }
        Fluid[] solar = { MaterialsElements.STANDALONE.CELESTIAL_TUNGSTEN.getPlasma(),
            MaterialsElements.STANDALONE.ASTRAL_TITANIUM.getPlasma(), MaterialsElements.STANDALONE.RUNITE.getPlasma(),
            MaterialsElements.STANDALONE.ADVANCED_NITINOL.getPlasma(), proto(), Materials.RawStarMatter.mFluid };
        for (Fluid f : solar) rates.remove(f);
        if (core) {
            for (int i = 0; i < (high ? 4 : 2); i++) rates.put(solar[i], high ? 20000 : 5000);
            rates.put(proto(), high ? 48000 : 6000);
            if (high) rates.put(Materials.RawStarMatter.mFluid, 1000);
        }
        rates.remove(null);
        return rates;
    }
}
