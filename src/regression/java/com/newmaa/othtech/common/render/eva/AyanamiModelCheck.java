package com.newmaa.othtech.common.render.eva;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import javax.imageio.ImageIO;

import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiAction;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiBounds;

public final class AyanamiModelCheck {

    private AyanamiModelCheck() {}

    private static InputStream resource(String path) {
        return AyanamiModelCheck.class.getResourceAsStream("/assets/123technology/" + path);
    }

    public static void run() throws Exception {
        AyanamiModel m;
        try (InputStreamReader reader = new InputStreamReader(resource(AyanamiModel.ANIMATION), StandardCharsets.UTF_8);
            InputStream tex = resource(AyanamiModel.TEXTURE)) {
            m = new AyanamiModel(resource(AyanamiModel.MESH), reader);
            if (ImageIO.read(tex)
                .getWidth() != 2048) throw new AssertionError("Missing Ayanami atlas");
        }
        FloatBuffer out = FloatBuffer.allocate(m.floatCount()), hand = FloatBuffer.allocate(16);
        m.bake(out);
        float[] rest = out.array()
            .clone();
        float height = 0;
        for (int i = 0; i < rest.length; i += 8) {
            height = Math.max(height, rest[i + 6]);
            if (rest[i] < 0 || rest[i] > 1 || rest[i + 1] < 0 || rest[i + 1] > 1) throw new AssertionError("UV");
        }
        if (Math.abs(height - AyanamiBounds.STANDING_HEIGHT) > .0001 || rest.length != 2508 * 24)
            throw new AssertionError("Ayanami dimensions");
        m.track(2, 1.6, 3, 0, 1, 1);
        m.bake(out);
        if (!Arrays.equals(rest, out.array())) throw new AssertionError("Tracked a player behind the head");
        m.reset();
        m.track(2, 1.6, -3, 0, 1, 1);
        m.bake(out);
        float[] tracked = out.array()
            .clone();
        int moved = 0;
        for (int i = 5; i < rest.length; i += 8) {
            if (tracked[i] == rest[i]) continue;
            if (tracked[i] < rest[i] || rest[i + 1] < 1.45F || rest[i + 1] > 1.7F)
                throw new AssertionError("Wrong eye direction or layer");
            moved++;
        }
        if (moved != 6 * 36) throw new AssertionError("Expected iris, pupil and highlight on both sides: " + moved);
        m.reset();
        m.track(-3, 1.6, -2, 90, 1, 1);
        m.bake(out);
        for (int i = 0; i < tracked.length; i++)
            if (Math.abs(tracked[i] - out.get(i)) > .00001F) throw new AssertionError("Body yaw changed relative gaze");
        for (AyanamiAction event : new AyanamiAction[] { AyanamiAction.AWAKENING, AyanamiAction.EXAMINE_ITEM }) {
            boolean wake = event == AyanamiAction.AWAKENING;
            m.reset();
            AyanamiPose.apply(m, event, wake ? 33 : 17, 0, 0, 0, 0, 0, 0);
            m.bake(out);
            m.hand(hand);
            float[] start = hand.array()
                .clone();
            if (start[13] < .95F || start[14] > -.34F) throw new AssertionError("Missing lift: " + event);
            m.reset();
            AyanamiPose.apply(m, event, wake ? 47 : 24, 0, 0, 0, 0, 0, 0);
            m.bake(out);
            m.hand(hand);
            if (!wake && Math.abs(start[0] - hand.get(0)) + Math.abs(start[1] - hand.get(1)) < .1F)
                throw new AssertionError("Missing item turn");
            if (wake && hand.get(13) < .95F) throw new AssertionError("Released before line");
            m.reset();
            AyanamiPose.apply(m, event, wake ? 84 : 52, 0, 0, 0, 0, 0, 0);
            m.bake(out);
            if (!Arrays.equals(rest, out.array())) throw new AssertionError("Did not settle: " + event);
        }
        for (AyanamiAction a : AyanamiAction.values()) {
            boolean changed = false;
            for (int frame = 0; frame <= 160; frame++) {
                m.reset();
                AyanamiPose.apply(m, a, AyanamiPose.time(a, frame, 0), frame / 20F, 0, 0, 0, 0, 0);
                m.bake(out);
                m.hand(hand);
                if (!Arrays.equals(rest, out.array())) changed = true;
                for (float v : hand.array()) if (!Float.isFinite(v)) throw new AssertionError("Invalid hand " + a);
                float floor = Float.MAX_VALUE;
                for (int i = 5; i < rest.length; i += 8) {
                    float y = out.get(i + 1);
                    floor = Math.min(floor, y);
                    if (!(Math.abs(out.get(i)) < 3 && y < 3 && Math.abs(out.get(i + 2)) < 3))
                        throw new AssertionError("Invalid pose " + a);
                }
                if (floor != 0) throw new AssertionError("Floating " + a);
            }
            if (!changed) throw new AssertionError("Missing pose " + a);
        }
        for (String name : new String[] { "walk", "run", "idle" }) {
            m.reset();
            m.clip(name, 0, 1);
            m.bake(out);
            float[] first = out.array()
                .clone();
            m.reset();
            m.clip(name, .21F, 1);
            m.bake(out);
            if (Arrays.equals(first, out.array())) throw new AssertionError(name);
        }
        m.reset();
        m.bake(out);
        if (!Arrays.equals(rest, out.array())) throw new AssertionError("Pose leaked between entities");
        System.out.println("Ayanami: 2508 triangles, all 14 actions grounded, locomotion and hand transforms verified");
    }
}
