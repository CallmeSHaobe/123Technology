package com.newmaa.othtech.common.render.eva;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.AdvancedModelLoader;
import net.minecraftforge.client.model.IModelCustom;
import net.minecraftforge.client.model.obj.Face;
import net.minecraftforge.client.model.obj.GroupObject;
import net.minecraftforge.client.model.obj.Vertex;
import net.minecraftforge.client.model.obj.WavefrontObject;

import org.apache.logging.log4j.LogManager;
import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiAction;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Shared OBJ geometry and bone traversal for the statue, its inventory model and the NPC. */
@SideOnly(Side.CLIENT)
public final class RenderAyanamiModel {

    public static final ResourceLocation TEXTURE = new ResourceLocation("123technology", "models/ayanamiTexture.png");
    private static final ResourceLocation MODEL = new ResourceLocation("123technology", "models/Ayanami.obj");
    private static final ResourceLocation RIG = new ResourceLocation("123technology", "models/Ayanami.rig.json");
    private static final ResourceLocation BLINK = new ResourceLocation("123technology", "models/AyanamiBlink.obj");

    private final IModelCustom model = loadFlatModel(MODEL);
    private final RenderAyanamiRig rig = loadRig(model);
    private final AyanamiSkirt skirt = new AyanamiSkirt();
    private final float[][] corners = new float[3][3];
    private final float[] rotation = new float[3];
    private final float[] translation = new float[3];
    private final float[] pupilOffset = new float[3];

    private RenderAyanamiModel() {}

    private static final class Assets {

        private static final RenderAyanamiModel INSTANCE = new RenderAyanamiModel();
    }

    private static final class BlinkAssets {

        private static final IModelCustom MODEL = loadFlatModel(BLINK);
        private static final float[] HINGE = findBlinkHinge(MODEL);
    }

    /** Both closed lids share a plane and a horizontal upper edge in the head's rest space. */
    private static float[] findBlinkHinge(IModelCustom model) {
        if (model instanceof WavefrontObject obj) {
            for (GroupObject group : obj.groupObjects) {
                if (!"blink_lids".equals(group.name) || group.faces.isEmpty()) continue;
                Face lid = group.faces.get(0);
                Vertex top = lid.vertices[0];
                Vertex bottom = top;
                for (Vertex vertex : lid.vertices) {
                    if (vertex.y > top.y) top = vertex;
                    if (vertex.y < bottom.y) bottom = vertex;
                }
                if (top.y > bottom.y) {
                    float tilt = (float) Math.toDegrees(Math.atan2(top.z - bottom.z, top.y - bottom.y));
                    return new float[] { top.y, top.z, tilt };
                }
            }
        }
        LogManager.getLogger("123technology")
            .warn("Missing blink lid plane; disabling Ayanami blink overlay");
        return null;
    }

    private static IModelCustom loadFlatModel(ResourceLocation location) {
        IModelCustom loaded = AdvancedModelLoader.loadModel(location);
        if (loaded instanceof WavefrontObject obj) {
            for (GroupObject group : obj.groupObjects) {
                for (Face face : group.faces) {
                    // Forge's Vec3.normalize can replace tiny face cross products with zero. Our flat OBJ
                    // stores a unit normal per face, shared by every corner, irrespective of face size.
                    Vertex[] normals = face.vertexNormals;
                    if (normals == null || normals.length == 0) continue;
                    Vertex normal = normals[0];
                    if (normal == null) continue;
                    float length = normal.x * normal.x + normal.y * normal.y + normal.z * normal.z;
                    if (!(length >= 0.999F && length <= 1.001F)) continue;
                    boolean flat = true;
                    for (Vertex corner : normals) {
                        if (corner == null || corner.x != normal.x || corner.y != normal.y || corner.z != normal.z) {
                            flat = false;
                            break;
                        }
                    }
                    if (flat) face.faceNormal = normal;
                }
            }
        }
        return loaded;
    }

    /** Statues and their inventory icons historically displayed the unscaled author model, unlike the NPC. */
    public static void applyStatueDisplayScale() {
        final float scale = 1F / 1.15F;
        GL11.glScalef(scale, scale, scale);
    }

    public static void renderStanding() {
        IModelCustom model = Assets.INSTANCE.model;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
        try {
            GL11.glEnable(GL11.GL_NORMALIZE);
            // Forge's renderAll uses the last OBJ group's primitive mode for the entire mesh.
            if (model instanceof WavefrontObject obj) {
                for (GroupObject group : obj.groupObjects) group.render();
            } else {
                model.renderAll();
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    static void renderStatue(AyanamiAction action, long elapsed, float partialTick) {
        render(action, elapsed, partialTick, 0, 0, 0, 0, null, 0, 0, null);
    }

    static void render(AyanamiAction action, long elapsed, float partialTick, float phase, float weight, float aimYaw,
        float aimPitch, RenderAyanamiRig.Gaze gaze, float eyeClosure, float unfocused, Runnable heldItem) {
        RenderAyanamiModel renderer = Assets.INSTANCE;
        if (renderer.rig == null) {
            renderStanding();
            return;
        }
        RenderAyanamiRig.Clip clip = renderer.rig.clip(action);
        float tick = action.isOneShot() ? clip.oneShotTime(elapsed, partialTick) : clip.loopTime(elapsed, partialTick);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
        try {
            // Applies to entity scaling, widened pupils, and the non-uniform blink animation.
            GL11.glEnable(GL11.GL_NORMALIZE);
            if (action.isQuiet()) {
                if (QuietAssets.INSTANCE == null) renderStanding();
                else QuietAssets.INSTANCE.render(renderer.model, action, tick, eyeClosure);
                return;
            }
            renderer.renderBone(
                renderer.rig.root(),
                clip,
                tick,
                phase,
                weight,
                aimYaw,
                aimPitch,
                gaze,
                eyeClosure,
                unfocused,
                heldItem);
        } finally {
            GL11.glPopAttrib();
        }
    }

    /** Lazy: existing characters and inventory icons need not decompress the four studies. */
    private static final class QuietAssets {

        private static final QuietAssets INSTANCE = load();
        private final AyanamiQuiet data;
        private final float[] body, head;
        private final FloatBuffer transform = org.lwjgl.BufferUtils.createFloatBuffer(16);

        private QuietAssets(AyanamiQuiet data) {
            this.data = data;
            body = data.newBody();
            head = data.newHead();
        }

        private static QuietAssets load() {
            ResourceLocation file = new ResourceLocation("123technology", AyanamiQuiet.RESOURCE);
            try (java.io.InputStream input = Minecraft.getMinecraft()
                .getResourceManager()
                .getResource(file)
                .getInputStream()) {
                return new QuietAssets(AyanamiQuiet.read(input));
            } catch (IOException | RuntimeException e) {
                LogManager.getLogger("123technology")
                    .warn("Invalid Ayanami Quiet animation; using standing mesh", e);
                return null;
            }
        }

        private void render(IModelCustom model, AyanamiAction action, float tick, float eyeClosure) {
            data.sample(action, tick, body, head);
            GL11.glBegin(GL11.GL_TRIANGLES);
            try {
                for (int i = 0; i < data.corners.length; i += 3) {
                    int a = data.corners[i], b = data.corners[i + 1], c = data.corners[i + 2];
                    float x = body[b] - body[a], y = body[b + 1] - body[a + 1], z = body[b + 2] - body[a + 2];
                    float u = body[c] - body[a], v = body[c + 1] - body[a + 1], w = body[c + 2] - body[a + 2];
                    // Flat normals must follow compressed cloth, not the unposed OBJ normals.
                    GL11.glNormal3f(y * w - z * v, z * u - x * w, x * v - y * u);
                    for (int j = i; j < i + 3; j++) {
                        int vertex = data.corners[j];
                        GL11.glTexCoord2f(data.uv[2 * j], data.uv[2 * j + 1]);
                        GL11.glVertex3f(body[vertex], body[vertex + 1], body[vertex + 2]);
                    }
                }
            } finally {
                GL11.glEnd();
            }
            // The authored head matrix already includes the torso. Keep the original face shading and blink.
            transform.clear();
            for (int column = 0; column < 4; column++) {
                transform.put(head[column])
                    .put(head[4 + column])
                    .put(head[8 + column])
                    .put(column == 3 ? 1F : 0F);
            }
            transform.flip();
            GL11.glPushMatrix();
            try {
                GL11.glMultMatrix(transform);
                model.renderPart("head");
                model.renderPart("upper_eyelids");
                model.renderPart("right_lashes");
                model.renderPart("left_lashes");
                for (int i = 12; i <= 15; i += 3) {
                    GL11.glPushMatrix();
                    try {
                        GL11.glTranslatef(head[i], head[i + 1], head[i + 2]);
                        model.renderPart(i == 12 ? "right_eye" : "left_eye");
                    } finally {
                        GL11.glPopMatrix();
                    }
                }
                if (eyeClosure > 0) renderBlink(eyeClosure);
            } finally {
                GL11.glPopMatrix();
            }
        }
    }

    private static RenderAyanamiRig loadRig(IModelCustom model) {
        try (Reader reader = new InputStreamReader(
            Minecraft.getMinecraft()
                .getResourceManager()
                .getResource(RIG)
                .getInputStream(),
            StandardCharsets.UTF_8)) {
            RenderAyanamiRig rig = RenderAyanamiRig.read(reader);
            Set<String> groups = new HashSet<>();
            if (model instanceof WavefrontObject) {
                for (GroupObject group : ((WavefrontObject) model).groupObjects) {
                    groups.add(group.name);
                }
            }
            if (!rig.matchesMeshes(groups)) throw new IllegalArgumentException("OBJ groups do not match Ayanami rig");
            return rig;
        } catch (IOException | RuntimeException e) {
            LogManager.getLogger("123technology")
                .warn("Could not load Ayanami rig; using standing mesh", e);
            return null;
        }
    }

    private void renderBone(RenderAyanamiRig.Bone bone, RenderAyanamiRig.Clip clip, float tick, float phase,
        float weight, float aimYaw, float aimPitch, RenderAyanamiRig.Gaze gaze, float eyeClosure, float unfocused,
        Runnable heldItem) {
        clip.samplePose(bone.name, tick, phase, weight, aimYaw, aimPitch, rotation, translation);
        float recovery = clip.recoveryTime(tick);
        if (unfocused > 0 && recovery < 0) {
            rotation[0] *= 1 - unfocused;
            rotation[1] *= 1 - unfocused;
            rotation[2] *= 1 - unfocused;
            translation[0] *= 1 - unfocused;
            translation[1] *= 1 - unfocused;
            translation[2] *= 1 - unfocused;
        }
        boolean dilated = bone.pupilTravel != null && unfocused > 0;
        boolean rotated = rotation[0] != 0 || rotation[1] != 0 || rotation[2] != 0;
        boolean translated = translation[0] != 0 || translation[1] != 0 || translation[2] != 0;
        RenderAyanamiRig.Gaze localGaze = gaze != null && translated ? gaze.withoutTranslation(translation) : gaze;
        boolean moved = localGaze != null && bone.pupilTravel != null && localGaze.pupilOffset(bone, pupilOffset);
        boolean transformed = translated || rotated || moved || dilated;
        if (transformed) GL11.glPushMatrix();
        try {
            if (translated) GL11.glTranslatef(translation[0], translation[1], translation[2]);
            if (moved) GL11.glTranslatef(
                pupilOffset[0] * (1 - unfocused),
                pupilOffset[1] * (1 - unfocused),
                pupilOffset[2] * (1 - unfocused));
            if (rotated) {
                float[] pivot = bone.pivot;
                GL11.glTranslatef(pivot[0], pivot[1], pivot[2]);
                if (rotation[2] != 0) GL11.glRotatef(rotation[2], 0, 0, 1);
                if (rotation[1] != 0) GL11.glRotatef(rotation[1], 0, 1, 0);
                if (rotation[0] != 0) GL11.glRotatef(rotation[0], 1, 0, 0);
                GL11.glTranslatef(-pivot[0], -pivot[1], -pivot[2]);
            }
            if (dilated) {
                // The revised pupils already fill the eye white vertically. Widen them without covering the lashes.
                float[] pivot = bone.pivot;
                GL11.glTranslatef(pivot[0], pivot[1], pivot[2]);
                float eyeYaw = (float) -Math.toDegrees(Math.atan(bone.pupilHorizontalSlope()));
                GL11.glRotatef(eyeYaw, 0, 1, 0);
                GL11.glScalef(1 + 0.28F * unfocused, 1, 1);
                GL11.glRotatef(-eyeYaw, 0, 1, 0);
                GL11.glTranslatef(-pivot[0], -pivot[1], -pivot[2]);
            }
            for (String mesh : bone.meshes) {
                if ((recovery >= 0 || clip.crouches()) && "skirt".equals(mesh)) {
                    skirt.prepare(clip, tick);
                    if (renderFoldedSkirt()) continue;
                }
                model.renderPart(mesh);
            }
            if (!bone.children.isEmpty()) {
                RenderAyanamiRig.Gaze childGaze = localGaze != null && rotated
                    ? localGaze.inBoneSpace(bone.pivot, rotation)
                    : localGaze;
                for (RenderAyanamiRig.Bone child : bone.children) {
                    renderBone(
                        child,
                        clip,
                        tick,
                        phase,
                        weight,
                        aimYaw,
                        aimPitch,
                        childGaze,
                        eyeClosure,
                        unfocused,
                        heldItem);
                }
            }
            if (heldItem != null && RenderAyanamiRig.HELD_ITEM_SOCKET.equals(bone.name)) {
                GL11.glPushMatrix();
                try {
                    GL11.glTranslatef(bone.pivot[0], bone.pivot[1], bone.pivot[2]);
                    heldItem.run();
                } finally {
                    GL11.glPopMatrix();
                }
            }
            if (eyeClosure > 0 && "head".equals(bone.name)) renderBlink(eyeClosure);
        } finally {
            if (transformed) GL11.glPopMatrix();
        }
    }

    /** Draw the original textured triangles without mutating Forge's shared OBJ vertices. */
    private boolean renderFoldedSkirt() {
        if (!(model instanceof WavefrontObject obj)) return false;
        for (GroupObject group : obj.groupObjects) {
            if (!"skirt".equals(group.name)) continue;
            for (Face face : group.faces) {
                if (face.vertices.length != 3 || face.textureCoordinates == null || face.textureCoordinates.length != 3)
                    return false;
            }
            GL11.glBegin(GL11.GL_TRIANGLES);
            try {
                for (Face face : group.faces) {
                    for (int i = 0; i < 3; i++) {
                        Vertex v = face.vertices[i];
                        skirt.deform(v.x, v.y, v.z, corners[i]);
                    }
                    float[] a = corners[0], b = corners[1], c = corners[2];
                    float x = b[0] - a[0], y = b[1] - a[1], z = b[2] - a[2];
                    float u = c[0] - a[0], v = c[1] - a[1], w = c[2] - a[2];
                    GL11.glNormal3f(y * w - z * v, z * u - x * w, x * v - y * u);
                    for (int i = 0; i < 3; i++) {
                        GL11.glTexCoord2f(face.textureCoordinates[i].u, face.textureCoordinates[i].v);
                        GL11.glVertex3f(corners[i][0], corners[i][1], corners[i][2]);
                    }
                }
            } finally {
                GL11.glEnd();
            }
            return true;
        }
        return false;
    }

    private static void renderBlink(float closure) {
        float[] hinge = BlinkAssets.HINGE;
        if (hinge == null) return;
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(0, hinge[0], hinge[1]);
            GL11.glRotatef(hinge[2], 1, 0, 0);
            GL11.glScalef(1, closure, 1);
            GL11.glRotatef(-hinge[2], 1, 0, 0);
            GL11.glTranslatef(0, -hinge[0], -hinge[1]);
            BlinkAssets.MODEL.renderAll();
        } finally {
            GL11.glPopMatrix();
        }
    }
}
