package com.newmaa.othtech.common.render.eva;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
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

    private final IModelCustom model = AdvancedModelLoader.loadModel(MODEL);
    private final RenderAyanamiRig rig = loadRig(model);
    private final AyanamiPortraitRenderer portrait = rig != null ? AyanamiPortraitRenderer.load() : null;
    private final Map<String, Surface> surfaces = surfaces(model, portrait != null);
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

        private static final Map<String, Surface> PARTS = surfaces(AdvancedModelLoader.loadModel(BLINK), false);
    }

    private static Map<String, Surface> surfaces(IModelCustom model, boolean replaceHead) {
        Map<String, Surface> surfaces = new LinkedHashMap<>();
        if (model instanceof WavefrontObject obj) {
            for (GroupObject group : obj.groupObjects) {
                if (replaceHead && AyanamiPortrait.replaces(group.name)) continue;
                for (Face face : group.faces) {
                    if (face.vertices.length != 3 || face.vertexNormals == null || face.textureCoordinates == null) {
                        return new LinkedHashMap<>();
                    }
                }
                surfaces.put(group.name, new Surface(group));
            }
        }
        return surfaces;
    }

    /**
     * Forge's OBJ path uses one normal per face and insets UVs by half a texel on a 1K atlas.
     * Keep the exported split normals/UVs instead. All buffers are reused between render calls.
     */
    private static final class Surface {

        private final FloatBuffer vertices;
        private final AyanamiVertexBuffer mesh;
        private final float[] lastRotation = new float[3];
        private final float[] lastTranslation = new float[3];
        private final float[] source;
        private final float[] weights;
        private final float top;
        private boolean posed;

        Surface(GroupObject group) {
            int count = group.faces.size() * 3;
            vertices = org.lwjgl.BufferUtils.createFloatBuffer(8 * count);
            weights = new float[count];
            source = new float[6 * count];
            int i = 0;
            float highest = Float.NEGATIVE_INFINITY;
            for (Face face : group.faces) {
                for (int j = 0; j < 3; j++) {
                    Vertex n = face.vertexNormals[j], v = face.vertices[j];
                    highest = Math.max(highest, v.y);
                    weights[i] = RenderAyanamiRig.jointWeight(group.name, v.x, v.y);
                    int k = i++ * 6;
                    source[k] = n.x;
                    source[k + 1] = n.y;
                    source[k + 2] = n.z;
                    source[k + 3] = v.x;
                    source[k + 4] = v.y;
                    source[k + 5] = v.z;
                    vertices.put(face.textureCoordinates[j].u)
                        .put(face.textureCoordinates[j].v)
                        .put(source, k, 6);
                }
            }
            top = highest;
            vertices.flip();
            mesh = new AyanamiVertexBuffer(
                vertices,
                RenderAyanamiRig.blendsJoint(group.name) || "hair_back".equals(group.name));
        }

        void rest() {
            if (posed) {
                for (int i = 0; i < weights.length; i++) {
                    for (int j = 0; j < 6; j++) vertices.put(i * 8 + j + 2, source[i * 6 + j]);
                }
                posed = false;
                mesh.changed();
            }
            draw();
        }

        // Blend in parent space, leaving the adjoining group's shared edge exactly stationary.
        void pose(float[] pivot, float[] rotation, float[] translation) {
            if (rotation[0] == 0 && rotation[1] == 0
                && rotation[2] == 0
                && translation[0] == 0
                && translation[1] == 0
                && translation[2] == 0) {
                rest();
                return;
            }
            // A surface belongs to one bind pivot. Compare values, not the shared scratch arrays
            // or the current entity: consecutive entities can use different poses in the same tick.
            if (posed && java.util.Arrays.equals(lastRotation, rotation)
                && java.util.Arrays.equals(lastTranslation, translation)) {
                draw();
                return;
            }
            System.arraycopy(rotation, 0, lastRotation, 0, 3);
            System.arraycopy(translation, 0, lastTranslation, 0, 3);
            posed = true;
            mesh.changed();
            double x = Math.toRadians(rotation[0]), y = Math.toRadians(rotation[1]), z = Math.toRadians(rotation[2]);
            float cx = (float) Math.cos(x), sx = (float) Math.sin(x);
            float cy = (float) Math.cos(y), sy = (float) Math.sin(y);
            float cz = (float) Math.cos(z), sz = (float) Math.sin(z);
            for (int i = 0; i < weights.length; i++) {
                float w = weights[i];
                if (w == 0) continue;
                for (int j = 0; j <= 3; j += 3) {
                    int k = i * 6 + j, dst = i * 8 + 2 + j;
                    boolean point = j == 3;
                    float a = source[k] - (point ? pivot[0] : 0);
                    float b = source[k + 1] - (point ? pivot[1] : 0);
                    float c = source[k + 2] - (point ? pivot[2] : 0);
                    float yy = cx * b - sx * c, zz = sx * b + cx * c;
                    float xx = cy * a + sy * zz;
                    vertices.put(dst, source[k] + w * (cz * xx - sz * yy - a + (point ? translation[0] : 0)));
                    vertices.put(dst + 1, source[k + 1] + w * (sz * xx + cz * yy - b + (point ? translation[1] : 0)));
                    vertices.put(dst + 2, source[k + 2] + w * (cy * zz - sy * a - c + (point ? translation[2] : 0)));
                }
            }
            draw();
        }

        void draw() {
            mesh.draw();
        }
    }

    /** Called by the client on texture reload, without forcing any lazy model loads. */
    public static void releaseVertexBuffers() {
        AyanamiVertexBuffer.releaseAll();
    }

    private void renderPart(String name) {
        Surface surface = surfaces.get(name);
        if (surface != null) surface.draw();
        else model.renderPart(name);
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
            RenderAyanamiModel renderer = Assets.INSTANCE;
            if (!renderer.surfaces.isEmpty()) {
                for (Surface part : renderer.surfaces.values()) part.rest();
            } else if (model instanceof WavefrontObject obj) {
                for (GroupObject group : obj.groupObjects) {
                    if (renderer.portrait == null || !AyanamiPortrait.replaces(group.name)) group.render();
                }
            } else {
                model.renderAll();
            }
            if (renderer.portrait != null) renderer.portrait.standing();
        } finally {
            GL11.glPopAttrib();
        }
    }

    static void renderStatue(AyanamiAction action, long elapsed, float partialTick) {
        render(action, elapsed, partialTick, 0, 0, 0, 0, null, 0, 0, -1, null);
    }

    static void render(AyanamiAction action, long elapsed, float partialTick, float phase, float weight, float aimYaw,
        float aimPitch, RenderAyanamiRig.Gaze gaze, float eyeClosure, float unfocused, float speechTick,
        Runnable heldItem) {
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
                else QuietAssets.INSTANCE.render(renderer, action, tick, eyeClosure, speechTick);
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
                speechTick,
                heldItem);
        } finally {
            GL11.glPopAttrib();
        }
    }

    /** Lazy: existing characters and inventory icons need not decompress the Quiet studies. */
    private static final class QuietAssets {

        private static final QuietAssets INSTANCE = load();
        private final AyanamiQuiet data;
        private final float[] body, head, normals;
        private final FloatBuffer vertices;
        private final AyanamiVertexBuffer mesh;
        private AyanamiAction lastAction;
        private float lastTick;
        private final FloatBuffer transform = org.lwjgl.BufferUtils.createFloatBuffer(16);

        private final AyanamiPortrait.QuietTorso torso;

        private QuietAssets(AyanamiQuiet data, boolean replaceHair) {
            this.data = data;
            torso = replaceHair ? new AyanamiPortrait.QuietTorso(data) : null;
            body = data.newBody();
            normals = data.newBody();
            vertices = org.lwjgl.BufferUtils.createFloatBuffer(8 * data.corners.length);
            mesh = new AyanamiVertexBuffer(vertices, true);
            head = data.newHead();
        }

        private static QuietAssets load() {
            ResourceLocation file = new ResourceLocation("123technology", AyanamiQuiet.RESOURCE);
            try (java.io.InputStream input = Minecraft.getMinecraft()
                .getResourceManager()
                .getResource(file)
                .getInputStream()) {
                boolean replaceHair = Assets.INSTANCE.portrait != null;
                return new QuietAssets(AyanamiQuiet.read(input, replaceHair), replaceHair);
            } catch (IOException | RuntimeException e) {
                LogManager.getLogger("123technology")
                    .warn("Invalid Ayanami Quiet animation; using standing mesh", e);
                return null;
            }
        }

        private void sample(AyanamiAction action, float tick) {
            data.sample(action, tick, body, head);
            // AQ01 shares vertices across adjacent triangles, with separate UVs at each corner.
            // Reconstruct area-weighted normals on the sampled body and submit it in one draw.
            java.util.Arrays.fill(normals, 0);
            for (int i = 0; i < data.corners.length; i += 3) {
                int a = data.corners[i], b = data.corners[i + 1], c = data.corners[i + 2];
                float x = body[b] - body[a], y = body[b + 1] - body[a + 1], z = body[b + 2] - body[a + 2];
                float u = body[c] - body[a], v = body[c + 1] - body[a + 1], w = body[c + 2] - body[a + 2];
                for (int j = i; j < i + 3; j++) {
                    int offset = data.corners[j];
                    normals[offset] += y * w - z * v;
                    normals[offset + 1] += z * u - x * w;
                    normals[offset + 2] += x * v - y * u;
                }
            }
            vertices.clear();
            for (int i = 0; i < data.corners.length; i++) {
                int offset = data.corners[i];
                vertices.put(data.uv[2 * i])
                    .put(data.uv[2 * i + 1]);
                vertices.put(normals[offset])
                    .put(normals[offset + 1])
                    .put(normals[offset + 2]);
                vertices.put(body[offset])
                    .put(body[offset + 1])
                    .put(body[offset + 2]);
            }
            vertices.flip();
            mesh.changed();
            lastAction = action;
            lastTick = tick;
        }

        private void render(RenderAyanamiModel model, AyanamiAction action, float tick, float eyeClosure,
            float speechTick) {
            if (lastAction != action || lastTick != tick) {
                sample(action, tick);
                if (torso != null) torso.sample(body);
            }
            mesh.draw();
            if (model.portrait != null) model.portrait.drawHair(head, torso.matrix);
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
                if (model.portrait != null) {
                    model.portrait.drawHead(head[12], head[13], head[15], head[16], eyeClosure, 0, speechTick);
                    return;
                }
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
        float speechTick, Runnable heldItem) {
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
        // Adjacent groups have duplicated OBJ corners but share their bind positions. Only the head
        // carries the high part of the back hair; the ends stay on the torso, not the turning face.
        boolean pxHead = portrait != null && "head".equals(bone.name);
        if (pxHead) {
            portrait.drawHair(bone.pivot, rotation, translation);
        } else if ("head".equals(bone.name) && surfaces.containsKey("hair_back")) {
            surfaces.get("hair_back")
                .pose(bone.pivot, rotation, translation);
        }
        for (String mesh : bone.meshes) {
            if (RenderAyanamiRig.blendsJoint(mesh) && surfaces.containsKey(mesh)) {
                surfaces.get(mesh)
                    .pose(bone.pivot, rotation, translation);
            }
        }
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
            if (pxHead) {
                // The two pupil children are sampled in head space by the atlas, not drawn as old OBJ parts.
                RenderAyanamiRig.Gaze target = localGaze != null && rotated
                    ? localGaze.inBoneSpace(bone.pivot, rotation)
                    : localGaze;
                portrait.drawHead(bone, target, eyeClosure, unfocused, speechTick);
                return;
            }
            for (String mesh : bone.meshes) {
                if (portrait != null && AyanamiPortrait.replaces(mesh)) continue;
                if ((recovery >= 0 || clip.crouches()) && "skirt".equals(mesh)) {
                    skirt.prepare(clip, tick);
                    if (renderFoldedSkirt()) continue;
                }
                if (surfaces.containsKey(mesh) && (RenderAyanamiRig.blendsJoint(mesh) || "hair_back".equals(mesh))) {
                    continue;
                }
                renderPart(mesh);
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
                        speechTick,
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
        Surface lids = BlinkAssets.PARTS.get("blink_lids");
        if (lids == null) return;
        GL11.glPushMatrix();
        try {
            // The eyelids now follow the cheek curvature in Z; a single tilted plane is not valid.
            GL11.glTranslatef(0, lids.top, 0);
            GL11.glScalef(1, closure, 1);
            GL11.glTranslatef(0, -lids.top, 0);
            for (Surface part : BlinkAssets.PARTS.values()) part.draw();
        } finally {
            GL11.glPopMatrix();
        }
    }
}
