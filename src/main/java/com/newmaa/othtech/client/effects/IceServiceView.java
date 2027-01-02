package com.newmaa.othtech.client.effects;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Orthographic service bench. Colour, picking and callouts share the very same depth test. Coordinates are
 * top-left image pixels, not GUI units. No graphics context is needed to turn the model or inspect a part.
 */
public final class IceServiceView {

    private static final int COVER = -2;
    private static final int PARTS = 36;
    private static final int FAULT = 0xFF963B, SELECTED = 0xAAFFDC, AVAILABLE = 0x51B9FF;
    private static final long MASK = (1L << PARTS) - 1;

    private final int width, height, rim;
    private final int[] pixels, surface;
    private final float[] depth;
    private final Face[] visible;
    private final byte[] owner;
    private final List<Face> faces = new ArrayList<>();
    private final int[] markers = new int[PARTS];
    private final float[] score = new float[PARTS];
    private final float[] anchors = new float[3 * PARTS];
    private final int[] accent = new int[PARTS];
    private int cover = -1;

    private int layer = -1, selected, fault;
    private long upgrades, available;
    private float yaw, pitch;
    private float sinYaw, cosYaw, sinPitch, cosPitch, scale, cx, cy;

    public IceServiceView(int width, int height) {
        if (width < 1 || height < 1) throw new IllegalArgumentException("Empty service viewport");
        this.width = width;
        this.height = height;
        rim = Math.max(1, Math.round(Math.min(width, height) / 220f));
        pixels = new int[Math.multiplyExact(width, height)];
        surface = new int[pixels.length];
        depth = new float[pixels.length];
        visible = new Face[pixels.length];
        owner = new byte[pixels.length];
        Arrays.fill(owner, (byte) -1);
        Arrays.fill(markers, -1);
    }

    /** The image is owned by the view and remains valid until the next render. Transparent pixels are zero. */
    public int[] pixels() {
        return pixels;
    }

    public int pick(int x, int y) {
        return x < 0 || y < 0 || x >= width || y >= height ? -1 : owner[y * width + x];
    }

    /** Return a visible point on the requested part, never the projection of a hidden anchor. */
    public int[] marker(int part) {
        int at = part == COVER ? cover : valid(part) ? markers[part] : -1;
        return at < 0 ? null : new int[] { at % width, at / width };
    }

    private static boolean valid(int part) {
        return part >= 0 && part < PARTS;
    }

    /** After a resource reload the next frame must reacquire all sprite arrays, even at the same camera angle. */
    public void invalidate() {
        layer = -1;
    }

    /** An unchanged frame requires neither rasterization nor a new texture upload. */
    public boolean render(int layer, long upgrades, float yaw, float pitch, int selected, int fault, long available) {
        if (layer < 0 || layer > 2) throw new IllegalArgumentException("Invalid shell layer");
        upgrades &= MASK;
        available &= MASK;
        selected = valid(selected) ? selected : -1;
        fault = valid(fault) ? fault : -1;
        yaw = yaw % 360;
        boolean rebuild = this.layer != layer || this.upgrades != upgrades;
        boolean turn = rebuild || this.yaw != yaw || this.pitch != pitch;
        if (!turn && this.selected == selected && this.fault == fault && this.available == available) return false;
        if (rebuild) {
            faces.clear();
            IceServiceModel.build(
                layer,
                upgrades,
                (part, rgb, ax, ay, az, bx, by, bz, dx, dy, dz, ex, ey, ez) -> faces
                    .add(new Face(part, rgb, new float[] { ax, ay, az, bx, by, bz, dx, dy, dz, ex, ey, ez })));
        }
        this.layer = layer;
        this.upgrades = upgrades;
        this.yaw = yaw;
        this.pitch = pitch;
        this.selected = selected;
        this.fault = fault;
        this.available = available;
        if (turn) rasterize();
        finish();
        return true;
    }

    private static final class Face {

        final int part, tint;
        final int[] texture;
        final float[] world;
        final float[] view = new float[12];
        float nx, ny, nz;

        Face(int part, int rgb, float[] world) {
            this.part = part;
            this.world = world;
            int material = rgb >>> 24;
            texture = material == 0 ? null : IceServiceTextures.get(material);
            int color = rgb & 0xFFFFFF;
            if (material != 0 && texture == null && color == 0xFFFFFF) color = 0xD4DBE1;

            // Minecraft-style flat lighting follows the model axes, including when a side faces the camera.
            float ux = world[3] - world[0], uy = world[4] - world[1], uz = world[5] - world[2];
            float vx = world[9] - world[0], vy = world[10] - world[1], vz = world[11] - world[2];
            float x = uy * vz - uz * vy, y = uz * vx - ux * vz, z = ux * vy - uy * vx;
            float length2 = x * x + y * y + z * z;
            float light = length2 == 0 ? 1 : 1 - (.28f * x * x + (y < 0 ? .4f * y * y : 0)) / length2;
            tint = shade(color, light);
        }
    }

    // ===================== Projection and depth =====================

    private void transform(float[] in, int offset, float[] out, int at) {
        float x = in[offset], y = in[offset + 1], z = in[offset + 2];
        float front = x * sinYaw + z * cosYaw;
        out[at] = x * cosYaw - z * sinYaw;
        out[at + 1] = front * sinPitch - y * cosPitch;
        out[at + 2] = front * cosPitch + y * sinPitch;
    }

    private void rasterize() {
        sinYaw = (float) Math.sin(Math.toRadians(yaw));
        cosYaw = (float) Math.cos(Math.toRadians(yaw));
        sinPitch = (float) Math.sin(Math.toRadians(pitch));
        cosPitch = (float) Math.cos(Math.toRadians(pitch));
        float left = 0, right = 0, top = 0, bottom = 0;
        for (Face face : faces) {
            float[] v = face.view;
            for (int i = 0; i < 12; i += 3) {
                transform(face.world, i, v, i);
                left = Math.min(left, v[i]);
                right = Math.max(right, v[i]);
                top = Math.min(top, v[i + 1]);
                bottom = Math.max(bottom, v[i + 1]);
            }
        }
        // Fit oblique views without cropping corners. A minimum span keeps the stripped core in scale.
        scale = .935f * Math.min(width / Math.max(38, right - left), height / Math.max(40, bottom - top));
        cx = (width - (left + right) * scale) * .5f;
        cy = (height - (top + bottom) * scale) * .5f;
        Arrays.fill(owner, (byte) -1);
        Arrays.fill(depth, Float.NEGATIVE_INFINITY);
        Arrays.fill(visible, null);
        for (Face face : faces) draw(face);
        contactShadows();
        locateParts();
    }

    private void draw(Face face) {
        float[] v = face.view;
        // Screen Y points down. Reversing the cross product recovers the outward normal in camera space.
        float ux = v[3] - v[0], uy = v[4] - v[1], uz = v[5] - v[2];
        float vx = v[9] - v[0], vy = v[10] - v[1], vz = v[11] - v[2];
        float nz = uy * vx - ux * vy;
        if (nz <= .000001f) return;
        float nx = uz * vy - uy * vz, ny = ux * vz - uz * vx;
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        face.nx = nx / length;
        face.ny = ny / length;
        face.nz = nz / length;
        for (int i = 0; i < 12; i += 3) {
            v[i] = cx + v[i] * scale;
            v[i + 1] = cy + v[i + 1] * scale;
        }
        triangle(v, 6, 3, face);
        triangle(v, 9, 6, face);
    }

    /** A, B, C, D map to bottom left, bottom right, top right and top left of a 16 x 16 sprite. */
    private void triangle(float[] v, int b, int c, Face face) {
        double ax = v[0], ay = v[1];
        double bx = v[b], by = v[b + 1], cx = v[c], cy = v[c + 1];
        double dx = bx - ax, dy = by - ay, ex = cx - ax, ey = cy - ay;
        double area = dx * ey - ex * dy;
        if (area <= .0001) return;
        int x0 = Math.max(0, (int) Math.min(ax, Math.min(bx, cx)));
        int y0 = Math.max(0, (int) Math.min(ay, Math.min(by, cy)));
        int x1 = Math.min(width - 1, (int) Math.max(ax, Math.max(bx, cx)));
        int y1 = Math.min(height - 1, (int) Math.max(ay, Math.max(by, cy)));
        double dzB = (v[b + 2] - v[2]) / area, dzC = (v[c + 2] - v[2]) / area;
        double texels = 16 / area;
        boolean lower = b == 6;
        double epsilon = area * .000001;
        for (int y = y0; y <= y1; y++) {
            double oy = y + .5 - ay;
            int p = y * width + x0;
            for (int x = x0; x <= x1; x++, p++) {
                double ox = x + .5 - ax;
                double u = ox * ey - oy * ex;
                double t = oy * dx - ox * dy;
                if (u < -epsilon || t < -epsilon || u + t > area + epsilon) continue;
                float z = (float) (v[2] + u * dzB + t * dzC);
                if (z + .00001f < depth[p]) continue;
                int rgb = face.tint;
                if (face.texture != null) {
                    // The rasterizer walks ACB and ADC in screen order. Use the same barycentrics for UV and
                    // depth, including on the shared AC edge. Clamp the outermost texel instead of wrapping.
                    int col = Math.min(15, (int) ((lower ? u + t : t) * texels + .000001));
                    int row = Math.min(15, (int) ((area - (lower ? u : u + t)) * texels + .000001));
                    int texel = face.texture[(row << 4) + col];
                    if ((texel >>> 24) < 128) continue;
                    rgb = IceServiceTextures.multiply(texel, rgb);
                }
                // The alpha test precedes all writes, including picking. The geometry below a cutout stays live.
                depth[p] = z;
                owner[p] = (byte) face.part;
                visible[p] = face;
                surface[p] = rgb;
            }
        }
    }

    /** Only nearby, raised pieces of solid casing cast contact shadows. Shared flat faces stay seamless. */
    private int contact(Face face, int p, int other, float slope) {
        Face blocker = visible[other];
        if (blocker == null || blocker == face || blocker.texture != null) return 0;
        float dz = depth[other] - depth[p];
        if (dz <= .05f || dz >= 2.5f) return 0;
        float lift = dz * face.nz + slope;
        return lift > .1f ? Math.min(8, (int) (lift * 16)) : 0;
    }

    private void contactShadows() {
        int stride = width * rim;
        float step = rim / scale;
        for (int y = rim; y < height - rim; y++) {
            int p = y * width + rim;
            for (int x = rim; x < width - rim; x++, p++) {
                Face face = visible[p];
                if (face == null || face.texture != null) continue;
                float dx = face.nx * step, dy = face.ny * step;
                int dark = contact(face, p, p - rim, -dx) + contact(face, p, p + rim, dx)
                    + contact(face, p, p - stride, -dy)
                    + contact(face, p, p + stride, dy);
                if (dark != 0) surface[p] = mix(surface[p], 0, dark);
            }
        }
    }

    // ===================== Visible anchors and finishes =====================

    private void locateParts() {
        Arrays.fill(markers, -1);
        Arrays.fill(score, Float.POSITIVE_INFINITY);
        for (int i = 0; i < PARTS; i++) {
            int j = 3 * i;
            transform(IceServiceModel.anchor(i), 0, anchors, j);
            anchors[j] = cx + anchors[j] * scale;
            anchors[j + 1] = cy + anchors[j + 1] * scale;
        }
        int inset = rim * 2;
        for (int p = 0; p < owner.length; p++) {
            int id = owner[p];
            if (id < 0) continue;
            int x = p % width, y = p / width;
            float dx = x + .5f - anchors[3 * id], dy = y + .5f - anchors[3 * id + 1];
            float distance = dx * dx + dy * dy;
            if (distance >= score[id]) continue;
            if (!interior(p, x, y, inset)) distance += 100 * rim * rim;
            if (distance < score[id]) {
                score[id] = distance;
                markers[id] = p;
            }
        }
    }

    private boolean interior(int p, int x, int y, int radius) {
        if (x < radius || x + radius >= width || y < radius || y + radius >= height) return false;
        int d = width * radius;
        byte id = owner[p];
        return owner[p - radius] == id && owner[p + radius] == id
            && owner[p - d] == id
            && owner[p + d] == id
            && owner[p - d - radius] == id
            && owner[p - d + radius] == id
            && owner[p + d - radius] == id
            && owner[p + d + radius] == id;
    }

    private int hiddenTarget() {
        if (fault >= 0 && markers[fault] < 0) return fault;
        if (selected >= 0 && markers[selected] < 0) return selected;
        for (int i = 0; i < PARTS; i++) {
            if (markers[i] < 0 && (available & 1L << i) != 0) return i;
        }
        return -1;
    }

    private void finish() {
        for (int i = 0; i < PARTS; i++) {
            accent[i] = i == fault ? FAULT : i == selected ? SELECTED : (available & 1L << i) != 0 ? AVAILABLE : 0;
        }
        int target = hiddenTarget();
        float targetX = target < 0 ? cx : anchors[3 * target];
        float targetY = target < 0 ? cy : anchors[3 * target + 1];
        float best = Float.POSITIVE_INFINITY;
        cover = -1;
        int stroke = Math.max(1, Math.round(Math.min(width, height) / 145f));
        int stride = width * rim;
        for (int p = 0; p < pixels.length; p++) {
            if (depth[p] == Float.NEGATIVE_INFINITY) {
                pixels[p] = 0;
                continue;
            }
            int id = owner[p], x = p % width, y = p / width;
            if (id == COVER) {
                float dx = x - targetX, dy = y - targetY;
                float distance = dx * dx + dy * dy;
                if (distance < best) {
                    if (!interior(p, x, y, 5 * stroke)) distance += 900 * stroke * stroke;
                    if (distance < best) {
                        best = distance;
                        cover = p;
                    }
                }
            }
            int rgb = surface[p];
            int tint = id < 0 ? 0 : accent[id];
            if (tint != 0) {
                boolean top = x < rim || y < rim || edge(p, p - rim) || edge(p, p - stride);
                boolean bottom = x + rim >= width || y + rim >= height || edge(p, p + rim) || edge(p, p + stride);
                if (top || bottom) rgb = tint;
                else rgb = mix(rgb, tint, tint == AVAILABLE ? 38 : 82);
            }
            pixels[p] = 0xFF000000 | rgb;
        }
        if (cover >= 0 && target >= 0) guide(accent[target], stroke);
        if (valid(selected)) showResearch(selected, stroke);
        if (valid(fault) && fault != selected) showResearch(fault, stroke);
    }

    // A fault or selection takes the outline. Retain a blue diamond when the same part can also be upgraded.
    private void showResearch(int id, int stroke) {
        if (markers[id] < 0 || (available & 1L << id) == 0) return;
        int x0 = markers[id] % width, y0 = markers[id] / width, r = 2 * stroke;
        for (int y = Math.max(0, y0 - r); y <= Math.min(height - 1, y0 + r); y++) {
            for (int x = Math.max(0, x0 - r); x <= Math.min(width - 1, x0 + r); x++) {
                int distance = Math.abs(x - x0) + Math.abs(y - y0);
                int p = y * width + x;
                if (distance <= r && owner[p] == id) pixels[p] = distance == r ? 0xFF102D45 : 0xFF000000 | AVAILABLE;
            }
        }
    }

    private boolean edge(int p, int other) {
        return owner[p] != owner[other] || depth[p] - depth[other] > 1.25f;
    }

    /** Two lift chevrons belong to the occluding cover. They never make a hidden component clickable. */
    private void guide(int color, int stroke) {
        int x0 = cover % width, y0 = cover / width;
        int r = 5 * stroke;
        for (int y = Math.max(0, y0 - r); y <= Math.min(height - 1, y0 + r); y++) {
            for (int x = Math.max(0, x0 - r); x <= Math.min(width - 1, x0 + r); x++) {
                int p = y * width + x;
                if (owner[p] != COVER) continue;
                int dx = Math.abs(x - x0), dy = y - y0;
                int distance = Math.max(dx, Math.abs(dy)) + Math.max(0, Math.min(dx, Math.abs(dy)) - 3 * stroke);
                if (distance > r) continue;
                int offset = dy - dx * 2 / 3;
                boolean arrow = dx <= 3 * stroke
                    && (Math.abs(offset + 3 * stroke) <= stroke || Math.abs(offset - stroke) <= stroke);
                pixels[p] = 0xFF000000 | (arrow || distance > 4 * stroke ? color : 0x112231);
            }
        }
    }

    private static int shade(int rgb, float light) {
        int r = Math.min(255, Math.round(((rgb >> 16) & 255) * light));
        int g = Math.min(255, Math.round(((rgb >> 8) & 255) * light));
        int b = Math.min(255, Math.round((rgb & 255) * light));
        return r << 16 | g << 8 | b;
    }

    private static int mix(int a, int b, int amount) {
        int inv = 256 - amount;
        int rb = ((a & 0xFF00FF) * inv + (b & 0xFF00FF) * amount) >>> 8;
        int g = ((a & 0x00FF00) * inv + (b & 0x00FF00) * amount) >>> 8;
        return (rb & 0xFF00FF) | (g & 0x00FF00);
    }
}
