package com.newmaa.othtech.common.dimensions.solar;

import java.nio.FloatBuffer;

import net.minecraft.client.Minecraft;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL32;

import com.newmaa.othtech.client.effects.ClientShaderPass;
import com.newmaa.othtech.client.effects.ShaderPackStatus;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Render the opaque sky first. An unavailable particle pass must never replace a valid sky. */
@SideOnly(Side.CLIENT)
final class SolarPlasmaRenderer {

    private static final int[] MOTES = { 720, 1500, 690, 2300, 1700, 480 };
    private final Layer plasma = new Layer(false);
    private final Layer motes = new Layer(true);

    void invalidate() {
        plasma.invalidate();
        motes.invalidate();
    }

    boolean render(Minecraft mc, int from, int to, float blend, float time) {
        if (ShaderPackStatus.current() != ShaderPackStatus.OFF) return false;
        if (!plasma.draw(from, to, blend, time, mc.displayHeight)) return false;
        motes.draw(from, to, blend, time, mc.displayHeight);
        return true;
    }

    private static final class Layer extends ClientShaderPass {

        private final boolean particles;
        private int elapsed, zone, opacity, height;
        private int from, to, screenHeight;
        private float blend, time;

        private Layer(boolean particles) {
            super(particles ? "solar/motes" : "solar/plasma", !particles);
            this.particles = particles;
        }

        private boolean draw(int from, int to, float blend, float time, int screenHeight) {
            this.from = from;
            this.to = to;
            this.blend = blend;
            this.time = time;
            this.screenHeight = screenHeight;
            return renderPass();
        }

        @Override
        protected void link() {
            elapsed = location("elapsed");
            zone = location("zone");
            opacity = location("opacity");
            if (particles) height = location("height");
        }

        @Override
        protected void paint(FloatBuffer view) {
            GL20.glUniform1f(elapsed, time);
            if (particles) {
                drawMotes();
                return;
            }
            GL11.glDisable(GL11.GL_BLEND);
            if (blend < 1F) {
                region(from, 1F);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            }
            region(to, blend);
        }

        private void drawMotes() {
            // Legacy WGL contexts may report a zero profile mask and still need point sprites.
            boolean compatibility = (GL11.glGetInteger(GL32.GL_CONTEXT_PROFILE_MASK) & GL32.GL_CONTEXT_CORE_PROFILE_BIT)
                == 0;
            boolean sprites = compatibility && !GL11.glIsEnabled(GL20.GL_POINT_SPRITE);
            boolean pointSize = !GL11.glIsEnabled(GL20.GL_VERTEX_PROGRAM_POINT_SIZE);
            try {
                if (pointSize) GL11.glEnable(GL20.GL_VERTEX_PROGRAM_POINT_SIZE);
                if (sprites) GL11.glEnable(GL20.GL_POINT_SPRITE);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
                GL20.glUniform1f(height, screenHeight);
                if (blend < 1F) region(from, 1F - blend);
                region(to, blend);
            } finally {
                if (pointSize) GL11.glDisable(GL20.GL_VERTEX_PROGRAM_POINT_SIZE);
                if (sprites) GL11.glDisable(GL20.GL_POINT_SPRITE);
            }
        }

        private void region(int index, float weight) {
            GL20.glUniform1i(zone, index);
            GL20.glUniform1f(opacity, weight);
            if (particles) GL11.glDrawArrays(GL11.GL_POINTS, 0, MOTES[index]);
            else GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        }
    }
}
