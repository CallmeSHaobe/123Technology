package com.newmaa.othtech.machine.machineclass.blacksun;

import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunFluids.*;
import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunMath.*;

import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.recipe.IRecipePool;

import gregtech.GTMod;
import gregtech.api.enums.GTValues;
import gregtech.api.recipe.RecipeMap;

/** Searchable fluid examples for the four controllers. All settlement stays in BlackSunProcess. */
public final class BlackSunPreview implements IRecipePool {

    private static final String[] TIERS = { "UMV", "UXV", "MAX" };
    private int order;

    @Override
    public void loadRecipes() {
        siphonExamples();
        breedingExample(0, 0, false);
        breedingExample(1, 0, true);
        for (int med = 0; med <= 3; med++) breedingExample(1, med, false);
        for (int tier = 0; tier < MAX_MASS.length; tier++) {
            for (int i = 0; i < RESIDUE.length; i++) annihilationExample(tier, i);
        }
        for (int i = 0; i <= HALF_V.length; i++) polarizationRatio(i);
    }

    private static String text(String key, Object... args) {
        return StatCollector.translateToLocalFormatted("oth.blacksun.nei." + key, args);
    }

    private static FluidStack litres(Fluid fluid, int amount) {
        return fluid == null ? null : new FluidStack(fluid, amount);
    }

    private void show(RecipeMap<?> map, String[] description, FluidStack output, FluidStack... inputs) {
        if (output == null) return;
        for (FluidStack input : inputs) if (input == null) return;
        // GT requires duration and EU/t even on fake entries. The preview frontend hides both.
        GTValues.RA.stdBuilder()
            .fluidInputs(inputs)
            .fluidOutputs(output)
            .duration(1)
            .eut(1)
            .specialValue(order++)
            .fake()
            .ignoreCollision()
            .setNEIDesc(description)
            .addTo(map);
    }

    private void siphonExamples() {
        // GetDimension can dereference a live world provider. Only consult the loaded GT tables here.
        var solar = sources(Stream.empty(), true, 1);
        var low = configuredSources(0);
        var high = configuredSources(1);
        for (var entry : high.entrySet()) {
            Fluid fluid = entry.getKey();
            String source = solar.containsKey(fluid) ? "solar" : "local";
            boolean both = low.containsKey(fluid);
            String[] lines = both
                ? new String[] { text("siphon", "UMV"), text(source), text("upgrade", entry.getValue()), text("share") }
                : new String[] { text("siphon", "UXV"), text(source), text("share") };
            show(Recipemaps.SIPHON_PREVIEW, lines, litres(fluid, low.getOrDefault(fluid, entry.getValue())));
        }
        for (int tier = 0; tier <= 1; tier++) {
            Integer rate = (tier == 0 ? low : high).get(proto());
            if (rate == null) continue;
            show(
                Recipemaps.SIPHON_PREVIEW,
                new String[] { text("siphon", TIERS[tier]), text("solar"), text("boost"), text("share") },
                litres(proto(), rate * 6 / 5),
                litres(polar(), tier == 0 ? 10 : 40));
        }
    }

    private static Map<Fluid, Integer> configuredSources(int tier) {
        return sources(
            GTMod.proxy.mUndergroundOil.getDimensionList()
                .values()
                .stream(),
            true,
            tier);
    }

    private void breedingExample(int tier, int med, boolean stable) {
        // A square inventory gives whole-litre examples without fractional carry or medium credit.
        int stock = 262144;
        int log = med == 0 ? 0 : 1;
        int produced = (int) (production(tier, stock, log, med, 0) * 16);
        String[] lines = { text("breed", TIERS[tier], 1 << log), text("stock", stock), text("seed"), text("limits") };
        FluidStack feed = litres(proto(), produced);
        if (stable) {
            show(
                Recipemaps.BREEDER_PREVIEW,
                lines,
                litres(full(), produced / 16),
                feed,
                litres(prime(), produced / 16));
        } else if (med == 0) {
            show(Recipemaps.BREEDER_PREVIEW, lines, litres(half(), produced), feed);
        } else {
            int extra = (int) Math.ceil(mediumCost(produced / 16D, log, med));
            show(Recipemaps.BREEDER_PREVIEW, lines, litres(half(), produced), feed, litres(medium(med), extra));
        }
    }

    private void annihilationExample(int tier, int index) {
        int mass = MAX_MASS[tier];
        boolean advanced = tier > 0;
        int equivalent = 1250 * mass;
        int amount = equivalent / (advanced ? 16 : 1);
        int waste = (int) Math.round(equivalent * RESIDUE[index]);
        double gross = (advanced ? 4e10 : 1e10) * Math.pow(equivalent, exponent(index, mass));
        show(
            Recipemaps.ANNIHILATOR_PREVIEW,
            new String[] { text("mass", TIERS[tier], mass), text("annihilate"),
                text("gross", String.format(Locale.ROOT, "%.3g", gross)), text("blend") },
            litres(voidFluid(), waste),
            litres(advanced ? full() : half(), amount),
            litres(positive(index), amount));
    }

    private void polarizationRatio(int index) {
        boolean down = index == HALF_V.length;
        int depth = down ? 6 : DEPTH[index];
        String tier = down || depth > 6 ? "UXV" : "UMV+";
        // One litre of Nullity deposits two half-points. Show the smallest whole-litre exchange.
        int unitCost = down ? 2 : HALF_V[index];
        int units = (unitCost & 1) == 0 ? 1 : 2;
        int cost = unitCost * units / 2;
        String condition = text("polar", tier, depth);
        String energy = text(
            "cost",
            cost,
            String.format(Locale.ROOT, "%.3e", EU_PER_HALF_V * (double) unitCost * units));
        FluidStack source = litres(voidFluid(), cost);
        if (down) {
            show(
                Recipemaps.POLARIZER_PREVIEW,
                new String[] { condition, energy, text("ratio"), text("down") },
                litres(half(), 12),
                source,
                litres(full(), 1));
        } else {
            String[] lines = index == 0 ? new String[] { condition, energy, text("ratio") }
                : new String[] { condition, energy, text("ratio"), text("sample") };
            show(Recipemaps.POLARIZER_PREVIEW, lines, litres(regenerated(index), units), source);
        }
    }
}
