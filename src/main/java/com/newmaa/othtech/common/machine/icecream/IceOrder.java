package com.newmaa.othtech.common.machine.icecream;

import java.util.Arrays;
import java.util.Random;
import java.util.function.IntPredicate;

import net.minecraft.nbt.NBTTagCompound;

/** One shop's till, shift and in-flight order. The controller alone owns GT inventories and energy. */
public final class IceOrder {

    public static final int DURATION = 500;
    public static final int FIRST_FLAVOR = 32589;
    public static final int GT_FLAVORS = 104;
    public static final int SHOP_FLAVORS = 15;
    public static final int FLAVORS = GT_FLAVORS + SHOP_FLAVORS;
    private static final int FIRST_SHOP_FLAVOR = 65_536;
    private static final int CLEAN_INTERVAL = 8;

    // ===================== Terminal actions =====================

    // Bits 0..26 are persisted. They identify tasks, not upgrades. Several can be due on the same order.
    public static final int RESUME_SHIFT = 100;
    public static final int FIRST_ITEM = 101;
    public static final int SAMPLE = 102;
    public static final int RETURN_SAMPLE = 103;
    public static final int RISK_NOTICE = 104;
    public static final int COUNTERSIGN = 105;
    public static final int RELABEL = 106;
    public static final int VERIFY = 107;
    public static final int RESTORE_WINDOW = 108;
    public static final int UNIFY_NUMBER = 109;
    public static final int EXTRA_TRAY = 110;
    public static final int RELEASE_TRAY = 111;
    public static final int CLOSE_SHIFT = 112;
    public static final int SIGN_IN = 113;
    public static final int SHIFT_BOOKS = 114;
    public static final int ACCEPT = 115;
    public static final int REPRINT = 116;
    public static final int CLOSE_LEFT = 117;
    public static final int CLOSE_RIGHT = 118;
    public static final int EMPTY_PRINTER = 119;
    public static final int AUTHORIZE = 120;
    public static final int WASH = 121;
    public static final int RINSE = 122;
    public static final int CLAIM_VOUCHERS = 123;
    public static final int TOGGLE_VOUCHERS = 124;
    public static final int CANCEL = 125;
    public static final int REFUND = 126;
    private static final int TICKET_TASKS = (bit(CLOSE_SHIFT) - 1) | bit(REFUND);
    private static final int SHOP_TASKS = bit(CLAIM_VOUCHERS) - bit(CLOSE_SHIFT);

    // ===================== Batch quote =====================

    /** Snapshot of the pricing and inspection contract. Only the prefix that fits in GT is actually sold. */
    public static final class Batch {

        public final int cups;
        public final int price;
        public final int reserve;
        public final int used;
        public final int refund;
        public final int[] flavors;
        private final int finance;
        private final int food;
        private final int production;
        private final int hazards;
        private final boolean couponLimit;
        private final boolean cancelled;
        private final int[] drawn;
        private final int available;

        private Batch(int[] drawn, int count, int finance, int food, int production, int available, boolean cancelled) {
            this.finance = finance;
            this.food = food;
            this.production = production;
            this.cancelled = cancelled;
            this.drawn = cancelled ? new int[count] : Arrays.copyOf(drawn, count);
            this.available = available;
            cups = count;
            price = finance == 8 ? 1 : 2;
            reserve = count * price;

            int dangerous = 0;
            int passed = 0;
            int[] result = new int[count];
            for (int i = 0; !cancelled && i < count; i++) {
                int code = this.drawn[i];
                if (flavorIndex(code) < 0) throw new IllegalArgumentException("Invalid flavor code " + code);
                if (hazardous(code)) {
                    dangerous++;
                    if (food == 4) continue;
                }
                result[passed++] = code;
            }
            hazards = dangerous;
            flavors = passed == count ? result : Arrays.copyOf(result, passed);
            couponLimit = finance == 5 && passed >= 2 && available >= 2;
            int limit = finance == 4 || finance == 5 ? 1 : passed;
            used = finance >= 4 && finance < 8 ? Math.min(Math.min(available, limit), passed) : 0;
            refund = cancelled ? reserve : (finance > 0 ? price * (cups - passed) : 0) + used;
        }
    }

    /** Preserve GT metadata from Acid to WitchyWildberry. Shop ticket codes lie outside the metadata range. */
    public static int flavorCode(int index) {
        if (index < 0 || index >= FLAVORS) throw new IllegalArgumentException("Invalid flavor index " + index);
        return index < GT_FLAVORS ? FIRST_FLAVOR + index : FIRST_SHOP_FLAVOR + index - GT_FLAVORS;
    }

    /** Only actual flavors have indices. In particular, GT's Random and Trophy are not shop items. */
    public static int flavorIndex(int code) {
        if (code >= FIRST_FLAVOR && code < FIRST_FLAVOR + GT_FLAVORS) return code - FIRST_FLAVOR;
        if (code >= FIRST_SHOP_FLAVOR && code < FIRST_SHOP_FLAVOR + SHOP_FLAVORS) {
            return GT_FLAVORS + code - FIRST_SHOP_FLAVOR;
        }
        return -1;
    }

    private static void draw(int[] result, int prefix, Random rng) {
        for (int i = prefix; i < result.length; i++) result[i] = flavorCode(rng.nextInt(FLAVORS));
    }

    public static int[] roll(int cups, Random rng) {
        if (cups < 1 || cups > 256) throw new IllegalArgumentException("Invalid cup count");
        int[] result = new int[cups];
        draw(result, 0, rng);
        return result;
    }

    public int candidateSize() {
        return candidate.length;
    }

    /** A full or filtered bus must not turn repeated checks into free re-rolls. */
    public int[] candidate(int cups, Random rng) {
        if (cups < 1 || cups > 256) throw new IllegalArgumentException("Invalid cup count");
        if (cups > candidate.length) {
            int prefix = candidate.length;
            candidate = Arrays.copyOf(candidate, cups);
            draw(candidate, prefix, rng);
        }
        return Arrays.copyOf(candidate, cups);
    }

    public static boolean hazardous(int code) {
        switch (code) {
            case 32589:
            case 32592:
            case 32631:
            case 32643:
            case 32649:
            case 32654:
            case 32656:
            case 32658:
            case 32672:
            case 32675:
            case 32679:
            case 32683:
                return true;
            default:
                return false;
        }
    }

    public Batch quote(IceShop s, int[] roll, int count) {
        if (roll == null || count <= 0 || count > roll.length || count > 256) {
            throw new IllegalArgumentException("Invalid prefix");
        }
        return new Batch(roll, count, s.level(0), s.level(2), s.level(3), noVoucher ? 0 : vouchers, false);
    }

    public int price(IceShop s) {
        return s.has(7) ? 1 : 2;
    }

    // ===================== Persistent state =====================

    public Batch batch;
    public int progress;
    public int left;
    public int right;
    public boolean jammed;

    private long businessDay = -1;
    private int[] candidate = new int[0];
    private int quota;
    private int lastNumber;
    private int ordersToday;
    private int sold;
    private int yesterday;
    private boolean approved;
    private int ordersUntilWash = CLEAN_INTERVAL;
    private boolean sampleDue;
    private boolean firstDue = true;
    private boolean crossedDay;
    private boolean beforeYesterday;
    private boolean attended;
    private boolean counterCalled;
    private int tasks;
    private int notices;
    private int invoices;
    private int vouchers;
    private int unclaimed;
    private int towardVoucher;
    private boolean noVoucher;
    private int lastCount;
    private int lastCharge;

    public boolean busy() {
        return batch != null;
    }

    public boolean blocked() {
        return jammed || tasks != 0;
    }

    public boolean ready() {
        return busy() && progress == DURATION && !blocked();
    }

    public boolean needsNotice() {
        return busy() && !attended && progress < DURATION && batch.food == 6 && batch.hazards > 0;
    }

    /** Called on the server only after successful notification. Missed notices still require a countersignature. */
    public boolean markAttended() {
        if (!needsNotice()) return false;
        attended = true;
        return true;
    }

    private static int bit(int action) {
        return 1 << (action - RESUME_SHIFT);
    }

    public int task() {
        return tasks == 0 ? 0 : RESUME_SHIFT + Integer.numberOfTrailingZeros(tasks);
    }

    private void require(int action) {
        tasks |= bit(action);
    }

    private void clear(int action) {
        tasks &= ~bit(action);
    }

    private void incident(IceShop s, int node, int action) {
        s.record(node);
        require(action);
    }

    // ===================== Shift and opening =====================

    /** Only one shift change is processed when a shop is reloaded after a long absence. */
    public boolean day(IceShop s, long day, Random rng) {
        if (day == businessDay) return false;
        boolean opening = businessDay < 0;
        boolean consecutive = !opening && day == businessDay + 1;
        yesterday = consecutive ? sold : 0;
        businessDay = day;
        quota = 1 + rng.nextInt(8);
        ordersToday = 0;
        approved = false;
        jammed = false;
        unclaimed = 0;
        firstDue = true;
        clear(AUTHORIZE);
        if (!opening) {
            if (busy()) {
                beforeYesterday = crossedDay || !consecutive;
                crossedDay = true;
                if (s.level(3) == 5 && progress < DURATION) incident(s, 29, RESUME_SHIFT);
            }
            if (s.level(3) == 7) incident(s, 31, SIGN_IN);
            if (s.level(3) == 8 && !s.graduated()) require(SHIFT_BOOKS);
            if (s.level(0) == 3 && sold > 0) {
                incident(s, 3, CLOSE_LEFT);
                if (right > 0) require(CLOSE_RIGHT);
            }
        }
        sold = 0;
        // The previous shift keeps its window numbers until its paid ticket has actually left the counter.
        if (!busy()) resetNumbers();
        return true;
    }

    private void resetNumbers() {
        lastNumber = 0;
        left = 0;
        right = 0;
    }

    public boolean open(IceShop s, Batch b, IntPredicate debit) {
        return open(s, b, debit, false);
    }

    /** Caller checks power, output capacity and affordability before offering a batch. */
    public boolean open(IceShop s, Batch b, IntPredicate debit, boolean attended) {
        if (busy() || blocked()
            || b.cancelled
            || b.cups > 1 << s.level(3)
            || b.used > vouchers
            || b.finance != s.level(0)
            || b.food != s.level(2)
            || b.production != s.level(3)) return false;

        if (!s.has(24) && ordersToday >= quota) {
            if (!s.has(0)) {
                if (!debit.test(b.price)) return false;
                s.record(0);
                lastCount = 0;
                lastCharge = b.price;
            }
            s.record(24);
            jammed = true;
            return false;
        }
        boolean openingAllowance = yesterday == 0 && ordersToday == 0;
        if (s.has(7) && !s.graduated() && !approved && !openingAllowance && sold + b.cups > yesterday) {
            require(AUTHORIZE);
            return false;
        }
        if (!debit.test(b.reserve)) return false;
        candidate = new int[0];
        this.attended = attended;
        batch = b;
        ordersToday += b.cups;
        progress = 0;
        counterCalled = false;
        crossedDay = false;
        notices = 0;
        return true;
    }

    public boolean tape() {
        if (!jammed) return false;
        jammed = false;
        return true;
    }

    // ===================== Production, inspection and dispatch =====================

    /** Called once for each paid production tick. Hand-offs and form filling do not consume power. */
    public void step(IceShop s) {
        if (!busy() || blocked() || progress >= DURATION) return;
        progress++;
        if (progress == DURATION) {
            inspect(s);
            callWindows(s);
        }
    }

    /** The two-window display advances one number per accepted cup during the 500-tick run. */
    public int displayLeft() {
        if (busy() && batch.production == 2 && progress < DURATION) {
            return number(lastNumber + progress * batch.cups / DURATION + 1);
        }
        return left;
    }

    private static int number(int n) {
        return n == 0 ? 0 : (n - 1) % 999 + 1;
    }

    private void inspect(IceShop s) {
        int passed = batch.flavors.length;
        if (batch.food == 4 && passed < batch.cups) s.record(20);
        if (passed == 0) return;

        if (batch.food == 8 && firstDue && !s.graduated()) require(FIRST_ITEM);
        firstDue = false;
        if (sampleDue) {
            if (batch.food == 2 && !s.has(18)) incident(s, 18, SAMPLE);
            if (batch.food == 3 && !s.has(19)) incident(s, 19, RETURN_SAMPLE);
            sampleDue = false;
        }
        if (batch.hazards > 0) {
            if (batch.food == 5 && !s.has(21)) {
                notices = batch.hazards;
                incident(s, 21, RISK_NOTICE);
            }
            if (batch.food == 6 && !attended && !s.has(22)) incident(s, 22, COUNTERSIGN);
            if (batch.food == 7 && !s.has(23)) incident(s, 23, RELABEL);
        }
        if (batch.couponLimit) s.record(5);
        if (batch.finance == 6 && passed >= 4 && !s.has(6)) incident(s, 6, VERIFY);
    }

    /** Never issue tickets for destroyed cups or for work still held at the quality desk. */
    private void callWindows(IceShop s) {
        if (blocked() || !busy() || progress != DURATION || counterCalled || batch.cancelled) return;
        counterCalled = true;
        int passed = batch.flavors.length;
        if (passed == 0) return;
        int level = batch.production;
        if (level < 2) {
            left = number(left + 1);
            lastNumber = left;
            if (level == 1 && passed > 1) {
                right = number(right + 1);
                if (left == right && !s.has(25)) {
                    incident(s, 25, RESTORE_WINDOW);
                    if (!s.has(0)) s.record(0);
                }
            }
        } else {
            // In per-cup mode the left window takes the odd positions and the right takes the even ones.
            int numbers = level == 2 ? passed : 1;
            left = number(lastNumber + (numbers % 2 == 0 ? numbers - 1 : numbers));
            if (passed > 1) right = level == 2 ? number(lastNumber + numbers / 2 * 2) : left;
            lastNumber = number(lastNumber + numbers);
            if (level == 2 && passed > 1 && !s.has(26)) incident(s, 26, UNIFY_NUMBER);
            if (level == 3 && passed > 4 && !s.has(27)) incident(s, 27, EXTRA_TRAY);
            if (level == 4 && passed % 4 != 0 && !s.has(28)) incident(s, 28, RELEASE_TRAY);
        }
    }

    /** Called once, immediately after GT accepts the outputs. No compensation is issued for overflow. */
    public void delivered(IceShop s, boolean nextFunded) {
        if (!ready()) return;
        lastCount = batch.flavors.length;
        lastCharge = batch.reserve - batch.refund;
        if (crossedDay && nextFunded && s.level(3) == 6) incident(s, 30, CLOSE_SHIFT);
        if (!batch.cancelled) {
            if (!crossedDay) sold += lastCount;
            else if (!beforeYesterday) yesterday += lastCount;
            if (lastCount > 0) settle(s);
            if (--ordersUntilWash <= 0) clean(s);
        }
        finish();
    }

    private void settle(IceShop s) {
        int finance = batch.finance;
        if (finance == 1 && !s.has(1)) incident(s, 1, ACCEPT);
        if (finance == 2 && batch.production > 0 && lastCount > 1 && !s.has(2)) incident(s, 2, REPRINT);
        if (finance == 7 && !s.has(7) && ++invoices >= 8) incident(s, 7, EMPTY_PRINTER);
        vouchers -= batch.used;
        if (finance < 4 || finance >= 8 || s.has(7)) return;
        towardVoucher += lastCount;
        int earned = towardVoucher / 4;
        towardVoucher %= 4;
        if (s.has(4)) {
            creditVouchers(earned);
        } else if (earned > 0) {
            unclaimed += earned;
            s.record(4);
        }
    }

    /** Accident: the paid reserve is lost, but no voucher has been redeemed and no sale has been delivered. */
    public void scrap(IceShop s) {
        if (!busy() || batch.cancelled) return;
        lastCount = 0;
        lastCharge = batch.reserve;
        // Remove only tasks of the destroyed order. Shift and hygiene duties can survive the accident.
        tasks &= ~TICKET_TASKS;
        finish();
    }

    private void finish() {
        if (crossedDay) resetNumbers();
        batch = null;
        progress = 0;
        crossedDay = false;
        beforeYesterday = false;
        attended = false;
        counterCalled = false;
        notices = 0;
    }

    // ===================== Hygiene and manual actions =====================

    public void clean(IceShop s) {
        ordersUntilWash = CLEAN_INTERVAL;
        if (!s.has(16)) incident(s, 16, WASH);
        else if (!s.has(17)) incident(s, 17, RINSE);
        else sampleDue = !s.has(19);
    }

    public boolean contaminated() {
        return busy() && progress < DURATION && (tasks & (bit(WASH) | bit(RINSE))) != 0;
    }

    private void creditVouchers(int count) {
        vouchers += Math.min(count, Integer.MAX_VALUE - vouchers);
    }

    public boolean act(IceShop s, int action, int value) {
        if (action == CLAIM_VOUCHERS) {
            if (unclaimed == 0 || s.has(7)) return false;
            creditVouchers(unclaimed);
            unclaimed = 0;
            return true;
        }
        if (action == TOGGLE_VOUCHERS) {
            if (!s.has(3) || s.has(7)) return false;
            noVoucher = !noVoucher;
            return true;
        }
        if (action == CANCEL) {
            if (!busy() || blocked() || batch.finance > 0 || progress >= DURATION) return false;
            incident(s, 0, REFUND);
            return true;
        }
        if (action == 0 || task() != action) return false;
        switch (action) {
            case RISK_NOTICE:
                if (--notices > 0) return true;
                break;
            case VERIFY:
                if (batch == null || value != batch.reserve - batch.refund) return false;
                break;
            case EMPTY_PRINTER:
                invoices = 0;
                break;
            case AUTHORIZE:
                approved = true;
                break;
            case REFUND:
                if (batch == null) return false;
                // Return all coins through the normal GT settlement path, with no remaining production cost.
                batch = new Batch(null, batch.cups, batch.finance, batch.food, batch.production, 0, true);
                progress = DURATION;
                break;
            case WASH:
            case RINSE:
                sampleDue = true;
                break;
            default:
                break;
        }
        clear(action);
        callWindows(s);
        return true;
    }

    /** Permanent repairs also clear an outstanding prompt. Pricing and inspection keep the original quote. */
    public void upgraded(IceShop s, int node) {
        switch (node) {
            case 1:
                clear(ACCEPT);
                break;
            case 2:
                clear(REPRINT);
                break;
            case 3:
                clear(CLOSE_LEFT);
                clear(CLOSE_RIGHT);
                break;
            case 4:
                creditVouchers(unclaimed);
                unclaimed = 0;
                break;
            case 6:
                clear(VERIFY);
                break;
            case 7:
                invoices = 0;
                clear(EMPTY_PRINTER);
                break;
            case 16:
                if ((tasks & bit(WASH)) != 0) {
                    clear(WASH);
                    clean(s);
                }
                break;
            case 17:
                if ((tasks & bit(RINSE)) != 0) {
                    clear(RINSE);
                    sampleDue = true;
                }
                break;
            case 18:
                clear(SAMPLE);
                break;
            case 19:
                clear(RETURN_SAMPLE);
                break;
            case 21:
                notices = 0;
                clear(RISK_NOTICE);
                break;
            case 22:
                clear(COUNTERSIGN);
                break;
            case 23:
                clear(RELABEL);
                break;
            case 24:
                jammed = false;
                break;
            case 25:
                clear(RESTORE_WINDOW);
                break;
            case 26:
                clear(UNIFY_NUMBER);
                break;
            case 27:
                clear(EXTRA_TRAY);
                break;
            case 28:
                clear(RELEASE_TRAY);
                break;
            case 29:
                clear(RESUME_SHIFT);
                break;
            case 30:
                clear(CLOSE_SHIFT);
                break;
            case 31:
                clear(SIGN_IN);
                break;
            case 35:
                clear(AUTHORIZE);
                clear(FIRST_ITEM);
                clear(SHIFT_BOOKS);
                break;
            default:
                break;
        }
        callWindows(s);
    }

    // ===================== Client view =====================

    /** The terminal receives neither the hidden quota nor the answer to the bank's challenge. */
    public void panel(int[] data, int offset) {
        boolean inspected = busy() && progress == DURATION && !batch.cancelled;
        data[offset] = task();
        data[offset + 1] = progress;
        data[offset + 2] = busy() ? batch.cups : 0;
        data[offset + 3] = busy() ? batch.price : 0;
        data[offset + 4] = busy() ? batch.reserve : 0;
        data[offset + 5] = inspected ? batch.cups - batch.flavors.length : 0;
        data[offset + 6] = inspected ? batch.used : 0;
        data[offset + 7] = vouchers;
        data[offset + 8] = unclaimed;
        data[offset + 9] = noVoucher ? 1 : 0;
        data[offset + 10] = sold;
        data[offset + 11] = yesterday;
        data[offset + 12] = displayLeft();
        data[offset + 13] = right;
        data[offset + 14] = invoices;
        data[offset + 15] = jammed ? 1 : 0;
        data[offset + 16] = lastCount;
        data[offset + 17] = lastCharge;
        data[offset + 18] = notices;
        data[offset + 19] = inspected ? 1 : 0;
    }

    // ===================== NBT =====================

    public void save(NBTTagCompound tag) {
        tag.setLong("Day", businessDay);
        tag.setIntArray("Candidate", candidate.clone());
        tag.setInteger("Limit", quota);
        tag.setInteger("Ordered", ordersToday);
        tag.setInteger("Sold", sold);
        tag.setInteger("Yesterday", yesterday);
        tag.setBoolean("Approved", approved);
        tag.setBoolean("Jammed", jammed);
        tag.setInteger("Left", left);
        tag.setInteger("LastNumber", lastNumber);
        tag.setInteger("Right", right);
        tag.setInteger("WashIn", ordersUntilWash);
        tag.setBoolean("Sample", sampleDue);
        tag.setBoolean("First", firstDue);
        tag.setInteger("Tasks", tasks);
        tag.setInteger("Invoices", invoices);
        tag.setInteger("Vouchers", vouchers);
        tag.setInteger("Unclaimed", unclaimed);
        tag.setInteger("Remainder", towardVoucher);
        tag.setBoolean("NoVoucher", noVoucher);
        tag.setInteger("LastCount", lastCount);
        tag.setInteger("LastCharge", lastCharge);

        if (busy()) {
            NBTTagCompound ticket = new NBTTagCompound();
            ticket.setIntArray("Draw", batch.drawn.clone());
            ticket.setInteger("Finance", batch.finance);
            ticket.setInteger("Food", batch.food);
            ticket.setInteger("Production", batch.production);
            ticket.setInteger("Available", batch.available);
            ticket.setBoolean("Cancelled", batch.cancelled);
            ticket.setInteger("Ticks", progress);
            ticket.setBoolean("CrossedDay", crossedDay);
            ticket.setBoolean("BeforeYesterday", beforeYesterday);
            ticket.setBoolean("Attended", attended);
            ticket.setBoolean("Called", counterCalled);
            ticket.setInteger("Notices", notices);
            tag.setTag("Ticket", ticket);
        } else {
            tag.removeTag("Ticket");
        }
    }

    private static int bounded(int value, int upper) {
        return Math.max(0, Math.min(value, upper));
    }

    private static boolean validDraw(int[] draw) {
        if (draw.length > 256) return false;
        for (int code : draw) {
            if (flavorIndex(code) < 0) return false;
        }
        return true;
    }

    public void load(NBTTagCompound tag) {
        finish();
        businessDay = tag.hasKey("Day") ? tag.getLong("Day") : -1;
        int[] prefix = tag.hasKey("Candidate", 11) ? tag.getIntArray("Candidate") : new int[0];
        candidate = validDraw(prefix) ? prefix.clone() : new int[0];
        quota = Math.max(1, bounded(tag.getInteger("Limit"), 8));
        int dailyBound = 24000 * 256;
        ordersToday = bounded(tag.getInteger("Ordered"), dailyBound);
        sold = bounded(tag.getInteger("Sold"), dailyBound);
        yesterday = bounded(tag.getInteger("Yesterday"), dailyBound);
        approved = tag.getBoolean("Approved");
        jammed = tag.getBoolean("Jammed");
        left = bounded(tag.getInteger("Left"), 999);
        lastNumber = tag.hasKey("LastNumber") ? bounded(tag.getInteger("LastNumber"), 999) : left;
        right = bounded(tag.getInteger("Right"), 999);
        ordersUntilWash = bounded(tag.getInteger("WashIn"), CLEAN_INTERVAL);
        if (ordersUntilWash == 0) ordersUntilWash = CLEAN_INTERVAL;
        sampleDue = tag.getBoolean("Sample");
        firstDue = !tag.hasKey("First") || tag.getBoolean("First");
        tasks = tag.getInteger("Tasks") & SHOP_TASKS;
        invoices = bounded(tag.getInteger("Invoices"), 8);
        vouchers = Math.max(0, tag.getInteger("Vouchers"));
        unclaimed = bounded(tag.getInteger("Unclaimed"), dailyBound / 4);
        towardVoucher = bounded(tag.getInteger("Remainder"), 3);
        noVoucher = tag.getBoolean("NoVoucher");
        lastCount = bounded(tag.getInteger("LastCount"), 256);
        lastCharge = bounded(tag.getInteger("LastCharge"), 512);

        // Invalid ticket metadata must never index the controller's flavor array or generate a fresh refund.
        if (!tag.hasKey("Ticket", 10)) return;
        NBTTagCompound ticket = tag.getCompoundTag("Ticket");
        if (!ticket.hasKey("Draw", 11)) return;
        int[] drawn = ticket.getIntArray("Draw");
        if (drawn.length == 0 || drawn.length > 256) return;
        int finance = ticket.getInteger("Finance");
        int food = ticket.getInteger("Food");
        int production = ticket.getInteger("Production");
        int ticks = ticket.getInteger("Ticks");
        boolean cancelled = ticket.getBoolean("Cancelled");
        if (finance < 0 || finance > 8 || food < 0 || food > 8 || production < 0 || production > 8) return;
        if (drawn.length > 1 << production || ticks < 0 || ticks > DURATION) return;
        if (cancelled) {
            if (ticks != DURATION || finance != 0 || !ticket.hasKey("Finance", 3)) return;
            // Refunds preserve only the number of cups, encoded by a zero-filled array.
            for (int code : drawn) if (code != 0) return;
        } else if (!validDraw(drawn)) return;
        int available = bounded(ticket.getInteger("Available"), vouchers);
        batch = new Batch(drawn, drawn.length, finance, food, production, available, cancelled);
        progress = ticks;
        if (!cancelled) tasks |= tag.getInteger("Tasks") & TICKET_TASKS;
        // A saved prompt cannot turn a completed order or a pay-on-delivery ticket into a refund.
        if (finance != 0 || ticks >= DURATION || !ticket.hasKey("Finance", 3)) clear(REFUND);
        crossedDay = ticket.getBoolean("CrossedDay");
        beforeYesterday = crossedDay && ticket.getBoolean("BeforeYesterday");
        attended = ticket.getBoolean("Attended");
        counterCalled = ticket.getBoolean("Called");
        notices = bounded(ticket.getInteger("Notices"), batch.hazards);
    }
}
