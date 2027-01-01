package com.newmaa.othtech.common.machine.icecream;

import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.nbt.NBTTagCompound;

import com.newmaa.othtech.client.effects.IceServiceViewCheck;
import com.newmaa.othtech.client.effects.IceShopModelCheck;

/** Run with iceShopCheck. All accounting uses the same domain classes as the server controller. */
public final class IceShopCheck {

    private IceShopCheck() {}

    public static void main(String[] args) throws java.io.IOException {
        IceResourcesCheck.run();
        IceShopModelCheck.run();
        IceServiceViewCheck.run();
        IceServiceGuideCheck.run();
        inspections();
        progress();
        moving();
        nightShift();
        IceOrderCheck.run();
        IceMechanicsCheck.run();
        System.out.println("Ice shop verified: ledger, 36 retrofits, relocation, 48,000 production ticks, sales, repairs");
    }

    private static void check(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }

    private static IceShop reload(IceShop original, boolean moving) {
        NBTTagCompound tag = new NBTTagCompound();
        original.save(tag, moving);
        IceShop copy = new IceShop();
        copy.load(tag);
        check(copy.revision != original.revision, "an old panel cannot operate the reloaded tile");
        return copy;
    }

    private static void inspections() {
        IceShop store = new IceShop();
        check(!store.commission(-1) && !store.commission(36) && !store.commission(2), "invalid or locked commission");
        store.upgrades = 3;
        AtomicInteger coins = new AtomicInteger(63);
        check(store.commission(2) && !store.commission(24), "only one commission");
        check(!store.collect(amount -> amount <= coins.get()), "partial debit");
        check(reload(store, true).pending == -1 && coins.get() == 63, "unpaid commission should not move");
        IceShop resumed = reload(store, false);
        check(resumed.pending == 2 && !resumed.evidence(2), "unload cancelled request");
        coins.incrementAndGet();
        check(resumed.collect(amount -> coins.addAndGet(-amount) == 0), "fee must be 64");
        check(!resumed.collect(amount -> { throw new AssertionError("double debit"); }), "request replay");
        IceShop moved = reload(resumed, true);
        check(moved.evidence(2) && !moved.has(2) && !moved.commission(2), "report must be retained, not installed");
        check(!moved.install(2, () -> false) && moved.upgrades == 3, "missing materials");
        check(moved.install(2, () -> true) && moved.has(2), "material handoff");
        check(!moved.install(2, () -> { throw new AssertionError("duplicate charge"); }), "double installation");
        check(store.pending == 2 && !store.evidence(2), "state crossed stores");
        store.record(2);
        check(store.paused && store.pending == -1 && store.reports == 0, "real incident cancels fee and holds coins");
    }

    private static void progress() {
        IceShop store = new IceShop();
        int sum = 0;
        for (int id = 0; id < 32; id++) {
            sum += IceShop.fee(id);
            if (store.evidence(id)) {
                check(!store.commission(id), "unnecessary inspection " + id);
            } else {
                check(store.commission(id), "commission " + id);
                check(store.collect(cost -> cost > 0), "report " + id);
            }
            check(store.install(id, () -> true), "install " + id);
            if (id == 16) check(!IceShop.prerequisite(store.upgrades, 32), "diagnosis after only 17");
            if (id == 17) {
                check(store.evidence(32) && !store.has(32), "manufacturer refusal");
                check(store.install(32, () -> true), "diagnostic PC");
                check(store.feedback(1) && store.install(33, () -> true), "service form");
                check(store.evidence(34) && store.install(34, () -> true), "ticket assigned to self");
                check(!store.feedback(0) && store.feedback(5) && !store.feedback(5), "callback once");
                check(!store.install(35, () -> true), "premature automation");
            }
        }
        check(sum == 3840 && store.level(3) == 8 && store.install(35, () -> true), "branch fees or final node");
        check(reload(store, true).graduated() && !new IceShop().graduated(), "graduation is per controller");
        IceShop production = new IceShop();
        production.upgrades = 255L << 24;
        check(1 << production.level(3) == 256 && !production.graduated(), "capacity needs only production");
    }

    private static void moving() {
        IceShop store = new IceShop();
        store.opened = store.issued = true;
        store.upgrades = 255L << 24;
        store.order.day(store, 2, new Random(1));
        int[] roll = IceOrder.roll(64, new Random(2));
        check(store.order.open(store, store.order.quote(store, roll, roll.length), coins -> coins == 128), "reserve");
        for (int i = 0; i < 499; i++) store.order.step(store);
        check(store.commission(0), "commission during sale");
        IceShop moved = reload(store, true);
        check(moved.opened && moved.issued && moved.pending < 0 && moved.order.progress == 499, "controller move");
        check(Arrays.equals(moved.order.batch.flavors, roll) && moved.order.batch.reserve == 128, "quote changed");
        moved.order.step(moved);
        check(moved.order.ready(), "one tick left");
        moved.order.delivered(moved, false);
        check(!reload(moved, true).order.busy(), "already delivered");
    }

    private static void nightShift() {
        IceShop store = new IceShop();
        store.opened = true;
        store.upgrades = IceShop.ALL;
        Random rng = new Random(5);
        int charged = 0, cups = 0;
        for (int tick = 1; tick <= 48000; tick++) {
            store.order.day(store, tick / 24000, rng);
            store.mechanics.tick(store, tick / 24000, rng);
            check(!store.mechanics.blocked() && !store.order.blocked(), "operator needed after graduation");
            if (!store.order.busy()) {
                IceOrder.Batch b = store.order.quote(store, store.order.candidate(256, rng), 256);
                check(store.order.open(store, b, price -> price == 256), "full order");
                charged += b.reserve - b.refund;
            }
            store.order.step(store);
            if (store.order.ready()) {
                cups += store.order.batch.flavors.length;
                store.order.delivered(store, true);
            }
        }
        check(cups == 24576 && charged == cups && !store.order.busy(), "96 orders at protocol price");
    }
}
