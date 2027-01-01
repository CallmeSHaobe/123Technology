package com.newmaa.othtech.client;

import static com.newmaa.othtech.client.FieldAnimation.jitter;
import static com.newmaa.othtech.client.FieldAnimation.noise;

import net.minecraft.client.renderer.ActiveRenderInfo;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import com.newmaa.othtech.common.machine.machineclass.AntimonyField;
import com.newmaa.othtech.common.machine.machineclass.AntimonyFieldGenerator;
import com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyLedger;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Texture-free, world-aligned field spheres. The render thread shares both unit meshes. */
@SideOnly(Side.CLIENT)
public final class AntimonyFieldRenderer {

    private static final float REACTOR_RADIUS = 1.2f;
    private static final float GENERATOR_RADIUS = 14.4f;
    private static final int ANTIMONY = 0xC5DEFF;
    private static final int NIOBIUM = 0xE4D8D8;

    // Radius in units of the sphere radius, then additive brightness from the rim to the outer halo.
    // Overlap the inscribed mesh slightly so its straight edges leave no gaps against the circular glow.
    private static final float[][] HALO = { { 0.996f, 0.62f }, { 1.012f, 0.25f }, { 1.032f, 0.06f }, { 1.043f, 0.15f },
        { 1.052f, 0.92f }, { 1.057f, 0.92f }, { 1.064f, 0.22f }, { 1.090f, 0 } };
    private static final float[] CIRCLE = circle(128);
    private static final float[] OUTER_RING = circle(320);
    private static final float[] NEAR = sphere(96);
    private static final float[] FAR = sphere(48);

    private AntimonyFieldRenderer() {}

    public static void renderReactor(double x, double y, double z, int strength, long tick, float partialTicks) {
        if (strength <= 0) return;
        render(x, y, z, REACTOR_RADIUS, strength / (float) AntimonyField.MAX_STRENGTH, false, tick, partialTicks);
    }

    public static void renderGenerator(double x, double y, double z, int signedBs, long tick, float partialTicks) {
        if (signedBs == 0) return;
        float intensity = (float) Math.sqrt(Math.abs(signedBs) / (double) AntimonyFieldGenerator.LIMIT_BS);
        render(x, y, z, GENERATOR_RADIUS, intensity, signedBs < 0, tick, partialTicks);
    }

    /** Coordinates are relative to the center of the temple's bottom block. */
    public static void renderTemple(double x, double bottom, double z, int bs, int bn, long tick, float partialTicks) {
        if (bs <= 0 && bn <= 0) return;
        float sb = intensity(bs), nb = intensity(bn);
        int peak = Math.max(bs, bn);
        float radius = FieldAnimation.templeRadius(peak);
        // Keep both shells concentric and the island rings anchored to the structure.
        double x0 = x, y0 = bottom + 61, z0 = z;
        double amplitude = FieldAnimation.templeAmplitude(peak);
        if (amplitude > 0) {
            float t = partialTicks * partialTicks * (3 - 2 * partialTicks);
            x0 += amplitude * jitter(tick, t);
            y0 += amplitude * jitter(tick + 91, t);
            z0 += amplitude * jitter(tick + 173, t);
        }
        if (bn > 0) {
            float inner = bs > 0 ? FieldAnimation.templeRadius(bn) * 0.6f : radius;
            renderSphere(x0, y0, z0, inner, nb, true);
        }
        if (bs > 0) renderSphere(x0, y0, z0, radius, sb, false);

        int texture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GL11.glTranslated(x, bottom + 17, z);
            prepareField();
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            float angle = (tick % 480 + partialTicks) * .75f;
            GL11.glRotatef(angle, 0, 1, 0);
            if (bs > 0) drawRing(78.8f, ANTIMONY, sb);
            GL11.glRotatef(-2 * angle, 0, 1, 0);
            if (bn > 0) drawRing(77.2f, NIOBIUM, nb);
        } finally {
            GL11.glPopAttrib();
            GL13.glActiveTexture(texture);
            GL11.glPopMatrix();
        }
    }

    private static float intensity(int strength) {
        return (float) Math.sqrt(Math.max(0, strength) / (double) HyperologyLedger.MAX_FIELD);
    }

    // Crossed ribbons keep the rim visible at island level as well as from above.
    private static void drawRing(float radius, int color, float intensity) {
        float r = (color >> 16 & 255) / 255f, g = (color >> 8 & 255) / 255f, b = (color & 255) / 255f;
        for (int band = 0; band < 4; band++) {
            float width = band % 2 == 0 ? .8f : -.8f;
            GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
            try {
                for (int i = 0; i < OUTER_RING.length; i += 2) {
                    float x = OUTER_RING[i], z = OUTER_RING[i + 1];
                    // Eight crests, one per island. cos(8a) from cos(a).
                    float wave = 2 * x * x - 1;
                    wave = 2 * wave * wave - 1;
                    wave = 2 * wave * wave - 1;
                    float pulse = .5f + .5f * wave;
                    float alpha = (.45f + .35f * intensity) * (.55f + .45f * pulse * pulse * pulse);
                    GL11.glColor4f(r, g, b, alpha);
                    GL11.glVertex3f(x * radius, 0, z * radius);
                    GL11.glColor4f(r, g, b, 0);
                    if (band < 2) GL11.glVertex3f(x * (radius + width), 0, z * (radius + width));
                    else GL11.glVertex3f(x * radius, width * .55f, z * radius);
                }
            } finally {
                GL11.glEnd();
            }
        }
    }

    static void render(double x, double y, double z, float radius, float intensity, boolean niobium, long tick,
        float partialTicks) {
        if (intensity > 0.75f && noise(tick / 4) > 0.25) {
            // At maximum strength the generator's outer envelope stays below the nearest glass corner (16.148).
            double amplitude = radius * (intensity - 0.75) * 0.08;
            x += amplitude * jitter(tick, partialTicks);
            y += amplitude * jitter(tick + 91, partialTicks);
        }
        renderSphere(x, y, z, radius, intensity, niobium);
    }

    private static void renderSphere(double x, double y, double z, float radius, float intensity, boolean niobium) {
        // TESR coordinates are relative to the view entity. Use the camera offset for shading and the tangent circles.
        float eyeX = (float) ((ActiveRenderInfo.objectX - x) / radius);
        float eyeY = (float) ((ActiveRenderInfo.objectY - y) / radius);
        float eyeZ = (float) ((ActiveRenderInfo.objectZ - z) / radius);
        float distanceSq = eyeX * eyeX + eyeY * eyeY + eyeZ * eyeZ;
        float[] mesh = distanceSq > 144 ? FAR : NEAR;
        int color = niobium ? NIOBIUM : ANTIMONY;
        float red = (color >> 16 & 255) / 255f;
        float green = (color >> 8 & 255) / 255f;
        float blue = (color & 255) / 255f;
        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GL11.glTranslated(x, y, z);
            GL11.glScalef(radius, radius, radius);
            prepareField();
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glFrontFace(GL11.GL_CCW);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

            // A convex shell can be blended back to front without sorting individual triangles.
            GL11.glCullFace(GL11.GL_FRONT);
            drawSurface(mesh, eyeX, eyeY, eyeZ, red, green, blue, intensity, true);
            if (distanceSq > 1) {
                GL11.glCullFace(GL11.GL_BACK);
                drawSurface(mesh, eyeX, eyeY, eyeZ, red, green, blue, intensity, false);
                drawHalo(eyeX, eyeY, eyeZ, (float) Math.sqrt(distanceSq), red, green, blue, intensity);
            }
        } finally {
            GL11.glPopAttrib();
            GL13.glActiveTexture(activeTexture);
            GL11.glPopMatrix();
        }
    }

    private static void prepareField() {
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDepthMask(false);
    }

    // Consecutive latitude strips share an endpoint, so the join produces only degenerate triangles.
    private static float[] sphere(int slices) {
        int bands = slices / 2;
        float[] positions = new float[bands * (slices + 1) * 6];
        int i = 0;
        for (int band = 0; band < bands; band++) {
            for (int slice = 0; slice <= slices; slice++) {
                double longitude = 2 * Math.PI * (slice % slices) / slices;
                for (int row = band; row <= band + 1; row++) {
                    double latitude = Math.PI * (row / (double) bands - 0.5);
                    double ring = row == 0 || row == bands ? 0 : Math.cos(latitude);
                    positions[i++] = (float) (ring * Math.cos(longitude));
                    positions[i++] = (float) Math.sin(latitude);
                    positions[i++] = (float) (ring * Math.sin(longitude));
                }
            }
        }
        return positions;
    }

    private static void drawSurface(float[] mesh, float eyeX, float eyeY, float eyeZ, float red, float green,
        float blue, float intensity, boolean back) {
        GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
        try {
            for (int i = 0; i < mesh.length; i += 3) {
                float nx = mesh[i], ny = mesh[i + 1], nz = mesh[i + 2];
                float vx = eyeX - nx, vy = eyeY - ny, vz = eyeZ - nz;
                float invLength = (float) (1 / Math.sqrt(Math.max(1e-8f, vx * vx + vy * vy + vz * vz)));
                float facing = (nx * vx + ny * vy + nz * vz) * invLength;
                float edge = 1 - Math.min(1, Math.abs(facing));
                float rim = edge * edge * edge;
                if (back) {
                    GL11.glColor4f(red, green, blue, 0.12f + 0.32f * rim);
                } else {
                    float light = -0.48f * nx + 0.8f * ny + 0.36f * nz;
                    float reflection = 2 * light * facing - (-0.48f * vx + 0.8f * vy + 0.36f * vz) * invLength;
                    float specular = Math.max(0, reflection);
                    specular *= specular;
                    specular *= specular;
                    specular *= specular;
                    float reflectedY = 2 * ny * facing - vy * invLength;
                    float body = 0.72f + 0.27f * light + 0.08f * ny + 0.12f * reflectedY;
                    float highlight = specular * (0.13f + 0.41f * specular * specular)
                        + rim * (0.42f + 0.4f * intensity);
                    float alpha = Math.min(1, 0.30f + 0.12f * edge + 0.52f * rim + 0.40f * specular);
                    GL11.glColor4f(red * body + highlight, green * body + highlight, blue * body + highlight, alpha);
                }
                GL11.glVertex3f(nx, ny, nz);
            }
        } finally {
            GL11.glEnd();
        }
    }

    private static float[] circle(int slices) {
        float[] points = new float[(slices + 1) * 2];
        for (int i = 0; i <= slices; i++) {
            double angle = 2 * Math.PI * (i % slices) / slices;
            points[2 * i] = (float) Math.cos(angle);
            points[2 * i + 1] = (float) Math.sin(angle);
        }
        return points;
    }

    private static void drawHalo(float eyeX, float eyeY, float eyeZ, float distance, float red, float green, float blue,
        float intensity) {
        float outer = HALO[HALO.length - 1][0];
        if (distance <= outer) return;
        float brightness = (0.52f + 0.48f * intensity) * Math.min(1, (distance - outer) * 10);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glRotatef((float) Math.toDegrees(Math.atan2(eyeX, eyeZ)), 0, 1, 0);
        GL11.glRotatef((float) -Math.toDegrees(Math.atan2(eyeY, Math.hypot(eyeX, eyeZ))), 1, 0, 0);

        // Each band follows the tangent circle of a concentric sphere. Its depth changes with eye distance.
        float previousRadius = 0, previousZ = 0, previousAlpha = 0;
        for (float[] band : HALO) {
            float z = band[0] * band[0] / distance;
            float radius = (float) Math.sqrt(band[0] * band[0] - z * z);
            float alpha = brightness * band[1];
            if (previousRadius > 0) {
                GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
                try {
                    for (int i = 0; i < CIRCLE.length; i += 2) {
                        float x = CIRCLE[i], y = CIRCLE[i + 1];
                        GL11.glColor4f(red, green, blue, previousAlpha);
                        GL11.glVertex3f(x * previousRadius, y * previousRadius, previousZ);
                        GL11.glColor4f(red, green, blue, alpha);
                        GL11.glVertex3f(x * radius, y * radius, z);
                    }
                } finally {
                    GL11.glEnd();
                }
            }
            previousRadius = radius;
            previousZ = z;
            previousAlpha = alpha;
        }
    }
}
