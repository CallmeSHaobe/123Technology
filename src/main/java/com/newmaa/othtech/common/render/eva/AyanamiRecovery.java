package com.newmaa.othtech.common.render.eva;

/** In-place fall, relaxed seat and leg-driven recovery for the layered Ayanami rig. */
public final class AyanamiRecovery {

    private static final double HIP = .9327693125;
    private static final double THIGH = .4387436875;
    private static final double SHIN = .494922625;
    private static final double TOE = -.10319309;
    private static final double HEEL = .05595325;
    private static final double SHOULDER = .5651056875;
    private static final double UPPER_ARM = .3090804687;
    private static final double ELBOW_Z = .0095234375;
    // The ring fingertip bears the seated contact on the relaxed V7 hand (forearm vertex 247).
    private static final double CONTACT_X = .24818505859375;
    private static final double PALM = 1.1887945313 - .7720947265625;
    private static final double PALM_Z = .04474765625 - .0178724375;
    private static final double SEAT_Z = .16;
    private static final double HAND_Z = SEAT_Z + .062;
    // Tick, left thigh, left shin, right shin, torso, head (absolute pitch), free upper arm, elbow.
    private static final double[][] POSES = { { 0, 0, 0, 0, 0, 0, 0, 0 }, { 3, 17, -8, -3, -5, -8, 12, 14 },
        { 6, 52, -19, 8, 1, -5, -12, 18 }, { 9, 96, -22, 43, 8, 1, -25, 27 }, { 11, 128, 12, 70, 12, 3, -34, 49 },
        { 13, 144, 34, 86, 11, 0, -28, 58 }, { 16, 146, 36, 87.5, 7, -8, -28, 58 },
        { 23, 146, 36, 87.5, 6, -15, -28, 58 }, { 38, 146, 36, 87.5, 7.5, -10, -28, 58 },
        { 51, 146, 36, 87.5, 6.5, -12, -28, 58 }, { 60, 146, 36, 87.5, 7, -8, -28, 63 },
        { 63, 145, 35, 87, 2, -13, -20, 62 }, { 67, 141, 19, 76, -10, -18, -8, 55 },
        { 71, 132, -6, 57, -20, -25, 3, 45 }, { 75, 118, -26, 30, -26, -26, 17, 34 },
        { 80, 100, -34, -7, -29, -22, 24, 30 }, { 84, 84, -33, -27, -30, -17, 31, 28 },
        { 89, 60, -27, -26, -22, -11, 17, 19 }, { 95, 25, -12, -12, -9, -4, -4, 9 }, { 98, 6, -3, -3, -2, 1, -3, 4 },
        { 100, 0, 0, 0, 0, 0, 0, 0 } };

    private AyanamiRecovery() {}

    /** Local XYZ degrees and parent-space block offsets; neutral outside the hundred-tick action. */
    public static void sample(String bone, float elapsed, float[] rotation, float[] translation) {
        rotation[0] = rotation[1] = rotation[2] = 0;
        translation[0] = translation[1] = translation[2] = 0;
        if (!(elapsed > 0 && elapsed < 100)) return;
        int i = 0;
        while (elapsed > POSES[i + 1][0]) i++;
        double lean = curve(i, 4, elapsed);
        double left = curve(i, 1, elapsed);
        double shin = curve(i, 2, elapsed);
        // Anchor the left toe during the roll onto the ball of the foot. Preserve the neutral
        // mesh's 0.000897-block sole overhang at the two action seams only.
        double support = THIGH * cos(left) + shoe(shin);
        double y = support + (HIP - THIGH - SHIN) * (1 - smooth(Math.min(elapsed, 100 - elapsed) / 3));
        double z = THIGH * sin(left) + SHIN * sin(shin) + TOE * (1 - cos(shin));
        // Slide the left foot forward into a comfortable heel rest. Gather it back under the
        // knee while leaning forward, before straightening the legs. No sudden root shift.
        double seated = smooth((elapsed - 6) / 7) * smooth((79 - elapsed) / 7);
        z += (SEAT_Z - z) * seated;
        switch (bone) {
            case "torso":
                translation[1] = (float) (y - HIP * cos(lean));
                translation[2] = (float) (z - HIP * sin(lean));
                rotation[0] = (float) lean;
                break;
            case "head":
                rotation[0] = (float) (curve(i, 5, elapsed) - lean);
                break;
            case "left_leg":
                rotation[0] = (float) (left - lean);
                break;
            case "left_shin":
                rotation[0] = (float) (shin - left);
                break;
            case "right_leg":
            case "right_shin":
                // Release the right heel as it is drawn under the body rather than scraping it back.
                double rightShin = shin + (curve(i, 3, elapsed) - shin) * smooth(elapsed / 5);
                double lift = .032 * smooth((elapsed - 68) / 8) * smooth((85 - elapsed) / 9);
                double right = acos((support - lift - shoe(rightShin)) / THIGH);
                rotation[0] = (float) (bone.equals("right_leg") ? right - lean : rightShin - right);
                break;
            case "left_arm":
            case "right_arm":
            case "left_elbow":
            case "right_elbow":
                arm(i, elapsed, lean, y, z, bone.endsWith("arm"), bone.startsWith("right"), rotation);
                break;
            default:
                break;
        }
    }

    private static double shoe(double pitch) {
        return SHIN * cos(pitch) + (pitch < 0 ? TOE : HEEL) * sin(pitch);
    }

    private static void arm(int i, double time, double lean, double y, double z, boolean upper, boolean right,
        float[] r) {
        double pitch = curve(i, 6, time), bend = curve(i, 7, time);
        // Swing the entire arm out from the shoulder, keeping the sleeve connected to the torso.
        double height = y + SHOULDER * cos(lean) - .008349 * sin(lean);
        double restX = CONTACT_X - .1591664687;
        double handX = restX + (.3 - CONTACT_X) * smooth((time - 5) / 8) * smooth((79 - time) / 12);
        double down = Math.sqrt(height * height + handX * handX - restX * restX);
        double roll = (right ? 1 : -1) * Math.toDegrees(Math.atan2(handX, height) - Math.atan2(restX, down));
        double weight = smooth((time - 10) / 3) * smooth((67 - time) / 6);
        if (weight > 0) {
            double reach = HAND_Z - (z + SHOULDER * sin(lean) + .008349 * cos(lean));
            // Place the palm edge by the hip. The shoulder follows the torso throughout;
            // there is no shoulder drop or push-up. Ease out of contact as the chest comes forward.
            double reachLength = Math.hypot(down, reach);
            double d = reachLength <= .672 ? reachLength : .672 + .009 * Math.tanh((reachLength - .672) / .009);
            double aim = Math.toDegrees(Math.atan2(-reach, down));
            double a = Math.hypot(UPPER_ARM, ELBOW_Z), b = Math.hypot(PALM, PALM_Z);
            double u = aim - acos((d * d + a * a - b * b) / (2 * d * a))
                + Math.toDegrees(Math.atan2(ELBOW_Z, UPPER_ARM));
            double v = aim + acos((d * d + b * b - a * a) / (2 * d * b)) + Math.toDegrees(Math.atan2(PALM_Z, PALM));
            pitch += (u - pitch) * weight;
            bend += (v - u - bend) * weight;
        }
        if (upper) {
            // Convert torso-relative Rx(-lean) Rz(roll) Rx(pitch) to the renderer's XYZ channels.
            r[0] = (float) (pitch - Math.toDegrees(Math.atan2(sin(lean) * cos(roll), cos(lean))));
            r[1] = (float) Math.toDegrees(Math.asin(sin(lean) * sin(roll)));
            r[2] = (float) Math.toDegrees(Math.atan2(cos(lean) * sin(roll), cos(roll)));
        } else {
            r[0] = (float) bend;
        }
    }

    private static double curve(int i, int channel, double time) {
        double[] a = POSES[i], b = POSES[i + 1];
        double dt = b[0] - a[0], u = (time - a[0]) / dt;
        return a[channel] + (b[channel] - a[channel]) * smooth(u)
            + dt * u * (1 - u) * ((1 - u) * tangent(i, channel) - u * tangent(i + 1, channel));
    }

    private static double tangent(int i, int c) {
        if (i == 0 || i == POSES.length - 1) return 0;
        double[] a = POSES[i - 1], b = POSES[i], d = POSES[i + 1];
        double incoming = (b[c] - a[c]) / (b[0] - a[0]), outgoing = (d[c] - b[c]) / (d[0] - b[0]);
        return incoming * outgoing <= 0 ? 0 : 2 * incoming * outgoing / (incoming + outgoing);
    }

    private static double smooth(double u) {
        u = Math.max(0, Math.min(1, u));
        return u * u * (3 - 2 * u);
    }

    private static double sin(double degrees) {
        return Math.sin(Math.toRadians(degrees));
    }

    private static double cos(double degrees) {
        return Math.cos(Math.toRadians(degrees));
    }

    private static double acos(double c) {
        return Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, c))));
    }
}
