package com.newmaa.othtech.recipe.blacksun;

import static com.newmaa.othtech.common.blocks.fluids.BlackSunFluids.*;
import static com.newmaa.othtech.machine.machineclass.blacksun.BlackSunMath.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.recipe.IRecipePool;
import com.newmaa.othtech.utils.OTHLocalization;

import gregtech.GTMod;
import gregtech.api.enums.GTValues;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMetadataKey;
import gregtech.api.recipe.metadata.SimpleRecipeMetadataKey;
import gregtech.api.util.GTRecipe;

/** Searchable fluid examples for the four controllers. All settlement stays in BlackSunProcess. */
public final class BlackSunPreview implements IRecipePool {

    private static final String[] TIERS = { "UMV", "UXV", "MAX" };
    private static final OTHLocalization.Scope NEI = OTHLocalization.scope("oth.blacksun.nei");
    private static final RecipeMetadataKey<Line[]> LINES = SimpleRecipeMetadataKey
        .create(Line[].class, "oth.blacksun.nei.lines");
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

    // Recipes survive language changes. Resolve their text only when NEI draws the page.
    private interface Line {

        String translate();
    }

    private static Line text(String key, Object... args) {
        return () -> args.length == 0 ? NEI.text(key) : NEI.format(key, args);
    }

    public static List<String> description(GTRecipe recipe) {
        List<String> result = new ArrayList<>(4);
        Line[] lines = recipe.getMetadata(LINES);
        if (lines != null) {
            for (Line line : lines) result.add(line.translate());
        }
        return result;
    }

    private static String number(int amount) {
        return String.format(Locale.ROOT, "%,d", amount);
    }

    private static FluidStack litres(Fluid fluid, int amount) {
        return fluid == null ? null : new FluidStack(fluid, amount);
    }

    private void show(RecipeMap<?> map, Line[] description, FluidStack output, FluidStack... inputs) {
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
            .metadata(LINES, description)
            .addTo(map);
    }

    private void siphonExamples() {
        // GetDimension can dereference a live world provider. Only consult the loaded GT tables here.
        var solar = sources(Stream.empty(), true, 1);
        var low = configuredSources(0);
        var high = configuredSources(1);
        for (var entry : high.entrySet()) {
            Fluid fluid = entry.getKey();
            Line source = text(solar.containsKey(fluid) ? "solar" : "local");
            Line upgraded = text("siphon", "UXV", number(entry.getValue()));
            Line[] lines = low.containsKey(fluid)
                ? new Line[] { source, text("siphon", "UMV", number(low.get(fluid))), upgraded, text("share") }
                : new Line[] { source, upgraded, text("share") };
            show(Recipemaps.SIPHON_PREVIEW, lines, litres(fluid, low.getOrDefault(fluid, entry.getValue())));
        }
        for (int tier = 0; tier <= 1; tier++) {
            Integer rate = (tier == 0 ? low : high).get(proto());
            if (rate == null) continue;
            int boosted = rate * 6 / 5;
            show(
                Recipemaps.SIPHON_PREVIEW,
                new Line[] { text("solar"), text("siphon", TIERS[tier], number(boosted)), text("boost"),
                    text("share") },
                litres(proto(), boosted),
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
        Line[] lines = { text("solar"), text("breed", TIERS[tier], 1 << log), text("stock", number(stock)),
            text("yield", number(stable ? produced / 16 : produced)) };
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
            new Line[] { text("mass", TIERS[tier], number(mass)), text("ignite"), text("cycle"),
                text("gross", String.format(Locale.ROOT, "%.3g", gross)) },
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
        Line condition = text("polar", tier, depth);
        Line energy = text(
            "cost",
            number(cost),
            String.format(Locale.ROOT, "%.3e", EU_PER_HALF_V * (double) unitCost * units));
        FluidStack source = litres(voidFluid(), cost);
        if (down) {
            show(
                Recipemaps.POLARIZER_PREVIEW,
                new Line[] { condition, text("ratio"), energy, text("down") },
                litres(half(), 12),
                source,
                litres(full(), 1));
        } else {
            Line[] lines = index == 0 ? new Line[] { condition, text("ratio"), energy }
                : new Line[] { condition, text("ratio"), energy, text("sample") };
            show(Recipemaps.POLARIZER_PREVIEW, lines, litres(regenerated(index), units), source);
        }
    }
}
