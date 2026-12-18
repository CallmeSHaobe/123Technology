package com.newmaa.othtech.common.render.eva;

/** Distance-driven, model-local walking pose. No dependency on client rendering classes. */
public final class AyanamiWalk {

    // Vanilla limbSwing advances by four units per horizontal block. Two footfalls per cycle.
    private static final float CYCLE_BLOCKS = 0.74F;

    private AyanamiWalk() {}

    /** Per-entity visual clock. Integrate once per client tick, never once per draw call. */
    public static final class Clock {

        private float start;
        private float advance;

        public void tick(float swingAmount) {
            start = wrap(start + advance);
            // Cap only the visual cadence (~3 steps/s), not pathfinding or movement speed.
            advance = phase(Math.max(0, Math.min(.22F, swingAmount)));
        }

        public float at(float partialTick) {
            return wrap(start + advance * partialTick);
        }
    }

    public static float phase(float limbSwing) {
        return wrap(limbSwing / (4 * CYCLE_BLOCKS));
    }

    public static float weight(float limbSwingAmount) {
        float t = Math.max(0, Math.min(1, limbSwingAmount * 2.5F));
        return t * t * (3 - 2 * t);
    }

    private static float wrap(float p) {
        return p - (float) Math.floor(p);
    }
}
