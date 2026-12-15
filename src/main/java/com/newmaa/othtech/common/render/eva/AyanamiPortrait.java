package com.newmaa.othtech.common.render.eva;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.zip.GZIPInputStream;

import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiAction;

/** PX40 bind-space triangles. The rigid block and the drape share a split at Y=1.64. */
final class AyanamiPortrait {

    static final String RESOURCE = "models/AyanamiPortrait.bin.gz";
    static final String TEXTURE = "models/ayanamiPortrait.png";
    static final float[] IDENTITY = { 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0 };
    final float[] rigid, drape;
    private final float[] weights;

    static boolean replaces(String name) {
        return "head".equals(name) || "hair_back".equals(name)
            || "upper_eyelids".equals(name)
            || "right_lashes".equals(name)
            || "left_lashes".equals(name)
            || "right_eye".equals(name)
            || "left_eye".equals(name);
    }

    static AyanamiPortrait read(InputStream stream) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(stream)))) {
            if (in.readInt() != 0x41503430) throw new IOException("Expected AP40");
            AyanamiPortrait portrait = new AyanamiPortrait(block(in), block(in));
            if (in.read() != -1) throw new IOException("Trailing portrait data");
            return portrait;
        }
    }

    private static float[] block(DataInputStream in) throws IOException {
        int triangles = in.readInt();
        if (triangles <= 0 || triangles > 32768) throw new IOException("Bad portrait triangle count");
        float[] data = new float[triangles * 24];
        for (int i = 0; i < data.length; i++) {
            float value = in.readFloat();
            if (!Float.isFinite(value) || Math.abs(value) > 2 || ((i & 7) < 2 && (value < 0 || value > 1))) {
                throw new IOException("Invalid portrait component " + i);
            }
            data[i] = value;
        }
        return data;
    }

    private AyanamiPortrait(float[] rigid, float[] drape) {
        this.rigid = rigid;
        this.drape = drape;
        weights = new float[drape.length / 8];
        for (int i = 0; i < weights.length; i++) {
            float y = drape[i * 8 + 6];
            float t = Math.max(0, Math.min(1, (y - 1.45F) / .19F));
            weights[i] = y >= 1.64F ? 1 : t * t * (3 - 2 * t);
        }
    }

    /** Head is local to the torso in bone traversal, but absolute in AQ01. Never rotate the tips twice. */
    void sampleHair(FloatBuffer dst, float[] head, float[] torso) {
        for (int i = 0; i < drape.length; i += 8) {
            float w = weights[i / 8];
            dst.put(drape[i])
                .put(drape[i + 1]);
            for (int j = 2; j <= 5; j += 3) {
                float x = drape[i + j], y = drape[i + j + 1], z = drape[i + j + 2];
                for (int k = 0; k < 12; k += 4) {
                    float a = torso[k] * x + torso[k + 1] * y + torso[k + 2] * z + (j == 5 ? torso[k + 3] : 0);
                    float b = head[k] * x + head[k + 1] * y + head[k + 2] * z + (j == 5 ? head[k + 3] : 0);
                    dst.put(a + w * (b - a));
                }
            }
        }
    }

    /** Same T(translation+pivot) Rz Ry Rx T(-pivot) as the GL bone stack, row-major affine. */
    static void boneMatrix(float[] out, float[] pivot, float[] angles, float[] translation) {
        double x = Math.toRadians(angles[0]), y = Math.toRadians(angles[1]), z = Math.toRadians(angles[2]);
        float cx = (float) Math.cos(x), sx = (float) Math.sin(x);
        float cy = (float) Math.cos(y), sy = (float) Math.sin(y);
        float cz = (float) Math.cos(z), sz = (float) Math.sin(z);
        out[0] = cz * cy;
        out[1] = cz * sy * sx - sz * cx;
        out[2] = cz * sy * cx + sz * sx;
        out[4] = sz * cy;
        out[5] = sz * sy * sx + cz * cx;
        out[6] = sz * sy * cx - cz * sx;
        out[8] = -sy;
        out[9] = cy * sx;
        out[10] = cy * cx;
        for (int i = 0; i < 3; i++) {
            int k = 4 * i;
            out[k + 3] = translation[i] + pivot[i]
                - (out[k] * pivot[0] + out[k + 1] * pivot[1] + out[k + 2] * pivot[2]);
        }
    }

    /** AQ01 supplies only a head matrix. Recover the torso frame from three rigid back-panel points. */
    static final class QuietTorso {

        private final int left, right, waist;
        private final float[] bind = new float[12], current = new float[12];
        final float[] matrix = new float[12];

        QuietTorso(AyanamiQuiet data) {
            float[] rest = data.newBody();
            data.sample(AyanamiAction.LOOK_AT_PALM, 4, rest, data.newHead()); // F104
            left = nearest(data, rest, -.112F, 1.436F, .092F);
            right = nearest(data, rest, .100F, 1.441F, .096F);
            waist = nearest(data, rest, .025F, 1.257F, .091F);
            frame(rest, bind);
        }

        private static int nearest(AyanamiQuiet data, float[] p, float x, float y, float z) {
            int best = -1;
            float distance = .02F * .02F;
            for (int i = data.start("torso"); i < data.end("torso"); i += 3) {
                float a = p[i] - x, b = p[i + 1] - y, c = p[i + 2] - z;
                float d = a * a + b * b + c * c;
                if (d < distance) {
                    best = i;
                    distance = d;
                }
            }
            if (best < 0) throw new IllegalArgumentException("Missing Quiet back-panel landmark");
            return best;
        }

        private void frame(float[] p, float[] dst) {
            // Orthonormal axes stored consecutively, then the origin.
            for (int i = 0; i < 3; i++) {
                dst[i] = p[right + i] - p[left + i];
                dst[i + 3] = p[left + i] - p[waist + i];
                dst[i + 9] = p[left + i];
            }
            unit(dst, 0);
            cross(dst, 0, 3, 6);
            unit(dst, 6);
            cross(dst, 6, 0, 3);
        }

        private static void unit(float[] p, int i) {
            float len = (float) Math.sqrt(p[i] * p[i] + p[i + 1] * p[i + 1] + p[i + 2] * p[i + 2]);
            if (len < .001F) throw new IllegalArgumentException("Collapsed Quiet back panel");
            for (int j = i; j < i + 3; j++) p[j] /= len;
        }

        private static void cross(float[] p, int a, int b, int dst) {
            p[dst] = p[a + 1] * p[b + 2] - p[a + 2] * p[b + 1];
            p[dst + 1] = p[a + 2] * p[b] - p[a] * p[b + 2];
            p[dst + 2] = p[a] * p[b + 1] - p[a + 1] * p[b];
        }

        void sample(float[] body) {
            frame(body, current);
            for (int i = 0; i < 3; i++) {
                int k = 4 * i;
                matrix[k + 3] = current[9 + i];
                for (int j = 0; j < 3; j++) {
                    matrix[k + j] = current[i] * bind[j] + current[i + 3] * bind[j + 3] + current[i + 6] * bind[j + 6];
                    matrix[k + 3] -= matrix[k + j] * bind[9 + j];
                }
            }
        }
    }
}
