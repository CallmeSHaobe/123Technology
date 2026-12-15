package com.newmaa.othtech.common.render.eva;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.Arrays;

import javax.imageio.ImageIO;

/** CPU-only checks of the shipped expression stream and its top-origin atlas. */
public final class AyanamiExpressionCheck {

    private AyanamiExpressionCheck() {}

    public static void main(String[] args) throws Exception {
        run();
    }

    public static void run() throws Exception {
        AyanamiExpression model;
        try (InputStream input = resource(AyanamiExpression.RESOURCE)) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int length;
            while ((length = input.read(chunk)) != -1) bytes.write(chunk, 0, length);
            byte[] data = bytes.toByteArray();
            model = AyanamiExpression.read(new ByteArrayInputStream(data));
            try {
                AyanamiExpression.read(new ByteArrayInputStream(data, 0, data.length - 4));
                throw new AssertionError("Truncated expression cache accepted");
            } catch (IOException expected) {
                // The complete stream, including its gzip footer, must be consumed.
            }
        }
        check(model.floatCount() == 2524 * 24, "Unexpected expression triangle count");
        try (InputStream input = resource(AyanamiExpression.TEXTURE)) {
            BufferedImage image = ImageIO.read(input);
            check(image.getWidth() == 128 && image.getHeight() == 128, "Bad atlas size");
            check(red(image, 64, 32) < 50 && red(image, 64, 41) > 150, "Missing pupil or inverted iris");
            check(red(image, 85, 32) > 210 && red(image, 8, 72) < 60, "Sclera or ink missing");
            check(red(image, 40, 88) > red(image, 24, 88), "Tooth/cavity swatches swapped");
        }
        float[] rest = pose(model, 0, 0, 0, 0, 0, 0, -1);
        float[] right = pose(model, .0052F, -.00115F, 0, 0, 0, 0, -1);
        float[] left = pose(model, 0, 0, -.0052F, .0005F, 0, 0, -1);
        float[] wide = pose(model, .0052F, -.00115F, -.0052F, .0005F, 0, 1, -1);
        float[] half = pose(model, 0, 0, 0, 0, .5F, 0, -1);
        float[] closed = pose(model, 0, 0, 0, 0, 1, 0, -1);
        int eyes = 0;
        for (int i = 0; i < rest.length; i += 8) {
            if (rest[i + 1] < .5F) {
                boolean positive = rest[i + 5] > 0;
                float[] moved = positive ? right : left;
                float[] fixed = positive ? left : right;
                near(fixed[i], rest[i]);
                near(fixed[i + 1], rest[i + 1]);
                near(moved[i] - rest[i], (positive ? .0052F : -.0052F) * 39.292732F / 4);
                near(moved[i + 1] - rest[i + 1], (positive ? -.00115F : .0005F) * 32.258064F * 36 / 128);
                near(wide[i] - .5F, (rest[i] - .5F) / 1.28F);
                near(wide[i + 1], rest[i + 1]);
                near(half[i + 6], (rest[i + 6] + closed[i + 6]) / 2);
                check(closed[i + 1] > .5F, "Closed aperture still samples the eye texture");
                eyes++;
            }
            for (int j = 5; j < 8; j++) {
                near(right[i + j], rest[i + j]);
                near(left[i + j], rest[i + j]);
                if (rest[i + 6] < 1.65F) near(rest[i + j], closed[i + j]);
            }
        }
        check(eyes == 680 * 3, "Wrong aperture topology");
        check(span(rest, rest, true) > .022F && span(rest, closed, true) < .00001F, "Lids did not meet");
        check(span(rest, half, true) > .011F && span(rest, half, true) < .013F, "Bad half blink");
        checkSpeech(model, rest, closed);
    }

    private static void checkSpeech(AyanamiExpression model, float[] rest, float[] closed) {
        check(Arrays.equals(rest, pose(model, 0, 0, 0, 0, 0, 0, 0)), "Non-neutral clip start");
        check(Arrays.equals(rest, pose(model, 0, 0, 0, 0, 0, 0, 43)), "Non-neutral clip end");
        float[] open = pose(model, 0, 0, 0, 0, 0, 0, 28);
        check(span(rest, rest, false) < .002F && span(rest, open, false) > .010F, "Missing F076 vowel");
        float[] blink = pose(model, 0, 0, 0, 0, 1, 0, 28);
        float[] next = pose(model, 0, 0, 0, 0, 0, 0, 29);
        float[] partial = pose(model, 0, 0, 0, 0, 0, 0, 28.5F);
        check(Arrays.equals(partial, pose(model, 0, 0, 0, 0, 0, 0, 72.5F)), "Speech loop drift");
        boolean brow = false;
        for (int i = 0; i < rest.length; i += 8) {
            if (rest[i + 6] > 1.726F && Math.abs(open[i + 6] - rest[i + 6]) > .0001F) brow = true;
            for (int j = 5; j < 8; j++) {
                near(partial[i + j], (open[i + j] + next[i + j]) / 2);
                near(blink[i + j], rest[i + 6] < 1.65F ? open[i + j] : closed[i + j]);
            }
        }
        check(brow, "Missing authored brow motion");
        FloatBuffer buffer = FloatBuffer.allocate(model.floatCount());
        for (int tick = 0; tick < 160; tick++) {
            buffer.clear();
            model.sample(buffer, -.0052F, .0005F, .0052F, -.00115F, (tick % 5) * .25F, 0, tick + .5F);
            check(buffer.position() == buffer.capacity(), "Sampler must append exactly floatCount floats");
            verifyTriangles(buffer.array());
        }
        check(Arrays.equals(rest, pose(model, 0, 0, 0, 0, 0, 0, -1)), "Speech leaked to next entity");
    }

    private static void verifyTriangles(float[] data) {
        for (int i = 0; i < data.length; i += 8) {
            float nx = data[i + 2], ny = data[i + 3], nz = data[i + 4];
            check(nz < 0 && Math.abs(nx * nx + ny * ny + nz * nz - 1) < .001F, "Bad front normal");
            check(data[i] >= 0 && data[i] <= 1 && data[i + 1] >= 0 && data[i + 1] <= 1, "UV out of range");
            check(data[i + 7] < -.07F && data[i + 7] > -.15F, "Expression detached from face");
            if (i % 24 == 0) {
                float x = data[i + 5], y = data[i + 6];
                float crossZ = (data[i + 13] - x) * (data[i + 22] - y) - (data[i + 14] - y) * (data[i + 21] - x);
                check(crossZ < 0, "Back-facing or collapsed expression triangle");
            }
        }
    }

    private static float span(float[] rest, float[] pose, boolean eyelid) {
        float min = 2, max = 0;
        for (int i = 0; i < rest.length; i += 8) {
            float x = rest[i + 5];
            if (eyelid ? rest[i + 1] < .5F && Math.abs(x - .058F) < .0005F : rest[i + 6] < 1.65F && x == 0) {
                min = Math.min(min, pose[i + 6]);
                max = Math.max(max, pose[i + 6]);
            }
        }
        check(min < max, "Missing marker column");
        return max - min;
    }

    private static float[] pose(AyanamiExpression model, float rx, float ry, float lx, float ly, float blink,
        float blur, float time) {
        FloatBuffer buffer = FloatBuffer.allocate(model.floatCount());
        model.sample(buffer, rx, ry, lx, ly, blink, blur, time);
        check(buffer.position() == model.floatCount(), "Incorrect expression buffer position");
        return buffer.array();
    }

    private static int red(BufferedImage image, int x, int y) {
        return image.getRGB(x, y) >>> 16 & 255;
    }

    private static InputStream resource(String file) {
        InputStream input = AyanamiExpressionCheck.class.getResourceAsStream("/assets/123technology/" + file);
        check(input != null, "Missing " + file);
        return input;
    }

    private static void near(float a, float b) {
        if (!(Math.abs(a - b) < .000002F)) throw new AssertionError(a + " != " + b);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
