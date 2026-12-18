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

@SideOnly(Side.CLIENT)
public class SkyProviderAntimonia extends ShaderAwareSky implements ResourcesDimensions {

    static final AntimoniaBlackHoleRenderer BLACK_HOLE = new AntimoniaBlackHoleRenderer();
    // 美术半径，单位与星图 unScaledDistance 一致。锑星轨道 0.5，暗影视直径约 57°。
    static final double SHADOW_RADIUS = 0.27;
    private static final double ROSS_HALF_SIZE = 0.145;
    // 123b 的 64 像素贴图中星体占 58 像素；星图中月面与行星直径为 29:158，不计红晕。
    private static final double ROSS_DISC_FRACTION = 58.0 / 64;
    private static final double MOON_RATIO = 29.0 / 158;
    private static final double SKY_DEPTH = 20;

    private void drawRoss(Minecraft mc, long ticks, float partialTicks, double innerOrbit) {
        // 共转系中锑罗斯在锑洞的反方位，月轨沿视线指向锑星，月面始终在前。
        double outerOrbit = RegisterDimensions.planetRoss123b.getRelativeDistanceFromCenter().unScaledDistance;
        double size = ROSS_HALF_SIZE * SKY_DEPTH / (outerOrbit - innerOrbit);
        GL11.glRotatef(20, 1, 0, 0);
        GL11.glPushMatrix();
        try {
            drawPlanet(mc, size);
        } finally {
            GL11.glPopMatrix();
        }
        if (shaderPass) bindSolid(mc);
        double scale = size * ROSS_DISC_FRACTION * MOON_RATIO / BlackMoonRenderer.RADIUS;
        GL11.glScaled(scale, scale, SKY_DEPTH / BlackMoonRenderer.DEPTH);
        BlackMoonRenderer.draw(ticks, partialTicks, shaderPass);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
    }

    private static void drawPlanet(Minecraft mc, double size) {
        GL11.glRotatef(-45, 0, 0, 1);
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

            long ticks = world.getTotalWorldTime();
            double orbit = RegisterDimensions.planetAntimonia.getRelativeDistanceFromCenter().unScaledDistance;
            GL11.glPushMatrix();
            try {
                drawRoss(mc, ticks, partialTicks, orbit);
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
                BLACK_HOLE.draw(mc, ticks, partialTicks, shaderPass);
            } finally {
                GL11.glPopMatrix();
            }
        } finally {
            GL11.glPopAttrib();
        }
    }
}
