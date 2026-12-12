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

import javax.imageio.ImageIO;

import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiAction;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiBlink;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiBounds;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiIdlePose;
import com.newmaa.othtech.common.render.eva.AyanamiQuiet;
import com.newmaa.othtech.common.render.eva.AyanamiSkirt;
import com.newmaa.othtech.common.render.eva.AyanamiWalk;
import com.newmaa.othtech.common.render.eva.RenderAyanamiRig;

/** Offline checks for the actual shipped rig and mesh; no Minecraft or OpenGL context. */
public final class AyanamiRigCheck {

    // One authored Blockbench pixel in the runtime assets; the renderer must not scale these lengths again.
    private static final float MODEL_PIXEL = 1.15F / 16;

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
        check(meshes.size() == 20 && faces == 4394, "Expected 20 mesh groups and 4394 faces; got " + faces);
        for (Map.Entry<String, List<double[][]>> mesh : meshes.entrySet()) {
            String name = mesh.getKey();
            int triangles;
            switch (name) {
                case "torso":
                    triangles = 406;
                    break;
                case "skirt":
                    triangles = 328;
                    break;
                case "bow":
                    triangles = 260;
                    break;
                case "head":
                    triangles = 1380; // Includes 180 new cheek, nose and jaw triangles; hair is unchanged.
                    break;
                case "neck":
                    triangles = 92;
                    break;
                case "right_forearm":
                case "left_forearm":
                    triangles = 740;
                    checkFingerSegments(mesh.getValue(), name);
                    break;
                case "right_arm":
                case "left_arm":
                    triangles = 162;
                    break;
                default:
                    triangles = 0;
            }
            check(
                triangles == 0 || mesh.getValue()
                    .size() == triangles,
                "Incorrect triangulated face count for " + name);
            for (double[][] face : mesh.getValue()) {
                check(face.length == (triangles == 0 ? 4 : 3), "Incorrect OBJ primitive type for " + name);
            }
        }
        near(
            1.931608F,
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
            AyanamiAction.LOOK_AROUND, AyanamiAction.WAVE, AyanamiAction.HUG_KNEES, AyanamiAction.HANDS_BEHIND_BACK,
            AyanamiAction.LOOK_AT_PALM, AyanamiAction.TURN_TO_SOUND }) {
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
        checkQuiet(rig);
        checkIdlePose();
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
        checkInteractionClips(rig);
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
                for (double[][] face : meshes.get("head")) {
                    for (double[] v : face) crown = Math.max(crown, torso.apply(head.apply(v))[1]);
                }
                check(Math.abs(crown - AyanamiBounds.height(i)) < .003, "Wrong box height at " + i);
                double[] eyes = torso.apply(head.apply(new double[] { 0, 1.7014462031, -.11776089845 }));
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
                        near(side.equals("right") ? .3F : -.3F, (float) palm[0]);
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
                    near(left ? -110F : -3.53615F, shin.rotation[0]);
                    double[] seat = torso.apply(new double[] { 0, hip.pivot()[1], 0 });
                    check(
                        seat[1] > .065 && seat[1] < .075 && Math.abs(seat[2] - palm[2]) < .07,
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
        if (local == 0) check(edgeZ > .05, "Expected heel contact: " + side);
        if (local == .5F) check(edgeZ < -.10, "Expected toe-off: " + side);
        return lowest - axisBound(shoe, 1, false);
    }

    private static void checkInteractionClips(RenderAyanamiRig rig) {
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
                double[] toe = body
                    .apply(thigh.apply(knee.apply(new double[] { hip.pivot()[0], -.000897, -.10319309 })));
                check(Math.abs(toe[1]) < .001 && Math.abs(toe[2] + .10319309) < .0001, "Foot slip at " + frame);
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
                    check(
                        group != null && (fields.length == 4 || fields.length == 5),
                        "Expected grouped triangle or quad");
                    double[][] face = new double[fields.length - 1][];
                    double u = 0, v = 0;
                    int flatNormal = -1;
                    for (int i = 0; i < face.length; i++) {
                        String[] indices = fields[i + 1].split("/");
                        face[i] = vertices.get(Integer.parseInt(indices[0]) - 1);
                        check(indices.length == 3, "Missing authored OBJ vertex normal in " + line);
                        double[] uv = texcoords.get(Integer.parseInt(indices[1]) - 1);
                        u += uv[0] / face.length;
                        v += uv[1] / face.length;
                        int index = Integer.parseInt(indices[2]) - 1;
                        if (i == 0) flatNormal = index;
                        else check(index == flatNormal, "All corners must use the same flat normal");
                    }
                    double[] authored = normals.get(flatNormal);
                    double[] cross = normal(face);
                    double length = Math.sqrt(dot(cross, cross));
                    check(
                        length > 0 && Math.abs(dot(authored, authored) - 1) < 1e-7,
                        "Degenerate face or non-unit authored normal in " + line);
                    for (int axis = 0; axis < 3; axis++) cross[axis] /= length;
                    if (body && "head".equals(groupName)) {
                        checkFaceNormal(atlas, face, u, v, headOrigin, cross, authored, jaw, cheek);
                    } else {
                        check(sameNormal(cross, authored), "Unexpected shading change outside the head: " + line);
                    }
                    check(
                        group.isEmpty() || group.get(0).length == face.length,
                        "Mixed primitives in one Forge OBJ group");
                    group.add(face);
                }
            }
        }
        if (body) {
            check(jaw[0] && jaw[1] && cheek[0] && cheek[1], "Both cheeks and both sides of the jaw must be softened");
        }
        return meshes;
    }

    private static boolean sameNormal(double[] a, double[] b) {
        return Math.abs(a[0] - b[0]) < 1e-6 && Math.abs(a[1] - b[1]) < 1e-6 && Math.abs(a[2] - b[2]) < 1e-6;
    }

    private static double smoothBand(double lo, double hi, double value) {
        double t = Math.min(1, Math.max(0, (value - lo) / (hi - lo)));
        return t * t * (3 - 2 * t);
    }

    /** Recover the target from the shipped triangle coordinates, UVs and atlas (no exporter-side flags). */
    private static void checkFaceNormal(BufferedImage atlas, double[][] face, double u, double v, float[] origin,
        double[] geometric, double[] authored, boolean[] jaw, boolean[] cheek) {
        check(face.length == 3, "Head shading must be evaluated on the exported triangle");
        double[] center = new double[3];
        for (double[] p : face) {
            for (int i = 0; i < 3; i++) center[i] += (p[i] - origin[i]) / (3 * MODEL_PIXEL);
        }
        double x = center[0], y = center[1], z = center[2];
        int col = Math.floorMod((int) Math.floor(u * atlas.getWidth() + 1e-8), atlas.getWidth());
        int row = Math.floorMod((int) Math.floor((1 - v) * atlas.getHeight() + 1e-8), atlas.getHeight());
        int argb = atlas.getRGB(col, row), rgb = argb & 0xFFFFFF;
        boolean skin = rgb == 0xFFEBDB || rgb == 0xFEC5C1
            || rgb == 0xF7D8CD
            || rgb == 0xF9E6D6
            || rgb == 0xF1D4C5
            || rgb == 0xEDB8B6
            || rgb == 0xF5BFBC
            || rgb == 0xE5C8BB;
        // The dedicated face island accepts warm blush gradients; swatches elsewhere stay an exact whitelist.
        int r = rgb >>> 16, g = rgb >> 8 & 255, b = rgb & 255;
        skin |= col >= 192 && row >= 16
            && row < 64
            && r >= 208
            && g >= 155
            && g <= r - 7
            && r - b >= 10
            && g - b >= -4
            && g - b <= 48;
        if (!skin || (argb >>> 24) == 0 || y <= -0.35 || y >= 2.6 || z >= -0.12 || geometric[2] >= 0) {
            check(sameNormal(geometric, authored), "Hair, eyes, or non-frontal head geometry was softened");
            return;
        }
        double ridge = Math.exp(-Math.pow(x / 0.42, 2) - Math.pow((y - 0.94) / 0.70, 2));
        double[] field = { x * (0.115 + 0.24 * ridge), 0.075 * (y - 0.82) + 0.08 * (y - 0.94) * ridge, -1 };
        double t = (0.64 + 0.29 * smoothBand(0.70, 1.34, -z)) * smoothBand(0.12, 0.77, -z)
            * smoothBand(0, 0.39, -geometric[2]);
        double fieldLength = Math.sqrt(dot(field, field));
        double[] expected = new double[3];
        for (int i = 0; i < 3; i++) expected[i] = (1 - t) * geometric[i] + t * field[i] / fieldLength;
        double length = Math.sqrt(dot(expected, expected));
        for (int i = 0; i < 3; i++) expected[i] /= length;
        check(sameNormal(expected, authored), "Baked facial normal disagrees with cheek/jaw/nose field");
        if (dot(authored, geometric) < 0.99999 && Math.abs(x) > 0.45) {
            int side = x > 0 ? 1 : 0;
            if (y < 0.61) jaw[side] = true;
            else if (y < 1.25) cheek[side] = true;
        }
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
        check(lids != null && lids.size() == 2, "Expected two blink panels");
        near(1.673217F, (float) axisBound(lids, 1, false));
        near(1.729220F, (float) axisBound(lids, 1, true));
        RenderAyanamiRig.Bone head = rig.root()
            .children()
            .stream()
            .filter(bone -> "head".equals(bone.name()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing head"));
        check(
            java.util.Arrays.asList(head.meshes())
                .containsAll(java.util.Arrays.asList("upper_eyelids", "right_lashes", "left_lashes")),
            "Fixed lashes and upper lids must follow head, not pupils");
        for (RenderAyanamiRig.Bone eye : head.children()) {
            double[][] lid = lids.get(eye.pivot()[0] > 0 ? 0 : 1);
            double[] n = normal(lid);
            check(n[2] < 0, "Blink panel must face out");
            for (double[] point : meshes.get(eye.name())
                .get(0)) {
                check(
                    point[0] - eye.pupilTravel()[0] > lid[1][0] && point[0] + eye.pupilTravel()[0] < lid[0][0]
                        && point[1] - eye.pupilTravel()[1] > lid[0][1]
                        && point[1] + eye.maxPupilUpTravel() < lid[2][1],
                    "Closed lids must cover the full pupil travel");
                for (double x : new double[] { -eye.pupilTravel()[0], eye.pupilTravel()[0] }) {
                    for (double y : new double[] { -eye.pupilTravel()[1], eye.maxPupilUpTravel() }) {
                        double z = x * eye.pupilHorizontalSlope() + y * eye.pupilTravel()[2];
                        double[] relative = { point[0] + x - lid[0][0], point[1] + y - lid[0][1],
                            point[2] + z - lid[0][2] };
                        check(dot(n, relative) < 0, "Blink panel must sit in front of the pupil across its travel");
                    }
                }
            }
        }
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
            check(mesh != null && mesh.size() == 1 && normal(mesh.get(0))[2] < 0, "Expected a front-facing eye plane");
            double[][] face = mesh.get(0);
            for (int axis = 0; axis < 3; axis++) {
                near(eye.pivot()[axis], (float) ((face[0][axis] + face[1][axis] + face[2][axis] + face[3][axis]) / 4));
            }
            float centerY = eye.pivot()[1];
            float centerZ = eye.pivot()[2];
            // The iris travel is a length; the two eye-plane slopes are dimensionless.
            check(Math.abs(eye.pupilTravel()[0] - 0.0069F) < 1e-7F, "Wrong world-space lateral iris travel");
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
            double[] plane = normal(face);
            check(
                Math.abs(across + plane[0] / plane[2]) < 2e-5 && Math.abs(slope + plane[1] / plane[2]) < 2e-5,
                "Gaze movement must stay in the skewed pupil plane");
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
            new RenderAyanamiRig.Gaze(8, centerY + 2, centerZ - 1).pupilOffset(eye, offset);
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
            near(0, offset[1]); // The revised iris already meets the upper edge of the eye white.
            new RenderAyanamiRig.Gaze(eye.pivot()[0], centerY - 1, centerZ - 1).pupilOffset(eye, offset);
            near(-eye.pupilTravel()[1], offset[1]);
            new RenderAyanamiRig.Gaze(eye.pivot()[0] + 2, centerY + slope, centerZ - 1).pupilOffset(eye, offset);
            near(eye.pupilTravel()[0], offset[0]);
            near(0, offset[1]);
            check(
                !new RenderAyanamiRig.Gaze(0, centerY, centerZ + 2).pupilOffset(eye, offset),
                "Targets behind the face must not pull the pupils out of their sockets");
        }
    }

    /** The widened, longer-neck authoring pose in baked world units; hands and shoe fit remain unchanged. */
    private static void checkBodyProportions(RenderAyanamiRig rig, Map<String, List<double[][]>> meshes) {
        List<double[][]> head = meshes.get("head"), neck = meshes.get("neck");
        // Reference extents and clearances below are the in-game block dimensions, not raw authoring units.
        near(0.3737625F, extent(head, 0));
        near(0.3489031F, extent(head, 1));
        near(0.3367138F, extent(head, 2));
        near(0.1656176F, extent(neck, 0));
        near(0.155380F, extent(neck, 1));
        near(0.1850551F, extent(neck, 2));
        check(axisBound(neck, 1, true) > axisBound(head, 1, false), "Neck must still reach the head");
        check(axisBound(neck, 1, false) < axisBound(meshes.get("torso"), 1, true), "Neck must enter the collar");
        near(1.518051F + 0.42F * MODEL_PIXEL, (float) axisBound(meshes.get("torso"), 1, true));
        List<double[][]> skirt = meshes.get("skirt");
        near(0.6066758F, extent(skirt, 0));
        near(0.3375397F, extent(skirt, 2));
        double waistHalfWidth = skirt.stream()
            .flatMap(java.util.Arrays::stream)
            .filter(p -> p[1] > 1.219)
            .mapToDouble(p -> Math.abs(p[0]))
            .max()
            .orElseThrow(AssertionError::new);
        near(0.1482511F, (float) waistHalfWidth);
        for (String side : new String[] { "right", "left" }) {
            float sign = side.equals("right") ? 1 : -1;
            float[] shoulder = child(rig.root(), side + "_arm").pivot();
            near(sign * 1.97722F * 1.12F * MODEL_PIXEL, shoulder[0]);
            near((20.42F + 0.42F) * MODEL_PIXEL, shoulder[1]);
            near(0.1056F * 1.10F * MODEL_PIXEL, shoulder[2]);
            near(1.7014462F, child(child(rig.root(), "head"), side + "_eye").pivot()[1]);
            List<double[][]> thigh = meshes.get(side + "_upper_leg"), calf = meshes.get(side + "_calf");
            // A short overlap of two flat boxes leaves a notch at flexion. The rounded end must
            // cover the hinge centre even beyond the old flat cut, on both sides of each limb.
            for (String joint : new String[] { "arm", "leg" }) {
                boolean knee = joint.equals("leg");
                float[] pivot = child(child(rig.root(), side + "_" + joint), side + (knee ? "_shin" : "_elbow"))
                    .pivot();
                List<double[][]> upper = meshes.get(side + (knee ? "_upper_leg" : "_arm"));
                double radius = pivot[1] - axisBound(upper, 1, false);
                check(radius > .042 && radius < .052, "Missing rounded cap at " + side + " " + joint);
                checkJointSection(sectionAt(upper, pivot[1] - .034), pivot, .014, side + " " + joint + " end");
            }
            near(0.1492772F, extent(thigh, 0));
            near(0.124614F, extent(thigh, 2));
            near(0.1293994F, extent(calf, 0));
            near(0.1125976F, extent(calf, 2));
            List<double[][]> shoe = meshes.get(side + "_shoe");
            near(0.105823F, extent(shoe, 0));
            near(0.1591462F, extent(shoe, 2));
        }
        float[] grip = child(child(child(rig.root(), "right_arm"), "right_elbow"), RenderAyanamiRig.HELD_ITEM_SOCKET)
            .pivot();
        near(0.268939F, grip[0]);
        near(0.83503F, grip[1]);
        near(-0.0044218F, grip[2]);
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
            // The contoured sleeve and torso are no longer convex boxes. At each shoulder, require their
            // actual local cross-sections to overlap around the stationary center of the animated arm.
            check(
                java.util.Arrays.asList(shoulder.meshes())
                    .contains(arm),
                "Sleeve must follow " + arm);
            float[] pivot = shoulder.pivot();
            for (double y : new double[] { pivot[1] - 0.0115, pivot[1], pivot[1] + 0.0115 }) {
                List<double[][]> torso = sectionAt(meshes.get("torso"), y);
                List<double[][]> sleeve = sectionAt(meshes.get(arm), y);
                checkJointSection(torso, pivot, 0.01725, arm + " / torso");
                if (y <= pivot[1]) {
                    checkJointSection(sleeve, pivot, 0.01725, arm + " / sleeve");
                } else {
                    // The upper sleeve tapers inward above the hinge, but still overlaps the torso.
                    double[] body = sectionSpan(torso, 1, pivot[2]);
                    double[] cuff = sectionSpan(sleeve, 1, pivot[2]);
                    check(
                        Math.min(body[1], cuff[1]) - Math.max(body[0], cuff[0]) > 0.01725,
                        "Tapered upper sleeve must overlap the torso: " + arm);
                }
            }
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
        // The pleats end at different heights; slice just above the highest tip (~0.664 blocks), not the lowest one.
        double skirtSectionY = hem + 0.023;
        double waist = axisBound(skirt, 1, true);
        near(0.6417104F, (float) hem);
        near(1.2254826F, (float) waist);
        check(skirt.size() == 328, "Expected all pleat and lining strips");
        RenderAyanamiRig.Clip standing = rig.clip(AyanamiAction.STANDING);
        double minClearance = Double.POSITIVE_INFINITY;
        // Include incomplete hem sections, the first full ring and the inside of the skirt up to the hips.
        double[] levels = { hem + .001, hem + .010, hem + .0211, skirtSectionY, .69, .74, .80, .86, .90, .93 };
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
            near(6.8734F * MODEL_PIXEL, shin.pivot()[1]);
            List<double[][]> shoeFaces = meshes.get(shoe);
            check(shoeFaces.size() == 24, "Missing revised shoe panels: " + side);
            near(-0.000897F, (float) axisBound(shoeFaces, 1, false));
            near(0.0579554F, (float) axisBound(shoeFaces, 1, true));
            near(-0.103193F, (float) axisBound(shoeFaces, 2, false));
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
        near(
            0.0551942F,
            (float) (axisBound(meshes.get("right_shoe"), 0, false) - axisBound(meshes.get("left_shoe"), 0, true)));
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
                if (high < .825) tips++;
            }
        }
        check(segments == 10 && tips == 4, name + " needs four long fingers and an articulated thumb in the base OBJ");
    }

    private static void checkGripSurface(List<double[][]> faces, double[] palm, String side) {
        List<double[][]> section = sectionAt(faces, palm[1]);
        double[] depth = sectionSpan(section, 0, palm[0]);
        // The item may protrude just in front of the painted fingers, but must stay close to their actual surface.
        check(
            Double.isFinite(depth[0]) && depth[1] - depth[0] > 0.046 && Math.abs(palm[2] - depth[0]) < 0.02875,
            "Held-item socket must track the front of the " + side + " palm");
        double[] width = sectionSpan(section, 1, (depth[0] + depth[1]) * 0.5);
        check(
            width[0] + 0.0115 < palm[0] && palm[0] < width[1] - 0.0115,
            "Held-item socket must not drift past the sides of the " + side
                + " palm: "
                + java.util.Arrays.toString(width)
                + " at "
                + palm[0]);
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
        Random random = new Random(173);
        AyanamiAction previous = null;
        java.util.EnumSet<AyanamiAction> seen = java.util.EnumSet.noneOf(AyanamiAction.class);
        int last = 0, count = 0;
        for (int t = 0; t < 120000; t++) {
            boolean playing = count > 0 && t - last < AyanamiAction.QUIET_TICKS;
            if (!poses.ready(t, random, playing, !playing)) continue;
            check(t - last >= 500 && t - last <= 900, "Idle interval outside 25–45 seconds");
            boolean canSit = count % 3 != 0;
            AyanamiAction action = poses.choose(random, count % 2 == 0, count % 5 < 2, canSit);
            check(action.isQuiet() && action != previous, "Repeated or non-idle action");
            check(canSit || action != AyanamiAction.HUG_KNEES, "Sat on unsuitable ground");
            seen.add(action);
            previous = action;
            count++;
            last = t;
        }
        check(count > 130 && seen.size() == 4, "Idle poses missing or starved");
        for (int t = 120000; t < 121000; t++) check(!poses.ready(t, random, true, true), "Interrupted dialogue");
        for (int t = 121000; t < 121180; t++) check(!poses.ready(t, random, false, true), "No post-chat pause");
        for (int t = 121180; t < 122000; t++) check(!poses.ready(t, random, false, false), "Interrupted walk");
        for (int t = 122000; t < 122019; t++) check(!poses.ready(t, random, false, true), "Not settled yet");
        check(poses.ready(122019, random, false, true), "Overdue pose lost after walking");
    }

    private static void checkQuiet(RenderAyanamiRig rig) throws Exception {
        AyanamiQuiet data;
        try (InputStream stream = AyanamiRigCheck.class
            .getResourceAsStream("/assets/123technology/" + AyanamiQuiet.RESOURCE)) {
            check(stream != null, "Missing Quiet mesh animation");
            data = AyanamiQuiet.read(stream);
        }
        float[] body = data.newBody(), head = data.newHead(), previous = data.newBody();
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
                    check(step < (t == 0 ? .005F : .075F), "Quiet mesh jumps across frames");
                    previous[i] = body[i];
                }
                for (int i = 12; i < 18; i++) check(Math.abs(head[i]) < .01F, "Pupil leaves face");
            }
        }
        int wrist = data.start("right_forearm") + 12 * 3;
        data.sample(AyanamiAction.HUG_KNEES, 50, body, head);
        float neck = 1.59825F * head[5] + head[7];
        check(neck > .72F && neck < .75F && body[wrist + 1] < .5F, "Seated pose missing");
        data.sample(AyanamiAction.LOOK_AT_PALM, 50, body, head);
        check(body[wrist + 1] > 1.3F && body[wrist + 2] < -.25F, "Palm is not raised");
        data.sample(AyanamiAction.TURN_TO_SOUND, 50, body, head);
        check(head[2] > .7F && head[12] < -.003F, "Head turn or eye motion missing");
        AyanamiAction back = AyanamiAction.HANDS_BEHIND_BACK;
        int waist = data.start("skirt") + 60 * 3 + 2;
        data.sample(back, 0, body, head);
        float rest = body[waist];
        data.sample(back, 12, body, head);
        near(rest, body[waist]);
        data.sample(back, 20, body, head);
        float contact = body[waist];
        data.sample(back, 50, body, head);
        check(rest > contact && contact > body[waist] && body[wrist + 2] > .08F, "Wrist contact timing");
        data.sample(back, 95, body, head);
        near(rest, body[waist]);
        data.sample(back, 20.5F, body, head);
        data.sample(back, 21, previous, head);
        near((contact + previous[waist]) * .5F, body[waist]);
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
