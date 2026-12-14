package com.newmaa.othtech.common.render.eva;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiBounds;

/** Blockbench bind-space corners and additive Bedrock tracks. Reused on the client render thread. */
final class AyanamiModel {

    static final String MESH = "models/Ayanami.bin.gz", ANIMATION = "models/Ayanami.animation.json",
        TEXTURE = "models/Ayanami.png";
    private final Map<String, Bone> bones = new HashMap<>();
    private final Map<String, Clip> clips = new HashMap<>();
    private final Bone[] ordered;
    private int floats;
    private float unit = 1;
    private final float[] local = new float[12];

    AyanamiModel(InputStream mesh, Reader animations) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(mesh)))) {
            if (in.readInt() != 0x57463031 || in.readInt() != 116) throw new IOException("Unexpected Ayanami rig");
            ordered = new Bone[116];
            for (int i = 0; i < ordered.length; i++) {
                String name = in.readUTF();
                int parent = in.readInt();
                if (parent >= i || parent < -1 || (parent == -1) != (i == 0) || bones.containsKey(name))
                    throw new IOException("Invalid parent or duplicate: " + name);
                Bone b = new Bone();
                ordered[i] = b;
                bones.put(name, b);
                b.parent = parent < 0 ? null : ordered[parent];
                b.pivot = read(in, 3);
                b.bind = read(in, 3);
                int count = in.readInt();
                if (count < 0 || count > 2508 || floats + 24 * count > 2508 * 24)
                    throw new IOException("Invalid Ayanami mesh size");
                b.vertices = read(in, count * 24);
                floats += count * 24;
            }
            if (in.read() != -1 || floats != 2508 * 24) throw new IOException("Unexpected Ayanami topology");
        }
        bone("RightHandLocator");
        JsonObject data = new JsonParser().parse(animations)
            .getAsJsonObject()
            .getAsJsonObject("animations");
        for (String name : new String[] { "idle", "walk", "run", "wave", "nod", "blink" }) {
            JsonObject obj = data.getAsJsonObject("animation.rei." + name);
            Clip c = new Clip();
            c.length = obj.get("animation_length")
                .getAsFloat();
            c.loop = obj.has("loop") && obj.get("loop")
                .getAsBoolean();
            if (!(c.length > 0 && c.length <= 10)) throw new IOException("Invalid duration: " + name);
            for (Map.Entry<String, JsonElement> e : obj.getAsJsonObject("bones")
                .entrySet()) {
                // A single entity blink clock owns the eyelids even during gestures.
                if (!name.equals("blink") && (e.getKey()
                    .equals("EyeBrow")
                    || e.getKey()
                        .equals("Eyelid")))
                    continue;
                Bone b = bone(e.getKey());
                for (Map.Entry<String, JsonElement> channel : e.getValue()
                    .getAsJsonObject()
                    .entrySet()) {
                    c.tracks.add(
                        new Track(
                            b,
                            channel.getKey(),
                            channel.getValue()
                                .getAsJsonObject()));
                }
            }
            clips.put(name, c);
        }
        reset();
        FloatBuffer bind = FloatBuffer.allocate(floats);
        bake(bind);
        float height = 0;
        for (int i = 6; i < floats; i += 8) height = Math.max(height, bind.get(i));
        if (!(height > 40 && height < 45)) throw new IOException("Bad standing height: " + height);
        unit = AyanamiBounds.STANDING_HEIGHT / height;
    }

    private static float[] read(DataInputStream in, int size) throws IOException {
        float[] a = new float[size];
        for (int i = 0; i < size; i++) {
            a[i] = in.readFloat();
            if (!(Math.abs(a[i]) <= 360)) throw new IOException("Invalid WF01 vector");
        }
        return a;
    }

    private Bone bone(String name) {
        Bone b = bones.get(name);
        if (b == null) throw new IllegalArgumentException("Missing Ayanami bone: " + name);
        return b;
    }

    int floatCount() {
        return floats;
    }

    void reset() {
        for (Bone b : ordered) {
            Arrays.fill(b.pose, 0, 6, 0);
            Arrays.fill(b.pose, 6, 9, 1);
        }
    }

    void rotate(String name, float x, float y, float z) {
        float[] p = bone(name).pose;
        p[0] += x;
        p[1] += y;
        p[2] += z;
    }

    void move(String name, float x, float y, float z) {
        float[] p = bone(name).pose;
        p[3] += x;
        p[4] += y;
        p[5] += z;
    }

    void scale(String name, float x, float y, float z) {
        float[] p = bone(name).pose;
        p[6] *= x;
        p[7] *= y;
        p[8] *= z;
    }

    /** Player eye relative to the NPC feet, before body yaw and scale are applied. */
    void track(double dx, double dy, double dz, float yaw, float bodyScale, float strength) {
        if (strength <= 0) return;
        double a = Math.toRadians(yaw), c = Math.cos(a), s = Math.sin(a);
        double scale = bodyScale * unit;
        double x = (c * dx - s * dz) / scale, y = dy / scale + .1, z = (s * dx + c * dz) / scale;
        Bone head = bone("Head");
        // Resolve the actual animated head, including walking sway and nods, before projecting the target.
        for (Bone b : ordered) {
            b.transform(local);
            if (b == head) break;
        }
        float[] m = head.world;
        x -= m[3];
        y -= m[7];
        z -= m[11];
        double horizontal = m[0] * x + m[4] * y + m[8] * z;
        double vertical = m[1] * x + m[5] * y + m[9] * z - 35.42;
        double depth = -(m[2] * x + m[6] * y + m[10] * z) - 3.13;
        if (!(depth > 0)) return;
        float fade = strength * (float) Math.min(1, depth / 5);
        eye(true, (float) ((horizontal - 1.72) / depth) * 1.9F, (float) (vertical / depth) * 2.6F, fade);
        eye(false, (float) ((horizontal + 1.84) / depth) * 1.9F, (float) (vertical / depth) * 2.6F, fade);
    }

    void glance(float x, float y) {
        eye(true, x, y, 1);
        eye(false, x, y, 1);
    }

    private void eye(boolean right, float x, float y, float strength) {
        float u = Math.max(-1, Math.min(1, x)) * strength, v = Math.max(-1, Math.min(1, y)) * strength;
        // The ruby fills the aperture vertically. Slide it only within the white, then move the
        // dark centre and highlight inside the ruby. Eyelid is their common blink parent.
        float shift = u * ((right ? u : -u) > 0 ? .35F : .095F);
        move(right ? "ysmGlowRightEyelidBase" : "ysmGlowLeftEyelidBase", shift, 0, 0);
        move(right ? "ysmGlowRightEyePublic" : "ysmGlowLeftEyePublic", shift + .14F * u, .25F * v, 0);
        // The highlights sit on the same screen edge, not mirrored. Keep them off the bridge of the nose.
        float dot = shift + .05F * u;
        move(right ? "RightEyeDot" : "LeftEyeDot", right ? Math.max(0, dot) : Math.max(-.22F, dot), .08F * v, 0);
    }

    void clip(String name, float seconds, float weight) {
        if (weight == 0) return;
        Clip c = clips.get(name);
        float t = c.loop ? seconds % c.length : Math.min(c.length, Math.max(0, seconds));
        if (t < 0) t += c.length;
        for (int i = 0; i < c.tracks.size(); i++) c.tracks.get(i)
            .sample(t, weight);
    }

    private static final class Clip {

        float length;
        boolean loop;
        final List<Track> tracks = new ArrayList<>();
    }

    private static final class Track {

        final Bone bone;
        final int offset;
        final float[] keys;

        Track(Bone bone, String channel, JsonObject frames) throws IOException {
            this.bone = bone;
            offset = channel.equals("rotation") ? 0 : channel.equals("position") ? 3 : 6;
            int count = frames.entrySet()
                .size();
            if (count < 1 || count > 256) throw new IOException("Invalid key count");
            keys = new float[count * 4];
            int i = 0;
            for (Map.Entry<String, JsonElement> frame : frames.entrySet()) {
                float t = Float.parseFloat(frame.getKey());
                if (!(t >= 0 && t <= 10 && (i == 0 || t > keys[i - 4]))) throw new IOException("Unsorted keys");
                keys[i++] = t;
                for (int j = 0; j < 3; j++) {
                    float v = frame.getValue()
                        .getAsJsonArray()
                        .get(j)
                        .getAsFloat();
                    if (!(Math.abs(v) <= 360) || (offset == 6 && v <= 0)) throw new IOException("Invalid key value");
                    // Bedrock reflects X relative to the editor: flip translation X and rotation X/Y.
                    keys[i++] = (offset == 0 && j < 2 || offset == 3 && j == 0) ? -v : v;
                }
            }
        }

        void sample(float t, float weight) {
            int i = 0;
            while (i + 4 < keys.length && keys[i + 4] <= t) i += 4;
            int next = Math.min(i + 4, keys.length - 4);
            float f = i == next ? 0 : Math.max(0, (t - keys[i]) / (keys[next] - keys[i]));
            for (int j = 0; j < 3; j++) {
                float a = keys[i + 1 + j], v = a + (keys[next + 1 + j] - a) * f;
                if (offset == 6) bone.pose[6 + j] *= 1 + (v - 1) * weight;
                else bone.pose[offset + j] += v * weight;
            }
        }
    }

    private static final class Bone {

        Bone parent;
        float[] pivot, bind, vertices;
        final float[] pose = new float[9], world = new float[12], normal = new float[9];

        void transform(float[] m) {
            double x = Math.toRadians(bind[0] + pose[0]), y = Math.toRadians(bind[1] + pose[1]),
                z = Math.toRadians(bind[2] + pose[2]);
            float a = (float) Math.cos(x), b = (float) Math.sin(x), c = (float) Math.cos(y), d = (float) Math.sin(y),
                e = (float) Math.cos(z), f = (float) Math.sin(z);
            m[0] = e * c;
            m[1] = e * d * b - f * a;
            m[2] = e * d * a + f * b;
            m[4] = f * c;
            m[5] = f * d * b + e * a;
            m[6] = f * d * a - e * b;
            m[8] = -d;
            m[9] = c * b;
            m[10] = c * a;
            // Row-major affine transforms, with inverse-transpose normals for eyelids and skirt.
            for (int r = 0; r < 3; r++) {
                for (int j = 0; j < 3; j++) {
                    float n = parent == null ? m[r * 4 + j]
                        : parent.normal[r * 3] * m[j] + parent.normal[r * 3 + 1] * m[4 + j]
                            + parent.normal[r * 3 + 2] * m[8 + j];
                    normal[r * 3 + j] = n / pose[6 + j];
                }
            }
            for (int r = 0; r < 3; r++) {
                int k = 4 * r;
                m[k + 3] = pivot[r] + pose[3 + r];
                for (int j = 0; j < 3; j++) {
                    m[k + j] *= pose[6 + j];
                    m[k + 3] -= m[k + j] * pivot[j];
                }
            }
            if (parent == null) System.arraycopy(m, 0, world, 0, 12);
            else {
                float[] p = parent.world;
                for (int r = 0; r < 12; r += 4) {
                    for (int j = 0; j < 4; j++) world[r + j] = p[r] * m[j] + p[r + 1] * m[j + 4] + p[r + 2] * m[j + 8];
                    world[r + 3] += p[r + 3];
                }
            }
        }
    }

    private float floor;

    /** One interleaved draw for the entire model. Keep the lowest point on the ground during rigid strides. */
    void bake(FloatBuffer out) {
        out.clear();
        floor = Float.POSITIVE_INFINITY;
        for (Bone b : ordered) {
            b.transform(local);
            float[] v = b.vertices, m = b.world, n = b.normal;
            for (int i = 0; i < v.length; i += 8) {
                float x = v[i + 2], y = v[i + 3], z = v[i + 4];
                out.put(v[i])
                    .put(v[i + 1]);
                out.put(n[0] * x + n[1] * y + n[2] * z)
                    .put(n[3] * x + n[4] * y + n[5] * z)
                    .put(n[6] * x + n[7] * y + n[8] * z);
                x = v[i + 5];
                y = v[i + 6];
                z = v[i + 7];
                float h = unit * (m[4] * x + m[5] * y + m[6] * z + m[7]);
                floor = Math.min(floor, h);
                out.put(unit * (m[0] * x + m[1] * y + m[2] * z + m[3]))
                    .put(h)
                    .put(unit * (m[8] * x + m[9] * y + m[10] * z + m[11]));
            }
        }
        out.flip();
        for (int i = 6; i < floats; i += 8) out.put(i, out.get(i) - floor);
    }

    void hand(FloatBuffer out) {
        Bone b = bone("RightHandLocator");
        float[] m = b.world, p = b.pivot;
        out.clear();
        for (int i = 0; i < 3; i++) out.put(m[i])
            .put(m[i + 4])
            .put(m[i + 8])
            .put(0);
        for (int i = 0; i < 12; i += 4)
            out.put(unit * (m[i] * p[0] + m[i + 1] * p[1] + m[i + 2] * p[2] + m[i + 3]) - (i == 4 ? floor : 0));
        out.put(1)
            .flip();
    }
}
