package com.newmaa.othtech.common.machine.machineclass;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import gregtech.api.enums.ItemList;
import gregtech.api.items.ItemBreederCell;
import gregtech.api.items.ItemRadioactiveCellIC;
import ic2.api.reactor.IReactor;
import ic2.api.reactor.IReactorComponent;
import ic2.core.init.MainConfig;
import ic2.core.item.reactor.ItemReactorMOX;
import ic2.core.item.reactor.ItemReactorUranium;
import ic2.core.util.ConfigUtil;

/** A six-chamber IC2 reactor. Only the final server tick commits a batch. */
public final class NuclearBlastFuel {

    public static final long GLOWSTONE_ROD_EU = 100_000L;
    private static final int WIDTH = 9;
    private static final int HEIGHT = 6;

    private final List<Rod> rods = new ArrayList<>();
    private long requiredEU;
    private double remainingEU;
    private float blastPower;

    private NuclearBlastFuel() {}

    public static NuclearBlastFuel scan(IReactor reactor) {
        NuclearBlastFuel batch = new NuclearBlastFuel();
        int cycleTicks = reactor.getTickRate();
        float multiplier = ConfigUtil.getFloat(MainConfig.get(), "balance/energy/generator/nuclear");
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                ItemStack stack = reactor.getItemAt(x, y);
                if (stack == null || stack.stackSize != 1) continue;
                // Damage tracks breeding progress. Only glowstone, not every breeder, can be finished for EU.
                if (stack.getItem() == ItemList.RodGlowstone.getItem()) {
                    batch.requiredEU += GLOWSTONE_ROD_EU;
                    batch.rods.add(new Rod(x, y, 0, 0, 0, 0, ItemList.DepletedRodGlowstone.get(1)));
                    continue;
                }
                Rod rod = readRod(reactor, stack, x, y);
                if (rod == null) continue;
                batch.rods.add(rod);
                batch.remainingEU += NuclearBlastCalculator
                    .remainingEU(rod.cells, rod.pulseOutput, rod.remainingCycles, cycleTicks, multiplier);
                batch.blastPower += rod.blastPower;
            }
        }
        return batch;
    }

    public long requiredEU() {
        return requiredEU;
    }

    public void deplete(IReactor reactor) {
        for (Rod rod : rods) {
            reactor.setItemAt(rod.x, rod.y, rod.depleted.copy());
        }
    }

    public static void destroyFuel(IReactor reactor) {
        // Depleted GT rods also extend ItemRadioactiveCellIC, but have no further depletion product.
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                ItemStack stack = reactor.getItemAt(x, y);
                if (stack == null) continue;
                if (stack.getItem() instanceof ItemBreederCell || stack.getItem() instanceof ItemReactorUranium
                    || (stack.getItem() instanceof ItemRadioactiveCellIC gt && gt.sDepleted != null)) {
                    reactor.setItemAt(x, y, null);
                }
            }
        }
    }

    public boolean isEmpty() {
        return rods.isEmpty();
    }

    public long recoveredEU(int tier) {
        return NuclearBlastCalculator.recoveredEU(tier, remainingEU);
    }

    public float explosionPower(int tier) {
        return NuclearBlastCalculator.explosionPower(
            tier,
            blastPower,
            ConfigUtil.getFloat(MainConfig.get(), "protection/nukeExplosionPowerLimit"));
    }

    private static Rod readRod(IReactor reactor, ItemStack stack, int x, int y) {
        int cells;
        int remaining;
        float pulseOutput;
        ItemStack depleted;
        if (stack.getItem() instanceof ItemRadioactiveCellIC gt) {
            cells = gt.numberOfCells;
            remaining = gt.getMaxDamageEx() - Math.max(0, gt.getDamageOfStack(stack));
            pulseOutput = gt.sEnergy;
            depleted = gt.sDepleted;
        } else if (stack.getItem() instanceof ItemReactorUranium ic2) {
            cells = ic2.numberOfCells;
            remaining = ic2.getMaxCustomDamage(stack) - Math.max(0, ic2.getCustomDamage(stack));
            // One base pulse, including MOX. Deliberately exclude heat, reflectors and external neighbours.
            pulseOutput = 1.0F;
            depleted = depletedIC2(cells, ic2 instanceof ItemReactorMOX);
        } else {
            return null;
        }
        if (remaining <= 0 || pulseOutput <= 0 || cells <= 0 || depleted == null) return null;
        float power = ((IReactorComponent) stack.getItem()).influenceExplosion(reactor, stack);
        return new Rod(x, y, cells, remaining, pulseOutput, power, depleted);
    }

    private static ItemStack depletedIC2(int cells, boolean mox) {
        // GT5U suppresses registration of IC2's depleted rods. Their ItemStacks cannot be rendered or saved.
        return switch (cells) {
            case 1 -> (mox ? ItemList.DepletedRodMOX : ItemList.DepletedRodUranium).get(1);
            case 2 -> (mox ? ItemList.DepletedRodMOX2 : ItemList.DepletedRodUranium2).get(1);
            case 4 -> (mox ? ItemList.DepletedRodMOX4 : ItemList.DepletedRodUranium4).get(1);
            default -> null;
        };
    }

    private static final class Rod {

        final int x;
        final int y;
        final int cells;
        final int remainingCycles;
        final float pulseOutput;
        final float blastPower;
        final ItemStack depleted;

        Rod(int x, int y, int cells, int remainingCycles, float pulseOutput, float blastPower, ItemStack depleted) {
            this.x = x;
            this.y = y;
            this.cells = cells;
            this.remainingCycles = remainingCycles;
            this.pulseOutput = pulseOutput;
            this.blastPower = blastPower;
            this.depleted = depleted;
        }
    }
}
