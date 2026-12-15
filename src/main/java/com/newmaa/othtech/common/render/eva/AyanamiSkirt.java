package com.newmaa.othtech.common.render.eva;

/** Bend only the free hem; the pleated waistband remains welded to the torso. Coordinates are torso-local. */
public final class AyanamiSkirt {

    private static final double HIP = AyanamiRecovery.HIP;
    private final float[] rotation = new float[3];
    private final float[] translation = new float[3];
    private double left, right, sin, cos, rootY;

    private boolean crouching;

    void prepare(RenderAyanamiRig.Clip clip, float tick) {
        if (!clip.crouches()) {
            pose(clip.recoveryTime(tick));
            return;
        }
        crouching = true;
        clip.sample("left_leg", tick, rotation);
        double fold = Math.toRadians(rotation[0] * .875);
        sin = Math.sin(fold);
        cos = Math.cos(fold);
    }

    public void pose(float tick) {
        crouching = false;
        AyanamiRecovery.sample("left_leg", tick, rotation, translation);
        left = Math.toRadians(rotation[0]);
        AyanamiRecovery.sample("right_leg", tick, rotation, translation);
        right = Math.toRadians(rotation[0]);
        AyanamiRecovery.sample("torso", tick, rotation, translation);
        sin = Math.sin(Math.toRadians(rotation[0]));
        cos = Math.cos(Math.toRadians(rotation[0]));
        rootY = translation[1];
    }

    public void deform(float x, float y, float z, float[] out) {
        out[0] = x;
        out[1] = y;
        out[2] = z;
        if (y >= .9F) return;
        if (crouching) {
            out[1] = (float) (HIP + (y - HIP) * cos - z * sin);
            out[2] = (float) ((y - HIP) * sin + z * cos);
            return;
        }
        double u = Math.min(1, Math.max(0, .5 + x / .15));
        double angle = left + (right - left) * u * u * (3 - 2 * u);
        if (angle <= 0) return;
        double fold = Math.min(1, angle / 1.25);
        double length = HIP - y + .055 * fold;
        double c = Math.cos(angle), s = Math.sin(angle);
        double dy = HIP - length * c - z * s;
        double dz = -length * s + z * c;
        // A lifted knee carries the front pleat up and forward. The rear pleat stays under the seat.
        double back = Math.max(0, Math.min(1, .5 + z / .23));
        double gather = back * fold;
        dy += gather * (HIP - .135 - dy);
        dz += gather * (.105 - dz);
        if (z < 0 && angle > 1.25) dz = Math.min(dz, -.18 - .09 * Math.min(1, angle - 1.25));
        double clearance = cos * dy - sin * dz + rootY;
        if (clearance < .003) {
            dy += cos * (.003 - clearance);
            dz -= sin * (.003 - clearance);
        }
        out[1] = (float) dy;
        out[2] = (float) dz;
    }
}
