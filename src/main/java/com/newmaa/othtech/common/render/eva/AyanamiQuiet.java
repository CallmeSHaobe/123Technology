package com.newmaa.othtech.common.render.eva;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiAction;

/** Blender-evaluated body poses. One shared topology, four loops; no Blender dependency at runtime. */
public final class AyanamiQuiet {

    public static final String RESOURCE = "models/AyanamiQuiet.bin.gz";
    private static final int TICKS = AyanamiAction.QUIET_TICKS;
    private static final int POSE_SIZE = 18; // 3x4 head transform, right and left eye offsets
    private final Map<AyanamiAction, Frames> clips = new EnumMap<>(AyanamiAction.class);
    private final Map<String, Integer> starts = new HashMap<>();
    private final int coordinates;
    final int[] corners;
    final float[] uv;

    public static AyanamiQuiet read(InputStream source) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(source)))) {
            return new AyanamiQuiet(in);
        }
    }

    private AyanamiQuiet(DataInputStream in) throws IOException {
        require(in.readInt() == 0x41513031, "Unsupported Quiet format"); // AQ01
        int parts = in.readUnsignedByte(), count = in.readUnsignedByte();
        require(parts == 14 && count == 4, "Wrong Quiet part or clip count");
        int[] indices = new int[3 * 8192];
        float[] texture = new float[2 * indices.length];
        int vertices = 0, size = 0;
        for (int i = 0; i < parts; i++) {
            String name = in.readUTF();
            require(starts.put(name, vertices * 3) == null, "Duplicate Quiet mesh");
            int end = vertices + in.readUnsignedShort(), length = in.readUnsignedShort() * 3;
            require(end > vertices && end <= 4096 && length > 0 && size + length <= indices.length, "Bad mesh size");
            for (int j = 0; j < length; j++, size++) {
                int index = in.readUnsignedShort();
                require(index >= vertices && index < end, "Triangle outside its mesh");
                indices[size] = 3 * index;
                texture[2 * size] = finite(in);
                texture[2 * size + 1] = finite(in);
            }
            vertices = end;
        }
        coordinates = 3 * vertices;
        corners = java.util.Arrays.copyOf(indices, size);
        uv = java.util.Arrays.copyOf(texture, 2 * size);
        for (int i = 0; i < count; i++) {
            AyanamiAction action = AyanamiAction.fromId(in.readUTF());
            require(action.isQuiet() && !clips.containsKey(action), "Unknown or duplicate Quiet action");
            require(in.readUnsignedShort() == TICKS, "Wrong Quiet duration");
            Frames frames = new Frames(coordinates);
            for (int tick = 0; tick < TICKS; tick++) {
                for (int j = 0; j < POSE_SIZE; j++) frames.head[tick][j] = finite(in);
                short[] current = frames.xyz[tick];
                short[] last = frames.xyz[tick == 0 ? 0 : tick - 1];
                for (int j = 0; j < coordinates; j++) current[j] = (short) (last[j] + in.readShort());
            }
            clips.put(action, frames);
        }
        require(in.read() == -1, "Trailing Quiet data");
    }

    private static void require(boolean condition, String message) throws IOException {
        if (!condition) throw new IOException(message);
    }

    private static float finite(DataInputStream in) throws IOException {
        float value = in.readFloat();
        require(Float.isFinite(value) && Math.abs(value) <= 4, "Invalid Quiet transform or UV");
        return value;
    }

    private static final class Frames {

        final short[][] xyz;
        final float[][] head = new float[TICKS][POSE_SIZE];

        Frames(int coordinates) {
            xyz = new short[TICKS][coordinates];
        }
    }

    public int start(String mesh) {
        return starts.get(mesh);
    }

    public float[] newBody() {
        return new float[coordinates];
    }

    public float[] newHead() {
        return new float[POSE_SIZE];
    }

    /** Interpolate across the loop seam as well, without a duplicate endpoint or per-frame allocation. */
    public void sample(AyanamiAction action, float time, float[] body, float[] head) {
        Frames frames = clips.get(action);
        int tick = (int) time;
        float fraction = time - tick;
        int first = tick % TICKS, next = (first + 1) % TICKS;
        short[] a = frames.xyz[first], b = frames.xyz[next];
        for (int i = 0; i < coordinates; i++) body[i] = (a[i] + (b[i] - a[i]) * fraction) / 16384F;
        float[] h = frames.head[first], k = frames.head[next];
        for (int i = 0; i < POSE_SIZE; i++) head[i] = h[i] + (k[i] - h[i]) * fraction;
    }
}
