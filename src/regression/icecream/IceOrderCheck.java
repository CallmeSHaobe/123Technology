package com.newmaa.othtech.common.machine.icecream;

import static com.newmaa.othtech.common.machine.icecream.IceOrder.*;

import java.util.Arrays;
import java.util.Random;

import net.minecraft.nbt.NBTTagCompound;

/** Deterministic order, hygiene, shift and till regressions. No GT registries or world required. */
public final class IceOrderCheck {

    private static final int SAFE = 32590;
    private static final int HAZARD = 32656;

    private IceOrderCheck() {}

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static IceShop shop(int finance, int food, int production) {
        IceShop s = new IceShop();
        s.upgrades = (1L << finance) - 1 | ((1L << food) - 1) << 16 | ((1L << production) - 1) << 24;
        s.order.day(s, 1, new Random(1));
        return s;
    }

    private static IceShop move(IceShop s) {
        NBTTagCompound nbt = new NBTTagCompound();
        s.save(nbt, true);
        IceShop rebuilt = new IceShop();
        rebuilt.load(nbt);
        return rebuilt;
    }

    private static int[] view(IceShop s) {
        int[] data = new int[IcePanel.SIZE];
        s.order.panel(data, IcePanel.ORDERS);
        return data;
    }

    private static void pay(IceShop s, int... codes) {
        IceOrder o = s.order;
        Batch b = o.quote(s, codes, codes.length);
        check(o.open(s, b, amount -> amount == codes.length * o.price(s)), "purchase");
        check(!o.open(s, b, amount -> {
            throw new AssertionError("duplicate order debited");
        }), "second purchase while busy");
    }

    private static void make(IceShop s) {
        int ticks = 0;
        while (!s.order.blocked() && !s.order.ready() && ticks++ < DURATION) s.order.step(s);
        check(s.order.progress == DURATION, "completed production");
    }

    private static void act(IceShop s, int action) {
        int task = s.order.task();
        check(task == action && s.order.act(s, action, 0), "expected task " + action + ", got " + task);
    }

    private static void finish(IceShop s) {
        check(s.order.ready(), "dispatch permitted");
        s.order.delivered(s, false);
        int[] done = view(s);
        s.order.delivered(s, false);
        check(!s.order.busy() && Arrays.equals(done, view(s)), "idempotent delivery");
    }

    /** Walk the entire pool once, failing on any unexpected draw, including a reroll after a move. */
    private static final class PoolRandom extends Random {

        private int next;

        @Override
        public int nextInt(int bound) {
            check(bound == 119 && next < bound, "unexpected draw " + next + " from " + bound);
            return next++;
        }
    }

    private static void allFlavors() {
        check(GT_FLAVORS == 104 && SHOP_FLAVORS == 15 && FLAVORS == 119, "pool sizes");
        int[] all = roll(119, new PoolRandom());
        int[] bad = { 32589, 32592, 32631, 32643, 32649, 32654, 32656, 32658, 32672, 32675, 32679, 32683 };
        for (int i = 0; i < all.length; i++) {
            int code = i < 104 ? 32589 + i : 65536 + i - 104;
            check(all[i] == code && flavorCode(i) == code && flavorIndex(code) == i, "flavor mapping " + i);
            check(hazardous(code) == (Arrays.binarySearch(bad, code) >= 0), "hazard " + code);
        }
        int[] safe = Arrays.stream(all).filter(code -> Arrays.binarySearch(bad, code) < 0).toArray();
        check(safe.length == 107, "only the original 12 flavors are hazardous");
        for (int food = 0; food <= 8; food++) {
            for (int finance = 0; finance <= 8; finance++) {
                IceShop s = shop(finance, food, 8);
                Batch b = s.order.quote(s, all, all.length);
                check(Arrays.equals(b.flavors, food == 4 ? safe : all), "QC pool");
                check(b.refund == (food == 4 && finance > 0 ? b.price * 12 : 0), "QC refund");
                check(s.incidents == 0, "preview must not discover incidents");
            }
        }
        mixedOrder(all, safe);
        IceShop s = shop(1, 4, 1);
        pay(s, HAZARD, HAZARD);
        make(s);
        check(s.order.batch.refund == 4 && s.evidence(20), "entire order rejected");
        finish(s);
        check(!s.order.blocked() && !s.evidence(25) && !s.evidence(1), "no fictitious window or receipt");
    }

    /** Pre-expansion saves have raw GT metadata and no version marker. Read both kinds of durable draw directly. */
    private static void legacyOrder() {
        int[] gt = new int[104];
        for (int i = 0; i < gt.length; i++) gt[i] = 32589 + i;
        NBTTagCompound order = new NBTTagCompound();
        NBTTagCompound ticket = new NBTTagCompound();
        ticket.setIntArray("Draw", gt.clone());
        ticket.setInteger("Ticks", DURATION - 1);
        ticket.setInteger("Production", 8);
        order.setTag("Ticket", ticket);
        IceShop s = shop(0, 0, 8);
        s.order.load(order);
        s = move(s);
        check(s.order.progress == 499 && s.order.batch.reserve == 208, "legacy paid order");
        s.order.step(s);
        check(Arrays.equals(s.order.batch.flavors, gt), "legacy ticket remapped");
        finish(s);

        NBTTagCompound blocked = new NBTTagCompound();
        blocked.setIntArray("Candidate", gt.clone());
        s.order.load(blocked);
        PoolRandom rng = new PoolRandom();
        rng.next = 104;
        int[] extended = move(s).order.candidate(119, rng);
        check(Arrays.equals(Arrays.copyOf(extended, 104), gt), "legacy candidate redrawn");
        for (int i = 104; i < 119; i++) check(extended[i] == 65536 + i - 104, "new suffix " + i);
    }

    private static void mixedOrder(int[] all, int[] safe) {
        IceShop s = shop(1, 4, 8);
        PoolRandom rng = new PoolRandom();
        int[] prefix = s.order.candidate(105, rng);
        check(prefix[103] == 32692 && prefix[104] == 65536, "mixed candidate");
        prefix[104] = SAFE;
        s = move(s);
        check(Arrays.equals(s.order.candidate(105, rng), Arrays.copyOf(all, 105)), "candidate alias or reload");
        int[] expanded = s.order.candidate(119, rng);
        check(Arrays.equals(expanded, all) && rng.next == 119, "pool expansion must draw only the suffix");
        Batch quote = s.order.quote(s, expanded, 119);
        check(!s.order.open(s, quote, coins -> false), "unfunded mixed batch accepted");
        s = move(s);
        check(Arrays.equals(s.order.candidate(108, rng), Arrays.copyOf(all, 108)), "narrow prefix rerolled");
        pay(s, s.order.candidate(119, rng));
        for (int tick = 0; tick < 237; tick++) s.order.step(s);
        s = move(s);
        check(s.order.progress == 237 && s.order.batch.reserve == 238, "mixed order lost prepayment or progress");
        NBTTagCompound saved = new NBTTagCompound();
        s.order.save(saved);
        check(saved.getIntArray("Candidate").length == 0, "paid candidate reused");
        check(Arrays.equals(saved.getCompoundTag("Ticket").getIntArray("Draw"), all), "mixed ticket changed");
        make(s);
        s = move(s);
        check(Arrays.equals(s.order.batch.flavors, safe) && s.order.batch.refund == 24, "mixed QC and refund");
        finish(s);
        check(view(s)[IcePanel.SOLD] == 107 && view(s)[IcePanel.CHARGED] == 214, "mixed settlement");
    }

    private static void quotaAndRefund() {
        IceShop s = shop(0, 0, 0);
        IceOrder o = s.order;
        o.day(s, 2, new Random() {

            @Override
            public int nextInt(int bound) {
                return 0;
            }
        });
        pay(s, SAFE);
        make(s);
        finish(s);
        Batch b = o.quote(s, new int[] { SAFE }, 1);
        int[] till = { 0 };
        for (int i = 1; i <= 3; i++) {
            check(!o.open(s, b, coins -> (till[0] += coins) > 0), "over quota");
            check(till[0] == 2 * i && o.jammed && s.evidence(0) && s.evidence(24), "swallow once");
            check(!o.open(s, b, coins -> {
                throw new AssertionError("charged while jammed");
            }), "jammed");
            check(o.tape() && !o.tape(), "single tape repair");
        }
        check(s.install(0, () -> true), "cash on delivery");
        check(!o.open(s, o.quote(s, new int[] { SAFE }, 1), coins -> false) && o.jammed, "free rejection");
        check(s.install(24, () -> true) && !o.jammed, "lift quota");

        s = shop(0, 0, 1);
        pay(s, SAFE, 65550);
        check(s.order.act(s, CANCEL, 0), "refund requested");
        s = move(s);
        act(s, REFUND);
        check(s.order.batch.refund == 4 && s.order.batch.flavors.length == 0, "cancel refunds full amount");
        finish(move(s));
    }

    private static void relocation() {
        IceShop s = shop(2, 0, 1);
        pay(s, SAFE, SAFE);
        for (int i = 0; i < 499; i++) s.order.step(s);
        check(!s.evidence(25) && !s.evidence(2), "no premature incident credit");
        s = move(s);
        check(s.order.progress == 499 && s.order.batch.reserve == 4, "499/500 move");
        s.order.step(s);
        check(s.evidence(25) && !s.evidence(2), "duplicate window, not yet handed over");
        s = move(s);
        act(s, RESTORE_WINDOW);
        check(!s.order.act(s, RESTORE_WINDOW, 0), "old window click");
        finish(s);
        check(s.evidence(2) && view(s)[IcePanel.SOLD] == 2, "missing receipt after dispatch");
        act(s, REPRINT);
        s = move(s);
        check(!s.order.busy() && !s.order.blocked() && view(s)[IcePanel.SOLD] == 2, "completed order");
    }

    private static void till() {
        IceShop s = shop(6, 4, 5);
        pay(s, SAFE, SAFE, SAFE, SAFE);
        make(s);
        check(s.order.act(s, VERIFY, 8), "first verification");
        finish(s);
        check(view(s)[IcePanel.VOUCHERS] == 1, "one earned coupon");
        pay(s, SAFE, HAZARD, SAFE, SAFE, SAFE);
        check(view(s)[IcePanel.LOST] == 0, "do not leak quality results");
        make(s);
        check(!s.order.act(s, VERIFY, 8) && s.order.blocked(), "wrong verification");
        s = move(s);
        check(s.order.batch.reserve == 10 && s.order.batch.used == 1, "held payment");
        check(s.order.act(s, VERIFY, 7) && !s.order.act(s, VERIFY, 7), "one valid verification");
        check(s.order.batch.refund == 3 && s.order.batch.flavors.length == 4, "refund and output");
        finish(s);
        check(view(s)[IcePanel.VOUCHERS] == 1 && view(s)[IcePanel.CHARGED] == 7, "voucher accounting");
        pay(s, SAFE, SAFE);
        s.order.scrap(s);
        check(view(s)[IcePanel.VOUCHERS] == 1 && view(s)[IcePanel.CHARGED] == 4, "scrap forfeits cash only");
        check(!move(s).order.busy(), "no reclaimed inventory after accident");

        s = shop(5, 4, 5);
        pay(s, SAFE, SAFE, SAFE, SAFE, SAFE, SAFE, SAFE, SAFE);
        make(s);
        finish(s);
        pay(s, SAFE, HAZARD);
        make(s);
        check(!s.evidence(5), "one passed cup does not trigger a coupon limit");
        finish(s);
        check(s.order.act(s, TOGGLE_VOUCHERS, 0), "stop coupons");
        pay(s, SAFE, SAFE, SAFE);
        make(s);
        finish(s);
        check(s.order.act(s, TOGGLE_VOUCHERS, 0), "resume coupons");
        pay(s, SAFE, SAFE);
        make(s);
        check(s.evidence(5) && s.order.batch.used == 1, "coupon limit");
    }

    private static void receipts() {
        IceShop s = shop(1, 4, 5);
        pay(s, SAFE);
        make(s);
        finish(s);
        check(s.evidence(1), "signed receipt required");
        act(s, ACCEPT);

        s = shop(3, 4, 5);
        pay(s, SAFE, SAFE);
        make(s);
        finish(s);
        s.order.day(s, 2, new Random(2));
        act(s, CLOSE_LEFT);
        s = move(s);
        check(s.evidence(3), "close windows independently");
        act(s, CLOSE_RIGHT);
        check(s.install(3, () -> true), "consolidate books");
        pay(s, SAFE, SAFE, SAFE);
        make(s);
        finish(s);
        s.order.day(s, 3, new Random(3));
        check(!s.order.blocked(), "old balancing prompt removed");
        pay(s, SAFE);
        make(s);
        finish(s);
        check(s.evidence(4) && view(s)[IcePanel.UNCLAIMED] == 1, "fractional voucher progress crosses days");
        s.order.day(s, 4, new Random(4));
        check(!s.order.act(s, CLAIM_VOUCHERS, 0), "unclaimed voucher expired");
        pay(s, SAFE, SAFE, SAFE, SAFE);
        make(s);
        finish(s);
        check(s.order.act(s, CLAIM_VOUCHERS, 0) && !s.order.act(s, CLAIM_VOUCHERS, 0), "claim once");
        s.order.day(s, 5, new Random(5));
        pay(s, SAFE, SAFE);
        make(s);
        check(s.order.batch.refund == 1, "claimed coupon carried over");
        finish(s);

        s = shop(7, 4, 5);
        for (int i = 1; i <= 8; i++) {
            pay(s, SAFE);
            make(s);
            finish(s);
            check(view(s)[IcePanel.INVOICES] == i, "printer fills by receipt");
        }
        check(s.evidence(7), "printer full");
        act(s, EMPTY_PRINTER);
        pay(s, SAFE, SAFE);
        check(s.install(7, () -> true), "price change during production");
        s = move(s);
        check(s.order.batch.price == 2 && s.order.price(s) == 1, "only the next batch gets the new price");
        make(s);
        finish(s);
        check(view(s)[IcePanel.INVOICES] == 0, "no printer after paperless contract");
    }

    private static void capacity() {
        IceShop s = shop(4, 4, 5);
        Random rng = new Random(17);
        int[] expected = s.order.candidate(16, rng).clone();
        check(Arrays.equals(s.order.candidate(3, rng), Arrays.copyOf(expected, 3)), "narrower prefix");
        s = move(s);
        check(s.order.candidateSize() == 16, "blocked prefix length changed on reload");
        check(Arrays.equals(expected, s.order.candidate(16, rng)), "reload cannot reroll blocked flavors");
        int[] expanded = s.order.candidate(24, rng);
        check(Arrays.equals(expected, Arrays.copyOf(expanded, 16)), "larger prefix");
        Batch b = s.order.quote(s, expanded, 4);
        check(!s.order.open(s, b, amount -> false), "rejected debit");
        check(Arrays.equals(expected, s.order.candidate(16, rng)), "failed purchase cannot reroll");
        check(s.order.open(s, b, amount -> amount == 8), "fitting prefix");
        check(s.order.candidateSize() == 0, "successful sale kept the old draw");
        check(!Arrays.equals(expected, s.order.candidate(16, rng)), "subsequent draw is independent");
    }

    private static void safety() {
        for (int food = 0; food < 4; food++) {
            IceShop s = shop(0, food, 5);
            s.order.clean(s);
            if (food == 0) act(s, WASH);
            if (food == 1) act(s, RINSE);
            pay(s, SAFE);
            make(s);
            if (food == 2) act(s, SAMPLE);
            if (food == 3) act(s, RETURN_SAMPLE);
            check(s.evidence(16 + food), "hygiene incident");
            finish(s);
        }
        for (int food = 5; food <= 8; food++) {
            IceShop s = shop(0, food, 5);
            pay(s, HAZARD, HAZARD);
            make(s);
            if (food == 5) {
                act(s, RISK_NOTICE);
                s = move(s);
                act(s, RISK_NOTICE);
            }
            if (food == 6) act(s, COUNTERSIGN);
            if (food == 7) act(s, RELABEL);
            if (food == 8) act(s, FIRST_ITEM);
            check(s.order.batch.flavors.length == 2, "registered flavors pass");
            finish(s);
        }
        IceShop s = shop(0, 1, 5);
        pay(s, SAFE);
        s.order.clean(s);
        check(s.order.contaminated(), "unsafe agitation");
        s.order.scrap(s);
        check(!s.order.contaminated() && !s.order.busy() && s.evidence(17), "scrap keeps incident");
        act(s, RINSE);
    }

    private static void handover() {
        for (int prod = 2; prod <= 4; prod++) {
            IceShop s = shop(0, 4, prod);
            for (int n = 0; n < 2; n++) {
                if (prod == 2) pay(s, SAFE, SAFE);
                else pay(s, SAFE, SAFE, SAFE, SAFE, SAFE);
                make(s);
                if (prod == 2) {
                    check(s.order.left == 2 * n + 1 && s.order.right == 2 * n + 2, "shared ticket sequence");
                }
                act(s, UNIFY_NUMBER + prod - 2);
                finish(s);
                check(s.evidence(24 + prod), "per-ticket incident");
            }
        }
        for (int prod = 5; prod <= 8; prod++) {
            IceShop s = shop(0, 4, prod);
            pay(s, SAFE);
            for (int i = 0; i < 100; i++) s.order.step(s);
            s.order.day(s, 2, new Random(2));
            check(s.order.progress == 100, "shift retains progress");
            if (prod == 5) act(s, RESUME_SHIFT);
            if (prod == 7) act(s, SIGN_IN);
            if (prod == 8) act(s, SHIFT_BOOKS);
            make(s);
            s.order.delivered(s, true);
            if (prod == 6) act(s, CLOSE_SHIFT);
            check(!s.order.blocked() && view(s)[IcePanel.SOLD] == 0 && view(s)[IcePanel.YESTERDAY] == 1, "old sale");
        }
    }

    private static void olderTicket() {
        for (boolean offline : new boolean[] { true, false }) {
            IceShop s = shop(8, 4, 6);
            pay(s, SAFE, SAFE, SAFE);
            if (!offline) s.order.day(s, 2, new Random(2));
            s.order.day(s, 3, new Random(3));
            s = move(s);
            make(s);
            finish(s);
            check(view(s)[IcePanel.SOLD] == 0 && view(s)[IcePanel.YESTERDAY] == 0, "old ticket inflated sales");
            pay(s, SAFE);
            make(s);
            finish(s);
            Batch extra = s.order.quote(s, new int[] { SAFE }, 1);
            check(!s.order.open(s, extra, amount -> true), "old sale bypassed authorization");
            act(s, AUTHORIZE);
        }
    }

    private static void midnightWindow() {
        IceShop s = shop(0, 4, 1);
        pay(s, SAFE, SAFE);
        make(s);
        check(s.order.task() == RESTORE_WINDOW, "two windows claiming ticket 001");
        s.order.day(s, 2, new Random(2));
        s = move(s);
        int[] panel = view(s);
        check(panel[IcePanel.LEFT] == 1 && panel[IcePanel.RIGHT] == 1, "old order still visible at midnight");
        check(s.order.displayLeft() == 1 && s.order.right == 1, "shopfront still shows both numbers");
        act(s, RESTORE_WINDOW);
        s = move(s);
        check(s.order.left == 1 && s.order.right == 1, "released but not delivered");
        finish(s);
        check(s.order.left == 0 && s.order.right == 0, "numbers cleared after dispatch");
        pay(s, SAFE, SAFE);
        make(s);
        check(s.order.left == 1 && s.order.right == 1, "new day starts with 001");
        act(s, RESTORE_WINDOW);
        finish(s);
    }

    private static void notices() {
        IceShop s = shop(0, 6, 5);
        pay(s, SAFE);
        check(!s.order.needsNotice() && !s.order.markAttended(), "no warning needed for safe flavors");
        make(s);
        finish(s);
        pay(s, SAFE, HAZARD);
        for (int i = 0; i < 499; i++) s.order.step(s);
        check(s.order.needsNotice() && s.order.markAttended(), "notify payer before final tick");
        s = move(s);
        check(!s.order.needsNotice() && !s.order.markAttended(), "notification cannot be repeated");
        s.order.step(s);
        check(!s.evidence(22), "reachable payer does not cause a missing-recipient incident");
        finish(s);
        pay(s, HAZARD);
        make(s);
        check(!s.order.markAttended() && s.evidence(22), "late receipt cannot bypass countersignature");
        act(s, COUNTERSIGN);
        finish(s);
    }

    private static void expectInvalid(Runnable operation) {
        try {
            operation.run();
            throw new AssertionError("invalid flavor input accepted");
        } catch (IllegalArgumentException expected) {
            // Rejected before a draw or debit.
        }
    }

    private static void malformedData() {
        for (int finance = 0; finance <= 1; finance++) {
            IceShop store = shop(finance, 4, 1);
            pay(store, SAFE);
            if (finance == 0) make(store);
            NBTTagCompound saved = new NBTTagCompound();
            store.order.save(saved);
            saved.setInteger("Tasks", 1 << (REFUND - RESUME_SHIFT));
            store.order.load(saved);
            check(!store.order.blocked() && !store.order.act(store, REFUND, 0), "invalid refund prompt");
            make(store);
            check(store.order.batch.refund == 0 && store.order.batch.flavors.length == 1, "original sale lost");
            finish(store);
        }
        IceShop s = shop(0, 4, 1);
        for (int index : new int[] { Integer.MIN_VALUE, -1, 119, Integer.MAX_VALUE }) {
            expectInvalid(() -> flavorCode(index));
        }
        expectInvalid(() -> s.order.quote(s, null, 1));
        expectInvalid(() -> s.order.quote(s, new int[] { SAFE }, 2));
        expectInvalid(() -> s.order.candidate(257, new PoolRandom()));
        expectInvalid(() -> roll(0, new PoolRandom()));
        pay(s, SAFE, SAFE);
        make(s);
        NBTTagCompound tag = new NBTTagCompound();
        s.order.save(tag);
        NBTTagCompound ticket = tag.getCompoundTag("Ticket");
        for (int code : new int[] { Integer.MIN_VALUE, -1, 0, 32588, 32693, 32694, 32767, 65535, 65551,
            Integer.MAX_VALUE }) {
            check(flavorIndex(code) == -1, "unexpected flavor code " + code);
            int[] bad = { SAFE, code };
            expectInvalid(() -> s.order.quote(s, bad, 2));
            tag.setIntArray("Candidate", bad);
            ticket.setIntArray("Draw", bad);
            s.order.load(tag);
            check(!s.order.busy() && !s.order.blocked(), "bad ticket permits output " + code);
            PoolRandom rng = new PoolRandom();
            check(s.order.candidate(2, rng)[0] == 32589 && rng.next == 2, "bad prefix retained " + code);
        }
        ticket.setIntArray("Draw", new int[] { SAFE, SAFE });
        ticket.setInteger("Ticks", DURATION + 1);
        s.order.load(tag);
        check(!s.order.busy(), "no infinite order after invalid progress");
        tag.setString("Candidate", "invalid");
        ticket.setInteger("Draw", 1);
        s.order.load(tag);
        tag.setBoolean("Ticket", false);
        s.order.load(tag);
        check(!s.order.busy() && !s.order.blocked(), "wrong NBT types");
    }

    private static void graduation() {
        IceShop s = shop(8, 8, 8);
        pay(s, SAFE);
        make(s);
        act(s, FIRST_ITEM);
        finish(s);
        Batch extra = s.order.quote(s, new int[] { SAFE }, 1);
        check(!s.order.open(s, extra, amount -> true), "only the first order is exempt with no history");
        act(s, AUTHORIZE);
        s.order.day(s, 2, new Random(2));
        act(s, SHIFT_BOOKS);
        Batch b = s.order.quote(s, new int[] { SAFE, SAFE }, 2);
        check(!s.order.open(s, b, amount -> {
            throw new AssertionError("premature debit");
        }), "yesterday's quantity exceeded");
        act(s, AUTHORIZE);
        s.upgrades = IceShop.ALL;
        for (int n = 0; n < 96; n++) {
            if (n % 48 == 0) s.order.day(s, 3 + n / 48, new Random(n));
            pay(s, roll(256, new Random(n)));
            make(s);
            check(s.order.batch.reserve == 256 && s.order.batch.refund == 0, "graduate price");
            finish(s);
            check(!s.order.blocked(), "no attendant");
        }
        check(view(s)[IcePanel.SOLD] == 12288 && view(s)[IcePanel.YESTERDAY] == 12288, "two complete business days");
    }

    public static void run() {
        allFlavors();
        legacyOrder();
        quotaAndRefund();
        relocation();
        till();
        receipts();
        capacity();
        safety();
        handover();
        olderTicket();
        midnightWindow();
        notices();
        malformedData();
        graduation();
    }
}
