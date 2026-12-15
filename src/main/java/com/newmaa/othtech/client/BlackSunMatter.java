package com.newmaa.othtech.client;

import java.nio.FloatBuffer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** One bounded volume per active pole, using the same coordinates as the compatible ribbon mesh. */
@SideOnly(Side.CLIENT)
final class BlackSunMatter extends BlackSunShader implements BlackSunTrio.Matter {

    private final int[] order = new int[4];
    private final float[] depth = new float[4];
    private final int[] uniforms = new int[4];
    private float[] fields;
    private float opacity;

    BlackSunMatter() {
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
                GL20.glUniform4f(uniforms[row], fields[k], fields[k + 1], fields[k + 2], row == 2 ? w * opacity : w);
            }
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 36);
        }
    }
}
