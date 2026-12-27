package com.newmaa.othtech.common.machine.machineclass;

import com.newmaa.othtech.common.machine.machineclass.AntimonyFieldGenerator.Costs;

public final class AntimonyFieldGeneratorCheck {

    private static void require(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }

    private static void costs(int bs, long eu, long eut, int boron, int sulfur, int excited) {
        Costs c = new Costs(bs);
        require(c.ignitionEU == eu && c.maintenanceEUt == eut, "Power at " + bs);
        require(c.boronL == boron && c.sulfurL == sulfur && c.excitedAntimonyL == excited, "Fluids at " + bs);
    }

    public static void main(String[] args) {
        costs(0, 0, 0, 0, 0, 0);
        costs(1, 510_000, 51_051, 5, 1, 1);
        costs(51, 26_010_000, 56_711, 248, 14, 3);
        costs(-1000, 510_000_000, 254_035, 4845, 255, 51);
        costs(114_514, 58_402_140_000L, 60_057_802, 554_821, 29_202, 5841);
        costs(-114_514, 58_402_140_000L, 60_057_802, 554_821, 29_202, 5841);

        AntimonyFieldGenerator generator = new AntimonyFieldGenerator();
        require(!generator.ready() && !generator.ignite(), "Zero must stay off");
        generator.configure(114_514);
        generator.charge(58_402_139_999L);
        require(!generator.ignite() && generator.chargeNeeded() == 1, "Early ignition");
        generator.charge(1);
        require(generator.ready() && generator.ignite(), "Full ignition");
        require(generator.storedEU() == 0 && !generator.ignite(), "Duplicate ignition");
        generator.configure(114_514);
        require(generator.isIgnited(), "Identical settings restarted the field");
        generator.configure(-114_514);
        require(!generator.isIgnited() && !generator.ready(), "Free polarity change");
        generator.charge(600_000);
        generator.configure(-1);
        require(generator.ignite() && generator.storedEU() == 90_000, "Charge carryover");
        generator.restore(-1, generator.storedEU(), generator.isIgnited());
        require(generator.isIgnited() && generator.storedEU() == 90_000, "Restore");
        generator.collapse();
        require(!generator.ignite() && generator.chargeNeeded() == 420_000, "Free restart");
        generator.restore(Integer.MIN_VALUE, Long.MAX_VALUE, true);
        require(generator.storedEU() == 64_000_000_000L && !generator.isIgnited(), "Invalid NBT");
        generator.restore(0, -1, true);
        require(generator.storedEU() == 0 && !generator.isIgnited(), "Invalid zero field");
        System.out.println("Antimony field generator checks passed");
    }
}
