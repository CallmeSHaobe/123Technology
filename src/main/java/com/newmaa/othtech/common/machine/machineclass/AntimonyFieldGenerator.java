package com.newmaa.othtech.common.machine.machineclass;

/** Server state and the exact costs also shown in the Sb panel. Fluid quantities are GT litres. */
public final class AntimonyFieldGenerator {

    public static final long CAPACITY_EU = 64_000_000_000L;
    public static final int LIMIT_BS = WirelessAntimonyField.MAX_STRENGTH_BS;

    private Costs costs = new Costs(0);
    private long storedEU;
    private boolean ignited;

    public static final class Costs {

        public final int strengthBs;
        public final long ignitionEU;
        public final long maintenanceEUt;
        public final int boronL;
        public final int sulfurL;
        public final int excitedAntimonyL;

        public Costs(int requestedBs) {
            strengthBs = Math.max(-LIMIT_BS, Math.min(LIMIT_BS, requestedBs));
            int magnitude = Math.abs(strengthBs);
            ignitionEU = magnitude * 510_000L;
            maintenanceEUt = magnitude == 0 ? 0 : (long) Math.ceil(Math.pow(magnitude, 1.2) * 51 + 51_000);
            // 5.1 L split 95:5, plus 0.051 L Sb*. Round each fluid up once per ignition.
            boronL = (magnitude * 4845 + 999) / 1000;
            sulfurL = (magnitude * 255 + 999) / 1000;
            excitedAntimonyL = (magnitude * 51 + 999) / 1000;
        }
    }

    public Costs costs() {
        return costs;
    }

    public long storedEU() {
        return storedEU;
    }

    public boolean isIgnited() {
        return ignited;
    }

    public void restore(int strengthBs, long eu, boolean active) {
        costs = new Costs(strengthBs);
        storedEU = Math.max(0, Math.min(CAPACITY_EU, eu));
        ignited = active && costs.strengthBs != 0 && costs.strengthBs == strengthBs;
    }

    public void configure(int strengthBs) {
        if (strengthBs != costs.strengthBs) restore(strengthBs, storedEU, false);
    }

    public long chargeNeeded() {
        return ignited ? 0 : Math.max(0, costs.ignitionEU - storedEU);
    }

    public void charge(long eu) {
        storedEU += Math.min(chargeNeeded(), Math.max(0, eu));
    }

    public boolean ready() {
        return !ignited && costs.strengthBs != 0 && chargeNeeded() == 0;
    }

    public boolean ignite() {
        if (!ready()) return false;
        storedEU -= costs.ignitionEU;
        ignited = true;
        return true;
    }

    public void collapse() {
        ignited = false;
    }
}
