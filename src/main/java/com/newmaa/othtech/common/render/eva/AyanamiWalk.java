package com.newmaa.othtech.common.render.eva;

/** Distance-driven, model-local walking pose. No dependency on client rendering classes. */
public final class AyanamiWalk {

    // Vanilla limbSwing advances by four units per horizontal block. Two footfalls per cycle.
    private static final float CYCLE_BLOCKS = 0.74F;
    private static final float[] TIME = { 0, .125F, .25F, .375F, .5F, .575F, .70F, .80F, .90F, 1 };
    // Keep the thigh inside the innermost pleat. At contact, 6.4 degrees of heel pitch and
    // 21.65 degrees of trailing toe pitch put both soles at the same height.
    private static final float[] THIGH = { 9.4F, 8.6F, 2, -3.8F, -9.4F, -6, 6, 9.9F, 9.8F, 9.4F };
    private static final float[] SHIN = { -3, -8, -4, -3, -12.25F, -24, -43, -42, -12, -3 };
    private static final float[] ARM = { -6, -5.2F, -1, 3.4F, 5.8F, 5.7F, 3, -.9F, -4, -6 };
    private static final float[] ELBOW = { 2.4F, 1.5F, 2.4F, 4.3F, 6, 6.5F, 5.9F, 4.5F, 3.3F, 2.4F };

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

    /** One normalized cycle; right heel strike at zero. Local XYZ degrees and parent-space blocks. */
    public static void sample(String bone, float phase, float weight, float[] rotation, float[] offset) {
        rotation[0] = rotation[1] = rotation[2] = 0;
        offset[0] = offset[1] = offset[2] = 0;
        if (weight <= 0) return;
        float w = Math.min(1, weight);
        float p = wrap(phase);
        float opposite = wrap(p + .5F);
        float side = bone.startsWith("left_") ? opposite : p;
        switch (bone) {
            case "right_leg":
            case "left_leg":
                rotation[0] = curve(THIGH, side) * w;
                break;
            case "right_shin":
            case "left_shin":
                rotation[0] = curve(SHIN, side) * w;
                break;
            case "right_arm":
            case "left_arm":
                rotation[0] = curve(ARM, side) * w;
                break;
            case "right_elbow":
            case "left_elbow":
                rotation[0] = curve(ELBOW, side) * w;
                break;
            case "torso":
                // The OBJ root is at the feet. Only twist around vertical, so hip height and reach
                // don't change and the shoulders counter the advancing thigh, not the entire heading.
                rotation[1] = twist(p) * w;
                offset[0] = .016F * w * (float) Math.sin(2 * Math.PI * p);
                offset[1] = -Math.min(sole(p, w), sole(opposite, w));
                break;
            case "head":
                rotation[1] = -.90F * twist(p) * w;
                rotation[0] = .32F * w * (float) Math.sin(4 * Math.PI * (p - .04));
                break;
            default:
                break;
        }
    }

    private static float twist(float p) {
        return -1.65F * (float) Math.cos(2 * Math.PI * (p - .04));
    }

    // The rigid shoe shares its shin. Measure the lowest of its toe and heel after both X rotations.
    // Relative to the standing sole, so blending to rest introduces no translation discontinuity.
    private static float sole(float p, float w) {
        double thigh = Math.toRadians(curve(THIGH, p) * w);
        double shin = thigh + Math.toRadians(curve(SHIN, p) * w);
        double edge = shin > 0 ? .05595325 : -.10319309;
        return (float) (.4387436875 * (1 - Math.cos(thigh)) + .494922625 * (1 - Math.cos(shin))
            - edge * Math.sin(shin));
    }

    private static float wrap(float p) {
        return p - (float) Math.floor(p);
    }

    // Shape-preserving cyclic cubic interpolation: zero slope at extrema, shared tangents elsewhere.
    private static float curve(float[] values, float p) {
        int i = 0;
        while (i + 1 < TIME.length - 1 && p >= TIME[i + 1]) i++;
        float dt = TIME[i + 1] - TIME[i];
        float t = (p - TIME[i]) / dt;
        float s = 1 - t;
        return values[i] + (values[i + 1] - values[i]) * t * t * (3 - 2 * t)
            + dt * s * t * (s * tangent(values, i) - t * tangent(values, i + 1));
    }

    private static float tangent(float[] values, int i) {
        int last = TIME.length - 1;
        int a = i == 0 ? last - 1 : i - 1;
        int b = i == last ? 0 : i;
        float incoming = (values[a + 1] - values[a]) / (TIME[a + 1] - TIME[a]);
        float outgoing = (values[b + 1] - values[b]) / (TIME[b + 1] - TIME[b]);
        return incoming * outgoing <= 0 ? 0 : 2 * incoming * outgoing / (incoming + outgoing);
    }
}
