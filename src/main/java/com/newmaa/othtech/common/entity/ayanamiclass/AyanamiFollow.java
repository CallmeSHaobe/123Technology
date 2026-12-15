package com.newmaa.othtech.common.entity.ayanamiclass;

import java.util.UUID;

/** Server-side follow intent. No strong player reference, coordinates or path survive a reload. */
public final class AyanamiFollow {

    private UUID target;
    private boolean walking;
    private long nextPath;

    public UUID target() {
        return target;
    }

    public void restore(UUID id) {
        target = id;
        pause();
    }

    /** A conversation cannot take another player's follower or cancel someone else's request. */
    public boolean request(UUID speaker, boolean follow) {
        if (speaker == null || (target != null && !target.equals(speaker))) return false;
        restore(follow ? speaker : null);
        return true;
    }

    public void pause() {
        walking = false;
        nextPath = 0;
    }

    /** Start at four blocks, stop at two. Beyond 32 blocks wait rather than chase or teleport. */
    public boolean approach(double distanceSq) {
        if (target == null || !(distanceSq > 4D && distanceSq <= 32D * 32D)) {
            pause();
        } else if (distanceSq >= 16D) {
            walking = true;
        }
        return walking;
    }

    public boolean pathDue(long now) {
        if (!walking || now < nextPath) return false;
        nextPath = now + 10;
        return true;
    }
}
