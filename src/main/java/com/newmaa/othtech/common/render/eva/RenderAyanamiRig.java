package com.newmaa.othtech.common.render.eva;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.Gson;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiAction;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiBounds;

/** Rigid, hierarchical bones in the standing OBJ's coordinate system. */
public final class RenderAyanamiRig {

    public static final String HELD_ITEM_SOCKET = "right_hand";
    public static final float LONGINUS_GRIP_PITCH = -75F;

    private List<Bone> bones;
    private Map<String, Clip> clips;
    private transient Bone root;
    private transient Set<String> meshNames;

    public static RenderAyanamiRig read(Reader reader) {
        RenderAyanamiRig rig = new Gson().fromJson(reader, RenderAyanamiRig.class);
        require(rig != null, "Missing Ayanami rig");
        rig.bind();
        return rig;
    }

    public Bone root() {
        return root;
    }

    public boolean matchesMeshes(Set<String> names) {
        return meshNames.equals(names);
    }

    public Clip clip(AyanamiAction action) {
        return clips.get(action.getId());
    }

    private void bind() {
        require(bones != null && !bones.isEmpty(), "Missing bones");
        Map<String, Bone> byName = new HashMap<>();
        meshNames = new HashSet<>();
        for (Bone bone : bones) {
            require(
                bone != null && bone.name != null && !bone.name.isEmpty() && !byName.containsKey(bone.name),
                "Invalid or duplicate bone");
            require(bone.pivot != null && bone.pivot.length == 3, "Invalid pivot for " + bone.name);
            for (float coordinate : bone.pivot) {
                require(Float.isFinite(coordinate), "Non-finite pivot for " + bone.name);
            }
            if (bone.pupilTravel != null) {
                float[] travel = bone.pupilTravel;
                require(
                    "head".equals(bone.parent) && travel.length == 3 && travel[0] > 0 && travel[1] > 0,
                    "Invalid pupil travel for " + bone.name);
                for (float value : travel) require(Float.isFinite(value), "Non-finite pupil travel for " + bone.name);
            }
            require(
                Float.isFinite(bone.pupilHorizontalSlope)
                    && (bone.pupilTravel != null || bone.pupilHorizontalSlope == 0),
                "Invalid horizontal pupil slope for " + bone.name);
            if (bone.pupilUpTravel != null) {
                require(
                    bone.pupilTravel != null && Float.isFinite(bone.pupilUpTravel) && bone.pupilUpTravel >= 0,
                    "Invalid upward pupil travel for " + bone.name);
            }
            require(bone.meshes != null, "Missing mesh list for " + bone.name);
            for (String mesh : bone.meshes) {
                require(mesh != null && !mesh.isEmpty() && meshNames.add(mesh), "Invalid or duplicate mesh " + mesh);
            }
            if (bone.parent == null) {
                require(root == null, "Multiple root bones");
                root = bone;
            } else {
                Bone parent = byName.get(bone.parent);
                require(parent != null, "Parent must precede " + bone.name);
                parent.children.add(bone);
            }
            byName.put(bone.name, bone);
        }
        require(root != null && !meshNames.isEmpty(), "No root or mesh binding");
        Bone socket = byName.get(HELD_ITEM_SOCKET);
        Bone socketParent = socket == null ? null : byName.get(socket.parent);
        require(
            socketParent != null && socket.meshes.length == 0
                && ("right_arm".equals(socketParent.name)
                    || ("right_elbow".equals(socketParent.name) && "right_arm".equals(socketParent.parent))),
            "Missing held item socket under the right arm or elbow");
        require(clips != null, "Missing clips");
        for (AyanamiAction action : AyanamiAction.values()) {
            if (action.isQuiet() || action.isRecovery()) {
                // These clips share the tick clock, not the OBJ tracks: Quiet has a deformed mesh cache,
                // and recovery is solved from physical contacts.
                Clip timed = new Clip();
                timed.duration = action.isQuiet() ? AyanamiAction.QUIET_TICKS
                    : action == AyanamiAction.RISE ? AyanamiBounds.RISE_TICKS : AyanamiBounds.RISE_START_TICK;
                timed.tracks = new HashMap<>();
                clips.put(action.getId(), timed);
            }
            Clip clip = clip(action);
            require(clip != null && clip.duration > 0 && clip.tracks != null, "Invalid clip " + action.getId());
            clip.action = action;
            if (action == AyanamiAction.STANDING) {
                require(clip.translations == null || clip.translations.isEmpty(), "Idle cannot move the root");
                for (String bone : clip.tracks.keySet()) {
                    require(bone.endsWith("_arm") || bone.endsWith("_elbow"), "Idle must leave gaze and gait free");
                }
            }
            validateTracks(clip.tracks, byName, clip.duration);
            if (clip.translations != null) validateTracks(clip.translations, byName, clip.duration);
        }
    }

    private static void validateTracks(Map<String, float[][]> tracks, Map<String, Bone> byName, int duration) {
        for (Map.Entry<String, float[][]> track : tracks.entrySet()) {
            require(byName.containsKey(track.getKey()), "Unknown animated bone " + track.getKey());
            validateFrames(track.getValue(), duration);
        }
    }

    private static void validateFrames(float[][] frames, int duration) {
        require(frames != null && frames.length >= 2, "A track needs start and end frames");
        float previous = -1;
        for (float[] frame : frames) {
            require(frame != null && frame.length == 4, "Expected [tick, x, y, z] keyframe");
            for (float value : frame) {
                require(Float.isFinite(value), "Non-finite keyframe");
            }
            require(frame[0] > previous, "Keyframe times must increase");
            previous = frame[0];
        }
        float[] first = frames[0];
        float[] last = frames[frames.length - 1];
        require(first[0] == 0 && last[0] == duration, "Track must span the whole clip");
        for (int axis = 1; axis <= 3; axis++) {
            require(first[axis] == last[axis], "Track must end at its starting transform");
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalArgumentException(message);
    }

    static boolean blendsJoint(String mesh) {
        return mesh.endsWith("_arm") || mesh.endsWith("_upper_leg") || mesh.endsWith("_calf");
    }

    /** Smooth the duplicated seam into its child surface. All distances are metres in the bind OBJ. */
    public static float jointWeight(String mesh, float x, float y) {
        float t;
        if ("hair_back".equals(mesh)) t = (y - 1.45F) / .23F;
        else if (mesh.endsWith("_arm")) {
            t = Math.max((1.356F - y) / .09F, (Math.abs(x) - .186F) / .04F);
        } else if (mesh.endsWith("_upper_leg")) t = (.936F - y) / .075F;
        else if (mesh.endsWith("_calf")) t = (.602F - y) / .054F;
        else return 1;
        t = Math.max(0, Math.min(t, 1));
        return t * t * (3 - 2 * t);
    }

    public static final class Bone {

        String name;
        String parent;
        float[] pivot;
        String[] meshes;
        // [maximum local X, maximum downward Y, dZ/dY] for rigid planar pupils.
        float[] pupilTravel;
        float pupilHorizontalSlope;
        Float pupilUpTravel;
        public final transient List<Bone> children = new ArrayList<>();

        public String name() {
            return name;
        }

        public String parent() {
            return parent;
        }

        public float[] pivot() {
            return pivot.clone();
        }

        public String[] meshes() {
            return meshes.clone();
        }

        public float[] pupilTravel() {
            return pupilTravel == null ? null : pupilTravel.clone();
        }

        public float pupilHorizontalSlope() {
            return pupilHorizontalSlope;
        }

        public List<Bone> children() {
            return java.util.Collections.unmodifiableList(children);
        }

        public float maxPupilUpTravel() {
            return pupilUpTravel == null ? pupilTravel[1] : pupilUpTravel;
        }
    }

    /** Target eye position expressed in the coordinate system of the currently rendered bone. */
    public static final class Gaze {

        private final double x;
        private final double y;
        private final double z;

        public Gaze(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public static Gaze fromWorldOffset(double x, double y, double z, float modelYaw) {
            double angle = Math.toRadians(modelYaw);
            double cosine = Math.cos(angle), sine = Math.sin(angle);
            return new Gaze(cosine * x - sine * z, y, sine * x + cosine * z);
        }

        /** Undo authored translation before undoing the pivot rotation. */
        public Gaze withoutTranslation(float[] translation) {
            return new Gaze(x - translation[0], y - translation[1], z - translation[2]);
        }

        public Gaze inBoneSpace(float[] pivot, float[] rotation) {
            // Undo the renderer's Z/Y/X matrix in that order on the target point.
            double x = this.x - pivot[0], y = this.y - pivot[1], z = this.z - pivot[2];
            if (rotation[2] != 0) {
                double angle = Math.toRadians(rotation[2]);
                double cosine = Math.cos(angle), sine = Math.sin(angle);
                double nextX = cosine * x + sine * y;
                y = cosine * y - sine * x;
                x = nextX;
            }
            if (rotation[1] != 0) {
                double angle = Math.toRadians(rotation[1]);
                double cosine = Math.cos(angle), sine = Math.sin(angle);
                double nextX = cosine * x - sine * z;
                z = sine * x + cosine * z;
                x = nextX;
            }
            if (rotation[0] != 0) {
                double angle = Math.toRadians(rotation[0]);
                double cosine = Math.cos(angle), sine = Math.sin(angle);
                double nextY = cosine * y + sine * z;
                z = cosine * z - sine * y;
                y = nextY;
            }
            return new Gaze(x + pivot[0], y + pivot[1], z + pivot[2]);
        }

        public boolean pupilOffset(Bone eye, float[] result) {
            double dx = x - eye.pivot[0], dy = y - eye.pivot[1], dz = z - eye.pivot[2];
            float[] travel = eye.pupilTravel;
            double slope = travel[2], across = eye.pupilHorizontalSlope;
            double upScale = Math.sqrt(1 + slope * slope);
            double normalScale = Math.sqrt(1 + slope * slope + across * across);
            double forward = (across * dx + slope * dy - dz) / normalScale;
            if (forward <= 0.02875) return false; // Behind the face or too close to resolve a look direction.
            double up = (dy + slope * dz) / upScale;
            // The horizontal tangent is perpendicular to both the normal and the vertical tangent.
            double right = ((1 + slope * slope) * dx - across * slope * dy + across * dz) / (upScale * normalScale);
            double horizontal = right / (forward * 0.55);
            double vertical = up / (forward * 0.40);
            double limit = Math.max(1, Math.hypot(horizontal, vertical));
            result[0] = (float) (travel[0] * horizontal / limit);
            float verticalTravel = vertical < 0 ? travel[1] : eye.maxPupilUpTravel();
            result[1] = (float) (verticalTravel * vertical / limit);
            result[2] = travel[2] * result[1] + eye.pupilHorizontalSlope * result[0];
            return result[0] != 0 || result[1] != 0;
        }
    }

    public static final class Clip {

        private transient AyanamiAction action;
        private int duration;

        boolean crouches() {
            return action == AyanamiAction.INSPECT_MACHINE;
        }

        float recoveryTime(float tick) {
            if (action == AyanamiAction.RISE) return AyanamiBounds.RISE_START_TICK + tick;
            return action == AyanamiAction.DOWNED ? tick : -1;
        }

        private boolean linear;
        private Map<String, float[][]> tracks;
        private Map<String, float[][]> translations;

        public float loopTime(long elapsedTicks, float partialTick) {
            if (elapsedTicks < 0) return 0;
            return (elapsedTicks % duration + partialTick) % duration;
        }

        public float oneShotTime(long elapsedTicks, float partialTick) {
            return elapsedTicks < 0 ? 0 : Math.min(duration, elapsedTicks + partialTick);
        }

        /** Authored poses own the bone and its distal hinge. Walking fills only unkeyed channels. */
        public void samplePose(String bone, float tick, float phase, float weight, float aimYaw, float aimPitch,
            float[] rotation, float[] translation) {
            if (action.isRecovery()) {
                AyanamiRecovery.sample(bone, recoveryTime(tick), rotation, translation);
                return;
            }
            if (animated(bone) || parentPosed(bone)) {
                sample(bone, tick, rotation);
                sampleTranslation(bone, tick, translation);
                // Keep passive arm motion at rest, fading to the existing gait at full stride.
                if (weight > 0 && (bone.endsWith("_arm") || bone.endsWith("_elbow"))
                    && (action == AyanamiAction.STANDING || action == AyanamiAction.NOD
                        || action == AyanamiAction.LOOK_AROUND
                        || (action == AyanamiAction.WAVE && bone.startsWith("left_")))) {
                    float rest = 1 - Math.min(1, weight);
                    float x = rotation[0] * rest, y = rotation[1] * rest, z = rotation[2] * rest;
                    AyanamiWalk.sample(bone, phase, weight, rotation, translation);
                    rotation[0] += x;
                    rotation[1] += y;
                    rotation[2] += z;
                }
                return;
            }
            AyanamiWalk.sample(bone, phase, weight, rotation, translation);
            if ("head".equals(bone)) {
                rotation[0] += aimPitch;
                rotation[1] += aimYaw;
            }
        }

        private boolean animated(String bone) {
            return tracks.containsKey(bone) || (translations != null && translations.containsKey(bone));
        }

        private boolean parentPosed(String bone) {
            return ("right_shin".equals(bone) && animated("right_leg"))
                || ("left_shin".equals(bone) && animated("left_leg"))
                || ("right_elbow".equals(bone) && animated("right_arm"))
                || ("left_elbow".equals(bone) && animated("left_arm"));
        }

        public void sample(String bone, float tick, float[] rotation) {
            sampleTrack(tracks.get(bone), tick, rotation);
        }

        /** Sample the bone's offset in blocks, in its parent's coordinate system. */
        public void sampleTranslation(String bone, float tick, float[] translation) {
            sampleTrack(translations == null ? null : translations.get(bone), tick, translation);
            if (crouches() && "torso".equals(bone)) {
                // Rotation keys are still authored, but the old foot-lock translations assume a lower knee.
                // Reconstruct the new root in the same pitch-only plane as the two symmetric leg chains.
                sample("torso", tick, translation);
                float lean = translation[0];
                sample("left_leg", tick, translation);
                float leg = translation[0];
                sample("left_shin", tick, translation);
                AyanamiRecovery.plantFeet(lean, leg, translation[0], translation);
                translation[0] = 0;
            }
        }

        private void sampleTrack(float[][] frames, float tick, float[] result) {
            if (frames == null) {
                result[0] = result[1] = result[2] = 0;
                return;
            }
            int i = 1;
            while (i < frames.length - 1 && tick > frames[i][0]) i++;
            float[] from = frames[i - 1];
            float[] to = frames[i];
            float t = Math.max(0, Math.min(1, (tick - from[0]) / (to[0] - from[0])));
            // The original Bezier clips use level handles a third of the way along each interval.
            if (!linear) t = t * t * (3 - 2 * t);
            for (int axis = 0; axis < 3; axis++) {
                result[axis] = from[axis + 1] + (to[axis + 1] - from[axis + 1]) * t;
            }
        }
    }
}
