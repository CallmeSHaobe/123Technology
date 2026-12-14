package com.newmaa.othtech.common.render.eva;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.zip.GZIPInputStream;

/** Head-local PX40 eye and lip triangles. No renderer state, per-entity state or per-sample allocations. */
public final class AyanamiExpression {

    public static final String RESOURCE = "models/AyanamiExpression.bin.gz";
    public static final String TEXTURE = "models/ayanamiExpression.png";

    // AX01 fixes the topology. Never size an allocation from untrusted resource-pack counts.
    private static final int EYE_VERTICES = 1182;
    private static final int VERTICES = EYE_VERTICES + 561;
    private static final int TRIANGLES = 2524;
    private static final int TICKS = 44;
    private final int[] corners = new int[TRIANGLES * 3];
    private final byte[] materials = new byte[TRIANGLES];
    private final float[] rest = new float[VERTICES * 3];
    private final float[] normals = new float[VERTICES * 3];
    private final float[] closed = new float[EYE_VERTICES * 3];
    private final short[][] speech = new short[TICKS][VERTICES * 3];
    private final float centerX, centerY, scaleX, scaleY;

    public static AyanamiExpression read(InputStream input) throws IOException {
        if (input == null) throw new IOException("Missing " + RESOURCE);
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(input)))) {
            return new AyanamiExpression(in);
        }
    }

    private AyanamiExpression(DataInputStream in) throws IOException {
        if (in.readInt() != 0x41583031 || in.readUnsignedShort() != EYE_VERTICES
            || in.readUnsignedShort() != VERTICES
            || in.readUnsignedShort() != TRIANGLES
            || in.readUnsignedShort() != TICKS) {
            throw new IOException("Unexpected AX01 topology");
        }
        centerX = in.readFloat();
        centerY = in.readFloat();
        scaleX = in.readFloat();
        scaleY = in.readFloat();
        if (!(centerX > .05F && centerX < .07F
            && centerY > 1.69F
            && centerY < 1.72F
            && scaleX > 8
            && scaleX < 12
            && scaleY > 8
            && scaleY < 12)) throw new IOException("Invalid eye projection");
        for (int i = 0; i < TRIANGLES; i++) {
            int material = in.readUnsignedByte();
            if (material > 12) throw new IOException("Invalid expression material");
            materials[i] = (byte) material;
            for (int j = 0; j < 3; j++) {
                int vertex = in.readUnsignedShort();
                if (vertex >= VERTICES || (vertex < EYE_VERTICES) != (material < 6)) {
                    throw new IOException("Expression corner outside mesh");
                }
                corners[i * 3 + j] = vertex * 3;
            }
        }
        readVectors(in, rest);
        readVectors(in, normals);
        readVectors(in, closed);
        for (int i = 0; i < normals.length; i += 3) {
            float x = normals[i], y = normals[i + 1], z = normals[i + 2];
            if (z >= 0 || Math.abs(x * x + y * y + z * z - 1) > .001F) throw new IOException("Bad expression normal");
        }
        // Frame 0 and 43 have implicit zero deltas. The middle 42 samples are evaluated frames 49..90.
        for (int i = 1; i < TICKS - 1; i++) {
            for (int j = 0; j < rest.length; j++) speech[i][j] = in.readShort();
        }
        if (in.read() != -1) throw new IOException("Trailing expression data");
    }

    private static void readVectors(DataInputStream in, float[] values) throws IOException {
        for (int i = 0; i < values.length; i++) {
            float value = in.readFloat();
            if (!Float.isFinite(value) || Math.abs(value) > 2) throw new IOException("Invalid expression vector");
            values[i] = value;
        }
    }

    public int floatCount() {
        return corners.length * 8;
    }

    /**
     * Append T2F_N3F_V3F triangles. Caller clears/flips dst and applies the head transform exactly once.
     * Gaze offsets are unattenuated rig displacements in blocks, right eye at +X. Negative speech time is rest.
     */
    public void sample(FloatBuffer dst, float rightX, float rightY, float leftX, float leftY, float closure,
        float unfocused, float speechTick) {
        float time = speechTick >= 0 && Float.isFinite(speechTick) ? speechTick % TICKS : 0;
        int tick = (int) time;
        float t = time - tick;
        short[] a = speech[tick], b = speech[(tick + 1) % TICKS];
        float blink = clamp(closure, 0, 1), blur = clamp(unfocused, 0, 1);
        float uScale = scaleX / (1 + .28F * blur);
        for (int i = 0; i < TRIANGLES; i++) {
            int material = materials[i];
            boolean aperture = material < 2 && blink < 1;
            // Slot 0 is Blender Gaze.L (-X in game), slot 1 is Gaze.R (+X). Texture X was Blender +X.
            float cx = (material == 1 ? centerX : -centerX) + (material == 1 ? rightX : leftX) * (1 - blur);
            float cy = centerY + (material == 1 ? rightY : leftY) * (1 - blur);
            int swatch = Math.max(0, material - 2); // At full closure even a subpixel aperture samples ink.
            float u = ((swatch % 8) * 16 + 8) / 128F;
            float v = ((swatch / 8) * 16 + 72) / 128F;
            for (int j = 0; j < 3; j++) {
                int k = corners[i * 3 + j];
                float x = coordinate(k, a, b, t, blink);
                float y = coordinate(k + 1, a, b, t, blink);
                float z = coordinate(k + 2, a, b, t, blink);
                if (aperture) {
                    // Project onto the moving opening, rather than shrinking the iris with the eyelids.
                    u = clamp(.5F - (x - cx) * uScale, .01F, .99F);
                    v = clamp(.25F - (y - cy) * scaleY, .01F, .49F);
                }
                dst.put(u)
                    .put(v)
                    .put(normals, k, 3)
                    .put(x)
                    .put(y)
                    .put(z);
            }
        }
    }

    private float coordinate(int k, short[] a, short[] b, float t, float blink) {
        float open = rest[k] + (a[k] + (b[k] - a[k]) * t) * .0000005F;
        // Absolute target, not an additive blink: speech cannot over-close the lid or move the lips with it.
        return k >= closed.length ? open : open + (closed[k] - open) * blink;
    }

    private static float clamp(float value, float lo, float hi) {
        return Float.isFinite(value) ? Math.min(hi, Math.max(lo, value)) : lo;
    }
}
