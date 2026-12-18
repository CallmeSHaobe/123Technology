package com.newmaa.othtech.common.dimensions.sky;

import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.util.function.BooleanSupplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.common.dimensions.RegisterDimensions;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import galaxyspace.core.render.sky.SkyProviderBase;

/** Angelica already renders the horizon before CUSTOM_SKY. Only composite our celestial layers there. */
@SideOnly(Side.CLIENT)
abstract class ShaderAwareSky extends SkyProviderBase {

    private static final BooleanSupplier SHADERS = findShaderApi();
    private static ResourceLocation solid;
    private final FloatBuffer skyView = BufferUtils.createFloatBuffer(16);
    protected boolean shaderPass;

    @Override
    protected final void renderStarList(float partialTicks, WorldClient world) {
        // GalaxySpace rotates stars by Ry(-90) Rx(day). Replace that rotation about +Z only in the sky.
        double tick = world.getTotalWorldTime() % RegisterDimensions.SYSTEM_PERIOD_TICKS + (double) partialTicks;
        double angle = Math.toDegrees(RegisterDimensions.SYSTEM_PHASE)
            + 360 * tick / RegisterDimensions.SYSTEM_PERIOD_TICKS;
        GL11.glPushMatrix();
        try {
            GL11.glRotated(angle - 360 * world.getCelestialAngle(partialTicks), 0, 0, 1);
            drawBackgroundStars(partialTicks, world);
        } finally {
            GL11.glPopMatrix();
        }
    }

    protected void drawBackgroundStars(float partialTicks, WorldClient world) {
        super.renderStarList(partialTicks, world);
    }

    private static BooleanSupplier findShaderApi() {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object instance = api.getMethod("getInstance")
                .invoke(null);
            Method active = api.getMethod("isShaderPackInUse");
            return () -> {
                try {
                    return Boolean.TRUE.equals(active.invoke(instance));
                } catch (ReflectiveOperationException | LinkageError ignored) {
                    return false;
                }
            };
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return () -> false;
        }
    }

    @Override
    public void render(float partialTicks, WorldClient world, Minecraft mc) {
        if (!SHADERS.getAsBoolean()) {
            super.render(partialTicks, world, mc);
            return;
        }
        // Keep the whole celestial sphere inside short render distances, preserving angular sizes.
        GL11.glPushAttrib(GL11.GL_TRANSFORM_BIT);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        shaderPass = true;
        try {
            // Infinite sky: preserve camera rotation but keep bobbing and third-person offsets out of parallax.
            skyView.clear();
            GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, skyView);
            skyView.put(12, 0)
                .put(13, 0)
                .put(14, 0);
            GL11.glLoadMatrix(skyView);
            GL11.glScalef(0.1F, 0.1F, 0.1F);
            renderCelestialBodies(partialTicks, world, mc);
        } finally {
            shaderPass = false;
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    // BSL's skybasic reconstructs atmospheric colour per fragment and discards mesh colour/alpha.
    // Use skytextured with an opaque white texel, not the transparent Galacticraft sun placeholder.
    static void bindSolid(Minecraft mc) {
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        if (solid == null) {
            DynamicTexture pixel = new DynamicTexture(1, 1);
            pixel.getTextureData()[0] = 0xFFFFFFFF;
            pixel.updateDynamicTexture();
            solid = mc.getTextureManager()
                .getDynamicTextureLocation("oth_sky_solid", pixel);
        }
        mc.getTextureManager()
            .bindTexture(solid);
    }
}
