package com.newmaa.othtech.common.dimensions.sky;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.common.dimensions.RegisterDimensions;
import com.newmaa.othtech.common.dimensions.ResourcesDimensions;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import galaxyspace.core.render.sky.SkyProviderBase;
import micdoodle8.mods.galacticraft.api.galaxies.Planet;

@SideOnly(Side.CLIENT)
public class SkyProviderAntimonia extends SkyProviderBase implements ResourcesDimensions {

    private static final AntimoniaBlackHole BLACK_HOLE = new AntimoniaBlackHole();
    // 美术半径，单位与星图 unScaledDistance 一致。锑星轨道 0.5，暗影视直径约 57°。
    private static final double SHADOW_RADIUS = 0.27;
    private static final double ROSS_RADIUS = 0.145;
    private static final double SKY_DEPTH = 20;

    private static double phase(Planet planet, double ticks) {
        // 与 GC 星图相同的相位公式；改用世界时钟，关闭星图后仍继续公转。
        return planet.getPhaseShift() + ticks / (200.0 * planet.getRelativeOrbitTime());
    }

    private static void drawRoss(Minecraft mc, double time, double innerOrbit) {
        Planet ross = RegisterDimensions.planetRoss123b;
        double outerOrbit = ross.getRelativeDistanceFromCenter().unScaledDistance;
        double delta = phase(ross, time) - phase(RegisterDimensions.planetAntimonia, time);
        // 以锑星指向锑洞为零方位，在随内轨道旋转的参考系里求相对位置。
        double inward = innerOrbit - outerOrbit * Math.cos(delta);
        double across = outerOrbit * Math.sin(delta);
        double distance = Math.hypot(inward, across);
        if (distance < 1.0E-6) return;
        double bearing = Math.atan2(across, inward);
        double size = ROSS_RADIUS * SKY_DEPTH / distance;
        double altitude = Math.toRadians(30 + 10 * Math.cos(bearing));
        GL11.glRotated(180 - Math.toDegrees(bearing), 0, 1, 0);
        GL11.glRotated(Math.toDegrees(altitude), 1, 0, 0);
        // 把锑洞方向投影到贴图平面，原图受光侧在左上角。
        double lightX = -Math.sin(bearing);
        double lightY = Math.tan(Math.toRadians(40)) * Math.cos(altitude) - Math.sin(altitude) * Math.cos(bearing);
        GL11.glRotated(Math.toDegrees(Math.atan2(lightY, lightX)) - 135, 0, 0, 1);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
        mc.getTextureManager()
            .bindTexture(RossSky);
        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        tess.addVertexWithUV(-size, size, -SKY_DEPTH, 0, 0);
        tess.addVertexWithUV(-size, -size, -SKY_DEPTH, 0, 1);
        tess.addVertexWithUV(size, -size, -SKY_DEPTH, 1, 1);
        tess.addVertexWithUV(size, size, -SKY_DEPTH, 1, 0);
        tess.draw();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
    }

    @Override
    protected ResourceLocation getSunTexture() {
        return White;
    }

    // 保留基类星空，不叠加默认太阳、光斑或星系方形贴图。
    @Override
    protected void renderSun(float partialTicks, WorldClient world, Minecraft mc) {}

    @Override
    protected void renderGalaxies() {}

    @Override
    protected void renderCelestialBodies(float partialTicks, WorldClient world, Minecraft mc) {
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_LIGHTING_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_TEXTURE_BIT
                | GL11.GL_TRANSFORM_BIT);
        try {
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

            // 外轨道先画，合相时锑罗斯会被前景黑洞遮住。
            double orbit = RegisterDimensions.planetAntimonia.getRelativeDistanceFromCenter().unScaledDistance;
            GL11.glPushMatrix();
            try {
                drawRoss(mc, world.getTotalWorldTime() + (double) partialTicks, orbit);
            } finally {
                GL11.glPopMatrix();
            }
            GL11.glPushMatrix();
            try {
                GL11.glRotatef(180.0F, 0, 1, 0);
                GL11.glRotatef(40.0F, 1, 0, 0);
                GL11.glRotatef(-8.0F, 0, 0, 1);
                double radius = SKY_DEPTH * SHADOW_RADIUS / orbit;
                GL11.glScaled(radius, radius, SKY_DEPTH);
                BLACK_HOLE.draw(mc, world.getTotalWorldTime(), partialTicks);
            } finally {
                GL11.glPopMatrix();
            }
        } finally {
            GL11.glPopAttrib();
        }
    }
}
