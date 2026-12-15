package com.newmaa.othtech.client;

import java.nio.FloatBuffer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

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
}
