package com.newmaa.othtech.common.dimensions.sky;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.common.dimensions.RegisterDimensions;
import com.newmaa.othtech.common.dimensions.ResourcesDimensions;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import micdoodle8.mods.galacticraft.api.galaxies.Planet;

@SideOnly(Side.CLIENT)
public class SkyProviderRoss123b extends ShaderAwareSky implements ResourcesDimensions {

    public SkyProviderRoss123b() {}

    /** 天空里黑之月所在的深度平面。 */
    private static final double MOON_Z = -100.0D;
    /** 画圆盘/光带用的细分数。 */
    private static final int SEGMENTS = 96;
    /** 贯穿天空的红色光带: 半径、半宽(格)、以及中心处的不透明度。 */
    private static final float BAND_RADIUS = 100.0F;
    private static final float BAND_HALF_WIDTH = 6.0F;
    private static final float BAND_ALPHA = 0.3F;
    /** 银河: 光带半宽(1.0 = 90°)、光带条数、星点数量与星空半径。 */
    private static final double GALAXY_BAND = 0.46D;
    private static final int GALAXY_STRIPS = 24;
    private static final int GALAXY_STARS = 2600;
    private static final int GALAXY_BRIGHT_STARS = 400;
    /** 铺满整个天球的散星, 让天顶不是纯黑。 */
    private static final int SCATTER_STARS = 900;
    private static final double GALAXY_RADIUS = 100.0D;
    /** 银河盘面的法线, 决定这条银河斜跨天空的角度。 */
    private static final double[] AXIS_N = normalize(0.24D, 0.58D, 0.78D);
    private static final double[] AXIS_A = normalize(cross(AXIS_N, new double[] { 0.0D, 1.0D, 0.0D }));
    private static final double[] AXIS_B = cross(AXIS_N, AXIS_A);

    private static final double[] STAR_DIRS = new double[GALAXY_STARS * 3];
    private static final float[] STAR_COLORS = new float[GALAXY_STARS * 3];
    private static final double[] BRIGHT_DIRS = new double[GALAXY_BRIGHT_STARS * 3];
    private static final float[] BRIGHT_COLORS = new float[GALAXY_BRIGHT_STARS * 3];
    private static final double[] SCATTER_DIRS = new double[SCATTER_STARS * 3];
    private static final float[] SCATTER_COLORS = new float[SCATTER_STARS * 3];

    static {
        Random random = new Random(0x5EEDBEEFL);
        fillStars(random, STAR_DIRS, STAR_COLORS, 0.22D);
        fillStars(random, BRIGHT_DIRS, BRIGHT_COLORS, 0.10D);
        fillScatteredStars(random);
    }

    @Override
    protected void renderStarList(float partialTicks, WorldClient world) {
        renderStarListFullBrighness(partialTicks, world);
        renderGalaxy(partialTicks, world);
    }

    @Override
    protected void drawTexture(ResourceLocation texture, double radius) {}

    /** 银河: 一条斜跨天球的亮带(双臂尘埃带) + 大量集中在带内的星点, 跟着星空一起转。 */
    private void renderGalaxy(float partialTicks, WorldClient world) {
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_POINT_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_LIGHTING_BIT);
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_FOG);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        // 加法混合: 星点越叠越亮, 才有"璀璨"的味道
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);

        GL11.glRotatef(-90.0F, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(world.getCelestialAngle(partialTicks) * 360.0F, 1.0F, 0.0F, 0.0F);
        GL11.glRotatef(-19.0F, 0.0F, 1.0F, 0.0F);

        GL11.glShadeModel(GL11.GL_SMOOTH);
        drawGalaxyGlow();
        drawGalaxyStars(SCATTER_DIRS, SCATTER_COLORS, 1.8F);
        drawGalaxyStars(STAR_DIRS, STAR_COLORS, 2.5F);
        drawGalaxyStars(BRIGHT_DIRS, BRIGHT_COLORS, 3.5F);

        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    // Bake both sides of the dust lane once. Periodic harmonics close the seam at 2π.
    private static final float[][] DUST = bakeDust();

    private static float[][] bakeDust() {
        float[][] rows = new float[SEGMENTS][(GALAXY_STRIPS + 1) * 5];
        for (int i = 0; i < SEGMENTS; i++) {
            double a = Math.PI * 2 * i / SEGMENTS;
            double lane = 0.046 * Math.sin(5 * a) + 0.023 * Math.cos(13 * a);
            for (int j = 0; j <= GALAXY_STRIPS; j++) {
                double h = GALAXY_BAND * (2.0 * j / GALAXY_STRIPS - 1);
                double d = h - lane;
                double cloud = 0.69 + 0.17 * Math.cos(7 * a + 16 * h) + 0.14 * Math.sin(23 * a - 31 * h);
                double glow = Math.exp(-14 * h * h) * (1 - 0.86 * Math.exp(-420 * d * d));
                float[] row = rows[i];
                int k = j * 5;
                for (int axis = 0; axis < 3; axis++) {
                    double v = Math.cos(a) * AXIS_A[axis] + Math.sin(a) * AXIS_B[axis] + h * AXIS_N[axis];
                    row[k + axis] = (float) (v * GALAXY_RADIUS / Math.sqrt(1 + h * h));
                }
                row[k + 3] = (float) (0.51 + 0.22 * Math.sin(3 * a + 13 * h));
                row[k + 4] = j == 0 || j == GALAXY_STRIPS ? 0 : (float) (glow * cloud * 0.42);
            }
        }
        return rows;
    }

    private static void drawGalaxyGlow() {
        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        for (int i = 0; i < SEGMENTS; i++) {
            float[] a = DUST[i], b = DUST[(i + 1) % SEGMENTS];
            for (int k = 0; k < GALAXY_STRIPS * 5; k += 5) {
                dustVertex(tess, a, k);
                dustVertex(tess, b, k);
                dustVertex(tess, b, k + 5);
                dustVertex(tess, a, k + 5);
            }
        }
        tess.draw();
    }

    private static void dustVertex(Tessellator tess, float[] row, int k) {
        tess.setColorRGBA_F(row[k + 3], 0.42F, 0.86F, row[k + 4]);
        tess.addVertex(row[k], row[k + 1], row[k + 2]);
    }

    private static void drawGalaxyStars(double[] dirs, float[] colors, float pointSize) {
        GL11.glPointSize(pointSize);
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawing(GL11.GL_POINTS);
        for (int i = 0; i < dirs.length / 3; i++) {
            tessellator.setColorRGBA_F(colors[i * 3], colors[i * 3 + 1], colors[i * 3 + 2], 1.0F);
            tessellator.addVertex(
                dirs[i * 3] * GALAXY_RADIUS,
                dirs[i * 3 + 1] * GALAXY_RADIUS,
                dirs[i * 3 + 2] * GALAXY_RADIUS);
        }
        tessellator.draw();
    }

    /** 在银河盘面附近撒星点: 沿带子随机取角度, 垂直方向按高斯偏移, 越靠中线越密。 */
    private static void fillStars(Random random, double[] dirs, float[] colors, double spread) {
        for (int i = 0; i < dirs.length / 3; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double offset = gaussian(random) * spread;
            double x = Math.cos(angle) * AXIS_A[0] + Math.sin(angle) * AXIS_B[0] + offset * AXIS_N[0];
            double y = Math.cos(angle) * AXIS_A[1] + Math.sin(angle) * AXIS_B[1] + offset * AXIS_N[1];
            double z = Math.cos(angle) * AXIS_A[2] + Math.sin(angle) * AXIS_B[2] + offset * AXIS_N[2];
            double length = Math.sqrt(x * x + y * y + z * z);
            dirs[i * 3] = x / length;
            dirs[i * 3 + 1] = y / length;
            dirs[i * 3 + 2] = z / length;

            float warm = random.nextFloat();
            float brightness = 0.45F + 0.55F * random.nextFloat();
            colors[i * 3] = (0.86F + 0.14F * warm) * brightness;
            colors[i * 3 + 1] = (0.90F + 0.08F * warm) * brightness;
            colors[i * 3 + 2] = (1.0F - 0.10F * warm) * brightness;
        }
    }

    /** 天球上均匀撒一层暗一些的散星(高斯取三个分量再归一化, 方向就是球面均匀的)。 */
    private static void fillScatteredStars(Random random) {
        for (int i = 0; i < SCATTER_STARS; i++) {
            double x = random.nextGaussian();
            double y = random.nextGaussian();
            double z = random.nextGaussian();
            double length = Math.sqrt(x * x + y * y + z * z);
            SCATTER_DIRS[i * 3] = x / length;
            SCATTER_DIRS[i * 3 + 1] = y / length;
            SCATTER_DIRS[i * 3 + 2] = z / length;

            float brightness = 0.30F + 0.55F * random.nextFloat();
            SCATTER_COLORS[i * 3] = 0.82F * brightness;
            SCATTER_COLORS[i * 3 + 1] = 0.86F * brightness;
            SCATTER_COLORS[i * 3 + 2] = 0.96F * brightness;
        }
    }

    private static double gaussian(Random random) {
        return (random.nextDouble() + random.nextDouble() + random.nextDouble() - 1.5D) * 1.4D;
    }

    private static double[] normalize(double x, double y, double z) {
        double length = Math.sqrt(x * x + y * y + z * z);
        return new double[] { x / length, y / length, z / length };
    }

    private static double[] normalize(double[] vector) {
        return normalize(vector[0], vector[1], vector[2]);
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] { a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0] };
    }

    // A world-horizontal band, independent of both the rotating star field and the tilted lunar disc.
    private static final double[] HAZE_Y = { -7, -1.6, 0, 1.5, 3.4, 6.8 };
    private static final float[] HAZE_ALPHA = { 0, 0.20F, 0.29F, 0.18F, 0.065F, 0 };

    private static void drawHorizon(float strength) {
        if (strength <= 0) return;
        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        double x = 32, z = 0;
        for (int i = 1; i <= SEGMENTS; i++) {
            double angle = i * (Math.PI * 2 / SEGMENTS);
            double nextX = 32 * Math.cos(angle);
            double nextZ = 32 * Math.sin(angle);
            for (int j = 1; j < HAZE_Y.length; j++) {
                tess.setColorRGBA_F(0.84F, 0.095F, 0.065F, HAZE_ALPHA[j - 1] * strength);
                tess.addVertex(x, HAZE_Y[j - 1], z);
                tess.addVertex(nextX, HAZE_Y[j - 1], nextZ);
                tess.setColorRGBA_F(0.84F, 0.095F, 0.065F, HAZE_ALPHA[j] * strength);
                tess.addVertex(nextX, HAZE_Y[j], nextZ);
                tess.addVertex(x, HAZE_Y[j], z);
            }
            x = nextX;
            z = nextZ;
        }
        tess.draw();
    }

    @Override
    public void renderCelestialBodies(float partialTicks, WorldClient world, Minecraft mc) {
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_LIGHTING_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_TEXTURE_BIT
                | GL11.GL_TRANSFORM_BIT);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            long ticks = world.getTotalWorldTime();
            GL11.glPushMatrix();
            try {
                drawSystem(mc, ticks, partialTicks);
            } finally {
                GL11.glPopMatrix();
            }
            if (shaderPass) bindSolid(mc);
            else if (mc.renderViewEntity != null) {
                drawHorizon(
                    RossFogHandler.haze(
                        mc.renderViewEntity,
                        ActiveRenderInfo.getBlockAtEntityViewpoint(world, mc.renderViewEntity, partialTicks),
                        partialTicks));
            }
            GL11.glRotatef(18, 1, 0, 0);
            GL11.glRotatef(64, 0, 1, 0);
            drawBand(BAND_RADIUS, BAND_HALF_WIDTH, 0.82F, 0.05F, 0.03F, BAND_ALPHA);
            drawDisc(78, 0.009F, 0.002F, 0.006F);
            drawCorona((ticks % 6000 + partialTicks) * Math.PI * 2 / 6000);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private void drawSystem(Minecraft mc, long ticks, float partialTicks) {
        Planet inner = RegisterDimensions.planetAntimonia;
        Planet outer = RegisterDimensions.planetRoss123b;
        double r = inner.getRelativeDistanceFromCenter().unScaledDistance;
        double R = outer.getRelativeDistanceFromCenter().unScaledDistance;
        double time = ticks + (double) partialTicks;
        double phase = SkyProviderAntimonia.phase(inner, time) - SkyProviderAntimonia.phase(outer, time);
        double along = R - r * Math.cos(phase);
        double sideways = r * Math.sin(phase);
        double distance = Math.hypot(along, sideways);
        GL11.glRotatef(-9, 0, 1, 0);
        GL11.glRotatef(31, 1, 0, 0);
        GL11.glRotatef(-12, 0, 0, 1);
        // Draw the planet behind the shadow at superior conjunction, in front at inferior conjunction.
        boolean near = along < R;
        if (!near) drawPlanet(mc, along, sideways, distance);
        GL11.glPushMatrix();
        try {
            double radius = 20 * SkyProviderAntimonia.SHADOW_RADIUS / R;
            GL11.glScaled(radius, radius, 20);
            SkyProviderAntimonia.BLACK_HOLE.draw(mc, ticks, partialTicks, shaderPass);
        } finally {
            GL11.glPopMatrix();
        }
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        if (near) drawPlanet(mc, along, sideways, distance);
    }

    private static void drawPlanet(Minecraft mc, double along, double sideways, double distance) {
        GL11.glPushMatrix();
        try {
            GL11.glRotated(-Math.toDegrees(Math.atan2(sideways, along)), 0, 1, 0);
            // Keep the lit limb toward the disk without flipping the sprite at conjunction.
            GL11.glRotated(Math.toDegrees(Math.atan2(0.035, -sideways)) - 135, 0, 0, 1);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            mc.getTextureManager()
                .bindTexture(AntimoniaSky);
            GL11.glColor4f(1, 1, 1, 1);
            double size = 1.55 / distance;
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.addVertexWithUV(-size, size, -20, 0, 0);
            t.addVertexWithUV(-size, -size, -20, 0, 1);
            t.addVertexWithUV(size, -size, -20, 1, 1);
            t.addVertexWithUV(size, size, -20, 1, 0);
            t.draw();
        } finally {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glPopMatrix();
        }
    }

    private void drawDisc(float radius, float red, float green, float blue) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawing(GL11.GL_TRIANGLE_FAN);
        if (shaderPass) tessellator.setTextureUV(0.5, 0.5);
        tessellator.setColorRGBA_F(red, green, blue, 1.0F);
        tessellator.addVertex(0.0D, 0.0D, MOON_Z);
        for (int i = 0; i <= SEGMENTS; i++) {
            double angle = Math.PI * 2.0D * i / SEGMENTS;
            tessellator.setColorRGBA_F(red, green, blue, 1.0F);
            tessellator.addVertex(Math.cos(angle) * radius, Math.sin(angle) * radius, MOON_Z);
        }
        tessellator.draw();
    }

    private static final double[] RADII = { 78, 78.65, 79.7, 81.6, 86, 96, 118 };
    private static final float[] OPACITY = { 0.96F, 1, 0.91F, 0.58F, 0.28F, 0.10F, 0 };

    private void drawCorona(double phase) {
        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        if (shaderPass) tess.setTextureUV(0.5, 0.5);
        for (int i = 0; i < SEGMENTS; i++) {
            double a = i * Math.PI * 2 / SEGMENTS;
            double b = (i + 1) * Math.PI * 2 / SEGMENTS;
            double flareA = flare(a, phase), flareB = flare(b, phase);
            for (int j = 1; j < RADII.length; j++) {
                coronaVertex(tess, a, flareA, j - 1);
                coronaVertex(tess, b, flareB, j - 1);
                coronaVertex(tess, b, flareB, j);
                coronaVertex(tess, a, flareA, j);
            }
        }
        tess.draw();
    }

    private static double flare(double a, double phase) {
        return 1 + 0.17 * Math.cos(5 * a + phase)
            + 0.11 * Math.sin(13 * a - 2 * phase)
            + 0.06 * Math.sin(31 * a + 3 * phase);
    }

    private static void coronaVertex(Tessellator tess, double a, double flare, int j) {
        double radius = 78 + (RADII[j] - 78) * flare;
        float hot = j == 1 ? (float) flare : 0;
        tess.setColorRGBA_F(j < 4 ? 1 : 0.78F, 0.035F + 0.34F * hot, 0.045F + 0.12F * hot, OPACITY[j]);
        tess.addVertex(radius * Math.cos(a), radius * Math.sin(a), MOON_Z);
    }

    @Override
    protected void renderGalaxies() {}

    @Override
    public void renderSun(float partialTicks, WorldClient world, Minecraft mc) {}

    /** 绕天球一圈的红色光带: 中线最实, 往前/往后(朝向与背向黑之月的两个方向)逐渐淡到透明。 */
    private void drawBand(float radius, float halfWidth, float red, float green, float blue, float coreAlpha) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        if (shaderPass) tessellator.setTextureUV(0.5, 0.5);
        for (int i = 0; i < SEGMENTS; i++) {
            double angle0 = Math.PI * 2.0D * i / SEGMENTS;
            double angle1 = Math.PI * 2.0D * (i + 1) / SEGMENTS;
            float x0 = (float) Math.cos(angle0) * radius;
            float y0 = (float) Math.sin(angle0) * radius;
            float x1 = (float) Math.cos(angle1) * radius;
            float y1 = (float) Math.sin(angle1) * radius;

            tessellator.setColorRGBA_F(red, green, blue, 0.0F);
            tessellator.addVertex(x0, y0, -halfWidth);
            tessellator.addVertex(x1, y1, -halfWidth);
            tessellator.setColorRGBA_F(red, green, blue, coreAlpha);
            tessellator.addVertex(x1, y1, 0.0D);
            tessellator.addVertex(x0, y0, 0.0D);

            tessellator.setColorRGBA_F(red, green, blue, coreAlpha);
            tessellator.addVertex(x0, y0, 0.0D);
            tessellator.addVertex(x1, y1, 0.0D);
            tessellator.setColorRGBA_F(red, green, blue, 0.0F);
            tessellator.addVertex(x1, y1, halfWidth);
            tessellator.addVertex(x0, y0, halfWidth);
        }
        tessellator.draw();
    }
}
