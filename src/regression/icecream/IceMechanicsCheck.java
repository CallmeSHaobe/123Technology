package com.newmaa.othtech.common.machine.icecream;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** Deterministic interlock checks. Actual registered tools and inventory transactions need a loaded GT world. */
public final class IceMechanicsCheck {

    private IceMechanicsCheck() {}

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static IceShop reload(IceShop s) {
        NBTTagCompound tag = new NBTTagCompound();
        s.save(tag, true);
        IceShop copy = new IceShop();
        copy.load(tag);
        return copy;
    }

    private static final Random RNG = new Random(83);
    private static final BooleanSupplier NEVER_CHARGE = () -> {
        throw new AssertionError("charged a tool without a valid repair");
    };

    /** Drive the actual server transition with a rejected payment, one accepted payment, then a replay. */
    private static void tool(IceShop s, int action, int part) {
        IceMechanics m = s.mechanics;
        int before = m.fault();
        boolean jammed = s.order.jammed;
        check(IcePanel.toolAction(before, jammed, part) == action, "wrong model target for step " + before);
        check(!m.act(s, action), "free button bypass " + action);
        check(!m.operateTool(s, action, -1, NEVER_CHARGE), "unknown component");
        check(!m.operateTool(s, action + 1, part, NEVER_CHARGE), "wrong operation");
        check(!m.operateTool(s, action, part, () -> false), "insufficient charge");
        check(m.fault() == before && jammed == s.order.jammed, "failed payment advanced a repair");
        AtomicInteger remaining = new AtomicInteger(1);
        check(m.operateTool(s, action, part, () -> remaining.getAndDecrement() > 0), "tool refused " + action);
        check(remaining.get() == 0, "tool must be spent once");
        check(!m.operateTool(s, action, part, NEVER_CHARGE), "replayed tool " + action);
    }

    private static void fieldOnly(IceShop s) {
        for (int part = 0; part < IceShop.NODES; part++) {
            check(IcePanel.toolAction(s.mechanics.fault(), false, part) == -1, "field repair offered in model");
            check(!s.mechanics.operateTool(s, -1, part, NEVER_CHARGE), "accepted missing tool action");
            check(!s.mechanics.operateTool(s, 153, part, NEVER_CHARGE), "replaced a part remotely");
        }
    }

    private static void hotbar() {
        InventoryPlayer inventory = new InventoryPlayer(null);
        inventory.currentItem = 1;
        ItemStack source = new ItemStack(new Item(), 2, 5);
        source.setTagCompound(new NBTTagCompound());
        source.getTagCompound().setInteger("charge", 500);
        ItemStack expected = source.copy();
        ItemStack held = source.copy();
        inventory.setInventorySlotContents(1, held);
        inventory.setInventorySlotContents(8, source);
        inventory.setInventorySlotContents(9, source.copy());
        Predicate<ItemStack> reject = stack -> {
            throw new AssertionError("accepted stale or out-of-range hotbar source");
        };
        for (int slot : new int[] { -1, 0, 9, 36 }) {
            check(!IceMechanics.spendSlot(inventory, slot, expected, reject), "not a populated hotbar slot");
        }
        inventory.setItemStack(held.copy());
        check(!IceMechanics.spendSlot(inventory, 8, expected, reject), "cursor occupied");
        inventory.setItemStack(null);
        check(!IceMechanics.spendSlot(inventory, 8, null, reject), "no drag snapshot");
        source.stackSize--;
        check(!IceMechanics.spendSlot(inventory, 8, expected, reject), "changed count");
        source.stackSize++;
        source.setItemDamage(6);
        check(!IceMechanics.spendSlot(inventory, 8, expected, reject), "changed damage");
        source.setItemDamage(5);
        source.getTagCompound().setInteger("charge", 300);
        check(!IceMechanics.spendSlot(inventory, 8, expected, reject), "changed NBT");
        source.getTagCompound().setInteger("charge", 500);
        check(!IceMechanics.spendSlot(inventory, 8, expected, stack -> {
            stack.getTagCompound().setInteger("charge", 0);
            return false;
        }), "unpaid repair");
        check(ItemStack.areItemStacksEqual(source, expected), "failed use damaged a real stack");
        Predicate<ItemStack> consume = stack -> --stack.stackSize >= 0;
        check(IceMechanics.spendSlot(inventory, 8, expected, consume), "first use");
        check(inventory.getStackInSlot(8).stackSize == 1, "spent more than one");
        check(!IceMechanics.spendSlot(inventory, 8, expected, reject), "replayed snapshot");
        check(IceMechanics.spendSlot(inventory, 8, inventory.getStackInSlot(8).copy(), consume), "last use");
        check(inventory.getStackInSlot(8) == null, "empty tool left behind");
        check(inventory.currentItem == 1 && inventory.getCurrentItem() == held
            && ItemStack.areItemStacksEqual(held, expected), "selected tool was disturbed");
    }

    private static void inspection() {
        for (int roll = 0; roll < 100; roll++) {
            final int result = roll;
            Random fixed = new Random(0) {

                @Override
                public int nextInt(int bound) {
                    return result % bound;
                }
            };
            IceShop s = new IceShop();
            s.mechanics.tick(s, 17, fixed);
            s.opened = true;
            int expected = roll < 40 ? 2 + roll % 5 : 1;
            check(s.mechanics.dailyPart == expected && s.evidence(8), "factory defect");
            check(!s.install(8, () -> true), "broken parts must be replaced first");
            s = reload(s);
            s.mechanics.tick(s, 21, RNG);
            check(s.mechanics.dailyPart == expected, "moving across days rerolled a part");
            if (expected == 1) tool(s, 161, 8);
            else {
                fieldOnly(s);
                s.mechanics.dailyPart = 0; // Simulate successful field replacement before the next daily roll.
            }
            s.mechanics.tick(s, 21, fixed);
            check(!s.mechanics.blocked(), "repeated inspection within one day");
            s.mechanics.tick(s, 22, fixed);
            check(s.mechanics.dailyPart == (roll < 65 ? expected : 0), "daily threshold");
        }
    }

    private static IceShop shop(int level) {
        IceShop s = new IceShop();
        s.opened = true;
        s.upgrades = ((1L << level) - 1) << 8 | (1L << 24);
        s.order.day(s, 1, RNG);
        s.mechanics.tick(s, 1, RNG);
        return s;
    }

    private static void batch(IceShop s) {
        IceOrder.Batch b = s.order.quote(s, new int[] { 32590 }, 1);
        check(s.order.open(s, b, cost -> cost == 2), "paid order");
        for (int t = 0; t < IceOrder.DURATION; t++) {
            s.mechanics.tick(s, 1, RNG);
            if (s.mechanics.blocked()) return;
            s.order.step(s);
        }
        check(s.order.ready(), "expected completion");
        s.order.delivered(s, false);
    }

    private static void chilling() {
        IceShop s = shop(1);
        check(s.evidence(9) && s.mechanics.act(s, 150), "warm restart");
        for (int i = 0; i < 59; i++) s.mechanics.tick(s, 1, RNG);
        check(s.mechanics.blocked(), "premature chill");
        s = reload(s);
        s.mechanics.tick(s, 1, RNG);
        check(!s.mechanics.blocked(), "chill did not resume");
        for (int level = 2; level <= 4; level++) {
            s = shop(level);
            for (int i = 1; i < 120; i++) s.mechanics.tick(s, 1, RNG);
            check(s.mechanics.blocked() && s.evidence(8 + level), "empty vat and frost");
            if (level == 2) {
                check(!s.mechanics.act(s, 152), "defrost while running");
                check(!s.mechanics.operateTool(s, 153, 11, NEVER_CHARGE), "premature drain");
                check(s.mechanics.act(s, 151) && s.mechanics.act(s, 152), "defrost");
                check(!s.mechanics.operateTool(s, 153, 12, NEVER_CHARGE), "drained the wrong chamber");
                tool(s, 153, 11);
                check(s.mechanics.fault() == 12, "scraper still needs a mallet");
                IceShop unstuck = reload(s);
                tool(unstuck, 160, 10);
                check(!unstuck.mechanics.blocked() && unstuck.order.task() == IceOrder.WASH, "clean after mallet");
                check(s.mechanics.act(s, 156) && !s.mechanics.act(s, 156), "empty gearbox damage");
                check(!s.order.blocked() && !s.order.busy(), "empty vat cannot be scrapped");
            } else {
                tool(s, 150 + level, 11);
                check(!s.mechanics.blocked(), "drain or close valve");
            }
        }
    }

    private static void damage() {
        IceShop s = shop(2);
        for (int i = 0; i < 3; i++) batch(s);
        check(s.mechanics.fault() == 9 && s.order.progress == 250, "under-load frost");
        check(s.mechanics.act(s, 156) && s.mechanics.fault() == 19 && s.order.busy(), "recoverable gear damage");
        s = reload(s);
        check(s.install(10, () -> true) && s.mechanics.fault() == 19, "retrofit cannot repair broken gears");
        check(s.mechanics.act(s, 156) && !s.order.busy() && s.order.task() == IceOrder.WASH, "metal in mix");
        check(!s.mechanics.act(s, 156), "empty repeat must not scrap again");
        check(s.mechanics.act(s, 151) && s.mechanics.act(s, 152), "stop and defrost");
        s = reload(s);
        int[] panel = new int[IcePanel.SIZE];
        s.mechanics.panel(panel, IcePanel.MECHANICS);
        check(panel[IcePanel.FROZEN_GEAR] == 1 && panel[IcePanel.FAULT] == 11, "hidden broken gear after thaw");
        tool(s, 153, 11);
        check(s.mechanics.fault() == 20, "gear replacement needed");
        fieldOnly(s);
        s.mechanics.panel(panel, IcePanel.MECHANICS);
        s.order.panel(panel, IcePanel.ORDERS);
        check(panel[60] == 1 && panel[40] == 0 && panel[41] == 2, "charged once, no delivery");

        s = shop(5);
        batch(s);
        check(s.mechanics.act(s, 156) && s.mechanics.fault() == 22, "damaged sensor");
        check(s.mechanics.act(s, 151), "stop before rewiring");
        check(!s.mechanics.operateTool(s, 153, 11, NEVER_CHARGE), "drained the vat instead of the probe");
        tool(s, 153, 12);
        check(s.mechanics.fault() == 24, "rewire needed");
        fieldOnly(s);
        check(s.install(13, () -> true) && s.mechanics.fault() == 24, "retrofit bypassed probe repair");
        s.upgrades |= 1L << 16;
        s.order.clean(s);
        check(s.order.contaminated() && s.mechanics.act(s, 156) && !s.order.busy(), "rinse required");
    }

    private static void tapeAndAutomation() {
        IceShop s = new IceShop();
        s.mechanics.dailyPart = 1;
        s.order.jammed = true;
        tool(s, 162, 0);
        check(!s.order.jammed && s.mechanics.dailyPart == 1, "coin slot tape applied to the motor");
        s.order.jammed = true;
        tool(s, 161, 8);
        check(s.order.jammed && s.mechanics.dailyPart == 0, "motor tape applied to the coin slot");
        tool(s, 162, 0);

        // Resume the persisted calibration step immediately after a field rewire.
        NBTTagCompound afterRewire = new NBTTagCompound();
        afterRewire.setInteger("Step", 25);
        s.mechanics.load(afterRewire);
        tool(s, 157, 12);
        check(!s.mechanics.blocked(), "calibration after rewiring");

        for (int level = 2; level <= 4; level++) {
            IceShop upgraded = shop(level);
            for (int i = 1; i < 120; i++) upgraded.mechanics.tick(upgraded, 1, RNG);
            check(upgraded.install(8 + level, () -> true), "failed upgrade during a normal interlock");
            check(!upgraded.mechanics.blocked(), "installed automation did not clear the ordinary interlock");
            check(!upgraded.mechanics.operateTool(upgraded, 153, 11, NEVER_CHARGE), "stale drain after upgrade");
            check(!upgraded.mechanics.operateTool(upgraded, 154, 11, NEVER_CHARGE), "stale valve after upgrade");
        }
    }

    public static void run() {
        hotbar();
        inspection();
        chilling();
        damage();
        tapeAndAutomation();
        for (int level = 5; level <= 8; level++) {
            IceShop s = shop(level);
            batch(s);
            if (level >= 6) batch(s);
            check(s.mechanics.fault() == 10 + level, "wrong high-load interlock");
            if (level < 8) check(s.evidence(8 + level), "missing incident");
            int action = new int[] { 157, 155, 154, 159 }[level - 5];
            if (level == 5) tool(s, action, 12);
            else if (level == 7) tool(s, action, 15);
            else check(s.mechanics.act(s, action), "electrical recovery");
            check(!s.mechanics.blocked(), "manual recovery");
            check(!s.mechanics.act(s, action), "replayed action");
        }
        IceShop s = shop(8);
        s.upgrades = IceShop.ALL;
        for (int tick = 0; tick < 48000; tick++) s.mechanics.tick(s, 1 + tick / 24000, RNG);
        check(!s.mechanics.blocked(), "graduated shop must stay open");
    }
}
