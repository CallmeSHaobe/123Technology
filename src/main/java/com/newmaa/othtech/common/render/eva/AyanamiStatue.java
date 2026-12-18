package com.newmaa.othtech.common.render.eva;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.Reader;
import java.nio.FloatBuffer;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiAction;

/** The hand-built standing block. Read the saved face UVs, including mirrored faces, not integer box dimensions. */
final class AyanamiStatue {

    static final String FILE = "models/Ayanami.bbmodel";
    private static final String[] SIDES = { "east", "west", "up", "down", "south", "north" };
    private static final int[][] CORNERS = { { 7, 6, 5, 4 }, { 2, 3, 0, 1 }, { 2, 6, 3, 7 }, { 1, 5, 0, 4 },
        { 3, 7, 1, 5 }, { 6, 2, 4, 0 } };
    private static final int[] TRI = { 0, 2, 1, 2, 3, 1 };
    private final Map<String, Part> parts = new HashMap<>();
    final BufferedImage image;
    private float bottom = Float.POSITIVE_INFINITY;

    AyanamiStatue(Reader reader) throws IOException {
        JsonObject project = new JsonParser().parse(reader)
            .getAsJsonObject();
        String src = project.getAsJsonArray("textures")
            .get(1)
            .getAsJsonObject()
            .get("source")
            .getAsString();
        image = ImageIO.read(
            new ByteArrayInputStream(
                Base64.getDecoder()
                    .decode(src.substring(src.indexOf(',') + 1))));
        if (image == null || image.getWidth() != 64 || image.getHeight() != 64)
            throw new IOException("Invalid Ayanami atlas");
        Map<String, JsonObject> nodes = new HashMap<>();
        for (String key : new String[] { "groups", "elements" }) for (JsonElement e : project.getAsJsonArray(key)) {
            JsonObject n = e.getAsJsonObject();
            nodes.put(
                n.get("uuid")
                    .getAsString(),
                n);
        }
        int faces = 0;
        for (JsonElement element : project.getAsJsonArray("elements")) faces += element.getAsJsonObject()
            .getAsJsonObject("faces")
            .entrySet()
            .size();
        FloatBuffer buffer = BufferUtils.createFloatBuffer(faces * 6 * 8);
        for (JsonElement e : project.getAsJsonArray("outliner")) {
            JsonObject root = e.getAsJsonObject(), g = nodes.get(
                root.get("uuid")
                    .getAsString());
            Part part = new Part();
            part.origin = vector(g, "origin");
            buffer.clear();
            append(nodes, root, new Transform(g, null), buffer);
            buffer.flip();
            FloatBuffer exact = BufferUtils.createFloatBuffer(buffer.remaining());
            exact.put(buffer)
                .flip();
            part.mesh = new AyanamiVertexBuffer(exact, false);
            parts.put(
                g.get("name")
                    .getAsString(),
                part);
        }
        if (!nodes.isEmpty() || parts.size() != 5 || !Float.isFinite(bottom))
            throw new IOException("Unexpected statue hierarchy");
    }

    private void append(Map<String, JsonObject> nodes, JsonObject node, Transform group, FloatBuffer out) {
        nodes.remove(
            node.get("uuid")
                .getAsString());
        for (JsonElement child : node.getAsJsonArray("children")) {
            if (child.isJsonObject()) {
                JsonObject sub = child.getAsJsonObject();
                append(
                    nodes,
                    sub,
                    new Transform(
                        nodes.get(
                            sub.get("uuid")
                                .getAsString()),
                        group),
                    out);
                continue;
            }
            JsonObject cube = nodes.remove(child.getAsString());
            if ("mesh".equals(
                cube.get("type")
                    .getAsString())) {
                appendMesh(cube, group, out);
                continue;
            }
            float[] lo = vector(cube, "from"), hi = vector(cube, "to");
            Transform transform = new Transform(cube, group);
            float[][] points = new float[8][3];
            for (int j = 0; j < 8; j++) {
                for (int k = 0; k < 3; k++) points[j][k] = ((j & (4 >> k)) == 0 ? lo : hi)[k];
                transform.apply(points[j], false);
                bottom = Math.min(bottom, points[j][1]);
            }
            for (int side = 0; side < 6; side++) {
                JsonArray uv = cube.getAsJsonObject("faces")
                    .getAsJsonObject(SIDES[side])
                    .getAsJsonArray("uv");
                float[] normal = new float[3];
                normal[side / 2] = side % 2 == 0 ? 1 : -1;
                transform.apply(normal, true);
                for (int j : TRI) {
                    out.put(
                        uv.get((j & 1) * 2)
                            .getAsFloat() / 64)
                        .put(
                            uv.get(1 + (j & 2))
                                .getAsFloat() / 64);
                    out.put(normal)
                        .put(points[CORNERS[side][j]]);
                }
            }
        }
    }

    // Mesh vertices are local to the mesh origin, unlike the absolute cube corners above.
    private void appendMesh(JsonObject mesh, Transform group, FloatBuffer out) {
        Transform transform = new Transform(mesh, group);
        Map<String, float[]> points = new HashMap<>();
        JsonObject vertices = mesh.getAsJsonObject("vertices");
        for (Map.Entry<String, JsonElement> entry : vertices.entrySet()) {
            float[] v = vector(vertices, entry.getKey());
            for (int i = 0; i < 3; i++) v[i] += transform.pivot[i];
            transform.apply(v, false);
            bottom = Math.min(bottom, v[1]);
            points.put(entry.getKey(), v);
        }
        int[] indices = { 0, 1, 2, 0, 2, 3 };
        for (Map.Entry<String, JsonElement> entry : mesh.getAsJsonObject("faces")
            .entrySet()) {
            JsonObject face = entry.getValue()
                .getAsJsonObject();
            JsonArray ids = face.getAsJsonArray("vertices");
            if (ids.size() != 4) throw new IllegalArgumentException("Expected a quad in statue mesh");
            float[] a = points.get(
                ids.get(0)
                    .getAsString()),
                b = points.get(
                    ids.get(1)
                        .getAsString()),
                c = points.get(
                    ids.get(2)
                        .getAsString());
            float x = b[0] - a[0], y = b[1] - a[1], z = b[2] - a[2], u = c[0] - a[0], v = c[1] - a[1], w = c[2] - a[2];
            float nx = y * w - z * v, ny = z * u - x * w, nz = x * v - y * u;
            float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (!(length > 0)) throw new IllegalArgumentException("Degenerate statue face");
            for (int i : indices) {
                String id = ids.get(i)
                    .getAsString();
                JsonArray uv = face.getAsJsonObject("uv")
                    .getAsJsonArray(id);
                out.put(
                    uv.get(0)
                        .getAsFloat() / 64)
                    .put(
                        uv.get(1)
                            .getAsFloat() / 64);
                out.put(nx / length)
                    .put(ny / length)
                    .put(nz / length)
                    .put(points.get(id));
            }
        }
    }

    private static float[] vector(JsonObject node, String key) {
        JsonArray values = node.getAsJsonArray(key);
        float[] result = new float[3];
        if (values != null) for (int i = 0; i < 3; i++) result[i] = values.get(i)
            .getAsFloat();
        return result;
    }

    private static final class Transform {

        final Transform parent;
        final float[] pivot, angles;

        Transform(JsonObject node, Transform parent) {
            this.parent = parent;
            pivot = vector(node, "origin");
            angles = vector(node, "rotation");
        }

        void apply(float[] v, boolean normal) {
            for (int axis = 0; axis < 3; axis++) {
                if (angles[axis] == 0) continue;
                int i = (axis + 1) % 3, j = (axis + 2) % 3;
                float u = normal ? 0 : pivot[i], w = normal ? 0 : pivot[j];
                double a = Math.toRadians(angles[axis]), c = Math.cos(a), s = Math.sin(a), x = v[i] - u, y = v[j] - w;
                v[i] = u + (float) (x * c - y * s);
                v[j] = w + (float) (x * s + y * c);
            }
            if (parent != null) parent.apply(v, normal);
        }
    }

    private static final class Part {

        float[] origin;
        AyanamiVertexBuffer mesh;

        void draw(float x, float y, float z) {
            GL11.glPushMatrix();
            try {
                GL11.glTranslatef(origin[0], origin[1], origin[2]);
                GL11.glRotatef(z, 0, 0, 1);
                GL11.glRotatef(y, 0, 1, 0);
                GL11.glRotatef(x, 1, 0, 0);
                GL11.glTranslatef(-origin[0], -origin[1], -origin[2]);
                mesh.draw();
            } finally {
                GL11.glPopMatrix();
            }
        }
    }

    void draw(AyanamiAction action, float tick) {
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
        try {
            GL11.glEnable(GL11.GL_NORMALIZE);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glScalef(1F / 18, 1F / 18, 1F / 18);
            GL11.glTranslatef(0, -bottom, 0);
            // Keep the stored block presets as small offsets from the contemplative pose, never a standing NPC.
            float t = tick * (float) (Math.PI * 2 / 100), s = (float) Math.sin(t), w = (1 - (float) Math.cos(t)) * .5F;
            float nod = 0, turn = 0, arm = 0, wave = 0;
            switch (action) {
                case NOD:
                    nod = -12 * s * s;
                    break;
                case LOOK_AROUND:
                    turn = 23 * s;
                    break;
                case TURN_TO_SOUND:
                    turn = 32 * w;
                    break;
                case WAVE:
                    arm = 48 * w;
                    wave = (76 + 12 * (float) Math.sin(4 * t)) * w;
                    break;
                case HUG_KNEES:
                    nod = -12;
                    arm = 14;
                    break;
                case LOOK_AT_PALM:
                    nod = -16 * w;
                    arm = 47 * w;
                    break;
                default:
                    break;
            }
            parts.get("bone").mesh.draw();
            parts.get("bone2").mesh.draw();
            parts.get("head")
                .draw(nod, turn, 0);
            parts.get("bone3")
                .draw(arm, 0, wave);
            parts.get("bone14")
                .draw(action == AyanamiAction.HUG_KNEES ? 14 : 0, 0, 0);
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }
}
