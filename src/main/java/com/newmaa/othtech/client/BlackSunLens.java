package com.newmaa.othtech.client;

import java.nio.FloatBuffer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Analytic local lens. Its opaque event horizon writes depth in front of the outer disk. */
@SideOnly(Side.CLIENT)
final class BlackSunLens extends BlackSunShader {

    private int state;
    private float time, size, reaction, alpha;

    BlackSunLens() {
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
