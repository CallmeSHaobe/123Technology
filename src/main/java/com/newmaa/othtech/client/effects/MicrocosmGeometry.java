package com.newmaa.othtech.client.effects;

import static java.lang.Math.cos;
import static java.lang.Math.sin;

import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.Tessellator;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Unit meshes shared by all cabinets. Only the small light sprites use the camera basis. */
@SideOnly(Side.CLIENT)
final class MicrocosmGeometry {

    static final double TAU = Math.PI * 2;
    private static final Tessellator T = Tessellator.instance;

    static final class Sphere {

        private final int slices;
        private final double[] x, y, z, u, v;
        private final double[] limb;

        Sphere(int slices) {
            this.slices = slices;
            int count = (slices + 1) * (slices / 2 + 1);
            x = new double[count];
            y = new double[count];
            z = new double[count];
            u = new double[count];
            v = new double[count];
            limb = new double[count];
            for (int i = 0; i < count; i++) {
                u[i] = (i % (slices + 1)) / (double) slices;
                v[i] = (i / (slices + 1)) * 2.0 / slices;
                double lat = (v[i] - .5) * Math.PI;
                x[i] = cos(lat) * cos(TAU * u[i]);
                y[i] = sin(lat);
                z[i] = cos(lat) * sin(TAU * u[i]);
            }
        }

        // Inward winding. Cull BACK to see the sky through the open near hemisphere, FRONT for the solid sun.
        void draw(double radius, double phase, double opacity, double vx, double vy, double vz, Layer layer) {
            // Only submit the narrow illuminated rim. Scratch space belongs to this render-thread mesh.
            if (layer == Layer.LIMB) {
                for (int i = 0; i < limb.length; i++) {
                    double dot = vx * x[i] + vy * y[i] + vz * z[i];
                    double edge = Math.max(0, 1 - Math.abs(dot - phase) * 2.45);
                    limb[i] = opacity * edge * edge;
                }
            }
            T.startDrawingQuads();
            for (int row = 0; row < slices / 2; row++) {
                int begin = row * (slices + 1);
                for (int i = begin; i < begin + slices; i++) {
                    if (layer == Layer.LIMB && limb[i] + limb[i + 1] + limb[i + slices + 1] + limb[i + slices + 2] == 0)
                        continue;
                    vertex(i, radius, phase, opacity, vx, vy, vz, layer);
                    vertex(i + 1, radius, phase, opacity, vx, vy, vz, layer);
                    vertex(i + slices + 2, radius, phase, opacity, vx, vy, vz, layer);
                    vertex(i + slices + 1, radius, phase, opacity, vx, vy, vz, layer);
                }
            }
            T.draw();
        }

        private void vertex(int i, double r, double phase, double alpha, double vx, double vy, double vz, Layer layer) {
            if (layer == Layer.SKY) {
                color(0xFFFFFF, alpha);
                T.addVertexWithUV(x[i] * r, y[i] * r, z[i] * r, u[i] + phase, v[i]);
                return;
            }
            if (layer == Layer.SUN) {
                double dot = vx * x[i] + vy * y[i] + vz * z[i];
                double heat = Math.max(0, Math.min(1, dot * 1.24));
                T.setColorRGBA(255, (int) (156 + 93 * heat), (int) (60 + 157 * heat), (int) (255 * alpha));
            } else {
                // The silhouette of a perspective sphere is at n.view = radius / distance.
                color(0x539FFF, limb[i]);
            }
            T.addVertex(x[i] * r, y[i] * r, z[i] * r);
        }
    }

    enum Layer {
        SKY,
        LIMB,
        SUN
    }

    /** Orthonormal basis of a fixed, tilted disk. */
    static final class Plane {

        final double c, s, tilt, depth;

        Plane(double roll, double tilt) {
            c = cos(roll);
            s = sin(roll);
            this.tilt = tilt;
            depth = Math.sqrt(1 - tilt * tilt);
        }

        void ribbon(double a, double r, double height, double u, double v) {
            T.setTextureUV(u, v);
            point(a, r, height);
        }

        void star(double a, double r, double height, double size) {
            double x = r * cos(a);
            double y = r * sin(a);
            double h = y * tilt - height * depth;
            sprite(c * x - s * h, s * x + c * h, y * depth + height * tilt, size, true);
        }

        void band(double a, double b, double inner, double outer) {
            edge(cos(a), sin(a), inner, outer);
            edge(cos(b), sin(b), outer, inner);
        }

        void wave(double a, double b, double inner, double outer, double alpha) {
            color(0xFF7D36, 0);
            point(a, inner, 0);
            point(b, inner, 0);
            color(0xFFAE57, alpha);
            point(b, outer, 0);
            point(a, outer, 0);
        }

        private void point(double a, double r, double height) {
            double x = r * cos(a), y = r * sin(a);
            double h = y * tilt - height * depth;
            T.addVertex(c * x - s * h, s * x + c * h, y * depth + height * tilt);
        }

        private void edge(double x, double y, double r, double t) {
            double dx = c * x - s * y * tilt;
            double dy = s * x + c * y * tilt;
            double dz = depth * y;
            T.addVertex(dx * r, dy * r, dz * r);
            T.addVertex(dx * t, dy * t, dz * t);
        }
    }

    // Top half of the atlas is the dust lane. Lower quadrants are corona and diffraction respectively.
    static void sprite(double x, double y, double z, double r, boolean star) {
        double u = star ? .5 : 0;
        double dx = ActiveRenderInfo.rotationX * r, dz = ActiveRenderInfo.rotationZ * r;
        double ux = ActiveRenderInfo.rotationYZ * r, uy = ActiveRenderInfo.rotationXZ * r;
        double uz = ActiveRenderInfo.rotationXY * r;
        T.addVertexWithUV(x - dx - ux, y - uy, z - dz - uz, u + .003, .997);
        T.addVertexWithUV(x - dx + ux, y + uy, z - dz + uz, u + .003, .503);
        T.addVertexWithUV(x + dx + ux, y + uy, z + dz + uz, u + .497, .503);
        T.addVertexWithUV(x + dx - ux, y - uy, z + dz - uz, u + .497, .997);
    }

    static void color(int rgb, double alpha) {
        T.setColorRGBA_I(rgb, (int) (255 * Math.max(0, Math.min(1, alpha))));
    }

    private MicrocosmGeometry() {}
}
