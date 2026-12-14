package com.newmaa.othtech.common.render.eva;

import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiAction;

/** Add one game pose to a reset Ayanami rig. All transforms here are in Blockbench preview space. */
final class AyanamiPose {

    private AyanamiPose() {}

    static float time(AyanamiAction action, long clock, float partialTick) {
        if (action.isOneShot()) return Math.min(clock, 100) + partialTick;
        int period = action.isQuiet() ? AyanamiAction.QUIET_TICKS : 160;
        if (action == AyanamiAction.NOD) period = 76;
        if (action == AyanamiAction.LOOK_AROUND) period = 116;
        if (action == AyanamiAction.WAVE) period = 104;
        return clock % period + partialTick;
    }

    /**
     * tick is action-local elapsed time including partial ticks (20 Hz); RISE starts again at zero.
     * phase is one normalized stride, right foot forward at zero. Aim is already model-relative in degrees.
     */
    static void apply(AyanamiModel model, AyanamiAction action, float tick, float phase, float weight, float aimYaw,
        float aimPitch, float closure, float unfocused) {
        float t = Math.max(0, tick);
        float focus = 1 - unit(unfocused);
        // The entity already attenuates closure during a fall. Only blink owns Eyelid and EyeBrow.
        if (closure > 0) model.clip("blink", unit(closure) * .1F, 1);
        if (action.isRecovery()) {
            recovery(model, action == AyanamiAction.RISE ? 60 + Math.min(t, 40) : Math.min(t, 60));
            return;
        }
        if (action.isQuiet()) {
            quiet(model, action, t % AyanamiAction.QUIET_TICKS);
            return;
        }
        if (!action.isOneShot()) {
            float stride = unit(weight);
            if (action == AyanamiAction.STANDING && stride < 1) {
                model.clip("idle", (t % 160) / 20, (1 - stride) * focus);
            }
            if (stride > 0) {
                float cycle = phase - (float) Math.floor(phase);
                float run = ease(stride, .75F, 1);
                if (run < 1) model.clip("walk", cycle, stride * (1 - run) * focus);
                if (run > 0) model.clip("run", cycle * .7F, stride * run * focus);
            }
        }
        switch (action) {
            case STANDING:
            case STRIKE:
            case THRUST:
                model.rotate("Head", aimPitch * focus, aimYaw * focus, 0);
                if (action != AyanamiAction.STANDING) reach(model, t, action == AyanamiAction.THRUST);
                break;
            case NOD:
                model.clip("nod", Math.min(t % 76, 30) / 20, focus);
                break;
            case WAVE:
                model.clip("wave", Math.min(t % 104, 48) / 20, focus);
                break;
            case LOOK_AROUND:
                float scan = t % 116;
                float turn = pulse(scan, 0, 23, 31, 50) - pulse(scan, 49, 66, 75, 100);
                model.rotate("Head", turn - 3 * pulse(scan, 30, 49, 49, 63), 26 * turn, -3 * turn);
                break;
            case AWAKENING:
                handoff(model, AWAKENING, t);
                model.glance(
                    .32F * pulse(t, 6, 15, 36, 51),
                    -.94F * pulse(t, 5, 16, 45, 55) + .55F * pulse(t, 51, 60, 63, 77));
                break;
            case INSPECT_MACHINE:
                inspect(model, t);
                break;
            case EXAMINE_ITEM:
                handoff(model, EXAMINE, t);
                model.glance(
                    .6F * pulse(t, 0, 7, 15, 23) - .42F * pulse(t, 17, 24, 28, 34) + .48F * pulse(t, 28, 36, 40, 50),
                    -.9F * pulse(t, 0, 6, 40, 52) + .76F * pulse(t, 12, 23, 26, 34));
                break;
            default:
                break;
        }
    }

    private static void reach(AyanamiModel model, float t, boolean thrust) {
        // Keep the original event beats (tick 3/4), but move the entire arm from the shoulder.
        float wind = thrust ? pulse(t, 0, 1, 1, 3) : pulse(t, 0, 2, 2, 4);
        float extend = thrust ? pulse(t, 1, 3, 3, 14) : pulse(t, 2, 4, 4, 10);
        model.rotate("UpperBody", (thrust ? -10 : -3) * extend, 11 * extend - 9 * wind, 0);
        model.rotate(
            "RightArm",
            (thrust ? 94 : 76) * extend + (thrust ? 36 : -16) * wind,
            4 * extend - 7 * wind,
            -10 * extend);
        model.rotate("LeftArm", 13 * wind - 20 * extend, 0, -5 * extend);
    }

    // Tick, then local XYZ for torso, head, whole right arm, whole left arm and prop-only socket.
    // The locator turns the displayed item, not the fist: there is no elbow or wrist joint.
    private static final String[] HANDOFF_BONES = { "UpperBody", "Head", "RightArm", "LeftArm", "RightHandLocator" };
    private static final float[][] AWAKENING = { { 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 },
        { 7, -1, 0, 0, 3, 0, 0, -3, 0, 3, -3, 0, -3, 0, 0, 0 },
        { 12, -4, -2, 1, -8, -4, 1, 9, 1, 4, 6, -3, -4, -4, 2, 0 },
        { 19, -2, -3, 1, -19, -7, 2, 26, 4, -3, 22, -6, 1, -10, 12, 4 },
        { 28, 3, -3, 1, -25, -10, 3, 49, 7, -12, 58, -10, 12, -20, 35, 10 },
        { 33, 3, -3, 1, -26, -10, 3, 55, 8, -14, 68, -11, 15, -24, 45, 12 },
        { 45, 2, -2, 0, -23, -7, 2, 55, 8, -14, 68, -11, 15, -24, 45, 12 },
        { 47, 2, -2, 0, -21, -6, 2, 55, 8, -14, 68, -11, 15, -24, 45, 12 },
        { 55, 2, -2, 0, -8, -2, 1, 43, 6, -9, 49, -8, 10, -18, 31, 8 },
        { 62, 1, -1, 0, 3, 0, 0, 25, 2, -3, 26, -4, 3, -9, 14, 3 },
        { 69, 0, 0, 0, 2, 0, 0, 10, 0, 2, 9, 0, -2, -4, 6, 0 }, { 78, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 },
        { 84, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 } };
    private static final float[][] EXAMINE = { { 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 },
        { 5, -2, -4, 0, -6, -3, 0, 17, -2, -5, 2, 0, -1, -12, 0, 0 },
        { 12, -3, -6, -1, -15, -6, -3, 57, 2, -12, 19, -4, 1, -40, -9, 6 },
        { 17, -4, -7, -2, -18, -7, -4, 78, 7, -14, 46, -10, 9, -52, -12, 10 },
        { 24, -4, -7, -2, -14, 2, 3, 88, 12, -15, 66, -11, 15, -68, 17, 27 },
        { 34, -4, -7, -2, -19, -4, -3, 74, 5, -13, 48, -8, 10, -49, -16, 9 },
        { 39, -3, -5, -1, -13, -2, -2, 54, 2, -10, 32, -5, 5, -35, -8, 6 },
        { 45, -1, -2, 0, -3, 0, 0, 20, -2, -3, 11, -2, 0, -18, 0, 0 },
        { 52, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 } };

    private static void handoff(AyanamiModel model, float[][] keys, float tick) {
        int end = 1;
        while (end < keys.length - 1 && keys[end][0] < tick) end++;
        float[] a = keys[end - 1], b = keys[end];
        float f = unit((tick - a[0]) / (b[0] - a[0]));
        if (keys == AWAKENING) f = f * f * (3 - 2 * f);
        for (int j = 0; j < HANDOFF_BONES.length; j++) {
            int i = 1 + 3 * j;
            model.rotate(
                HANDOFF_BONES[j],
                a[i] + (b[i] - a[i]) * f,
                a[i + 1] + (b[i + 1] - a[i + 1]) * f,
                a[i + 2] + (b[i + 2] - a[i + 2]) * f);
        }
    }

    private static void inspect(AyanamiModel model, float t) {
        // Lean from the waist instead of driving a knee through the rigid skirt.
        float lean = pulse(t, 3, 23, 49, 66);
        float scan = pulse(t, 8, 29, 29, 37) - pulse(t, 36, 43, 43, 52);
        model.rotate("UpperBody", -23 * lean, 0, 0);
        model.rotate("Head", 7 * lean - 12 * pulse(t, 0, 6, 6, 19), -12 * scan, 6 * scan);
        model.rotate("RightArm", 64 * lean + 6 * scan, 6 * lean, -7 * lean);
        model.rotate("LeftArm", 41 * lean, -4 * lean, -3 * lean);
    }

    private static void quiet(AyanamiModel model, AyanamiAction action, float t) {
        if (action == AyanamiAction.HUG_KNEES) {
            // This is a persistent seated loop, not a fall and rise on every wrap.
            float tuck = pulse(t, 20, 50, 60, 90);
            seat(model, 1, -16 - 6 * tuck);
            model.rotate("Head", -4 - 8 * tuck, 4 * tuck, -3 * tuck);
            model.rotate("RightArm", 58 + 4 * tuck, 16, -16);
            model.rotate("LeftArm", 54 + 4 * tuck, -15, 16);
        } else if (action == AyanamiAction.LOOK_AT_PALM) {
            float hand = pulse(t, 5, 30, 70, 95);
            float gaze = pulse(t, 12, 40, 60, 90);
            model.rotate("RightArm", 82 * hand, 6 * hand, -13 * hand);
            model.rotate("LeftArm", 5 * gaze, 0, 0);
            model.rotate("Head", -26 * gaze, -13 * gaze, 4 * gaze);
        } else {
            float head = pulse(t, 12, 33, 62, 89);
            float body = pulse(t, 18, 42, 62, 90);
            model.rotate("UpperBody", 0, 21 * body, 0);
            model.rotate("Head", 3 * head - 6 * body, 37 * head - 6 * body, -6 * body);
            model.rotate("Bangs", 0, -3 * (head - body), 0);
        }
    }

    private static void recovery(AyanamiModel model, float t) {
        float seated = pulse(t, 0, 16, 60, 100);
        float push = pulse(t, 60, 77, 80, 100);
        float sag = pulse(t, 13, 23, 23, 38);
        seat(model, seated, 7 * seated - 28 * push);
        model.rotate("Head", -15 * seated - 7 * sag + 5 * push, 0, 4 * seated);
        model.rotate("RightArm", -23 * seated + 42 * push, 0, 6 * seated);
        model.rotate("LeftArm", 26 * seated + 20 * push, 0, 9 * seated);
    }

    private static void seat(AyanamiModel model, float amount, float lean) {
        // Grounding is applied to the final geometry by the renderer. Rotate the skirt about the hips,
        // not its high waist pivot (24.825); cancel its parent's lean around MUpBody (19.7) first.
        float angle = 87 * amount;
        model.rotate("RightLeg", angle, 0, 0);
        model.rotate("LeftLeg", angle, 0, 0);
        model.rotate("MUpBody", lean, 0, 0);
        model.rotate("clothe", angle - lean, 0, 0);
        double radians = Math.toRadians(angle - lean);
        float radius = 5.125F - 2.5F * amount;
        model.move("clothe", 0, radius * (float) Math.cos(radians) - 5.125F, radius * (float) Math.sin(radians));
        model.scale("clothe", 1, 1, 1 - .2F * amount);
    }

    private static float pulse(float t, float start, float full, float release, float end) {
        return ease(t, start, full) * (1 - ease(t, release, end));
    }

    private static float ease(float t, float start, float end) {
        float x = unit((t - start) / (end - start));
        return x * x * (3 - 2 * x);
    }

    private static float unit(float value) {
        return Math.min(1, Math.max(0, value));
    }
}
