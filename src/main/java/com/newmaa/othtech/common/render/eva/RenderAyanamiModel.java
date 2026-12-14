package com.newmaa.othtech.common.render.eva;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import org.apache.logging.log4j.LogManager;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.common.entity.EntityAyanami;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiAction;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Ayanami renderer for the living NPC only. */
@SideOnly(Side.CLIENT)
public final class RenderAyanamiModel {

    public static final ResourceLocation TEXTURE = new ResourceLocation("123technology", AyanamiModel.TEXTURE);
    private static RenderAyanamiModel instance;
    private static boolean failed;
    private final AyanamiModel model;
    private final FloatBuffer data, hand = BufferUtils.createFloatBuffer(16);
    private final AyanamiVertexBuffer animated;

    private RenderAyanamiModel() throws IOException {
        IResourceManager resources = Minecraft.getMinecraft()
            .getResourceManager();
        try (InputStream mesh = resources.getResource(new ResourceLocation("123technology", AyanamiModel.MESH))
            .getInputStream();
            Reader animations = new InputStreamReader(
                resources.getResource(new ResourceLocation("123technology", AyanamiModel.ANIMATION))
                    .getInputStream(),
                StandardCharsets.UTF_8)) {
            model = new AyanamiModel(mesh, animations);
        }
        data = BufferUtils.createFloatBuffer(model.floatCount());
        animated = new AyanamiVertexBuffer(data, true);
    }

    public static void releaseVertexBuffers() {
        AyanamiVertexBuffer.releaseAll();
        RenderAyanami.release();
        instance = null;
        failed = false;
    }

    static void render(AyanamiAction action, long elapsed, float partialTick, float phase, float weight, float aimYaw,
        float aimPitch, float closure, float unfocused, EntityAyanami npc, float modelYaw, Runnable heldItem) {
        if (failed) return;
        if (instance == null) {
            try {
                instance = new RenderAyanamiModel();
            } catch (IOException | RuntimeException e) {
                failed = true;
                LogManager.getLogger("123technology")
                    .error("Cannot load Ayanami model; reload resources to retry", e);
                return;
            }
        }
        RenderAyanamiModel r = instance;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
        try {
            GL11.glEnable(GL11.GL_NORMALIZE);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            long clock = Math.max(0, elapsed);
            float tick = AyanamiPose.time(action, clock, partialTick);
            r.model.reset();
            AyanamiPose.apply(r.model, action, tick, phase, weight, aimYaw, aimPitch, closure, unfocused);
            EntityPlayer target = npc == null ? null : npc.getFocusedPlayer();
            if (target != null && !target.isPlayerSleeping() && closure < 1) {
                double x = target.lastTickPosX - npc.lastTickPosX, y = target.lastTickPosY - npc.lastTickPosY,
                    z = target.lastTickPosZ - npc.lastTickPosZ;
                // Local and remote players in 1.7.10 store different yOffset and default eye heights.
                double eyes = 1.62 - target.yOffset + target.getEyeHeight() - target.getDefaultEyeHeight();
                r.model.track(
                    x + (target.posX - npc.posX - x) * partialTick,
                    y + (target.posY - npc.posY - y) * partialTick + eyes,
                    z + (target.posZ - npc.posZ - z) * partialTick,
                    modelYaw,
                    EntityAyanami.BODY_SCALE,
                    1 - unfocused);
            }
            r.model.bake(r.data);
            r.animated.changed();
            r.animated.draw();
            if (heldItem != null) {
                r.model.hand(r.hand);
                GL11.glPushMatrix();
                try {
                    GL11.glMultMatrix(r.hand);
                    heldItem.run();
                } finally {
                    GL11.glPopMatrix();
                }
            }
        } finally {
            GL11.glPopAttrib();
        }
    }
}
