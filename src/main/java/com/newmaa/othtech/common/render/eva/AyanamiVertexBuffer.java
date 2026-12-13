package com.newmaa.othtech.common.render.eva;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GLContext;

/** Render-thread only. One resident buffer per rigid part, three rotating stores per deforming part. */
final class AyanamiVertexBuffer {

    private static final int FLOATS_PER_VERTEX = 8; // T2F_N3F_V3F
    private static final boolean LEGACY = Boolean.getBoolean("oth.ayanami.legacyArrays");
    private static final boolean TRACE = Boolean.getBoolean("oth.ayanami.traceUploads");
    private static final List<AyanamiVertexBuffer> LIVE = new ArrayList<>();
    private static boolean failed;
    private static long reportStart, draws, allocations, uploads, bytes, clientDraws;

    private final FloatBuffer vertices;
    private final int[] buffers;
    private int slot = -1;
    private boolean dirty = true;

    AyanamiVertexBuffer(FloatBuffer vertices, boolean streaming) {
        this.vertices = vertices;
        buffers = new int[streaming ? 3 : 1];
    }

    void changed() {
        dirty = true;
    }

    void draw() {
        if (!vertices.hasRemaining()) return;
        // GL_CLIENT_VERTEX_ARRAY_BIT saves the incoming VBO binding and the array pointers. Restore
        // both before drawing a held item, an inventory icon or another mod's renderer.
        GL11.glPushClientAttrib(GL11.GL_CLIENT_VERTEX_ARRAY_BIT);
        try {
            boolean resident = !LEGACY && !failed && GLContext.getCapabilities().OpenGL15;
            if (resident) {
                try {
                    bind();
                    // Offset overload, not the FloatBuffer overload: Angelica would otherwise stream
                    // three overlapping client arrays into its scratch VBO for every single draw.
                    GL11.glInterleavedArrays(GL11.GL_T2F_N3F_V3F, 0, 0L);
                } catch (RuntimeException | LinkageError e) {
                    failed = true;
                    resident = false;
                    releaseAll();
                    LogManager.getLogger("123technology")
                        .warn("Ayanami VBO unavailable; using client arrays", e);
                }
            }
            if (!resident) {
                if (GLContext.getCapabilities().OpenGL15) GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
                GL11.glInterleavedArrays(GL11.GL_T2F_N3F_V3F, 0, vertices);
            }
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, vertices.remaining() / FLOATS_PER_VERTEX);
            if (TRACE) recordDraw(resident);
        } finally {
            GL11.glPopClientAttrib();
        }
    }

    private void bind() {
        if (!dirty) {
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffers[slot]);
            return;
        }
        // Rotate only on writes. The previous draw can still be consuming the last store. Once
        // warm, never orphan or resize a buffer, and never upload unchanged geometry.
        int next = (slot + 1) % buffers.length;
        if (buffers[next] == 0) {
            int id = GL15.glGenBuffers();
            if (id == 0) throw new IllegalStateException("Could not allocate Ayanami buffer");
            if (slot == -1) LIVE.add(this);
            buffers[next] = id;
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, id);
            int usage = buffers.length == 1 ? GL15.GL_STATIC_DRAW : GL15.GL_STREAM_DRAW;
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, vertices, usage);
            if (GL15.glGetBufferParameteri(GL15.GL_ARRAY_BUFFER, GL15.GL_BUFFER_SIZE) != vertices.remaining() * 4) {
                throw new IllegalStateException("Incomplete Ayanami vertex buffer");
            }
            if (TRACE) allocations++;
        } else {
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffers[next]);
            GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0L, vertices);
        }
        if (TRACE) {
            uploads++;
            bytes += vertices.remaining() * 4L;
        }
        slot = next;
        dirty = false;
    }

    static void releaseAll() {
        for (AyanamiVertexBuffer part : LIVE) {
            for (int i = 0; i < part.buffers.length; i++) {
                if (part.buffers[i] != 0) GL15.glDeleteBuffers(part.buffers[i]);
                part.buffers[i] = 0;
            }
            part.slot = -1;
            part.dirty = true;
        }
        LIVE.clear();
    }

    private static void recordDraw(boolean resident) {
        if (!resident) clientDraws++;
        long now = System.nanoTime();
        if (draws++ == 0) reportStart = now;
        if (now - reportStart < 5_000_000_000L) return;
        LogManager.getLogger("123technology")
            .info(
                "[Ayanami upload] draws={}, clientArrays={}, allocations={}, vboWrites={}, vboBytes={}",
                draws,
                clientDraws,
                allocations,
                uploads,
                bytes);
        draws = clientDraws = allocations = uploads = bytes = 0;
    }
}
