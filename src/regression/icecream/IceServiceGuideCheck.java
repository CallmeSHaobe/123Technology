package com.newmaa.othtech.common.machine.icecream;

import net.minecraft.nbt.NBTTagCompound;

/** The service bench must point to the current repair step, and advertise only earned upgrades. */
final class IceServiceGuideCheck {

    // Indexed by the saved fault ID. Zero in an action row denotes no action of that kind.
    // spotless:off
    private static final int[] PART = {
        -1, 8, 8, 14, 14, 12, 14, 9, 9, 10, 10, 11, 10, 11, 11, 12, 14, 15, 15, 14, 14, 14, 12, 12, 12, 12 };
    private static final int[] BUTTON = {
        0, 0, 0, 0, 0, 0, 0, 150, 0, 151, 152, 0, 0, 0, 0, 0, 155, 0, 159, 151, 0, 158, 151, 0, 0, 0 };
    private static final int[] TOOL = {
        0, 161, 0, 0, 0, 0, 0, 0, 0, 0, 0, 153, 160, 153, 154, 157, 0, 154, 0, 0, 0, 0, 0, 153, 0, 157 };
    // spotless:on

    private IceServiceGuideCheck() {}

    static void run() {
        for (int fault = 0; fault <= 25; fault++) {
            faults(fault, false);
            faults(fault, true);
        }
        for (int profile = 0; profile < 9 * 9 * 9 * 9; profile++) branches(profile);
        for (int id : new int[] { 19, 20 }) {
            require(!IceServiceGuide.canForce(id, false, false), "no unloaded restart with broken gears");
            require(IceServiceGuide.canForce(id, false, true), "lost emergency override under load");
        }
        require(!IceServiceGuide.canForce(10, true, false), "hidden broken gears");
        require(IceServiceGuide.canForce(10, false, false), "ordinary frost lock");
        restore(false);
        restore(true);
        System.out.println("Service guide verified: 26 faults, coin jams, 6561 upgrade profiles, fees and legacy NBT");
    }

    private static void faults(int fault, boolean jammed) {
        int target = jammed && fault == 0 ? 0 : PART[fault];
        require(IceServiceGuide.target(fault, jammed) == target, "wrong service target for " + fault);
        int control = BUTTON[fault] == 0 ? -1 : BUTTON[fault];
        require(IceServiceGuide.control(fault) == control, "wrong electrical control for " + fault);
        boolean field = fault >= 2 && fault <= 6 || fault == 20 || fault == 24;
        require(IceServiceGuide.fieldRepair(fault) == field, "wrong field repair for " + fault);
        for (int part = 0; part < IceShop.NODES; part++) {
            int expected = part == target && TOOL[fault] != 0 ? TOOL[fault] : -1;
            if (jammed && part == 0) expected = 162;
            require(IcePanel.toolAction(fault, jammed, part) == expected, "wrong tool for " + fault + " at " + part);
        }
    }

    /** Four independent branches each allow zero through eight installed parts. Warranty nodes stay off the bench. */
    private static void branches(int profile) {
        long installed = 0;
        long next = 0;
        int levels = profile;
        for (int branch = 0; branch < 4; branch++) {
            int base = 8 * branch;
            int level = levels % 9;
            levels /= 9;
            installed |= ((1L << level) - 1) << base;
            if (level < 8) next |= 1L << (base + level);
            require(IceServiceGuide.nextInBranch(installed, branch) == base + Math.min(level, 7),
                "wrong branch focus for " + profile);
        }
        for (int daily = 0; daily <= 1; daily++) {
            long expected = daily == 0 ? next : next & ~(1L << 8);
            require(IceServiceGuide.highlighted(installed, IceShop.ALL, daily) == expected,
                "wrong highlights for profile " + profile + ", daily part " + daily);
            require(IceServiceGuide.highlighted(installed, 0, daily) == 0, "missing evidence for " + profile);
        }
    }

    private static long highlighted(IceShop shop) {
        return IceServiceGuide.highlighted(shop.upgrades, shop.incidents | shop.reports, shop.mechanics.dailyPart);
    }

    /** Construct the pre-workbench tag directly, without using today's writer to invent missing fields. */
    private static void restore(boolean broken) {
        NBTTagCompound root = new NBTTagCompound();
        NBTTagCompound old = new NBTTagCompound();
        root.setTag("IceShop", old);
        old.setLong("Nodes", 1L);
        old.setLong("Reports", 1L << 1);
        old.setLong("Incidents", 1L << 8);
        old.setInteger("Pending", 24);
        NBTTagCompound repair = new NBTTagCompound();
        repair.setInteger("Part", 1);
        repair.setInteger("Step", 11);
        if (broken) repair.setBoolean("FrozenGear", true);
        old.setTag("Repair", repair);

        IceShop shop = new IceShop();
        shop.load(root);
        int[] panel = new int[IcePanel.SIZE];
        shop.mechanics.panel(panel, IcePanel.MECHANICS);
        require(panel[IcePanel.FAULT] == 1 && panel[IcePanel.FROZEN_GEAR] == (broken ? 1 : 0), "legacy repair");
        require(shop.pending == 24 && highlighted(shop) == 2L, "pending fee or unrepaired core highlighted");
        require(!shop.collect(amount -> false) && highlighted(shop) == 2L, "declined fee unlocked upgrade");
        require(shop.collect(amount -> amount == IceShop.fee(24)) && shop.pending == -1, "fee could not settle");
        long paid = 2L | (1L << 24);
        require(highlighted(shop) == paid, "paid report missing");
        require(shop.mechanics.operateTool(shop, 161, 8, () -> true), "legacy core repair");
        require(highlighted(shop) == (paid | (1L << 8)), "daily inspection did not release upgrade");
        require(shop.mechanics.fault() == 11 && shop.mechanics.operateTool(shop, 153, 11, () -> true), "legacy drain");
        require(shop.mechanics.fault() == (broken ? 20 : 12), "lost gear state after drainage");
    }

    private static void require(boolean valid, String reason) {
        if (!valid) throw new AssertionError(reason);
    }
}
