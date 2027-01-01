package com.newmaa.othtech.common.item.itemMisc;

import static com.newmaa.othtech.common.machine.machineclass.NuclearBlastCalculator.EV;
import static com.newmaa.othtech.common.machine.machineclass.NuclearBlastCalculator.UHV;
import static com.newmaa.othtech.common.machine.machineclass.NuclearBlastCalculator.acceptsTier;
import static com.newmaa.othtech.common.machine.machineclass.NuclearBlastCalculator.capacityEU;
import static com.newmaa.othtech.common.machine.machineclass.NuclearBlastCalculator.explosionPower;
import static com.newmaa.othtech.common.machine.machineclass.NuclearBlastCalculator.recoveredEU;
import static com.newmaa.othtech.common.machine.machineclass.NuclearBlastCalculator.recoveryPercent;
import static com.newmaa.othtech.common.machine.machineclass.NuclearBlastCalculator.remainingEU;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.item.ItemStack;

public final class NuclearBlastCheck {

    private NuclearBlastCheck() {}

    public static void main(String[] args) {
        double single = remainingEU(1, 2, 20_000, 20, 5);
        double half = remainingEU(1, 2, 10_000, 20, 5);
        equal(20_000_000L, (long) single);
        equal(80_000_000L, (long) remainingEU(2, 2, 20_000, 20, 5));
        equal(240_000_000L, (long) remainingEU(4, 2, 20_000, 20, 5));
        equal(0L, (long) remainingEU(4, 2, -1, 20, 5));
        equal(7_500_000L, recoveredEU(EV, single + half));
        equal(30_000_000L, recoveredEU(UHV, single + half));
        equal(12_960_000_000L, recoveredEU(UHV, 54 * remainingEU(4, 2, 20_000, 20, 5)));

        int[] percentages = { 25, 30, 45, 60, 80, 100 };
        for (int tier = EV; tier <= UHV; tier++) {
            equal(percentages[tier - EV], recoveryPercent(tier));
            equal(6_400_000L << (2 * (tier - EV)), capacityEU(tier));
            if (!acceptsTier(tier, tier) || !acceptsTier(tier, EV)) throw new AssertionError("Allowed tier");
            if (acceptsTier(tier, tier + 1) != (tier == UHV)) throw new AssertionError("Higher tier");
            if (tier > EV && explosionPower(tier, 432, 100) >= explosionPower(tier - 1, 432, 100)) {
                throw new AssertionError("Capped blast did not attenuate");
            }
        }
        equal(2, (long) explosionPower(EV, 2, 100));
        equal(100, (long) explosionPower(EV, 432, 100));
        equal(0, (long) explosionPower(UHV, 432, 100));
        equal(0, (long) explosionPower(EV, 0, 100));
        equal(0, (long) explosionPower(EV, 432, 0));

        checkBatteries();
        System.out.println("Nuclear blast checks passed.");
    }

    private static void checkBatteries() {
        ItemNuclearBlastBattery battery = new ItemNuclearBlastBattery();
        String[] names = { "EV", "IV", "LuV", "ZPM", "UV", "UHV" };
        equal(names.length, NuclearBlastBatteryTier.values().length);
        for (int i = 0; i < names.length; i++) {
            int meta = 23702 + i;
            int voltageTier = EV + i;
            NuclearBlastBatteryTier tier = NuclearBlastBatteryTier.fromMeta(meta);
            if (tier == null || !("NuclearBlastBattery" + names[i]).equals(tier.item.name())
                || !("BatteryHull_" + names[i] + "_Full").equals(tier.iconSource.name())) {
                throw new AssertionError("Incorrect battery binding for " + meta);
            }
            ItemStack stack = tier.stack(battery);
            long capacity = capacityEU(voltageTier);
            checkTooltip(battery, stack, 0, capacity);
            equal(voltageTier, battery.getTier(stack));
            equal(capacity, (long) battery.getMaxCharge(stack));
            equal(0, (long) battery.charge(stack, capacity, voltageTier - 1, true, false));
            equal(2048L << (2 * i), (long) battery.charge(stack, capacity, voltageTier, false, true));
            if (stack.hasTagCompound()) throw new AssertionError("Simulated charge wrote NBT");
            equal(capacity, (long) battery.charge(stack, 2 * capacity, voltageTier, true, false));
            checkTooltip(battery, stack, capacity, capacity);
            battery.chargeFromBlast(stack, capacity);
            battery.chargeFromBlast(stack, capacity);
            equal(0, (long) battery.charge(stack, capacity, voltageTier, true, false));
            equal(capacity, (long) battery.discharge(stack, capacity, voltageTier, true, true, false));
            equal(2 * capacity, (long) battery.getCharge(stack.copy()));
            checkTooltip(battery, stack, 2 * capacity, capacity);
            equal(meta, stack.getItemDamage());
            battery.chargeFromBlast(stack, Long.MAX_VALUE);
            checkTooltip(battery, stack, Long.MAX_VALUE, capacity);
            equal(
                Long.MAX_VALUE,
                stack.getTagCompound()
                    .getLong("NuclearBlastEU"));
        }
        for (int invalid : new int[] { Integer.MIN_VALUE, -1, 0, 23701, 23708, Integer.MAX_VALUE }) {
            if (NuclearBlastBatteryTier.fromMeta(invalid) != null) throw new AssertionError("Invalid meta " + invalid);
        }
    }

    private static void checkTooltip(ItemNuclearBlastBattery battery, ItemStack stack, long charge, long capacity) {
        List<String> lines = new ArrayList<>();
        battery.addInformation(stack, null, lines, false);
        String expected = String.format(Locale.ROOT, "%,d / %,d EU", charge, capacity);
        if (lines.size() != 1 || !expected.equals(lines.get(0)) || battery.getToolTip(stack) != null) {
            throw new AssertionError("Expected one charge line " + expected + ", got " + lines);
        }
    }

    private static void equal(long expected, long actual) {
        if (expected != actual) throw new AssertionError(expected + " != " + actual);
    }
}
