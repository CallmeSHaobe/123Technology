package com.newmaa.othtech.common.machine.bureau;

import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import java.util.function.ToIntFunction;

import net.minecraft.nbt.NBTTagCompound;

/** The five-minute case persists across interruptions. The final ten seconds need uninterrupted power. */
public final class BureauCycle {

    public static final int SECOND = 20;
    public static final int DEADLINE = 5 * 60 * SECOND;
    public static final int COUNTDOWN = 10 * SECOND;
    public static final int REVIEW = 4 * SECOND;
    private int dailyTicks;
    private BureauNotice notice;
    private int filedTier = BureauDistrict.MIN_TIER;
    private int numberYear;
    private int number;
    private String receipt = "";
    private int remaining;
    private int countdown;
    private boolean committed;
    private boolean compliant;
    private int reviewTicks;
    private boolean waitForRemoval;

    public boolean dailyTick() {
        if (active() || committed) return false;
        if (++dailyTicks < SECOND) return false;
        dailyTicks = 0;
        return true;
    }

    public int dailyTicks() {
        return dailyTicks;
    }

    /** A returned circuit left in a full controller slot must not file a second case by itself. */
    public boolean inspect(boolean circuit) {
        if (!circuit) waitForRemoval = false;
        return active() || (circuit && !waitForRemoval);
    }

    public void issue(List<BureauTarget> candidates, Random random) {
        issue(candidates, random, BureauDistrict.MIN_TIER);
    }

    /** Replacing the floor must not expand or evade a pending inspection, including after a reload. */
    public int districtTier(int installedTier) {
        return active() || committed ? filedTier : installedTier;
    }

    public void issue(List<BureauTarget> candidates, Random random, int tier) {
        if (committed || active() || waitForRemoval) return;
        if (!BureauDistrict.validTier(tier)) throw new IllegalArgumentException("Invalid filing tier " + tier);
        interrupt();
        filedTier = tier;
        LocalDate date = LocalDate.now();
        if (numberYear != date.getYear() || number == Integer.MAX_VALUE) number = 0;
        numberYear = date.getYear();
        notice = BureauNotice.issue(candidates, random, ++number, date);
        receipt = "";
        remaining = notice.targets.isEmpty() ? 0 : DEADLINE;
    }

    public String noticeData() {
        return active() ? notice.data : "";
    }

    public String documentData() {
        return active() ? notice.data : committed ? "" : receipt;
    }

    public boolean active() {
        return notice != null;
    }

    public boolean overdue() {
        return active() && remaining == 0;
    }

    public int remaining() {
        return remaining;
    }

    public boolean deadlineTick() {
        return active() && remaining > 0 && --remaining == 0;
    }

    public boolean accepts(long id) {
        return active() && remaining > 0 && notice.id == id;
    }

    public int check(long id, ToIntFunction<BureauTarget> inspect) {
        return accepts(id) ? notice.check(inspect) : -1;
    }

    public boolean countdownTick() {
        if (!overdue() || countdown >= COUNTDOWN) return false;
        return ++countdown == COUNTDOWN;
    }

    public void interrupt() {
        countdown = 0;
        dailyTicks = 0;
    }

    public int countdown() {
        return countdown;
    }

    /** A review and an enforcement share one settlement. No live case remains for a second click. */
    public boolean commit(boolean passed, long removed) {
        if (!active() || committed || (passed ? overdue() : countdown != COUNTDOWN) || removed <= 0) {
            interrupt();
            return false;
        }
        committed = true;
        compliant = passed;
        if (passed) {
            receipt = "done;" + notice.issued
                + ";"
                + notice.serial
                + ";"
                + notice.targets.size()
                + ";"
                + notice.retained.size()
                + ";"
                + LocalDate.now();
        }
        notice = null;
        remaining = 0;
        interrupt();
        return true;
    }

    public boolean committed() {
        return committed;
    }

    public boolean compliant() {
        return compliant;
    }

    public void completeReview(boolean circuitStillPresent) {
        if (!compliant) return;
        waitForRemoval = circuitStillPresent;
        committed = compliant = false;
    }

    public int reviewTick(boolean pending) {
        if (committed && !compliant && !pending && reviewTicks < REVIEW) reviewTicks++;
        return reviewTicks;
    }

    public void save(NBTTagCompound tag) {
        tag.setBoolean("ebCommitted", committed);
        tag.setBoolean("ebCompliant", compliant);
        tag.setBoolean("ebWaitForRemoval", waitForRemoval);
        tag.setInteger("ebReview", reviewTicks);
        tag.setInteger("ebNumberYear", numberYear);
        tag.setInteger("ebNumber", number);
        tag.setString("ebReceipt", receipt);
        tag.setString("ebNotice", noticeData());
        if (active() || committed) tag.setInteger("ebFiledTier", filedTier);
        else tag.removeTag("ebFiledTier");
        tag.setInteger("ebRemaining", remaining);
    }

    public void load(NBTTagCompound tag) {
        interrupt();
        committed = tag.getBoolean("ebCommitted");
        compliant = committed && tag.getBoolean("ebCompliant");
        reviewTicks = committed && !compliant ? Math.max(0, Math.min(REVIEW, tag.getInteger("ebReview"))) : 0;
        numberYear = tag.getInteger("ebNumberYear");
        number = Math.max(0, tag.getInteger("ebNumber"));
        receipt = tag.getString("ebReceipt");
        notice = committed ? null : BureauNotice.read(tag.getString("ebNotice"));
        int tier = tag.getInteger("ebFiledTier");
        filedTier = BureauDistrict.validTier(tier) ? tier : BureauDistrict.MIN_TIER;
        if (notice != null && number == 0) {
            number = notice.serial;
            numberYear = notice.issued.getYear();
        }
        remaining = active() && !notice.targets.isEmpty()
            ? Math.max(0, Math.min(DEADLINE, tag.getInteger("ebRemaining")))
            : 0;
        waitForRemoval = !committed && !active() && tag.getBoolean("ebWaitForRemoval");
    }
}
