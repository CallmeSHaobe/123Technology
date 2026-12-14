package com.newmaa.othtech.common.render.eva;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.Arrays;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.Pbuffer;
import org.lwjgl.opengl.PixelFormat;

/** Desktop-only GL regression. No Minecraft world, shader pack or mod launcher required. */
public final class AyanamiVboCheck {

    private static final int SIZE = 64;

    public static void main(String[] args) throws Exception {
        Pbuffer context = new Pbuffer(SIZE, SIZE, new PixelFormat(), null);
        try {
            context.makeCurrent();
            GL11.glViewport(0, 0, SIZE, SIZE);
            GL11.glEnable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_LIGHT0);
            FloatBuffer data = BufferUtils.createFloatBuffer(24);
            int caller = GL15.glGenBuffers();
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, caller);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, 64L, GL15.GL_STATIC_DRAW);
            GL11.glEnableClientState(GL11.GL_COLOR_ARRAY);
            GL11.glColorPointer(4, GL11.GL_FLOAT, 16, 0L);
            AyanamiVertexBuffer rigid = new AyanamiVertexBuffer(data, false);
            AyanamiVertexBuffer stream = new AyanamiVertexBuffer(data, true);
            byte[] first = null;
            for (int frame = 0; frame < 12; frame++) {
                triangle(data, (frame - 6) * .09F);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                GL11.glPushClientAttrib(GL11.GL_CLIENT_VERTEX_ARRAY_BIT);
                GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
                GL11.glInterleavedArrays(GL11.GL_T2F_N3F_V3F, 0, data);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                GL11.glPopClientAttrib();
                byte[] expected = pixels();
                if (frame == 0) {
                    first = expected;
                    check(!Arrays.equals(first, new byte[first.length]), "blank reference");
                } else check(!Arrays.equals(first, expected), "unmoving reference");
                // Deliberately share a staging buffer: a clean surface must keep its GPU copy even
                // when the next pose is already in staging. This also detects silent legacy fallback.
                draw(rigid, first, caller);
                stream.changed();
                draw(stream, expected, caller);
                draw(stream, expected, caller);
            }
            AyanamiVertexBuffer.releaseAll();
            AyanamiVertexBuffer.releaseAll();
            triangle(data, -6 * .09F);
            draw(rigid, first, caller);
            AyanamiVertexBuffer.releaseAll();
            GL15.glDeleteBuffers(caller);
            System.out.println(
                "Ayanami VBO: resident reuse, animation, state restoration and reload passed on "
                    + GL11.glGetString(GL11.GL_RENDERER));
        } finally {
            context.destroy();
        }
    }

    private static void triangle(FloatBuffer data, float x) {
        data.clear();
        data.put(
            new float[] { 0, 0, 0, 0, 1, x - .32F, -.4F, 0, 1, 0, 0, 0, 1, x + .32F, -.4F, 0, .5F, 1, 0, 0, 1, x, .5F,
                0 });
        data.flip();
    }

    private static void draw(AyanamiVertexBuffer mesh, byte[] expected, int caller) {
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        mesh.draw();
        check(GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING) == caller, "caller VBO lost");
        check(GL11.glIsEnabled(GL11.GL_COLOR_ARRAY), "caller color array lost");
        check(!GL11.glIsEnabled(GL11.GL_VERTEX_ARRAY) && !GL11.glIsEnabled(GL11.GL_TEXTURE_COORD_ARRAY), "array leak");
        check(Arrays.equals(pixels(), expected), "vertex data mismatch");
        check(GL11.glGetError() == GL11.GL_NO_ERROR, "GL error");
    }

    private static byte[] pixels() {
        ByteBuffer buffer = BufferUtils.createByteBuffer(SIZE * SIZE * 4);
        GL11.glReadPixels(0, 0, SIZE, SIZE, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buffer);
        byte[] pixels = new byte[buffer.remaining()];
        buffer.get(pixels);
        return pixels;
    }

    private static void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }
}
