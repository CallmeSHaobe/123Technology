package com.newmaa.othtech.common.machine.bureau;

import java.io.InputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.util.StringTranslate;

/** In-memory districts. The GT endpoint is replaced, its accounting code is shared. */
public final class BureauCheck {

    private static final int CAP = BureauDistrict.LIMIT - 1;
    private static final int CAPACITY = BureauDistrict.capacity(BureauDistrict.MIN_TIER);
    private static final int BUDGET = BureauDistrict.BUDGET;
    private static final int[] WIDTHS = { 3, 5, 9, 17, 33, 65 };
    private static final int[] RATES = { 1_230, 4_920, 19_680, 78_720, 314_880, 1_259_520 };
    private final int[] grid = new int[9];
    private final BureauDistrict district = new BureauDistrict();

    private static void require(boolean condition, String why) {
        if (!condition) throw new AssertionError(why);
    }

    public static void main(String[] args) throws Exception {
        BureauCheck test = new BureauCheck();
        test.regulation();
        test.surplus();
        test.savedDistrict();
        test.accounting();
        test.inspection();
        test.notices();
        test.annexSizes();
        test.timing();
        for (int tier = 1; tier <= WIDTHS.length; tier++) {
            tierLedger(tier);
            filedDistrict(tier);
        }
        BureauStructureRegression.main(args);
        BureauEvidenceCheck.main(args);
        BureauOutputsCheck.main(args);
        bilingualLetters();
        System.out.println("Bureau checks passed: LV-LuV throughput, full tanks, filed districts and reload.");
    }

    private static void tierLedger(int tier) {
        int width = WIDTHS[tier - 1], rate = RATES[tier - 1];
        int[] cells = new int[width * width];
        int center = cells.length / 2;
        long capacity = (cells.length - 1L) * CAP;
        require(BureauDistrict.span(tier) == width && BureauDistrict.budget(tier) == rate, "tier curve " + tier);
        require(BureauDistrict.capacity(tier) == capacity, "tier capacity " + tier);
        BureauDistrict ledger = new BureauDistrict(tier);
        java.util.function.IntBinaryOperator index = (x, z) -> {
            int dx = x + 37, dz = z - 5;
            require(Math.abs(dx) <= width / 2 && Math.abs(dz) <= width / 2, "outside district");
            return center + dz * width + dx;
        };
        BureauDistrict.Reader read = (x, z) -> cells[index.applyAsInt(x, z)];
        BureauDistrict.Writer write = (x, z, delta) -> {
            int i = index.applyAsInt(x, z);
            cells[i] = Math.addExact(cells[i], delta);
            require(cells[i] >= 0, "overdrawn district");
        };
        cells[center] = 2 * rate;
        ledger.read(-37, 5, read);
        require(!ledger.regulate(write, n -> { throw new AssertionError("premature liquefaction"); }),
            "unexpected suspension");
        require(cells[center] == rate && ledger.read(-37, 5, read) == 2 * rate, "distribution rate " + tier);
        for (int room : new int[] { 0, rate / 2, rate }) {
            Arrays.fill(cells, CAP);
            cells[center] = rate + 1;
            ledger.read(-37, 5, read);
            boolean stopped = ledger.regulate(write, n -> {
                require(n == rate, "liquefaction rate " + tier);
                return room;
            });
            require(stopped == (room < rate) && ledger.lastSmog() == room, "tank status " + tier);
            require(cells[center] == rate + 1 - room && ledger.read(-37, 5, read) == capacity + rate + 1 - room,
                "lost refused pollution " + tier);
        }
        Arrays.fill(cells, Integer.MAX_VALUE);
        long max = (long) cells.length * Integer.MAX_VALUE;
        require(ledger.read(-37, 5, read) == max && ledger.clear(write) == max, "inspection overflow " + tier);
        require(Arrays.stream(cells).allMatch(n -> n == 0), "missed chunk " + tier);
    }

    private static void filedDistrict(int tier) {
        int swapped = tier == 6 ? 1 : 6;
        BureauCycle cycle = new BureauCycle();
        cycle.issue(Collections.singletonList(new BureauTarget(0, 64, 0, 1)), new Random(1), tier);
        NBTTagCompound saved = new NBTTagCompound();
        cycle.save(saved);
        cycle = new BureauCycle();
        cycle.load(saved);
        require(cycle.districtTier(swapped) == tier, "changed pending district");
        require(cycle.check(BureauNoticeText.id(cycle.noticeData()), t -> 0) == 0 && cycle.commit(true, 400_000),
            "failed review after swap");
        NBTTagCompound settled = new NBTTagCompound();
        cycle.save(settled);
        cycle = new BureauCycle();
        cycle.load(settled);
        require(cycle.districtTier(swapped) == tier, "changed settlement district");
        cycle.completeReview(true);
        require(cycle.districtTier(swapped) == swapped, "new floor ignored after review");
        cycle.save(settled);
        require(!settled.hasKey("ebFiledTier"), "stale filed tier");
        saved.removeTag("ebFiledTier");
        cycle.load(saved);
        require(cycle.active() && cycle.districtTier(6) == 1, "legacy case expanded");
        saved.setInteger("ebFiledTier", 7);
        cycle.load(saved);
        require(cycle.districtTier(6) == 1, "invalid tier expanded");
    }

    /** Use the actual Minecraft translation table. Only the signature date changes at year-end. */
    private static void bilingualLetters() throws Exception {
        String notice = "v2;20261231;7;1;1;42,24,64,7,1110,26,64,7,1110";
        String direct = "v2;20261231;7;0;0;43";
        String closed = "done;2026-12-31;7;1;1;2027-01-01";
        for (String locale : Arrays.asList("en_US", "zh_CN", "en_US")) {
            try (InputStream in = BureauCheck.class.getResourceAsStream("/assets/123technology/lang/" + locale + ".lang")) {
                require(in != null, "missing language " + locale);
                StringTranslate.replaceWith(StringTranslate.parseLangFile(in));
            }
            boolean letter = "en_US".equals(locale);
            String name = letter ? "OTHtechnology" : "铱锇钐科技生态环境管理办公室";
            require(name.equals(StatCollector.translateToLocal("ote.eb.paper.issuer")), "issuer " + locale);
            if (letter) {
                String signer = StatCollector.translateToLocal("ote.eb.paper.signer");
                String signature = StatCollector.translateToLocalFormatted("ote.eb.paper.signature", signer);
                require("/s/ NewMaa T. Shaobelvysky".equals(signature), "electronic signature");
            }
            String number = letter ? "ACD-2026-0007" : "九环督〔2026〕7号";
            for (int tier = 1; tier <= WIDTHS.length; tier++) {
                int width = WIDTHS[tier - 1];
                String area = width + "×" + width;
                String office = BureauNoticeText.office(tier);
                for (String data : Arrays.asList(notice, direct)) {
                    String body = String.join("\n", BureauNoticeText.paragraphs(data, tier));
                    require(body.contains(office) && body.contains(area) && !body.contains("ote.eb."),
                        "letter district " + tier + " " + locale);
                }
                for (String key : Arrays.asList("filed", "direct", "start", "retry", "passed")) {
                    String line = StatCollector.translateToLocalFormatted("ote.eb.chat." + key, width);
                    require(line.contains(area), "district announcement " + key + " " + locale);
                }
            }
            for (String data : Arrays.asList(notice, direct, closed)) {
                require(number.equals(BureauNoticeText.number(data, letter)), "case year or sequence " + locale);
                String body = String.join("\n", BureauNoticeText.paragraphs(data));
                require(!body.contains("ote.eb.") && !body.contains("Format error"), "untranslated " + locale);
                require(BureauNoticeText.title(data).startsWith("Re: ") == letter, "subject line " + locale);
            }
            String sent = letter ? "December 31, 2026" : "2026年12月31日";
            String signed = letter ? "January 1, 2027" : "2027年1月1日";
            require(sent.equals(BureauNoticeText.signingDate(notice, letter)), "notice date " + locale);
            require(signed.equals(BureauNoticeText.signingDate(closed, letter)), "closure date " + locale);
            require(BureauNoticeText.appendix(direct).isEmpty() && BureauNoticeText.appendix(closed).isEmpty(),
                "unexpected enclosure " + locale);
        }
        System.out.println("Bureau bilingual letters passed: issuer, year-end case number, dates and enclosure.");
    }

    private int index(int x, int z) {
        require(x >= -4 && x <= -2 && z >= -1 && z <= 1, "outside district");
        return 3 * (z + 1) + x + 4;
    }

    private void write(int x, int z, int amount) {
        int index = index(x, z);
        grid[index] = Math.addExact(grid[index], amount);
        require(grid[index] >= 0, "overdrawn chunk");
    }

    private long read() {
        return district.read(-3, 0, (x, z) -> grid[index(x, z)]);
    }

    private void regulation() {
        grid[4] = 10000;
        for (int i = 0; i < 9; i++) {
            read();
            require(!district.regulate(this::write, n -> { throw new AssertionError("smog below capacity"); }),
                "throughput is not full storage");
            require(grid[4] == Math.max(0, 10000 - (i + 1) * 1230), "wrong budget");
            require(read() == 10000, "lost pollution");
        }
    }

    private void surplus() {
        require(CAPACITY == 3_199_992 && BUDGET == 1230, "daily tuning changed");
        Arrays.fill(grid, 0);
        grid[4] = CAPACITY;
        read();
        require(!district.regulate(this::write, n -> { throw new AssertionError("smog at capacity"); }),
            "capacity is not surplus");
        require(grid[4] == CAPACITY - BUDGET && read() == CAPACITY, "sharing at capacity");
        grid[4]++;
        read();
        require(!district.regulate(this::write, n -> {
            require(n == 1, "only one point above capacity");
            return n;
        }), "one litre accepted");
        require(grid[4] == CAPACITY + 1 - 2 * BUDGET && read() == CAPACITY && district.lastSmog() == 1,
            "one litre and the rest shared");
        Arrays.fill(grid, 0);
        read();
        require(!district.regulate(this::write, n -> 0) && district.lastSmog() == 0, "stale litres on idle tick");

        Arrays.fill(grid, CAP);
        grid[4] = 500;
        read();
        require(district.regulate(this::write, n -> {
            require(n == 500, "wrong surplus");
            return 100;
        }), "partial tank did not suspend");
        require(grid[4] == 400 && read() == CAPACITY + 400 && district.lastSmog() == 100, "lost rejected surplus");
        grid[0] -= 300;
        grid[8] += 1000;
        read();
        require(!district.regulate(this::write, n -> {
            require(n == 1100, "net district surplus");
            return n;
        }), "enough smog space");
        require(grid[4] == 0 && grid[0] == CAP - 170 && grid[8] == CAP + 170, "center priority or outer overflow");
        grid[0] = CAP;
        read();
        require(district.regulate(this::write, n -> 0), "outer surplus refused");
        require(grid[8] == CAP + 170 && district.lastSmog() == 0, "outer surplus deleted");

        Arrays.fill(grid, Integer.MAX_VALUE);
        read();
        require(!district.regulate(this::write, n -> n), "overflow in full district");
        require(read() == 9L * Integer.MAX_VALUE - BUDGET && district.lastSmog() == BUDGET, "surplus overflow");
    }

    private void savedDistrict() {
        // The four corners of the central test site were almost empty despite a large district surplus.
        int[] saved = { 16_016, 1_999_486, 16_016, 2_215_497, 51_326_281, 2_332_102, 16_016, 2_104_722, 15_912 };
        for (int room : new int[] { BUDGET, 0, BUDGET / 2 }) {
            System.arraycopy(saved, 0, grid, 0, grid.length);
            long before = read();
            boolean stopped = district.regulate(this::write, n -> {
                require(n == BUDGET, "surplus must be offered before redistribution");
                return room;
            });
            require(stopped == (room < BUDGET), "shutdown on rejected litres only");
            require(grid[4] == saved[4] - BUDGET, "wrong shared budget");
            int shared = 0;
            for (int i : new int[] { 0, 2, 6, 8 }) shared += grid[i] - saved[i];
            require(shared == BUDGET - room, "unused budget must fill the corners");
            require(read() == before - room && district.lastSmog() == room, "saved district balance");
        }
    }

    private void accounting() {
        Random random = new Random(23708);
        for (int i = 0; i < 10000; i++) {
            for (int j = 0; j < 9; j++) {
                grid[j] = i % 2 == 0 ? CAP + random.nextInt(1001) - 500 : random.nextInt(2 * CAP);
            }
            if (i % 2 == 0) grid[4] = random.nextInt(1600);
            int[] old = grid.clone();
            int room = random.nextInt(BUDGET + 1);
            long before = read();
            int surplus = (int) Math.min(BUDGET, Math.max(0L, before - CAPACITY));
            long headroom = 0;
            for (int k = 0; k < 9; k++) if (k != 4) headroom += Math.max(0, CAP - old[k]);
            long available = before - CAPACITY + headroom;
            boolean stopped = district.regulate(this::write, n -> Math.min(room, n));
            int debits = 0;
            int credits = 0;
            for (int k = 0; k < 9; k++) {
                if (grid[k] > old[k]) require(k != 4 && grid[k] <= CAP, "invalid destination");
                if (k != 4 && grid[k] < old[k]) require(grid[k] >= CAP, "unnecessary relocation");
                debits += Math.max(0, old[k] - grid[k]);
                credits += Math.max(0, grid[k] - old[k]);
            }
            long after = district.total();
            require(read() == after, "snapshot and GT differ");
            long stored = before - after;
            require(stored == Math.min(room, surplus) && district.lastSmog() == stored, "incorrect liquefaction");
            require(stopped == (room < surplus), "incorrect shutdown");
            require(credits + stored == debits && debits <= BUDGET, "ledger");
            require(credits == Math.min(headroom, Math.min(BUDGET, available) - stored), "missed redistribution");
        }
    }

    private void inspection() {
        Arrays.fill(grid, 0);
        grid[0] = CAP;
        read();
        require(district.clear(this::write) == 0 && grid[0] == CAP, "below threshold");
        require(district.clearFiled(this::write) == CAP && read() == 0, "natural decay invalidated an issued order");
        grid[0] = CAP;
        read();
        grid[8] = 1;
        read();
        require(district.clear(this::write) == 400000 && read() == 0, "exact threshold");
        require(district.clear(this::write) == 0, "double payment");
        Arrays.fill(grid, Integer.MAX_VALUE);
        require(read() == 9L * Integer.MAX_VALUE, "sum overflow");
        require(district.clear(this::write) == 9L * Integer.MAX_VALUE && read() == 0, "clear overflow");
    }

    private void annexSizes() {
        Random random = new Random(2405);
        List<BureauTarget> machines = new java.util.ArrayList<>();
        for (int count = 1; count <= 7; count++) {
            machines.add(new BureauTarget(2 * count, 64, 7, 1110));
            for (int n = 0; n < 100; n++) {
                BureauCycle cycle = new BureauCycle();
                cycle.issue(machines, random);
                BureauNotice notice = BureauNotice.read(cycle.noticeData());
                List<BureauDocket.Entry> entries = BureauDocket.entries(notice);
                require(entries.size() <= count && entries.size() <= 6, "invented site or oversized annex");
                require(notice.retained.isEmpty() == (count == 1), "production safeguard");
                require(count < 5 || notice.monitored.size() == 1, "missing monitoring point");
                require(cycle.check(notice.id, t -> 0) == (count == 1 ? 0 : 4), "blanket shutdown");
                require(cycle.check(notice.id, t -> entries.stream().filter(e -> e.machine.x == t.x)
                    .findFirst().get().initial == BureauDocket.Group.A ? 0 : 1) != 0, "uncorrected register");
                require(cycle.check(notice.id, t -> entries.stream().filter(e -> e.machine.x == t.x)
                    .findFirst().get().decision == BureauDocket.Group.B ? 1 : 0) == 0, "corrected register");
            }
        }
        require("九环督〔2027〕1号".equals(BureauNoticeText.composed("九环督[2027]1号")), "dispatch code");
        require("一、办理".equals(BureauNoticeText.composed("一. 办理")), "section number");
        require("Annex. Table".equals(BureauNoticeText.composed("Annex. Table")), "English typesetting");
        System.out.println("Bureau annex checks passed: 700 orders, 1-7 identical models, original and final switches.");
    }

    private void notices() {
        Random random = new Random(23708);
        List<BureauTarget> machines = Arrays.asList(new BureauTarget(-9, 0, -7, 15),
            new BureauTarget(3, 255, 11, 16), new BureauTarget(4, 73, -2, 17), new BureauTarget(5, 74, 3, 18));
        int counts = 0;
        for (int n = 0; n < 100; n++) {
            BureauCycle cycle = new BureauCycle();
            cycle.issue(machines, random);
            String data = cycle.noticeData();
            long id = BureauNoticeText.id(data);
            BureauNotice notice = BureauNotice.read(data);
            int count = notice.targets.size();
            require(count >= 1 && count <= 3 && id > 0, "order size");
            counts |= 1 << count;
            require(!notice.retained.isEmpty(), "no control while other controllers are available");
            require(cycle.check(id, t -> 0) == 4, "disabling everything passed");
            require(cycle.check(id, t -> t.meta < 15 + count ? 0 : 2) == 2, "unloaded control");
            require(cycle.check(id, t -> t.meta < 15 + count ? 0 : 3) == 3, "replaced control");
            int lastPermit = 15 + count + notice.retained.size();
            require(cycle.check(id, t -> t.meta < 15 + count ? 0 : t.meta < lastPermit ? 1 : 3) == 0,
                "observation-only rows must not be checked");
            List<BureauDocket.Entry> entries = BureauDocket.entries(notice);
            List<BureauDocket.Entry> repeat = BureauDocket.entries(BureauNotice.read(data));
            require(entries.size() == 4, "missing annex entries");
            boolean changedSwitch = false;
            int previous = 0;
            boolean[] gaps = new boolean[18];
            for (int i = 0; i < entries.size(); i++) {
                BureauDocket.Entry row = entries.get(i);
                BureauDocket.Entry copy = repeat.get(i);
                require(row.reference > previous && row.reference == copy.reference && row.initial == copy.initial
                    && row.decision == copy.decision && row.variant == copy.variant
                    && row.afterParagraph == copy.afterParagraph && row.machine.meta == copy.machine.meta,
                    "inconsistent document after reload");
                previous = row.reference;
                if (row.afterParagraph != 0) {
                    require(row.afterParagraph >= 5 && row.afterParagraph <= 17 && !gaps[row.afterParagraph],
                        "overlapping individual opinions");
                    gaps[row.afterParagraph] = true;
                    require(row.initial != row.decision, "unchanged individual ruling");
                    if (row.initial != BureauDocket.Group.C && row.decision != BureauDocket.Group.C)
                        changedSwitch = true;
                }
                BureauDocket.Group decision = row.afterParagraph == 0 ? row.initial : row.decision;
                require(decision == (row.machine.meta < 15 + count ? BureauDocket.Group.A
                    : row.machine.meta < lastPermit ? BureauDocket.Group.B : BureauDocket.Group.C),
                    "orders disagree with server");
            }
            require(changedSwitch, "the original annex could pass without reading the rulings");
            require(!cycle.accepts(id + 1) && cycle.check(id + 1, t -> 0) == -1, "stale review");
            for (int i = 0; i < count; i++) {
                BureauTarget actual = notice.targets.get(i);
                BureauTarget expected = machines.get(i);
                require(actual.meta == expected.meta && actual.x == expected.x && actual.y == expected.y
                    && actual.z == expected.z, "controller coordinates or machine type changed");
                for (int failure = 1; failure <= 3; failure++) {
                    final int code = failure;
                    require(cycle.check(id, t -> t.meta == expected.meta ? code : 0) == failure, "partial pass");
                }
            }
            require(cycle.inspect(false) && !cycle.dailyTick(), "unplug cancelled an active order");
            cycle.issue(Collections.emptyList(), random);
            for (int i = 0; i < 114; i++) require(!cycle.deadlineTick(), "premature deadline");
            cycle.interrupt();
            NBTTagCompound saved = new NBTTagCompound();
            cycle.save(saved);
            cycle = new BureauCycle();
            cycle.load(saved);
            require(cycle.noticeData().equals(data) && cycle.remaining() == 5886 && !cycle.countdownTick(),
                "reroll, early countdown or clock reset");
            require(cycle.check(id, t -> t.meta < 15 + count ? 0 : 1) == 0 && cycle.commit(true, 399999), "pass after natural decay");
            require(!cycle.commit(true, 400000) && !cycle.accepts(id), "double settlement");
            cycle.save(saved);
            cycle.load(saved);
            require(cycle.committed() && cycle.compliant() && cycle.reviewTick(false) == 0, "review caused demolition");
            require(cycle.documentData().isEmpty(), "receipt before delivery");
            cycle.completeReview(true);
            String receipt = cycle.documentData();
            require(receipt.startsWith("done;") && BureauNoticeText.id(receipt) == 0, "receipt accepted as an order");
            cycle.save(saved);
            cycle.load(saved);
            require(receipt.equals(cycle.documentData()), "receipt not saved");
            require(!cycle.committed() && !cycle.inspect(true), "leftover circuit rearmed the bureau");
            require(!cycle.inspect(false) && cycle.inspect(true), "new circuit rejected");
        }
        require(counts == 14, "missing notice sizes");
        BureauCycle legacy = new BureauCycle();
        NBTTagCompound old = new NBTTagCompound();
        old.setString("ebNotice", "123,-9,0,-7,15,3,255,11,16");
        old.setInteger("ebRemaining", 73);
        legacy.load(old);
        require(legacy.remaining() == 73 && legacy.check(123, t -> 0) == 0
            && legacy.check(123, t -> t.meta == 16 ? 1 : 0) == 1, "old file was reclassified");
        require(BureauNotice.read("v2;20270101;1;2;1;1,1,2,3,4") == null, "incomplete table");
        System.out.println("Bureau case checks passed: 100 annexes, corrected orders, permits, receipts, legacy files.");
        require(BureauNoticeText.id("") == 0 && BureauNoticeText.id("9,1,2,3") == 0
            && BureauNoticeText.id("1,a,b,c,d") == 0, "bad data accepted");
    }

    private void timing() {
        BureauCycle cycle = new BureauCycle();
        for (int tick = 1; tick <= 40; tick++) require(cycle.dailyTick() == (tick % 20 == 0), "daily period");
        cycle.issue(Collections.singletonList(new BureauTarget(-1, 64, 3, 7)), new Random(1));
        long id = BureauNoticeText.id(cycle.noticeData());
        for (int tick = 1; tick <= 6000; tick++) {
            require(cycle.accepts(id) && !cycle.overdue(), "deadline early");
            require(cycle.deadlineTick() == (tick == 6000), "deadline length");
        }
        require(cycle.overdue() && !cycle.accepts(id) && cycle.check(id, t -> 0) == -1, "late review accepted");
        require(!cycle.commit(true, 900000), "review after deadline");
        for (int tick = 1; tick < 200; tick++) require(!cycle.countdownTick(), "early inspection");
        cycle.interrupt();
        require(cycle.countdown() == 0 && !cycle.commit(false, 400000), "interruption did not reset");
        for (int tick = 1; tick <= 200; tick++) require(cycle.countdownTick() == (tick == 200), "countdown");
        require(!cycle.commit(false, 0), "stale clearance");
        NBTTagCompound save = new NBTTagCompound();
        cycle.countdownTick();
        cycle.save(save);
        cycle.load(save);
        require(cycle.countdown() == 0 && cycle.overdue() && cycle.inspect(false), "reload lost raid or kept timer");
        for (int tick = 1; tick <= 200; tick++) require(cycle.countdownTick() == (tick == 200), "restart");
        require(cycle.commit(false, 914514), "valid inspection");
        for (int tick = 0; tick < 300; tick++) require(cycle.reviewTick(true) == 0, "destroyed before delivery");
        cycle.save(save);
        cycle = new BureauCycle();
        cycle.load(save);
        require(cycle.committed() && !cycle.commit(false, 914514), "raid repeated");
        for (int tick = 1; tick <= 80; tick++) {
            require(!cycle.countdownTick(), "rearmed after raid");
            require(cycle.reviewTick(false) == tick, "review interrupted");
            cycle.save(save);
            cycle.load(save);
        }
        require(cycle.reviewTick(false) == 80, "review not terminal");
        cycle.load(new NBTTagCompound());
        require(!cycle.active() && !cycle.committed(), "old idle save");
        cycle.issue(Collections.emptyList(), new Random(2));
        require(cycle.overdue() && !cycle.accepts(BureauNoticeText.id(cycle.noticeData())), "empty list passed");
        for (int tick = 1; tick <= 200; tick++) require(cycle.countdownTick() == (tick == 200), "direct raid");
        require(cycle.commit(false, 400000), "no-target raid");
        NBTTagCompound old = new NBTTagCompound();
        old.setBoolean("ebCommitted", true);
        old.setInteger("ebReview", 25);
        cycle.load(old);
        require(cycle.committed() && !cycle.compliant() && cycle.reviewTick(false) == 26, "legacy raid recovery");
    }
}
