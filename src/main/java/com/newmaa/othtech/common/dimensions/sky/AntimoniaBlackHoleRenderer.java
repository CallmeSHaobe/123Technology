package com.newmaa.othtech.common.dimensions.sky;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 天球切平面上的近似透镜投影，坐标以黑洞暗影半径为单位。网格只在首次加载天空类时生成。 */
@SideOnly(Side.CLIENT)
final class AntimoniaBlackHoleRenderer {

    // SkyProviderAntimonia projects this unit mesh by the observer's orbital radius.
    private static final double RADIUS = 1.0;
    private static final double DEPTH = -1.0;
    private static final double TILT = Math.sin(Math.toRadians(12));
    private static final int HALF_SEGMENTS = 96;
    private static final int ROWS = 24;
    private static final int[] PERIODS = { 640, 1120, 2000 };

    private final AntimoniaDiskTexture texture = new AntimoniaDiskTexture();
    private final Mesh shadow = radial(new double[] { 0, 1.0 });
    private final Mesh ring = radial(new double[] { 1, 1.011, 1.025, 1.075, 1.24, 1.65 });
    private final Mesh haze = haze();
    private final Mesh upper = disk(Image.UPPER);
    private final Mesh lower = disk(Image.LOWER);
    private final Mesh foreground = disk(Image.FRONT);

    void draw(Minecraft mc, long ticks, float partialTicks, boolean shaderPass) {
        boolean textured = texture.bind(mc);
        if (textured) GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        if (shaderPass) ShaderAwareSky.bindSolid(mc);
        haze.draw(shaderPass, 0, 0);
        if (shaderPass && textured) texture.bind(mc);
        if (textured) GL11.glEnable(GL11.GL_TEXTURE_2D);
        upper.draw(textured || shaderPass, ticks, partialTicks);
        lower.draw(textured || shaderPass, ticks, partialTicks);

        // 暗影覆盖星空及远侧盘，近侧盘最后绘制，横穿光子环与暗影前方。
        if (shaderPass) ShaderAwareSky.bindSolid(mc);
        else GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        shadow.draw(shaderPass, 0, 0);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        ring.draw(shaderPass, 0, 0);
        if (shaderPass && textured) texture.bind(mc);
        if (textured) GL11.glEnable(GL11.GL_TEXTURE_2D);
        foreground.draw(textured || shaderPass, ticks, partialTicks);
    }

    private enum Image {
        UPPER,
        LOWER,
        FRONT
    }

    private static Mesh disk(Image image) {
        Mesh mesh = new Mesh(ROWS, HALF_SEGMENTS, true);
        for (int row = 0; row <= ROWS; row++) {
            double v = (double) row / ROWS;
            double radius = 1.22 + 3.15 * v;
            for (int i = 0; i <= HALF_SEGMENTS; i++) {
                double u = 0.5 * i / HALF_SEGMENTS;
                double angle = 2 * Math.PI * u;
                double side = Math.cos(angle);
                double x = radius * side;
                double arc = Math.sin(angle);
                double y = radius * TILT * arc;
                if (image == Image.UPPER) {
                    // 盘两端的偏折连续衰减到零，让近侧和远侧在同一条轮廓上相接。
                    double impact = 1.015 + 0.68 * Math.log(radius / 1.22);
                    double bend = impact * impact - x * x;
                    double lift = 0.5 * (bend + Math.sqrt(bend * bend + 0.14));
                    y = Math.sqrt(y * y + lift * (1 - Math.pow(side, 8)));
                } else if (image == Image.LOWER) {
                    // 二次像只占暗影下方狭窄的弧，不把整张盘重叠到前景上。
                    double impact = 1.015 + 0.19 * Math.log(radius / 1.22);
                    x = impact * side;
                    y = -impact * arc;
                } else {
                    y = -y;
                    u = -u;
                }

                // 左侧趋近、右侧远离：亮度与色温同时变化，外缘逐渐转为暗红。
                double blueShift = 0.5 - 0.5 * side;
                double heat = (1 - v) * (0.48 + 0.52 * blueShift);
                double fade = Math.min(1, row / 2.0) * (1 - v) * (1 - v);
                double gain = image == Image.LOWER ? 0.68 * arc : 1.25;
                double alpha = Math.min(1, fade * gain * (0.46 + 0.54 * blueShift));
                mesh.vertices[row][i] = new Vertex(x, y, 1, 0.22 + 0.84 * heat, 0.05 + heat * heat, alpha, u, v);
            }
        }
        return mesh;
    }

    // 在盘面背后叠加稀薄的散射光，固定管线下不需要全屏 bloom。
    private static Mesh haze() {
        Mesh mesh = new Mesh(24, 48, false);
        for (int row = 0; row <= 24; row++) {
            double y = (row - 12) / 6.0;
            for (int i = 0; i <= 48; i++) {
                double x = (i - 24) / 5.0;
                double intensity = Math.exp(-0.21 * x * x - 3.5 * y * y) * (0.32 - 0.045 * x);
                mesh.vertices[row][i] = new Vertex(x, y, 1, 0.52, 0.21, intensity, 0, 0);
            }
        }
        return mesh;
    }

    private static Mesh radial(double[] radii) {
        Mesh mesh = new Mesh(radii.length - 1, HALF_SEGMENTS * 2, false);
        double[] glow = { 0.22, 1, 0.58, 0.21, 0.06, 0 };
        for (int row = 0; row < radii.length; row++) {
            for (int i = 0; i <= HALF_SEGMENTS * 2; i++) {
                double angle = Math.PI * i / HALF_SEGMENTS;
                double x = radii[row] * Math.cos(angle);
                double y = radii[row] * Math.sin(angle);
                if (radii[0] == 0) {
                    mesh.vertices[row][i] = new Vertex(x, y, 0, 0, 0, 1, 0, 0);
                } else {
                    double alpha = glow[row] * (0.81 - 0.19 * Math.cos(angle));
                    mesh.vertices[row][i] = new Vertex(
                        x,
                        y,
                        1,
                        row < 3 ? 0.94 : 0.55,
                        row < 3 ? 0.78 : 0.2,
                        alpha,
                        0,
                        0);
                }
            }
        }
        return mesh;
    }

    private static final class Vertex {

        private final double x, y, u, v;
        private final float red, green, blue, alpha;

        Vertex(double x, double y, double red, double green, double blue, double alpha, double u, double v) {
            this.x = x * RADIUS;
            this.y = y * RADIUS;
            this.red = (float) red;
            this.green = (float) Math.min(1, green);
            this.blue = (float) Math.min(1, blue);
            this.alpha = (float) alpha;
            this.u = u;
            this.v = v;
        }

        void emit(Tessellator tess, boolean textured, double shift) {
            tess.setColorRGBA_F(red, green, blue, alpha);
            if (textured) tess.addVertexWithUV(x, y, DEPTH, u + shift, v);
            else tess.addVertex(x, y, DEPTH);
        }
    }

    private static final class Mesh {

        private final Vertex[][] vertices;
        private final boolean rotating;

        Mesh(int rows, int segments, boolean rotating) {
            vertices = new Vertex[rows + 1][segments + 1];
            this.rotating = rotating;
        }

        void draw(boolean textured, long ticks, float partialTicks) {
            Tessellator tess = Tessellator.instance;
            tess.startDrawingQuads();
            for (int row = 0; row < vertices.length - 1; row++) {
                // 分带平移而非逐帧旋转网格；长存档先取模，避免浮点抖动和 UV 无限拉伸。
                int period = rotating ? PERIODS[row * PERIODS.length / ROWS] : 1;
                double shift = textured ? (ticks % period + (double) partialTicks) / period : 0;
                Vertex[] a = vertices[row];
                Vertex[] b = vertices[row + 1];
                for (int i = 0; i < a.length - 1; i++) {
                    a[i].emit(tess, textured, shift);
                    b[i].emit(tess, textured, shift);
                    b[i + 1].emit(tess, textured, shift);
                    a[i + 1].emit(tess, textured, shift);
                }
            }
            tess.draw();
        }
    }
}
