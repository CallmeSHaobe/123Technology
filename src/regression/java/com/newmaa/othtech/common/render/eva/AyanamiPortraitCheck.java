package com.newmaa.othtech.common.render.eva;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiAction;

/** Checks the replacement against the same bind body, without requiring a running client. */
public final class AyanamiPortraitCheck {

    private AyanamiPortraitCheck() {}

    public static void run(Map<String, List<double[][]>> meshes) throws Exception {
        AyanamiPortrait model = AyanamiPortrait.read(resource(AyanamiPortrait.RESOURCE));
        check(model.rigid.length == 16413 * 24 && model.drape.length == 5629 * 24, "Wrong AP40 topology");
        try (InputStream input = resource(AyanamiPortrait.TEXTURE)) {
            BufferedImage atlas = ImageIO.read(input);
            check(atlas.getWidth() == 1024 && atlas.getHeight() == 512, "Wrong AP40 atlas");
            for (float[] block : new float[][] { model.rigid, model.drape }) {
                for (int i = 0; i < block.length; i += 8) {
                    int rgb = atlas.getRGB((int) (block[i] * 1024), (int) (block[i + 1] * 512));
                    check((rgb & 0xffffff) != 0 && (rgb >>> 24) == 255, "UV outside a painted tile");
                    float x = block[i + 2], y = block[i + 3], z = block[i + 4];
                    near(x * x + y * y + z * z, 1);
                }
            }
        }
        int remaining = 0, groups = 0;
        for (String name : meshes.keySet()) {
            if (AyanamiPortrait.replaces(name)) continue;
            remaining += meshes.get(name)
                .size();
            groups++;
        }
        check(groups == 14 && remaining == 12031, "Expected only the rigged body without legacy hair");
        AyanamiQuiet data = AyanamiQuiet.read(resource(AyanamiQuiet.RESOURCE), true);
        check(data.corners.length == remaining * 3, "Quiet kept old hair or lost body triangles");
        for (int index : data.corners) {
            check(index < data.start("hair_back") || index >= data.end("hair_back"), "Quiet retained old back hair");
        }
        FloatBuffer hair = FloatBuffer.allocate(model.drape.length);
        float[] head = data.newHead(), body = data.newBody();
        AyanamiPortrait.QuietTorso torso = new AyanamiPortrait.QuietTorso(data);
        data.sample(AyanamiAction.LOOK_AT_PALM, 4, body, head);
        torso.sample(body);
        for (int i = 0; i < 12; i++) near(torso.matrix[i], AyanamiPortrait.IDENTITY[i]);
        float[] pivot = { 0, 1.59825F, 0 };
        AyanamiPortrait.boneMatrix(head, pivot, new float[] { 0, 45, 0 }, new float[] { .01F, .02F, 0 });
        near(head[0], (float) Math.sqrt(.5));
        near(head[2], head[0]);
        near(head[8], -head[2]);
        near(head[3], .01F);
        near(head[7], .02F);
        verifyHair(model, hair, head, AyanamiPortrait.IDENTITY);
        for (AyanamiAction action : AyanamiAction.values()) {
            if (!action.isQuiet()) continue;
            for (int tick = 0; tick < AyanamiAction.QUIET_TICKS; tick++) {
                data.sample(action, tick, body, head);
                torso.sample(body);
                verifyHair(model, hair, head, torso.matrix);
            }
        }
        hair.clear();
        model.sampleHair(hair, AyanamiPortrait.IDENTITY, AyanamiPortrait.IDENTITY);
        for (int i = 0; i < model.drape.length; i++) {
            // Affine arithmetic can turn the mirrored centre seam's -0.0F into +0.0F.
            check(hair.get(i) == model.drape[i], "Hair did not return to bind pose");
        }
        int total = remaining + (model.rigid.length + model.drape.length) / 24
            + AyanamiExpression.read(resource(AyanamiExpression.RESOURCE))
                .floatCount() / 24;
        System.out.println("PX40: " + total + " rendered triangles, 14 original body groups; 300 Quiet poses verified");
    }

    private static void verifyHair(AyanamiPortrait model, FloatBuffer hair, float[] head, float[] torso) {
        hair.clear();
        model.sampleHair(hair, head, torso);
        check(!hair.hasRemaining(), "Incomplete drape");
        int roots = 0, tips = 0;
        for (int i = 0; i < model.drape.length; i += 8) {
            float x = model.drape[i + 5], y = model.drape[i + 6], z = model.drape[i + 7];
            for (int j = 5; j < 8; j++) check(Float.isFinite(hair.get(i + j)), "Invalid hair point");
            if (y > 1.45F && y < 1.64F) continue;
            float[] m = y >= 1.64F ? head : torso;
            if (m == head) roots++;
            else tips++;
            for (int k = 0; k < 12; k += 4) {
                near(hair.get(i + 5 + k / 4), m[k] * x + m[k + 1] * y + m[k + 2] * z + m[k + 3]);
            }
        }
        check(roots > 0 && tips > 0, "No rigid seam or no torso tips");
    }

    private static InputStream resource(String path) {
        InputStream input = AyanamiPortraitCheck.class.getResourceAsStream("/assets/123technology/" + path);
        check(input != null, "Missing " + path);
        return input;
    }

    private static void near(float a, float b) {
        if (!(Math.abs(a - b) < .00001F)) throw new AssertionError(a + " != " + b);
    }

    private static void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }
}
