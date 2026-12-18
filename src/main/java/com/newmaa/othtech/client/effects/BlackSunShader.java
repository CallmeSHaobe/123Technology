package com.newmaa.othtech.client.effects;

import java.nio.FloatBuffer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Machine volumes use premultiplied blending inside the additive effects pass. */
@SideOnly(Side.CLIENT)
abstract class BlackSunShader extends ClientShaderPass {

    private final boolean writeDepth;

    BlackSunShader(String name, boolean writeDepth, boolean withNoise) {
        super("blacksun/" + name, withNoise);
        this.writeDepth = writeDepth;
    }

    abstract void paintMachine(FloatBuffer view);

    @Override
    protected final void paint(FloatBuffer view) {
        boolean depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int src = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        int dst = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        int dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        try {
            GL11.glDepthMask(writeDepth);
            GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            paintMachine(view);
        } finally {
            GL14.glBlendFuncSeparate(src, dst, srcAlpha, dstAlpha);
            GL11.glDepthMask(depthWrite);
        }
    }

    /** Analytic local lens. Its opaque event horizon writes depth in front of the outer disk. */
    @SideOnly(Side.CLIENT)
    static final class Lens extends BlackSunShader {

        private int state;
        private float time, size, reaction, alpha;

        Lens() {
            super("lens", true, false);
        }

        boolean draw(double seconds, double radius, double power, double opacity) {
            time = (float) seconds;
            size = (float) radius;
            reaction = (float) power;
            alpha = (float) opacity;
            return renderPass();
        }

        @Override
        protected void link() {
            state = location("state");
        }

        @Override
        void paintMachine(FloatBuffer view) {
            GL20.glUniform4f(state, time, size, reaction, alpha);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 36);
        }
    }

    /** One bounded volume per active pole, using the same coordinates as the compatible ribbon mesh. */
    @SideOnly(Side.CLIENT)
    static final class Matter extends BlackSunShader implements BlackSunProcessorRenderer.Matter {

        private final int[] order = new int[4];
        private final float[] depth = new float[4];
        private final int[] uniforms = new int[4];
        private float[] fields;
        private float opacity;

        Matter() {
            super("matter", false, true);
        }

        @Override
        public boolean draw(float[] packets, double alpha) {
            fields = packets;
            opacity = (float) alpha;
            return renderPass();
        }

        @Override
        protected void link() {
            uniforms[0] = location("A");
            uniforms[1] = location("B");
            uniforms[2] = location("normalPhase");
            uniforms[3] = location("axisPhase");
        }

        // Premultiplied emission and absorption require back-to-front order, especially on the return arcs.
        private int sort(FloatBuffer view) {
            int count = 0;
            for (int i = 0; i < 4; i++) {
                int p = i * 16;
                if (fields[p + 11] <= 0) continue;
                float z = view.get(2) * (fields[p] + fields[p + 4]) + view.get(6) * (fields[p + 1] + fields[p + 5])
                    + view.get(10) * (fields[p + 2] + fields[p + 6]);
                int slot = count++;
                while (slot > 0 && depth[slot - 1] > z) {
                    depth[slot] = depth[slot - 1];
                    order[slot] = order[slot - 1];
                    slot--;
                }
                depth[slot] = z;
                order[slot] = p;
            }
            return count;
        }

        @Override
        void paintMachine(FloatBuffer view) {
            int count = sort(view);
            for (int i = 0; i < count; i++) {
                int k = order[i];
                for (int row = 0; row < 4; row++, k += 4) {
                    float w = fields[k + 3];
                    GL20.glUniform4f(
                        uniforms[row],
                        fields[k],
                        fields[k + 1],
                        fields[k + 2],
                        row == 2 ? w * opacity : w);
                }
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 36);
            }
        }
    }
}
