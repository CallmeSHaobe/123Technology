package com.newmaa.othtech.client.effects;

import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

import org.apache.commons.io.IOUtils;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import com.newmaa.othtech.OTHTechnology;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Local GL 3.3 pass with a compatibility fallback. No changes to the active framebuffer. */
@SideOnly(Side.CLIENT)
public abstract class ClientShaderPass {

    private final String name;
    private final boolean withNoise;
    private int texture, noise;

    private final FloatBuffer matrix = BufferUtils.createFloatBuffer(16);
    private int program, vao;
    private int projection, modelView;
    private boolean failed;
    private volatile boolean reload;

    /** Path is relative to assets/123technology/shaders, without the extension. */
    protected ClientShaderPass(String name, boolean withNoise) {
        this.name = name;
        this.withNoise = withNoise;
    }

    protected abstract void link();

    protected abstract void paint(FloatBuffer view);

    public final void invalidate() {
        // The resource manager can notify us before a render context is current.
        reload = true;
    }

    /** Call on the render thread after checking ShaderPackStatus once for the whole group. */
    protected final boolean renderPass() {
        if (reload) {
            reload = false;
            failed = false;
            release();
        }
        if (failed) return false;
        try {
            if (program == 0) {
                String version = GL11.glGetString(GL11.GL_VERSION);
                if (version == null || !version.matches("(?:3\\.[3-9]|[4-9]\\.[0-9]).*")) {
                    OTHTechnology.LOG.warn("Skipping {} on OpenGL {}", name, version);
                    failed = true;
                    return false;
                }
                initialize();
            }
            int previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
            int previousArray = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
            try {
                GL30.glBindVertexArray(vao);
                GL20.glUseProgram(program);
                setMatrix(projection, GL11.GL_PROJECTION_MATRIX);
                setMatrix(modelView, GL11.GL_MODELVIEW_MATRIX);
                if (withNoise) paintWithNoise();
                else paint(matrix);
                return true;
            } finally {
                GL30.glBindVertexArray(previousArray);
                GL20.glUseProgram(previousProgram);
            }
        } catch (IOException | RuntimeException | LinkageError e) {
            failed = true;
            release();
            OTHTechnology.LOG.warn("Skipping shader " + name + " until resource reload", e);
            return false;
        }
    }

    private void paintWithNoise() {
        int active = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        try {
            int bound = GL11.glGetInteger(GL12.GL_TEXTURE_BINDING_3D);
            try {
                if (texture == 0) {
                    texture = GL11.glGenTextures();
                    if (texture == 0) throw new IllegalStateException("Cannot allocate noise for " + name);
                    PlasmaNoise.upload(texture);
                } else GL11.glBindTexture(GL12.GL_TEXTURE_3D, texture);
                GL20.glUniform1i(noise, 0);
                paint(matrix);
            } finally {
                GL11.glBindTexture(GL12.GL_TEXTURE_3D, bound);
            }
        } finally {
            GL13.glActiveTexture(active);
        }
    }

    private void setMatrix(int location, int source) {
        matrix.clear();
        GL11.glGetFloat(source, matrix);
        matrix.rewind();
        GL20.glUniformMatrix4(location, false, matrix);
    }

    private void release() {
        if (texture != 0) GL11.glDeleteTextures(texture);
        if (program != 0) GL20.glDeleteProgram(program);
        if (vao != 0) GL30.glDeleteVertexArrays(vao);
        program = vao = texture = 0;
    }

    private void initialize() throws IOException {
        program = GL20.glCreateProgram();
        vao = GL30.glGenVertexArrays();
        if (program == 0 || vao == 0)
            throw new IllegalStateException("Cannot allocate shader program or VAO for " + name);
        attach(name + ".vert", GL20.GL_VERTEX_SHADER);
        attach(name + ".frag", GL20.GL_FRAGMENT_SHADER);
        GL20.glLinkProgram(program);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == 0) {
            throw new IllegalStateException(name + " link: " + GL20.glGetProgramInfoLog(program, 4096));
        }
        projection = location("projection");
        modelView = location("modelView");
        if (withNoise) noise = location("noiseMap");
        link();
    }

    protected final int location(String name) {
        int index = GL20.glGetUniformLocation(program, name);
        if (index < 0) throw new IllegalStateException("Missing shader uniform " + name);
        return index;
    }

    private void attach(String name, int type) throws IOException {
        ResourceLocation file = new ResourceLocation(OTHTechnology.MODID, "shaders/" + name);
        String source;
        try (InputStream stream = Minecraft.getMinecraft()
            .getResourceManager()
            .getResource(file)
            .getInputStream()) {
            source = IOUtils.toString(stream, StandardCharsets.UTF_8);
        }

        int shader = GL20.glCreateShader(type);
        if (shader == 0) throw new IllegalStateException("Cannot allocate shader " + name);
        try {
            GL20.glShaderSource(shader, source);
            GL20.glCompileShader(shader);
            if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == 0) {
                throw new IllegalStateException(name + ": " + GL20.glGetShaderInfoLog(shader, 4096));
            }
            GL20.glAttachShader(program, shader);
        } finally {
            GL20.glDeleteShader(shader);
        }
    }
}
