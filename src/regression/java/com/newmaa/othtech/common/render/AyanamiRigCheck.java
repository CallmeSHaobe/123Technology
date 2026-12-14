package com.newmaa.othtech.common.render;

import java.util.Random;
import java.util.UUID;

import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiAction;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiBlink;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiFollow;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiIdlePose;
import com.newmaa.othtech.common.render.eva.AyanamiModelCheck;

public final class AyanamiRigCheck {

    private AyanamiRigCheck() {}

    public static void main(String[] args) throws Exception {
        AyanamiModelCheck.run();
        checkIdlePose();
        checkFollowing();
        AyanamiBlink blink = new AyanamiBlink();
        Random random = new Random(342);
        int last = 0, shortest = 71, longest = 0;
        boolean wasClosing = false;
        for (int tick = 1; tick <= 12000; tick++) {
            blink.tick(random);
            float amount = blink.closure(0.5F);
            boolean closing = amount > 0;
            if (closing && !wasClosing) {
                shortest = Math.min(shortest, tick - last);
                longest = Math.max(longest, tick - last);
                near(0, blink.closure(0));
                check(amount < 1, "Blink should start smoothly");
                last = tick;
            }
            if (closing && tick - last == 2) near(1, amount);
            if (wasClosing && !closing) check(tick - last == 5, "Blink must last five ticks");
            wasClosing = closing;
        }
        check(shortest == 40 && longest == 70, "Blink interval must cover 40–70 ticks");
    }

    private static void checkIdlePose() {
        AyanamiIdlePose poses = new AyanamiIdlePose();
        check(AyanamiAction.fromId("hands_behind_back") == AyanamiAction.STANDING, "Retired pose in an old save");
        for (int t = 1; t < 600; t++) check(!poses.ready(false, true), "Sat before 30 seconds");
        check(poses.ready(false, true), "Failed to sit when idle");
        for (int t = 1; t < 20; t++) check(!poses.ready(false, true), "Unsafe seat checked too often");
        check(poses.ready(false, true), "No retry on safe ground");
        for (int t = 0; t < 900; t++) check(!poses.ready(true, true), "Interrupted dialogue or active pose");
        for (int t = 1; t < 600; t++) check(!poses.ready(false, true), "Post-chat delay lost");
        for (int t = 0; t < 100; t++) check(!poses.ready(false, false), "Interrupted wandering");
        for (int t = 1; t < 20; t++) check(!poses.ready(false, true), "Sat without settling");
        check(poses.ready(false, true), "Overdue idle after wandering");
    }

    private static void checkFollowing() {
        AyanamiFollow follow = new AyanamiFollow();
        UUID speaker = new UUID(7, 19), other = new UUID(1, 4);
        check(!follow.approach(25) && !follow.request(null, true), "Follow without a speaker");
        check(follow.request(speaker, true) && speaker.equals(follow.target()), "Follow not bound to speaker");
        check(!follow.request(other, true) && !follow.request(other, false), "Another player changed the binding");
        check(!follow.approach(9) && follow.approach(16) && follow.approach(9), "Start and stop hysteresis");
        check(follow.pathDue(12) && !follow.pathDue(21) && follow.pathDue(22), "Path throttle");
        check(!follow.approach(4) && !follow.pathDue(33), "Failed to stop near player");
        check(!follow.approach(1025) && !follow.approach(Double.POSITIVE_INFINITY), "Chased absent player");
        check(follow.approach(25), "Lost target after player returned");
        follow.pause();
        check(!follow.pathDue(50) && follow.approach(25), "Dialogue did not suspend and resume movement");
        follow.restore(new UUID(speaker.getMostSignificantBits(), speaker.getLeastSignificantBits()));
        check(!follow.approach(9) && follow.approach(100), "Restored stale path rather than intent");
        check(follow.request(speaker, false) && follow.target() == null && !follow.approach(25), "Stop failed");
    }

    private static void near(float expected, float value) {
        check(Math.abs(expected - value) < 0.001f, "Expected " + expected + ", got " + value);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
