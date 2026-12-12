package com.newmaa.othtech.common.entity.ayanamiclass;

import com.newmaa.othtech.common.render.eva.AyanamiRecovery;

/** Unscaled, foot-relative block dimensions. The server never needs to load a client model. */
public final class AyanamiBounds {

    public static final int DOWNED_TICKS = 100;
    public static final int FALL_TICKS = 16;
    public static final int RISE_TICKS = 40;
    public static final int RISE_START_TICK = DOWNED_TICKS - RISE_TICKS;
    public static final float STANDING_WIDTH = 0.69F;
    public static final float STANDING_HEIGHT = 1.9316076F;
    public static final float STANDING_EYE_HEIGHT = 1.7014462F;

    // The two recovery joints only pitch about X. These (Y,Z) vertices form the upper support
    // envelope of the head OBJ over that angle range; the topmost strand changes as the head tilts.
    private static final double HEAD_Y = 1.5982505937;
    private static final double[][] CROWN = { { 1.91668846875, .115163875 }, { 1.92523225, .073048 },
        { 1.9316075625, .0226679375 }, { 1.92822584375, -.01103784375 }, { 1.89967421875, -.1024118125 },
        { 1.88460778125, -.136904625 } };
    private static final float[] HEIGHT = new float[DOWNED_TICKS + 1];
    private static final float[] EYES = new float[DOWNED_TICKS + 1];
    // Toe/heel roll raises the crown by < .003 blocks around t=1 and t=98. Do not require
    // extra headroom beyond a standing entity just to start sitting down or finish standing.
    public static final float MAX_HEIGHT = STANDING_HEIGHT;

    static {
        float[] rotation = new float[3], offset = new float[3];
        for (int tick = 0; tick <= DOWNED_TICKS; tick++) {
            AyanamiRecovery.sample("torso", tick, rotation, offset);
            double torso = Math.toRadians(rotation[0]);
            double neck = offset[1] + HEAD_Y * Math.cos(torso);
            AyanamiRecovery.sample("head", tick, rotation, offset);
            double head = torso + Math.toRadians(rotation[0]);
            double cos = Math.cos(head), sin = Math.sin(head);
            double top = 0;
            for (double[] point : CROWN) {
                top = Math.max(top, neck + (point[0] - HEAD_Y) * cos - point[1] * sin);
            }
            HEIGHT[tick] = Math.min(MAX_HEIGHT, (float) top);
            // Midpoint of the left and right pupil pivots before gaze offsets.
            EYES[tick] = (float) (neck + (1.7014462031 - HEAD_Y) * cos + .11776089845 * sin);
        }
    }

    private AyanamiBounds() {}

    public static float height(int elapsed) {
        return elapsed < 0 || elapsed >= DOWNED_TICKS ? STANDING_HEIGHT : HEIGHT[elapsed];
    }

    public static float eyeHeight(int elapsed) {
        return elapsed < 0 || elapsed >= DOWNED_TICKS ? STANDING_EYE_HEIGHT : EYES[elapsed];
    }
}
