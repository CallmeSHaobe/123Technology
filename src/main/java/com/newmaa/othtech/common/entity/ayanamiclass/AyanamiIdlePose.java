package com.newmaa.othtech.common.entity.ayanamiclass;

import java.util.Random;

/** Per-NPC, server-side idle choices. No network requests and no extra client clock. */
public final class AyanamiIdlePose {

    private static final int MIN_INTERVAL = 25 * 20;
    private static final int MAX_INTERVAL = 45 * 20;
    private static final int AFTER_BUSY = 10 * 20;
    private static final int SETTLE = 20;
    private long nextStart = -1;
    private int stillTicks;
    private AyanamiAction previous;

    /** Count travel toward the interval, but never stop a walk to perform an overdue pose. */
    public boolean ready(long now, Random random, boolean busy, boolean still) {
        if (nextStart < 0) schedule(now, random);
        if (busy) nextStart = Math.max(nextStart, now + AFTER_BUSY);
        stillTicks = !busy && still ? Math.min(SETTLE, stillTicks + 1) : 0;
        if (now < nextStart || stillTicks < SETTLE) return false;
        schedule(now, random);
        stillTicks = 0;
        return true;
    }

    private void schedule(long now, Random random) {
        nextStart = now + MIN_INTERVAL + random.nextInt(MAX_INTERVAL - MIN_INTERVAL + 1);
    }

    public AyanamiAction choose(Random random, boolean company, boolean night, boolean canSit) {
        int wait = previous == AyanamiAction.HANDS_BEHIND_BACK ? 0 : company ? 5 : 3;
        int palm = previous == AyanamiAction.LOOK_AT_PALM ? 0 : company ? 2 : 4;
        int turn = previous == AyanamiAction.TURN_TO_SOUND ? 0 : 2;
        int sit = !canSit || previous == AyanamiAction.HUG_KNEES ? 0 : night && !company ? 4 : 1;
        int roll = random.nextInt(wait + palm + turn + sit);
        if (roll < wait) previous = AyanamiAction.HANDS_BEHIND_BACK;
        else if (roll < wait + palm) previous = AyanamiAction.LOOK_AT_PALM;
        else if (roll < wait + palm + turn) previous = AyanamiAction.TURN_TO_SOUND;
        else previous = AyanamiAction.HUG_KNEES;
        return previous;
    }
}
