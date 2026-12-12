package com.newmaa.othtech.common.render.eva;

import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.AdvancedModelLoader;
import net.minecraftforge.client.model.obj.Vertex;
import net.minecraftforge.client.model.obj.WavefrontObject;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.event.EventEvaPlugCrash;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The flight and wreck use the same world-sized geometry and the same vanilla yaw/pitch convention. */
@SideOnly(Side.CLIENT)
public final class RenderEva00EntryPlugModel {

    public static final ResourceLocation TEXTURE = new ResourceLocation(
        "123technology",
        "models/eva00EntryPlugTexture.png");
    private static final ResourceLocation MESH = new ResourceLocation("123technology", "models/Eva00EntryPlug.obj");
    private static final float FLOOR_MARGIN = 0.045F;

    private RenderEva00EntryPlugModel() {}

    private static final class Assets {

        private static final WavefrontObject MODEL = (WavefrontObject) AdvancedModelLoader.loadModel(MESH);
        private static final float[] LANDING_LIFT = buildLandingLift(MODEL);
    }

    public static void render(double x, double y, double z, float yaw, float pitch, boolean opened) {
        GL11.glPushMatrix();
        GL11.glPushAttrib(
            GL11.GL_CURRENT_BIT | GL11.GL_ENABLE_BIT
                | GL11.GL_TEXTURE_BIT
                | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT);
        try {
            GL11.glTranslated(x, y, z);
            GL11.glRotatef(-yaw, 0F, 1F, 0F);
            GL11.glRotatef(pitch, 1F, 0F, 0F);
            float scale = EventEvaPlugCrash.MODEL_SCALE;
            GL11.glScalef(scale, scale, scale);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            // The cockpit trim and recessed details were authored as double-sided parts.
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glColor4f(1F, 1F, 1F, 1F);
            Assets.MODEL.renderPart("plug_body");
            if (!opened) Assets.MODEL.renderPart("plug_hatch");

            // The insignia is on the hull, not the removable hatch. Draw it after the opaque model.
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDepthMask(false);
            Assets.MODEL.renderPart("plug_decals");
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    public static float groundLift(float pitch) {
        // Interpolate the already sampled support height rather than walking the mesh every frame.
        float index = MathHelper.clamp_float(pitch, -90F, 90F) + 90F;
        int low = (int) index;
        float[] lifts = Assets.LANDING_LIFT;
        if (low == 180) return lifts[180];
        return lifts[low] + (lifts[low + 1] - lifts[low]) * (index - low);
    }

    private static float[] buildLandingLift(WavefrontObject model) {
        float[] lifts = new float[181];
        for (int i = 0; i < lifts.length; i++) {
            double angle = Math.toRadians(i - 90);
            double sin = Math.sin(angle);
            double cos = Math.cos(angle);
            double minY = 0D;
            for (Vertex v : model.vertices) minY = Math.min(minY, v.y * cos - v.z * sin);
            lifts[i] = FLOOR_MARGIN - (float) minY * EventEvaPlugCrash.MODEL_SCALE;
        }
        return lifts;
    }
}
