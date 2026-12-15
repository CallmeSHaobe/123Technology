package com.newmaa.othtech.common.render.eva;

import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;

import org.apache.logging.log4j.LogManager;
import org.lwjgl.BufferUtils;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** One replacement for the old head, eyelids, lashes, pupils and back hair in all three render paths. */
@SideOnly(Side.CLIENT)
final class AyanamiPortraitRenderer {

    private static final ResourceLocation PORTRAIT = new ResourceLocation("123technology", AyanamiPortrait.RESOURCE);
    private static final ResourceLocation SKIN = new ResourceLocation("123technology", AyanamiPortrait.TEXTURE);
    private static final ResourceLocation EXPRESSION = new ResourceLocation(
        "123technology",
        AyanamiExpression.RESOURCE);
    private static final ResourceLocation INK = new ResourceLocation("123technology", AyanamiExpression.TEXTURE);

    private final AyanamiPortrait portrait;
    private final AyanamiExpression expression;
    private final AyanamiVertexBuffer rigid, hair, face;
    private final FloatBuffer hairData, faceData;
    private final float[] rotation = new float[12], previousHead = new float[12], previousTorso = new float[12];
    private final float[] right = new float[3], left = new float[3];
    private float rx, ry, lx, ly, blink = -1, dilation, speech;

    static AyanamiPortraitRenderer load() {
        IResourceManager manager = Minecraft.getMinecraft()
            .getResourceManager();
        try (InputStream body = manager.getResource(PORTRAIT)
            .getInputStream();
            InputStream eyes = manager.getResource(EXPRESSION)
                .getInputStream();
            InputStream skin = manager.getResource(SKIN)
                .getInputStream();
            InputStream ink = manager.getResource(INK)
                .getInputStream()) {
            if (skin.read() != 0x89 || ink.read() != 0x89) throw new IOException("Missing PX40 atlas");
            return new AyanamiPortraitRenderer(AyanamiPortrait.read(body), AyanamiExpression.read(eyes));
        } catch (IOException | RuntimeException e) {
            LogManager.getLogger("123technology")
                .warn("Cannot load Ayanami PX40; using the complete legacy head", e);
            return null;
        }
    }

    private AyanamiPortraitRenderer(AyanamiPortrait portrait, AyanamiExpression expression) {
        this.portrait = portrait;
        this.expression = expression;
        FloatBuffer fixed = BufferUtils.createFloatBuffer(portrait.rigid.length);
        fixed.put(portrait.rigid)
            .flip();
        rigid = new AyanamiVertexBuffer(fixed, false);
        hairData = BufferUtils.createFloatBuffer(portrait.drape.length);
        hair = new AyanamiVertexBuffer(hairData, true);
        faceData = BufferUtils.createFloatBuffer(expression.floatCount());
        face = new AyanamiVertexBuffer(faceData, true);
    }

    void standing() {
        drawHair(AyanamiPortrait.IDENTITY, AyanamiPortrait.IDENTITY);
        drawHead(0, 0, 0, 0, 0, 0, -1);
    }

    void drawHair(float[] pivot, float[] angles, float[] translation) {
        AyanamiPortrait.boneMatrix(rotation, pivot, angles, translation);
        drawHair(rotation, AyanamiPortrait.IDENTITY);
    }

    void drawHair(float[] head, float[] torso) {
        boolean changed = false;
        for (int i = 0; i < 12; i++) {
            if (head[i] != previousHead[i] || torso[i] != previousTorso[i]) changed = true;
        }
        if (changed) {
            hairData.clear();
            portrait.sampleHair(hairData, head, torso);
            hairData.flip();
            hair.changed();
            System.arraycopy(head, 0, previousHead, 0, 12);
            System.arraycopy(torso, 0, previousTorso, 0, 12);
        }
        draw(SKIN, hair);
    }

    void drawHead(RenderAyanamiRig.Bone head, RenderAyanamiRig.Gaze gaze, float closure, float unfocused,
        float speechTick) {
        right[0] = right[1] = left[0] = left[1] = 0;
        if (gaze != null) {
            for (RenderAyanamiRig.Bone eye : head.children) {
                if (eye.pupilTravel != null) gaze.pupilOffset(eye, "right_eye".equals(eye.name) ? right : left);
            }
        }
        drawHead(right[0], right[1], left[0], left[1], closure, unfocused, speechTick);
    }

    void drawHead(float rightX, float rightY, float leftX, float leftY, float closure, float unfocused,
        float speechTick) {
        // Pose caching must include both eyes and the speaker, not merely the current world tick.
        if (rx != rightX || ry != rightY
            || lx != leftX
            || ly != leftY
            || blink != closure
            || dilation != unfocused
            || speech != speechTick) {
            faceData.clear();
            expression.sample(faceData, rightX, rightY, leftX, leftY, closure, unfocused, speechTick);
            faceData.flip();
            face.changed();
            rx = rightX;
            ry = rightY;
            lx = leftX;
            ly = leftY;
            blink = closure;
            dilation = unfocused;
            speech = speechTick;
        }
        draw(SKIN, rigid);
        draw(INK, face);
    }

    private static void draw(ResourceLocation texture, AyanamiVertexBuffer part) {
        Minecraft mc = Minecraft.getMinecraft();
        try {
            mc.renderEngine.bindTexture(texture);
            part.draw();
        } finally {
            mc.renderEngine.bindTexture(RenderAyanamiModel.TEXTURE);
        }
    }
}
