package com.newmaa.othtech.common.machine.machineclass.microcosm;

import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.utils.LongFluidAmounts;

import gregtech.api.enums.Materials;
import gregtech.api.util.GTUtility;
import gregtech.api.util.GTUtility.FluidId;
import gregtech.api.util.GTUtility.ItemId;
import tectech.recipe.EyeOfHarmonyRecipe;

/** All field levels in the calculations are zero-based, just like MTEEyeOfHarmony. */
public final class MicrocosmPlan {

    final EyeOfHarmonyRecipe recipe;
    final int acceleration, compression, stability, arrays, circuit, parallels, ticks;
    final BigInteger cost, refund;
    final long hydrogen, helium, stellar;
    final double baseChance, outputYield;
    final int outputMultiplier;

    MicrocosmPlan(EyeOfHarmonyRecipe recipe, int acceleration, int compression, int stability, int arrays, int circuit,
        boolean debug, boolean cabinetBonus) {
        if (circuit < 0 || circuit > 24) throw new IllegalArgumentException("Invalid circuit level");
        this.recipe = recipe;
        this.acceleration = acceleration;
        this.compression = compression;
        this.stability = stability;
        this.arrays = arrays;
        this.circuit = circuit;
        int exponent = arrays == 0 ? 0 : (int) Math.floor(Math.log(8.0 * arrays) / Math.log(1.7));
        parallels = 1 << exponent;
        outputMultiplier = cabinetBonus ? 2 : 1;
        hydrogen = arrays == 0 ? required(recipe.getHydrogenRequirement(), cabinetBonus) : 0;
        helium = arrays == 0 ? required(recipe.getHeliumRequirement(), cabinetBonus) : 0;
        double exact = arrays == 0 ? 0 : recipe.getHeliumRequirement() * (12.4 / 1_000_000f) * parallels;
        // Preserve the Eye's rounding penalty. Only the amount drawn from ME is discounted.
        long originalStellar = (long) Math.ceil(exact);
        stellar = required(originalStellar, cabinetBonus);
        double penalty = originalStellar == 0 ? 0
            : 1 - Math.exp(-GTUtility.powInt(30 * (originalStellar / exact - 1), 2));
        baseChance = recipe.getBaseRecipeSuccessChance() - acceleration * 0.0925 + stability * 0.05 - penalty;
        outputYield = clamp(1 - stability * 0.05 - penalty);
        int originalTicks = debug ? Math.max(1, 400 >> circuit)
            : (int) Math.max(
                1,
                recipe.getRecipeTimeInTicks() * GTUtility.powInt(2, -acceleration)
                    * GTUtility.powInt(0.97, compression - recipe.getSpacetimeCasingTierRequired())
                    * GTUtility.powInt(2, -circuit));
        ticks = cabinetBonus ? Math.max(1, originalTicks / 2) : originalTicks;
        BigInteger start = BigInteger.valueOf(recipe.getEUStartCost())
            .shiftLeft(2 * circuit);
        BigInteger end = BigInteger.valueOf((long) (recipe.getEUOutput() * (1 - (8 - stability) * 0.05)));
        double power = GTUtility.powInt(2.3, exponent);
        cost = arrays == 0 ? start : scaledPower(start, power * 1.63);
        refund = arrays == 0 ? end : scaledPower(end, power);
        if (cost.signum() <= 0 || refund.signum() < 0 || (arrays == 0 ? hydrogen <= 0 || helium <= 0 : stellar <= 0))
            throw new IllegalArgumentException("Invalid Eye of Harmony cost");
    }

    private static long required(long amount, boolean cabinetBonus) {
        // Round odd mB up without overflowing at Long.MAX_VALUE.
        return cabinetBonus ? amount / 2 + amount % 2 : amount;
    }

    private static BigInteger scaledPower(BigInteger value, double power) {
        return value.multiply(BigInteger.valueOf((long) (power * 1_000_000)))
            .divide(BigInteger.valueOf(20_700_000));
    }

    static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    public static double maxUnits(BigInteger eu) {
        return eu.doubleValue() / Integer.MAX_VALUE;
    }

    public static String scientific(double value) {
        return String.format(java.util.Locale.ROOT, "%.2E", value);
    }

    public void preview(EntityPlayer player) {
        player.addChatMessage(
            new ChatComponentTranslation(
                "ote.mcc.preview",
                recipe.getRecipeTriggerItem()
                    .getDisplayName(),
                acceleration + 1,
                compression + 1,
                stability + 1,
                arrays,
                parallels,
                circuit));
        player.addChatMessage(
            new ChatComponentTranslation(
                "ote.mcc.energy",
                ticks,
                scientific(maxUnits(cost)),
                scientific(maxUnits(refund)),
                Math.round(clamp(baseChance) * 10000) / 100.0));
        player.addChatMessage(
            stellar > 0 ? new ChatComponentTranslation("ote.mcc.stellar", stellar, input(0).getLocalizedName())
                : new ChatComponentTranslation("ote.mcc.gases", hydrogen, helium));
    }

    FluidStack input(int index) {
        if (stellar > 0) return Materials.RawStarMatter.getFluid(1);
        return index == 0 ? Materials.Hydrogen.getGas(1) : Materials.Helium.getGas(1);
    }

    private long scale(long amount, double factor) {
        double product = amount * factor;
        if (!(product >= 0 && product < 0x1p63)) throw new ArithmeticException("Invalid Eye output");
        // Double the settled integer quantity, including failure byproducts, exactly once.
        return Math.multiplyExact((long) product, outputMultiplier);
    }

    void outputs(long successes, Map<ItemId, Long> items, Map<FluidId, Long> fluids) {
        if (successes == 0) return;
        double factor = outputYield * successes;
        for (var entry : recipe.getOutputItems()) {
            long quantity = scale(entry.stackSize, factor);
            if (quantity > 0) items.merge(ItemId.create(entry.itemStack), quantity, Math::addExact);
        }
        for (var entry : recipe.getOutputFluids())
            LongFluidAmounts.add(fluids, FluidId.create(entry.fluidStack), scale(entry.amount, factor));
    }

    long failure(long successes, double chance) {
        return scale(parallels - successes, chance * 14_400L * GTUtility.powInt(2, recipe.getRocketTier() + 1));
    }

    void validateOutputs() {
        outputs(parallels, new LinkedHashMap<>(), new LinkedHashMap<>());
        failure(0, 1);
    }
}
