package com.newmaa.othtech.common.render;

import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import javax.imageio.ImageIO;

import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiAction;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiBlink;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiBounds;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiFollow;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiIdlePose;
import com.newmaa.othtech.common.render.eva.AyanamiExpressionCheck;
import com.newmaa.othtech.common.render.eva.AyanamiPortraitCheck;
import com.newmaa.othtech.common.render.eva.AyanamiQuiet;
import com.newmaa.othtech.common.render.eva.AyanamiSkirt;
import com.newmaa.othtech.common.render.eva.AyanamiWalk;
import com.newmaa.othtech.common.render.eva.RenderAyanamiRig;

/** Offline checks for the actual shipped rig and mesh; no Minecraft or OpenGL context. */
public final class AyanamiRigCheck {

    public static void main(String[] args) throws Exception {
        RenderAyanamiRig rig;
        try (BufferedReader reader = resource("Ayanami.rig.json")) {
            rig = RenderAyanamiRig.read(reader);
        }
        Map<String, List<double[][]>> meshes = readMeshes("Ayanami.obj", child(rig.root(), "head").pivot());
        int faces = meshes.values()
            .stream()
            .mapToInt(List::size)
            .sum();
        check(rig.matchesMeshes(meshes.keySet()), "Every group must be bound exactly once");
        AyanamiPortraitCheck.run(meshes);
        AyanamiExpressionCheck.run();
        check(meshes.size() == 21 && faces > 20000, "Expected the full PX30A mesh including its nape");
        for (Map.Entry<String, List<double[][]>> mesh : meshes.entrySet()) {
            check(
                !mesh.getValue()
                    .isEmpty(),
                "Unpopulated part: " + mesh.getKey());
            if (mesh.getKey()
                .endsWith("_forearm")) checkFingerSegments(mesh.getValue(), mesh.getKey());
        }
        near(
            AyanamiBounds.STANDING_HEIGHT,
            (float) meshes.values()
                .stream()
                .flatMap(List::stream)
                .flatMap(java.util.Arrays::stream)
                .mapToDouble(point -> point[1])
                .max()
                .orElseThrow(AssertionError::new));
        check(
            java.util.Arrays.asList(
                rig.root()
                    .meshes())
                .contains("neck"),
            "Neck must stay on the torso");
        check(
            rig.root()
                .children()
                .size() == 5,
            "Missing body joints");
        // Authored root rotates at the feet, not the torso mesh origin.
        for (float axis : rig.root()
            .pivot()) near(0, axis);
        checkBodyProportions(rig, meshes);
        checkGarmentFit(rig, meshes);
        checkEyes(rig, meshes);
        checkBlink(rig, meshes, readMeshes("AyanamiBlink.obj", null).get("blink_lids"));
        check(AyanamiAction.fromId("") == AyanamiAction.STANDING, "Legacy state defaults to standing");
        AyanamiAction action = AyanamiAction.STANDING;
        for (AyanamiAction expected : new AyanamiAction[] { AyanamiAction.STANDING, AyanamiAction.NOD,
            AyanamiAction.LOOK_AROUND, AyanamiAction.WAVE, AyanamiAction.HUG_KNEES, AyanamiAction.LOOK_AT_PALM,
            AyanamiAction.TURN_TO_SOUND }) {
            check(action == expected && AyanamiAction.fromId(action.getId()) == action, "Invalid preset ID or order");
            action = action.next();
        }
        check(action == AyanamiAction.STANDING, "Action cycle must wrap");

        float[] rotation = new float[3];
        RenderAyanamiRig.Clip nod = rig.clip(AyanamiAction.NOD);
        nod.sample("head", 4.5f, rotation);
        near(-8.5f, rotation[0]);
        nod.sample("head", 9, rotation);
        near(-17, rotation[0]);
        nod.sample("left_arm", 18, rotation);
        near(0, rotation[0]);
        near(0, rotation[1]);
        near(0, rotation[2]);
        near(0.5f, nod.loopTime(76, 0.5f));
        near(0, nod.loopTime(-1, 0.5f));
        rig.clip(AyanamiAction.LOOK_AROUND)
            .sample("head", 19, rotation);
        near(24, rotation[1]);
        rig.clip(AyanamiAction.WAVE)
            .sample("right_arm", 16, rotation);
        near(54, rotation[2]);
        for (int tick = 16; tick <= 44; tick++) {
            RenderAyanamiRig.Clip waving = rig.clip(AyanamiAction.WAVE);
            waving.sampleTranslation("right_arm", tick, rotation);
            check(rotation[0] <= -.035F && rotation[1] < 0, "Sleeve root detached during wave");
            waving.sample("right_arm", tick, rotation);
            check(rotation[2] <= 56 && rotation[2] >= 50, "Wave must come from the forearm");
        }

        checkIdlePose();
        checkFollowing();
        for (AyanamiAction gesture : AyanamiAction.values()) {
            if (gesture.isRecovery() || gesture.isQuiet()) continue;
            RenderAyanamiRig.Clip clip = rig.clip(gesture);
            int end = (int) clip.oneShotTime(200, 0);
            for (String hinge : new String[] { "right_elbow", "left_elbow" }) {
                float peak = 0;
                for (int i = 0; i <= end; i++) {
                    clip.sample(hinge, i, rotation);
                    for (float axis : rotation) {
                        if (i == 0 || i == end) near(0, axis);
                        peak = Math.max(peak, Math.abs(axis));
                    }
                }
                check(peak > 3, gesture + " must articulate " + hinge);
            }
        }
        RenderAyanamiRig.Clip standing = rig.clip(AyanamiAction.STANDING);
        standing.sample("right_arm", 0, rotation);
        near(0, rotation[2]);
        AyanamiWalk.Clock clock = new AyanamiWalk.Clock();
        clock.tick(0.1F);
        near(AyanamiWalk.phase(0.05F), clock.at(0.5F));
        for (int tick = 0; tick < 40; tick++) {
            float end = clock.at(1);
            clock.tick(1);
            near(end, clock.at(0));
            float advance = clock.at(1) - end;
            near(AyanamiWalk.phase(0.22F), advance < 0 ? advance + 1 : advance);
        }
        clock.tick(0);
        near(clock.at(0), clock.at(1));
        checkWalk(rig, meshes);
        checkRecovery(rig, meshes);
        checkHeldItem(rig, meshes);
        RenderAyanamiRig.Clip strike = rig.clip(AyanamiAction.STRIKE);
        strike.sample("right_arm", 4, rotation);
        near(72, rotation[0]);
        strike.sample(RenderAyanamiRig.HELD_ITEM_SOCKET, 4, rotation);
        near(15, rotation[0]);
        near(10, strike.oneShotTime(30, 0.5F));
        RenderAyanamiRig.Clip thrust = rig.clip(AyanamiAction.THRUST);
        thrust.sample("right_arm", 3, rotation);
        near(79, rotation[0]);
        thrust.sample(RenderAyanamiRig.HELD_ITEM_SOCKET, 3, rotation);
        near(-105, rotation[0]);
        double[] shaft = heldItemDirection(thrust, 3);
        check(shaft[2] < -0.95, "Longinus must point forward, not upward, on the thrust hit frame");
        near(14, thrust.oneShotTime(30, 0.5F));
        checkInteractionClips(rig, meshes);
        checkQuiet(rig, meshes);
        System.out.println(
            "Ayanami rig: " + faces + " OBJ faces; clips, translations, gait, gaze, blink, garments and grip verified");
    }

    /** Sample the same composed channel used by rendering, then transform real OBJ points child first. */
    private static final class WalkPose {

        final float[] pivot, rotation = new float[3], offset = new float[3];

        WalkPose(RenderAyanamiRig.Clip clip, RenderAyanamiRig.Bone bone, float tick) {
            pivot = bone.pivot();
            clip.samplePose(bone.name(), tick, .25F, 1, 30, 12, rotation, offset);
        }

        WalkPose(RenderAyanamiRig.Clip clip, RenderAyanamiRig.Bone bone, float phase, float weight) {
            pivot = bone.pivot();
            clip.samplePose(bone.name(), 0, phase, weight, 0, 0, rotation, offset);
        }

        double[] apply(double[] point) {
            double[] result = rotatePoint(point, pivot, rotation);
            for (int i = 0; i < 3; i++) result[i] += offset[i];
            return result;
        }
    }

    private static void checkRecovery(RenderAyanamiRig rig, Map<String, List<double[][]>> meshes) {
        AyanamiSkirt skirt = new AyanamiSkirt();
        float[] folded = new float[3];
        RenderAyanamiRig.Bone root = rig.root();
        RenderAyanamiRig.Bone neck = child(root, "head");
        float[] leftEye = child(neck, "left_eye").pivot(), rightEye = child(neck, "right_eye").pivot();
        double[] center = { 0, (leftEye[1] + rightEye[1]) / 2, (leftEye[2] + rightEye[2]) / 2 };
        List<double[]> crownPoints = new ArrayList<>();
        for (double[][] face : meshes.get("head")) {
            for (double[] point : face) if (point[1] > 1.78) crownPoints.add(point);
        }
        near(AyanamiBounds.STANDING_HEIGHT, AyanamiBounds.height(-1));
        near(AyanamiBounds.STANDING_EYE_HEIGHT, AyanamiBounds.eyeHeight(100));
        for (AyanamiAction action : new AyanamiAction[] { AyanamiAction.DOWNED, AyanamiAction.RISE }) {
            check(
                action.isOneShot() && AyanamiAction.fromId(action.getId()) == AyanamiAction.STANDING,
                "Recovery must not be a statue preset");
            RenderAyanamiRig.Clip clip = rig.clip(action);
            int start = action == AyanamiAction.DOWNED ? 0 : AyanamiBounds.RISE_START_TICK;
            int end = start == 0 ? AyanamiBounds.RISE_START_TICK : AyanamiBounds.DOWNED_TICKS;
            near(end - start, clip.oneShotTime(200, 0));
            for (int i = start; i <= end; i++) {
                float tick = i - start;
                WalkPose torso = new WalkPose(clip, root, tick);
                WalkPose head = new WalkPose(clip, neck, tick);
                double crown = 0;
                for (double[] point : crownPoints) crown = Math.max(crown, torso.apply(head.apply(point))[1]);
                check(Math.abs(crown - AyanamiBounds.height(i)) < .003, "Wrong box height at " + i);
                double[] eyes = torso.apply(head.apply(center));
                check(Math.abs(eyes[1] - AyanamiBounds.eyeHeight(i)) < .00001, "Wrong eye height at " + i);
                skirt.pose(i);
                for (double[][] face : meshes.get("skirt")) {
                    for (double[] v : face) {
                        skirt.deform((float) v[0], (float) v[1], (float) v[2], folded);
                        double[] point = torso.apply(new double[] { folded[0], folded[1], folded[2] });
                        check(point[1] >= -.001, "Skirt below ground at " + i);
                    }
                }
                if (i < 13 || i > 67) continue;
                for (String side : new String[] { "right", "left" }) {
                    RenderAyanamiRig.Bone shoulder = child(root, side + "_arm");
                    WalkPose arm = new WalkPose(clip, shoulder, tick);
                    WalkPose elbow = new WalkPose(clip, child(shoulder, side + "_elbow"), tick);
                    double[] palm = { 0, Double.POSITIVE_INFINITY, 0 };
                    for (double[][] face : meshes.get(side + "_forearm")) {
                        for (double[] v : face) {
                            double[] point = torso.apply(arm.apply(elbow.apply(v)));
                            if (point[1] < palm[1]) palm = point;
                        }
                    }
                    if (i <= 61) {
                        near(side.equals("right") ? .24F : -.24F, (float) palm[0]);
                        near(0, (float) palm[1]);
                        near(.222F, (float) palm[2]);
                    } else {
                        check(palm[1] > 0, "Hand still bearing weight during rise at " + i);
                    }
                    if (i < 16 || i > 60) continue;
                    RenderAyanamiRig.Bone hip = child(root, side + "_leg");
                    WalkPose leg = new WalkPose(clip, hip, tick);
                    WalkPose shin = new WalkPose(clip, child(hip, side + "_shin"), tick);
                    boolean left = side.equals("left");
                    check(left ? shin.rotation[0] < -74 : Math.abs(shin.rotation[0]) < 12, "Wrong seated knee");
                    double[] seat = torso.apply(new double[] { 0, hip.pivot()[1], 0 });
                    check(
                        seat[1] > .036 && seat[1] < .055 && Math.abs(seat[2] - palm[2]) < .07,
                        "Seat must rest on the floor, with hands beside the hips");
                    double foot = Double.POSITIVE_INFINITY;
                    for (double[][] face : meshes.get(side + "_shoe")) {
                        for (double[] v : face) foot = Math.min(foot, torso.apply(leg.apply(shin.apply(v)))[1]);
                    }
                    check(Math.abs(foot) < .001, "Shoe lost contact at " + i);
                }
            }
        }
    }

    private static void checkWalk(RenderAyanamiRig rig, Map<String, List<double[][]>> meshes) {
        near(0, AyanamiWalk.phase(0));
        near(.5F, AyanamiWalk.phase(4 * .37F));
        near(0, AyanamiWalk.phase(4 * .74F));
        near(.75F, AyanamiWalk.phase(-4 * .185F));
        near(0, AyanamiWalk.weight(-1));
        near(0, AyanamiWalk.weight(0));
        near(.5F, AyanamiWalk.weight(.2F));
        near(1, AyanamiWalk.weight(2));
        RenderAyanamiRig.Clip walk = rig.clip(AyanamiAction.STANDING);
        float[] r = new float[3], t = new float[3], other = new float[3], shift = new float[3];
        for (String bone : new String[] { "torso", "head", "right_arm", "left_arm", "right_elbow", "left_elbow",
            "right_leg", "left_leg", "right_shin", "left_shin", RenderAyanamiRig.HELD_ITEM_SOCKET }) {
            // Wrapping phase 1 to 0 alone can hide a discontinuity just before the end of the curve.
            AyanamiWalk.sample(bone, .99999F, 1, r, t);
            AyanamiWalk.sample(bone, .00001F, 1, other, shift);
            for (int i = 0; i < 3; i++) {
                check(Math.abs(r[i] - other[i]) < .01, "Rotation jumps at cycle seam: " + bone);
                check(Math.abs(t[i] - shift[i]) < .0001, "Translation jumps at cycle seam: " + bone);
            }
            for (int step = 0; step < 80; step++) {
                float p = step / 80F;
                AyanamiWalk.sample(bone, p, 1, r, t);
                walk.samplePose(bone, 0, p + 1, 1, 0, 0, other, shift);
                for (int i = 0; i < 3; i++) {
                    near(r[i], other[i]);
                    near(t[i], shift[i]);
                }
                if (bone.startsWith("right_") && !bone.equals(RenderAyanamiRig.HELD_ITEM_SOCKET)) {
                    AyanamiWalk.sample(bone.replace("right_", "left_"), p + .5F, 1, other, shift);
                    for (int i = 0; i < 3; i++) {
                        near(r[i], other[i]);
                        near(t[i], shift[i]);
                    }
                }
                // Same buffers as the previous moving bone: stopped or unanimated channels must erase stale data.
                if (bone.equals(RenderAyanamiRig.HELD_ITEM_SOCKET)) {
                    for (int i = 0; i < 3; i++) {
                        near(0, r[i]);
                        near(0, t[i]);
                    }
                }
                walk.samplePose(bone, 0, p, 0, 0, 0, r, t);
                for (int i = 0; i < 3; i++) {
                    near(0, r[i]);
                    near(0, t[i]);
                }
            }
        }
        RenderAyanamiRig.Bone root = rig.root(), arm = child(root, "right_arm"), elbow = child(arm, "right_elbow");
        RenderAyanamiRig.Bone hand = child(elbow, RenderAyanamiRig.HELD_ITEM_SOCKET);
        double[] palm = { hand.pivot()[0], hand.pivot()[1], hand.pivot()[2] };
        for (int step = 0; step < 160; step++) {
            float phase = step / 160F;
            WalkPose body = new WalkPose(walk, root, phase, 1);
            WalkPose head = new WalkPose(walk, child(root, "head"), phase, 1);
            walk.samplePose("head", 0, phase, 1, -30, 10, r, t);
            near(10 + head.rotation[0], r[0]);
            near(-30 + head.rotation[1], r[1]);
            check(Math.abs(r[1] + body.rotation[1] + 30) < .4, "Head must counter the torso while aiming");
            if (step % 80 == 0) {
                int sign = step == 0 ? 1 : -1;
                check(sign * body.rotation[1] < -1, "Shoulders must twist against the forward leg");
                WalkPose shoulder = new WalkPose(walk, arm, phase, 1);
                WalkPose hinge = new WalkPose(walk, elbow, phase, 1);
                check(shoulder.rotation[0] * sign < -4 && hinge.rotation[0] > 0, "Missing arm or elbow swing");
                double[] grip = body.apply(shoulder.apply(hinge.apply(palm)));
                check(sign * grip[2] > .03, "Hand must follow the opposite foot through contact");
                List<double[][]> posed = new ArrayList<>();
                for (double[][] face : meshes.get("right_forearm")) {
                    double[][] panel = new double[face.length][];
                    for (int i = 0; i < face.length; i++) panel[i] = body.apply(shoulder.apply(hinge.apply(face[i])));
                    posed.add(panel);
                }
                checkGripSurface(posed, grip, "walking right");
            }
            if (step % 80 == 40) check(Math.abs(body.offset[0]) > .01, "Missing weight transfer");
            for (float weight : new float[] { .25F, .5F, 1 }) {
                WalkPose torso = new WalkPose(walk, root, phase, weight);
                double right = shoeHeight(walk, root, meshes, torso, "right", phase, weight);
                double left = shoeHeight(walk, root, meshes, torso, "left", phase, weight);
                check(Math.abs(Math.min(right, left)) < 1e-5, "Lost ground contact at " + phase + " weight=" + weight);
                if (weight != 1) continue;
                if (step % 80 == 0) check(Math.max(left, right) < .001, "Double support missing at " + phase);
                if (step % 80 >= 32 && step % 80 <= 48) {
                    check((step < 80 ? left : right) > .02, "Swing sole must clear the floor at " + phase);
                }
            }
        }
        // Authored actions own their keyed channels and dependent hinges; free legs still walk during a wave.
        RenderAyanamiRig.Clip wave = rig.clip(AyanamiAction.WAVE);
        for (float p : new float[] { .25F, .75F }) {
            rig.clip(AyanamiAction.NOD)
                .samplePose("head", 9, p, 1, -30, 10, r, t);
            near(-17, r[0]);
            near(0, r[1]);
            wave.samplePose("right_arm", 16, p, 1, -30, 10, r, t);
            near(12, r[0]);
            near(54, r[2]);
            near(-.041F, t[0]);
            wave.samplePose("right_elbow", 16, p, 1, 0, 0, r, t);
            near(16, r[0]);
            near(93, r[2]);
            wave.samplePose("right_elbow", 66, p, 1, 0, 0, r, t);
            near(0, r[0]);
            wave.samplePose("left_shin", 16, p, 1, 0, 0, r, t);
            check(p < .5F ? r[0] < -35 : r[0] > -10, "Wave must leave unkeyed legs walking");
            RenderAyanamiRig.Clip inspect = rig.clip(AyanamiAction.INSPECT_MACHINE);
            inspect.samplePose("torso", 32, p, 1, 0, 0, r, t);
            inspect.sampleTranslation("torso", 32, shift);
            for (int axis = 0; axis < 3; axis++) near(shift[axis], t[axis]);
            for (String knee : new String[] { "right_shin", "left_shin" }) {
                inspect.samplePose(knee, 32, p, 1, 0, 0, r, t);
                check(r[0] < -55 && r[0] >= -57, "Inspection must own both knees");
            }
        }
    }

    private static double shoeHeight(RenderAyanamiRig.Clip walk, RenderAyanamiRig.Bone root,
        Map<String, List<double[][]>> meshes, WalkPose torso, String side, float phase, float weight) {
        RenderAyanamiRig.Bone thigh = child(root, side + "_leg");
        WalkPose leg = new WalkPose(walk, thigh, phase, weight);
        WalkPose shin = new WalkPose(walk, child(thigh, side + "_shin"), phase, weight);
        float local = (phase + (side.equals("left") ? .5F : 0)) % 1;
        check(shin.rotation[0] <= 0 && shin.rotation[0] >= -50 * weight, "Knee reversed or over-flexed: " + side);
        if (local == 0) check(leg.rotation[0] > 8 * weight, "Missing forward reach at contact");
        if (local == .5F) check(leg.rotation[0] < -8 * weight, "Missing trailing thigh at toe-off");
        if (local == .75F) check(shin.rotation[0] < -35 * weight, "Knee must flex as the foot passes");
        if (local == .25F) check(shin.rotation[0] > -10 * weight, "Support leg must bear weight");
        List<double[][]> shoe = meshes.get(side + "_shoe");
        double lowest = Double.POSITIVE_INFINITY, edgeZ = 0;
        for (double[][] face : shoe) {
            for (double[] vertex : face) {
                double height = torso.apply(leg.apply(shin.apply(vertex)))[1];
                if (height < lowest) {
                    lowest = height;
                    edgeZ = vertex[2];
                }
            }
        }
        // Forward is -Z. The leading shoe lands heel first; the trailing shoe leaves on its toe.
        if (local == 0) check(edgeZ > .04, "Expected heel contact: " + side);
        if (local == .5F) check(edgeZ < -.10, "Expected toe-off: " + side);
        return lowest - axisBound(shoe, 1, false);
    }

    private static void checkInteractionClips(RenderAyanamiRig rig, Map<String, List<double[][]>> meshes) {
        check(
            AyanamiAction.INSPECT_MACHINE.isOneShot() && AyanamiAction.EXAMINE_ITEM.isOneShot(),
            "Interaction clips must play once");
        check(
            AyanamiAction.fromId(AyanamiAction.INSPECT_MACHINE.getId()) == AyanamiAction.STANDING
                && AyanamiAction.fromId(AyanamiAction.EXAMINE_ITEM.getId()) == AyanamiAction.STANDING,
            "Interaction clips are not decorative presets");
        RenderAyanamiRig.Clip inspect = rig.clip(AyanamiAction.INSPECT_MACHINE);
        RenderAyanamiRig.Clip examine = rig.clip(AyanamiAction.EXAMINE_ITEM);
        near(68, inspect.oneShotTime(100, 0.5F));
        near(52, examine.oneShotTime(100, 0.5F));
        float[] translation = new float[3];
        float[] start = new float[3], end = new float[3];
        inspect.sampleTranslation("torso", 9, start);
        inspect.sampleTranslation("torso", 10, end);
        inspect.sampleTranslation("torso", 9.25F, translation);
        near(.75F * start[1] + .25F * end[1], translation[1]);
        for (int frame = 0; frame <= 68; frame++) {
            WalkPose body = new WalkPose(inspect, rig.root(), frame);
            for (String side : new String[] { "right", "left" }) {
                RenderAyanamiRig.Bone hip = child(rig.root(), side + "_leg");
                WalkPose thigh = new WalkPose(inspect, hip, frame);
                WalkPose knee = new WalkPose(inspect, child(hip, side + "_shin"), frame);
                double[] toe = body.apply(thigh.apply(knee.apply(new double[] { hip.pivot()[0], -.000897, -.149 })));
                double lowest = Double.POSITIVE_INFINITY;
                for (double[][] face : meshes.get(side + "_shoe")) {
                    for (double[] p : face) lowest = Math.min(lowest, body.apply(thigh.apply(knee.apply(p)))[1]);
                }
                check(Math.abs(lowest) < .001 && Math.abs(toe[2] + .149) < .0001, "Foot slip at " + frame);
            }
        }
        boolean crouched = false;
        boolean raisedArm = false;
        for (int tick = 1; tick < 68; tick++) {
            inspect.sampleTranslation("torso", tick, translation);
            crouched |= translation[1] < 0;
            if (tick < 52) {
                examine.sample("right_arm", tick, translation);
                raisedArm |= translation[0] != 0 || translation[1] != 0 || translation[2] != 0;
            }
        }
        check(crouched, "Inspection must lower the root");
        check(raisedArm, "Item examination must animate the arm holding the item");
        inspect.sampleTranslation("torso", 68, translation);
        for (float value : translation) near(0, value);
        translation[1] = -0.25F;
        rig.clip(AyanamiAction.STANDING)
            .sampleTranslation("torso", 0, translation);
        for (float value : translation) near(0, value);
        checkTranslatedGaze(rig);
    }

    private static void checkTranslatedGaze(RenderAyanamiRig rig) {
        RenderAyanamiRig.Bone head = rig.root()
            .children()
            .stream()
            .filter(bone -> "head".equals(bone.name()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing head"));
        RenderAyanamiRig.Bone eye = head.children()
            .get(0);
        float[] pivot = head.pivot();
        float[] rotation = { 11, -18, 6 };
        float[] translation = { 0.1F, -0.25F, 0.05F };
        double[] target = { 0.15, 1.2, -1.3 };
        double[] transformed = rotatePoint(target, pivot, rotation);
        float[] expected = new float[3];
        check(
            new RenderAyanamiRig.Gaze(target[0], target[1], target[2]).pupilOffset(eye, expected),
            "Test target must produce a visible gaze offset");
        float[] actual = new float[3];
        new RenderAyanamiRig.Gaze(
            transformed[0] + translation[0],
            transformed[1] + translation[1],
            transformed[2] + translation[2]).withoutTranslation(translation)
                .inBoneSpace(pivot, rotation)
                .pupilOffset(eye, actual);
        for (int axis = 0; axis < actual.length; axis++) near(expected[axis], actual[axis]);
    }

    private static void checkHeldItem(RenderAyanamiRig rig, Map<String, List<double[][]>> meshes) {
        RenderAyanamiRig.Bone rightArm = rig.root()
            .children()
            .stream()
            .filter(bone -> "right_arm".equals(bone.name()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing right arm"));
        RenderAyanamiRig.Bone leftArm = rig.root()
            .children()
            .stream()
            .filter(bone -> "left_arm".equals(bone.name()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing left arm"));
        RenderAyanamiRig.Bone rightElbow = child(rightArm, "right_elbow");
        RenderAyanamiRig.Bone leftElbow = child(leftArm, "left_elbow");
        RenderAyanamiRig.Bone hand = child(rightElbow, RenderAyanamiRig.HELD_ITEM_SOCKET);
        double[] rightPalm = { hand.pivot()[0], hand.pivot()[1], hand.pivot()[2] };
        double[] leftPalm = { -hand.pivot()[0], hand.pivot()[1], hand.pivot()[2] };
        checkGripSurface(meshes.get("right_forearm"), rightPalm, "right");
        checkGripSurface(meshes.get("left_forearm"), leftPalm, "left");
        RenderAyanamiRig.Clip awaken = rig.clip(AyanamiAction.AWAKENING);
        near(0, awaken.oneShotTime(-1, 0.5F));
        near(42.5F, awaken.oneShotTime(42, 0.5F));
        near(84, awaken.oneShotTime(400, 0.5F));
        float[] armAngle = new float[3], wristAngle = new float[3], leftAngle = new float[3];
        awaken.sample(hand.name(), 84, wristAngle);
        near(0, wristAngle[1]);
        awaken.sample(rightArm.name(), 40, armAngle);
        awaken.sample(leftArm.name(), 40, leftAngle);
        float[] elbowAngle = new float[3];
        for (String elbow : new String[] { rightElbow.name(), leftElbow.name() }) {
            for (int tick = 0; tick <= 84; tick++) {
                awaken.sample(elbow, tick, elbowAngle);
                check(elbowAngle[0] >= 0 && elbowAngle[0] < 90, "Reversed awakening hinge: " + elbow);
                if (tick >= 33 && tick <= 47) check(elbowAngle[0] > 20, "Locked elbow: " + elbow);
                near(0, elbowAngle[1]);
                near(0, elbowAngle[2]);
            }
        }
        awaken.sample(rightElbow.name(), 40, elbowAngle);
        double[] right = rotatePoint(
            rotatePoint(rightPalm, rightElbow.pivot(), elbowAngle),
            rightArm.pivot(),
            armAngle);
        awaken.sample(leftElbow.name(), 40, elbowAngle);
        double[] left = rotatePoint(rotatePoint(leftPalm, leftElbow.pivot(), elbowAngle), leftArm.pivot(), leftAngle);
        double[] shaft = heldItemDirection(awaken, 40);
        double[] brace = { left[0] - right[0], left[1] - right[1], left[2] - right[2] };
        double along = dot(brace, shaft);
        check(
            along > 0.1725 && along < 0.46 && dot(brace, brace) - along * along < 0.0345 * 0.0345,
            "Left hand should brace the same shaft that the right wrist turns");
    }

    private static RenderAyanamiRig.Bone child(RenderAyanamiRig.Bone parent, String name) {
        return parent.children()
            .stream()
            .filter(bone -> name.equals(bone.name()))
            .findFirst()
            .orElseThrow(() -> new AssertionError(name + " must follow " + parent.name()));
    }

    private static double[] heldItemDirection(RenderAyanamiRig.Clip clip, float tick) {
        float[] origin = new float[3];
        float[] rotation = { RenderAyanamiRig.LONGINUS_GRIP_PITCH, 0, 0 };
        double[] shaft = rotatePoint(new double[] { 0, 1, 0 }, origin, rotation);
        // The root rotates both actor and target together; check the orientation relative to the torso.
        for (String joint : new String[] { RenderAyanamiRig.HELD_ITEM_SOCKET, "right_elbow", "right_arm" }) {
            clip.sample(joint, tick, rotation);
            shaft = rotatePoint(shaft, origin, rotation);
        }
        return shaft;
    }

    private static double[] rotatePoint(double[] point, float[] pivot, float[] degrees) {
        double x = point[0] - pivot[0], y = point[1] - pivot[1], z = point[2] - pivot[2];
        double a = Math.toRadians(degrees[0]), b = Math.toRadians(degrees[1]), c = Math.toRadians(degrees[2]);
        double nextY = y * Math.cos(a) - z * Math.sin(a);
        z = y * Math.sin(a) + z * Math.cos(a);
        double nextX = x * Math.cos(b) + z * Math.sin(b);
        z = -x * Math.sin(b) + z * Math.cos(b);
        return new double[] { nextX * Math.cos(c) - nextY * Math.sin(c) + pivot[0],
            nextX * Math.sin(c) + nextY * Math.cos(c) + pivot[1], z + pivot[2] };
    }

    private static Map<String, List<double[][]>> readMeshes(String filename, float[] headOrigin) throws Exception {
        Map<String, List<double[][]>> meshes = new LinkedHashMap<>();
        List<double[]> vertices = new ArrayList<>();
        List<double[]> normals = new ArrayList<>();
        List<double[]> texcoords = new ArrayList<>();
        boolean body = "Ayanami.obj".equals(filename);
        BufferedImage atlas = body
            ? ImageIO.read(AyanamiRigCheck.class.getResource("/assets/123technology/models/ayanamiTexture.png"))
            : null;
        boolean[] jaw = new boolean[2], cheek = new boolean[2];
        int smooth = 0, inverted = 0, triangles = 0;
        try (BufferedReader reader = resource(filename)) {
            List<double[][]> group = null;
            String groupName = null;
            for (String line; (line = reader.readLine()) != null;) {
                if (line.startsWith("g ") || line.startsWith("o ")) {
                    group = new ArrayList<>();
                    groupName = line.substring(2);
                    check(meshes.put(groupName, group) == null, "Duplicate OBJ group");
                } else if (line.startsWith("vt ")) {
                    String[] fields = line.split("\\s+");
                    texcoords.add(new double[] { Double.parseDouble(fields[1]), Double.parseDouble(fields[2]) });
                } else if (line.startsWith("v ")) {
                    String[] fields = line.split("\\s+");
                    vertices.add(
                        new double[] { Double.parseDouble(fields[1]), Double.parseDouble(fields[2]),
                            Double.parseDouble(fields[3]) });
                } else if (line.startsWith("vn ")) {
                    String[] fields = line.split("\\s+");
                    normals.add(
                        new double[] { Double.parseDouble(fields[1]), Double.parseDouble(fields[2]),
                            Double.parseDouble(fields[3]) });
                } else if (line.startsWith("f ")) {
                    String[] fields = line.split("\\s+");
                    check(group != null && fields.length == 4, "Expected grouped triangles");
                    double[][] face = new double[3][];
                    double u = 0, v = 0;
                    double[][] split = new double[3][];
                    for (int i = 0; i < face.length; i++) {
                        String[] indices = fields[i + 1].split("/");
                        check(indices.length == 3, "Missing OBJ position/UV/normal");
                        face[i] = vertices.get(Integer.parseInt(indices[0]) - 1);
                        for (double axis : face[i]) check(Double.isFinite(axis) && Math.abs(axis) < 2, "Bad vertex");
                        double[] uv = texcoords.get(Integer.parseInt(indices[1]) - 1);
                        for (double axis : uv) check(axis >= 0 && axis <= 1, "Unpacked atlas UV");
                        u += uv[0] / 3;
                        v += uv[1] / 3;
                        split[i] = normals.get(Integer.parseInt(indices[2]) - 1);
                        check(Math.abs(dot(split[i], split[i]) - 1) < 1e-4, "Non-unit OBJ corner normal");
                    }
                    double[] cross = normal(face);
                    double length = Math.sqrt(dot(cross, cross));
                    if (!(length > 1e-14)) throw new AssertionError("Degenerate triangle: " + line);
                    double agreement = 0;
                    for (double[] n : split) agreement += dot(cross, n) / length;
                    if (agreement < 0) inverted++;
                    triangles++;
                    boolean shaded = dot(split[0], split[1]) < .999999 || dot(split[0], split[2]) < .999999;
                    if (shaded) smooth++;
                    if (body && shaded && "head".equals(groupName)) {
                        checkFaceNormal(atlas, face, u, v, headOrigin, cross, split[0], jaw, cheek);
                    }
                    group.add(face);
                }
            }
        }
        check(inverted * 100 < triangles, "Reversed OBJ winding or normals: " + inverted);
        if (body) {
            check(smooth * 5 > triangles, "Missing authored split normals");
            check(jaw[0] && jaw[1] && cheek[0] && cheek[1], "Both cheeks and both sides of the jaw must be softened");
        }
        return meshes;
    }

    // Check the actual exported cheek/jaw skin rather than a formula for the old flat normal field.
    private static void checkFaceNormal(BufferedImage atlas, double[][] face, double u, double v, float[] origin,
        double[] geometric, double[] authored, boolean[] jaw, boolean[] cheek) {
        int col = Math.min(atlas.getWidth() - 1, (int) (u * atlas.getWidth()));
        int row = Math.min(atlas.getHeight() - 1, (int) ((1 - v) * atlas.getHeight()));
        int argb = atlas.getRGB(col, row), r = argb >> 16 & 255, b = argb & 255;
        double[] p = face[0];
        if ((argb >>> 24) == 0 || r < 200
            || r <= b + 6
            || p[2] > -.065
            || Math.abs(p[0]) < .025
            || geometric[2] >= 0
            || authored[2] >= 0) return;
        int side = p[0] > 0 ? 1 : 0;
        double height = p[1] - origin[1];
        if (height > 0 && height < .047) jaw[side] = true;
        else if (height >= .047 && height < .09) cheek[side] = true;
    }

    private static void checkBlink(RenderAyanamiRig rig, Map<String, List<double[][]>> meshes, List<double[][]> lids) {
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
        check(lids != null && lids.size() >= 4, "Expected curved blink panels");
        RenderAyanamiRig.Bone head = child(rig.root(), "head");
        check(
            java.util.Arrays.asList(head.meshes())
                .containsAll(java.util.Arrays.asList("upper_eyelids", "right_lashes", "left_lashes")),
            "Fixed lashes and upper lids must follow head, not pupils");
        for (RenderAyanamiRig.Bone eye : head.children()) {
            for (double[][] face : meshes.get(eye.name())) {
                for (double[] point : face) {
                    for (double dx : new double[] { -eye.pupilTravel()[0], 0, eye.pupilTravel()[0] }) {
                        for (double dy : new double[] { -eye.pupilTravel()[1], eye.maxPupilUpTravel() }) {
                            double z = point[2] + dx * eye.pupilHorizontalSlope() + dy * eye.pupilTravel()[2];
                            check(lidDepth(lids, point[0] + dx, point[1] + dy) < z, "Exposed pupil through blink");
                        }
                    }
                }
            }
        }
    }

    private static double lidDepth(List<double[][]> lids, double x, double y) {
        double depth = Double.POSITIVE_INFINITY;
        for (double[][] lid : lids) {
            double[] a = lid[0], b = lid[1], c = lid[2];
            double det = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
            if (det >= 0) continue;
            double u = ((x - a[0]) * (c[1] - a[1]) - (y - a[1]) * (c[0] - a[0])) / det;
            double v = ((b[0] - a[0]) * (y - a[1]) - (b[1] - a[1]) * (x - a[0])) / det;
            if (u >= 0 && v >= 0 && u + v <= 1) {
                depth = Math.min(depth, a[2] + u * (b[2] - a[2]) + v * (c[2] - a[2]));
            }
        }
        return depth;
    }

    private static void checkEyes(RenderAyanamiRig rig, Map<String, List<double[][]>> meshes) {
        RenderAyanamiRig.Bone head = rig.root()
            .children()
            .stream()
            .filter(bone -> "head".equals(bone.name()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing head"));
        check(
            head.children()
                .size() == 2,
            "Both pupils must follow the head independently");
        float[] offset = new float[3];
        for (RenderAyanamiRig.Bone eye : head.children()) {
            List<double[][]> mesh = meshes.get(eye.name());
            check(mesh != null && mesh.size() >= 2, "Missing curved iris");
            for (int axis = 0; axis < 2; axis++) {
                near(eye.pivot()[axis], (float) ((axisBound(mesh, axis, false) + axisBound(mesh, axis, true)) / 2));
            }
            float centerY = eye.pivot()[1];
            float centerZ = eye.pivot()[2];
            // The iris travel is a length; the two eye-plane slopes are dimensionless.
            check(Math.abs(eye.pupilTravel()[0] - 0.0052F) < 1e-7F, "Wrong world-space lateral iris travel");
            check(Math.abs(eye.pupilTravel()[1] - 0.00115F) < 1e-7F, "Wrong world-space downward iris travel");
            float slope = eye.pupilTravel()[2];
            float across = eye.pupilHorizontalSlope();
            // The previous 0.025-unit near cutoff was 0.02875 blocks in front of each eye.
            double normalScale = Math.sqrt(1 + slope * slope + across * across);
            for (double forward : new double[] { 0.0285, 0.029 }) {
                double z = centerZ + across * 0.01 - forward * normalScale;
                boolean tracks = new RenderAyanamiRig.Gaze(eye.pivot()[0] + 0.01, centerY, z).pupilOffset(eye, offset);
                check(tracks == (forward > 0.02875), "Near-eye gaze cutoff must stay in world units");
            }
            for (double[][] face : mesh) {
                check(normal(face)[2] < 0, "Pupil faces away");
                for (double[] p : face) {
                    double depth = centerZ + across * (p[0] - eye.pivot()[0]) + slope * (p[1] - centerY);
                    check(Math.abs(p[2] - depth) < .0035, "Iris tracking tangent detached from curved eye");
                }
            }
            RenderAyanamiRig.Gaze ahead = RenderAyanamiRig.Gaze
                .fromWorldOffset(0, centerY + slope * 2, 2 - centerZ, 180);
            check(
                ahead.pupilOffset(eye, offset) && offset[0] * eye.pivot()[0] < 0,
                "Pupils must converge independently");
            near(0, offset[1]);
            float straightX = offset[0];
            RenderAyanamiRig.Gaze quarterTurn = new RenderAyanamiRig.Gaze(centerZ - 2, centerY + slope * 2, 0)
                .inBoneSpace(head.pivot(), new float[] { 0, 90, 0 });
            check(quarterTurn.pupilOffset(eye, offset), "Head rotation was not removed before pupil tracking");
            near(straightX, offset[0]);
            new RenderAyanamiRig.Gaze(2, centerY + 2, centerZ - 2).pupilOffset(eye, offset);
            check(
                offset[0] > 0 && offset[1] >= 0
                    && offset[0] <= eye.pupilTravel()[0]
                    && offset[1] <= eye.maxPupilUpTravel(),
                "Pupils must remain inside the eye whites");
            check(
                Math.abs(offset[1] * slope + offset[0] * across - offset[2]) < 1e-7,
                "Pupil movement must follow lateral and vertical depth");
            new RenderAyanamiRig.Gaze(eye.pivot()[0], centerY + 1, centerZ - 1).pupilOffset(eye, offset);
            near(eye.maxPupilUpTravel(), offset[1]);
            check(eye.maxPupilUpTravel() <= .001F, "Iris may not cover the upper lashes");
            new RenderAyanamiRig.Gaze(eye.pivot()[0], centerY - 1, centerZ - 1).pupilOffset(eye, offset);
            near(-eye.pupilTravel()[1], offset[1]);
            // Steep curved eye surfaces need a target in the lateral tangent, not just a fixed world X.
            double lateral = (1 + across) / (1 - across);
            new RenderAyanamiRig.Gaze(eye.pivot()[0] + lateral, centerY + slope, centerZ - 1).pupilOffset(eye, offset);
            near(eye.pupilTravel()[0], offset[0]);
            near(0, offset[1]);
            check(
                !new RenderAyanamiRig.Gaze(0, centerY, centerZ + 2).pupilOffset(eye, offset),
                "Targets behind the face must not pull the pupils out of their sockets");
        }
    }

    private static void checkBodyProportions(RenderAyanamiRig rig, Map<String, List<double[][]>> meshes) {
        List<double[][]> head = meshes.get("head"), neck = meshes.get("neck"), hair = meshes.get("hair_back");
        check(extent(head, 0) > .24 && extent(head, 0) < .36, "Head width");
        check(extent(hair, 1) > .48 && axisBound(hair, 1, false) < 1.2, "Missing long back hair");
        check(axisBound(neck, 1, true) > axisBound(head, 1, false), "Neck must still reach the head");
        check(axisBound(neck, 1, false) < axisBound(meshes.get("torso"), 1, true), "Neck must enter the collar");
        checkJointSection(sectionAt(neck, 1.588), new float[] { 0, 1.588F, 0 }, .04, "neck");
        checkSeam(head, hair, "hair_back", 1, 57);
        for (String side : new String[] { "right", "left" }) {
            float sign = side.equals("right") ? 1 : -1;
            float[] shoulder = child(rig.root(), side + "_arm").pivot();
            near(sign * .102181F, shoulder[0]);
            near(1.497875F, shoulder[1]);
            near(.008349F, shoulder[2]);
            near(AyanamiBounds.STANDING_EYE_HEIGHT, child(child(rig.root(), "head"), side + "_eye").pivot()[1]);
            List<double[][]> thigh = meshes.get(side + "_upper_leg"), calf = meshes.get(side + "_calf");
            checkSeam(meshes.get("torso"), meshes.get(side + "_arm"), side + "_arm", 0, 20);
            checkSeam(meshes.get("torso"), thigh, side + "_upper_leg", 0, 5);
            checkSeam(thigh, calf, side + "_calf", 0, 8);
            check(extent(thigh, 0) > .09 && extent(calf, 0) > .06, "Missing leg volume");
            near(.198F, extent(meshes.get(side + "_shoe"), 2));
        }
    }

    private static void checkSeam(List<double[][]> parent, List<double[][]> child, String mesh, float fixed, int min) {
        java.util.Set<String> positions = new java.util.HashSet<>(), shared = new java.util.HashSet<>();
        for (double[][] face : parent) for (double[] p : face) positions.add(java.util.Arrays.toString(p));
        boolean movable = false;
        for (double[][] face : child) {
            for (double[] p : face) {
                String key = java.util.Arrays.toString(p);
                float w = RenderAyanamiRig.jointWeight(mesh, (float) p[0], (float) p[1]);
                if (positions.contains(key)) {
                    check(w == fixed, "Seam pulls apart: " + mesh + " " + key);
                    shared.add(key);
                }
                if (w == 1 - fixed) movable = true;
            }
        }
        check(shared.size() >= min && movable, "Disconnected or frozen " + mesh + ": " + shared.size());
    }

    private static float extent(List<double[][]> faces, int axis) {
        return (float) (axisBound(faces, axis, true) - axisBound(faces, axis, false));
    }

    private static void checkGarmentFit(RenderAyanamiRig rig, Map<String, List<double[][]>> meshes) {
        for (String side : new String[] { "right", "left" }) {
            String arm = side + "_arm";
            RenderAyanamiRig.Bone shoulder = rig.root()
                .children()
                .stream()
                .filter(bone -> arm.equals(bone.name()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing shoulder " + arm));
            check(
                java.util.Arrays.asList(shoulder.meshes())
                    .contains(arm),
                "Sleeve must follow " + arm);
            float[] pivot = shoulder.pivot();
            RenderAyanamiRig.Bone elbow = child(shoulder, side + "_elbow");
            String forearm = side + "_forearm";
            check(
                java.util.Arrays.asList(elbow.meshes())
                    .contains(forearm),
                "Forearm must follow " + elbow.name());
            float[] hinge = elbow.pivot();
            checkJointSection(sectionAt(meshes.get(arm), hinge[1]), hinge, 0.01725, arm + " / upper elbow");
            checkJointSection(sectionAt(meshes.get(forearm), hinge[1]), hinge, 0.01725, arm + " / lower elbow");
            check(pivot[1] - axisBound(meshes.get(forearm), 1, false) > 0.552, "Resting arm must hang below " + arm);
        }

        List<double[][]> skirt = meshes.get("skirt");
        double hem = axisBound(skirt, 1, false);
        double skirtSectionY = hem + .045;
        near(.7557F, (float) hem);
        near(1.2585F, (float) axisBound(skirt, 1, true));
        check(skirt.size() >= 320, "Missing pleat and lining strips");
        RenderAyanamiRig.Clip standing = rig.clip(AyanamiAction.STANDING);
        double minClearance = Double.POSITIVE_INFINITY;
        // Include incomplete hem sections, the first full ring and the inside of the skirt up to the hips.
        double[] levels = { hem + .001, hem + .010, hem + .0211, skirtSectionY, .82, .84, .86, .88, .90, .92 };
        List<List<double[][]>> pleats = new ArrayList<>();
        for (double level : levels) pleats.add(sectionAt(skirt, level));
        for (String side : new String[] { "right", "left" }) {
            RenderAyanamiRig.Bone leg = rig.root()
                .children()
                .stream()
                .filter(bone -> (side + "_leg").equals(bone.name()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing leg " + side));
            String shoe = side + "_shoe";
            RenderAyanamiRig.Bone shin = child(leg, side + "_shin");
            check(
                java.util.Arrays.asList(leg.meshes())
                    .contains(side + "_upper_leg"),
                "Unbound thigh: " + side);
            check(
                java.util.Arrays.asList(shin.meshes())
                    .containsAll(java.util.Arrays.asList(side + "_calf", shoe)),
                "Shoe and calf must bend together at the knee: " + side);
            near(.615F, shin.pivot()[1]);
            List<double[][]> shoeFaces = meshes.get(shoe);
            check(shoeFaces.size() >= 128, "Missing revised shoe panels: " + side);
            near(-0.000897F, (float) axisBound(shoeFaces, 1, false));
            near(0.0938F, (float) axisBound(shoeFaces, 1, true));
            near(-.149F, (float) axisBound(shoeFaces, 2, false));
            for (int step = 0; step < 160; step++) {
                // Both skirt and thigh inherit the root, so test them in torso space.
                WalkPose thigh = new WalkPose(standing, leg, step / 160F, 1);
                List<double[][]> posed = new ArrayList<>();
                for (double[][] face : meshes.get(side + "_upper_leg")) {
                    double[][] panel = new double[face.length][];
                    for (int i = 0; i < face.length; i++) panel[i] = thigh.apply(face[i]);
                    posed.add(panel);
                }
                for (int i = 0; i < levels.length; i++) {
                    List<double[][]> legCut = sectionAt(posed, levels[i]);
                    check(!legCut.isEmpty(), "Skirt check must intersect the moving thigh: " + side);
                    List<double[][]> skirtCut = pleats.get(i);
                    for (double[][] line : legCut) {
                        for (double[] point : line) {
                            if (levels[i] >= skirtSectionY) {
                                double[] span = sectionSpan(skirtCut, 0, point[0]);
                                check(
                                    Double.isFinite(span[0]) && span[0] < point[1] && point[1] < span[1],
                                    "Thigh escaped the skirt: " + side);
                            }
                        }
                        for (double[][] fold : skirtCut) {
                            double gap = pleatClearance(line, fold);
                            minClearance = Math.min(minClearance, gap);
                            if (!(gap > .000575)) {
                                throw new AssertionError(
                                    side + " thigh clips inward pleat at y="
                                        + levels[i]
                                        + " phase="
                                        + step / 160F
                                        + " angle="
                                        + thigh.rotation[0]
                                        + " gap="
                                        + gap);
                            }
                        }
                    }
                }
            }
        }
        check(Double.isFinite(minClearance), "Missing skirt and thigh overlap samples");
        System.out.println("Ayanami walk: minimum sampled inner pleat clearance = " + minClearance + " blocks");
        check(
            axisBound(meshes.get("right_shoe"), 0, false) > axisBound(meshes.get("left_shoe"), 0, true),
            "Shoes must have separate footprints");
    }

    // Over a common X interval, the signed depth gap between two cut segments is affine. Checking both
    // ends catches a fold cutting through the middle of a broad thigh panel even when all its corners fit.
    private static double pleatClearance(double[][] leg, double[][] fold) {
        double lo = Math.max(Math.min(leg[0][0], leg[1][0]), Math.min(fold[0][0], fold[1][0]));
        double hi = Math.min(Math.max(leg[0][0], leg[1][0]), Math.max(fold[0][0], fold[1][0]));
        if (hi < lo) return Double.POSITIVE_INFINITY;
        double sign = Math.signum(fold[0][1] + fold[1][1]);
        return Math.min(
            edgeDepth(fold, lo, sign) + edgeDepth(leg, lo, -sign),
            edgeDepth(fold, hi, sign) + edgeDepth(leg, hi, -sign));
    }

    private static double edgeDepth(double[][] edge, double x, double sign) {
        double[] a = edge[0], b = edge[1];
        if (a[0] == b[0]) return Math.min(sign * a[1], sign * b[1]);
        return sign * (a[1] + (x - a[0]) * (b[1] - a[1]) / (b[0] - a[0]));
    }

    private static double axisBound(List<double[][]> faces, int axis, boolean max) {
        double bound = max ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
        for (double[][] face : faces) {
            for (double[] point : face) bound = max ? Math.max(bound, point[axis]) : Math.min(bound, point[axis]);
        }
        return bound;
    }

    private static void collectCut(double[][] face, double y, List<double[]> cut) {
        for (int i = 0; i < face.length; i++) {
            double[] a = face[i], b = face[(i + 1) % face.length];
            if ((a[1] < y) == (b[1] < y)) continue;
            double t = (y - a[1]) / (b[1] - a[1]);
            cut.add(new double[] { a[0] + t * (b[0] - a[0]), a[2] + t * (b[2] - a[2]) });
        }
    }

    private static List<double[][]> sectionAt(List<double[][]> faces, double y) {
        List<double[][]> section = new ArrayList<>();
        for (double[][] face : faces) {
            List<double[]> cut = new ArrayList<>(2);
            collectCut(face, y, cut);
            check(cut.size() % 2 == 0, "Face cannot have an odd number of section intersections");
            for (int i = 0; i < cut.size(); i += 2) section.add(new double[][] { cut.get(i), cut.get(i + 1) });
        }
        return section;
    }

    private static double[] sectionSpan(List<double[][]> section, int fixedAxis, double fixedPoint) {
        double min = Double.POSITIVE_INFINITY, max = Double.NEGATIVE_INFINITY;
        int sampledAxis = 1 - fixedAxis; // Each point from collectCut contains only X and Z.
        for (double[][] line : section) {
            double[] a = line[0], b = line[1];
            if ((a[fixedAxis] < fixedPoint) == (b[fixedAxis] < fixedPoint)) continue;
            double t = (fixedPoint - a[fixedAxis]) / (b[fixedAxis] - a[fixedAxis]);
            double cross = a[sampledAxis] + t * (b[sampledAxis] - a[sampledAxis]);
            min = Math.min(min, cross);
            max = Math.max(max, cross);
        }
        return new double[] { min, max };
    }

    private static void checkJointSection(List<double[][]> section, float[] pivot, double margin, String group) {
        double[] x = sectionSpan(section, 1, pivot[2]);
        double[] z = sectionSpan(section, 0, pivot[0]);
        check(
            x[0] + margin < pivot[0] && pivot[0] < x[1] - margin
                && z[0] + margin < pivot[2]
                && pivot[2] < z[1] - margin,
            "Insufficient joint overlap: " + group);
    }

    // readMeshes preserves vertex identity. Each digit has two separate 32-vertex sections.
    private static void checkFingerSegments(List<double[][]> faces, String name) {
        Map<double[], java.util.Set<double[]>> graph = new java.util.HashMap<>();
        for (double[][] face : faces) {
            for (double[] v : face) {
                graph.computeIfAbsent(v, key -> new java.util.HashSet<>())
                    .addAll(java.util.Arrays.asList(face));
            }
        }
        int segments = 0, tips = 0;
        while (!graph.isEmpty()) {
            java.util.ArrayDeque<double[]> pending = new java.util.ArrayDeque<>();
            pending.push(
                graph.keySet()
                    .iterator()
                    .next());
            int count = 0;
            double high = Double.NEGATIVE_INFINITY;
            while (!pending.isEmpty()) {
                double[] vertex = pending.pop();
                java.util.Set<double[]> neighbors = graph.remove(vertex);
                if (neighbors == null) continue;
                count++;
                high = Math.max(high, vertex[1]);
                pending.addAll(neighbors);
            }
            if (count == 32) {
                segments++;
                if (high < .927) tips++;
            }
        }
        check(segments == 10 && tips == 4, name + " needs four long fingers and an articulated thumb in the base OBJ");
    }

    private static void checkGripSurface(List<double[][]> faces, double[] palm, String side) {
        List<double[][]> section = sectionAt(faces, palm[1]);
        // The articulated fingers are independent islands: a single ray through an inter-finger gap
        // need not hit a triangle. Measure the whole hand section and distance to its closest edge.
        double nearest = Double.POSITIVE_INFINITY;
        for (double[][] line : section) {
            double[] a = line[0], b = line[1];
            double dx = b[0] - a[0], dz = b[1] - a[1];
            double length = dx * dx + dz * dz;
            if (length == 0) continue;
            double u = Math.min(1, Math.max(0, ((palm[0] - a[0]) * dx + (palm[2] - a[1]) * dz) / length));
            nearest = Math.min(nearest, Math.hypot(palm[0] - a[0] - u * dx, palm[2] - a[1] - u * dz));
        }
        check(nearest < .016 && extent(section, 1) > .04, "Detached item socket at " + side + ": " + nearest);
        check(
            axisBound(section, 0, false) + .006 < palm[0] && palm[0] < axisBound(section, 0, true) - .006,
            "Socket drifted past the palm: " + side);
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] normal(double[][] face) {
        double[] n = new double[3];
        for (int i = 0; i < 3; i++) {
            int j = (i + 1) % 3, k = (i + 2) % 3;
            n[i] = (face[1][j] - face[0][j]) * (face[2][k] - face[0][k])
                - (face[1][k] - face[0][k]) * (face[2][j] - face[0][j]);
        }
        return n;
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

    private static int landmark(AyanamiQuiet data, float[] body, String group, float[] target) {
        double nearest = Double.POSITIVE_INFINITY;
        int point = -1;
        for (int i = data.start(group); i < data.end(group); i += 3) {
            double d = 0;
            for (int j = 0; j < 3; j++) d += (body[i + j] - target[j]) * (body[i + j] - target[j]);
            if (d < nearest) {
                nearest = d;
                point = i;
            }
        }
        check(nearest < .0009, "Missing landmark in " + group);
        return point;
    }

    private static void checkQuiet(RenderAyanamiRig rig, Map<String, List<double[][]>> meshes) throws Exception {
        AyanamiQuiet data;
        try (InputStream stream = AyanamiRigCheck.class
            .getResourceAsStream("/assets/123technology/" + AyanamiQuiet.RESOURCE)) {
            check(stream != null, "Missing Quiet mesh animation");
            data = AyanamiQuiet.read(stream);
        }
        float[] body = data.newBody(), head = data.newHead(), previous = data.newBody();
        // F104 is the actual OBJ bind sample. Check every group, not a few old hard-coded indices.
        data.sample(AyanamiAction.LOOK_AT_PALM, 4, body, head);
        for (String name : meshes.keySet()) {
            if (name.equals("head") || name.equals("upper_eyelids")
                || name.endsWith("_lashes")
                || name.endsWith("_eye")) {
                continue;
            }
            java.util.Set<double[]> vertices = new java.util.HashSet<>();
            for (double[][] face : meshes.get(name)) java.util.Collections.addAll(vertices, face);
            check(vertices.size() * 3 == data.end(name) - data.start(name), "Stale Quiet topology: " + name);
            for (int axis = 0; axis < 3; axis++) {
                double min = Double.POSITIVE_INFINITY, max = Double.NEGATIVE_INFINITY;
                for (int i = data.start(name) + axis; i < data.end(name); i += 3) {
                    min = Math.min(min, body[i]);
                    max = Math.max(max, body[i]);
                }
                near((float) axisBound(meshes.get(name), axis, false), (float) min);
                near((float) axisBound(meshes.get(name), axis, true), (float) max);
            }
        }
        Map<Integer, double[]> seam = new LinkedHashMap<>();
        java.util.Set<String> scalp = new java.util.HashSet<>();
        for (double[][] face : meshes.get("head")) {
            for (double[] point : face) scalp.add(java.util.Arrays.toString(point));
        }
        for (double[][] face : meshes.get("hair_back")) {
            for (double[] p : face) {
                if (!scalp.remove(java.util.Arrays.toString(p))) continue;
                int index = landmark(data, body, "hair_back", new float[] { (float) p[0], (float) p[1], (float) p[2] });
                seam.put(index, p);
            }
        }
        check(seam.size() == 57, "Back hair must share all 57 crown vertices with the rigid head");
        double worstSeam = 0;
        float[] socket = child(child(child(rig.root(), "right_arm"), "right_elbow"), RenderAyanamiRig.HELD_ITEM_SOCKET)
            .pivot();
        int wrist = landmark(data, body, "right_forearm", socket);
        for (AyanamiAction action : AyanamiAction.values()) {
            if (!action.isQuiet()) continue;
            check(!action.isOneShot(), "Quiet actions are looping presets");
            near(
                .5F,
                rig.clip(action)
                    .loopTime(100, .5F));
            data.sample(action, 99, previous, head);
            for (int t = 0; t < 100; t++) {
                data.sample(action, t, body, head);
                for (int i = 0; i < body.length; i++) {
                    float step = Math.abs(previous[i] - body[i]);
                    if (step >= (t == 0 ? .005F : .075F)) {
                        throw new AssertionError(action + " mesh jumps by " + step + " at tick " + t + " axis " + i);
                    }
                    previous[i] = body[i];
                }
                for (int i = 12; i < 18; i++) check(Math.abs(head[i]) < .01F, "Pupil leaves face");
                for (Map.Entry<Integer, double[]> pair : seam.entrySet()) {
                    double[] p = pair.getValue();
                    for (int axis = 0; axis < 3; axis++) {
                        int j = 4 * axis;
                        double expected = head[j] * p[0] + head[j + 1] * p[1] + head[j + 2] * p[2] + head[j + 3];
                        double error = Math.abs(body[pair.getKey() + axis] - expected);
                        worstSeam = Math.max(worstSeam, error);
                    }
                }
            }
        }
        check(worstSeam < .0001, "Hair root detached from the Quiet head by " + worstSeam);
        System.out.println(
            "Ayanami Quiet: " + body.length / 3
                + " body vertices; 57 seams x 300 frames; max error "
                + worstSeam
                + " blocks");
        data.sample(AyanamiAction.HUG_KNEES, 50, body, head);
        float neck = child(rig.root(), "head").pivot()[1] * head[5] + head[7];
        check(neck > .72F && neck < .75F && body[wrist + 1] < .5F, "Seated pose missing");
        data.sample(AyanamiAction.LOOK_AT_PALM, 50, body, head);
        check(body[wrist + 1] > 1.3F && body[wrist + 2] < -.21F, "Palm is not raised");
        data.sample(AyanamiAction.TURN_TO_SOUND, 50, body, head);
        check(head[2] > .7F && head[12] < -.003F, "Head turn or eye motion missing");
        data.sample(AyanamiAction.HUG_KNEES, 99, body, head);
        data.sample(AyanamiAction.HUG_KNEES, 0, previous, head);
        float[] midpoint = data.newBody();
        data.sample(AyanamiAction.HUG_KNEES, 99.5F, midpoint, head);
        for (int i = 0; i < body.length; i++) near((body[i] + previous[i]) * .5F, midpoint[i]);
    }

    private static BufferedReader resource(String file) {
        InputStream stream = AyanamiRigCheck.class.getResourceAsStream("/assets/123technology/models/" + file);
        check(stream != null, "Missing asset " + file);
        return new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
    }

    private static void near(float expected, float value) {
        check(Math.abs(expected - value) < 0.001f, "Expected " + expected + ", got " + value);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
