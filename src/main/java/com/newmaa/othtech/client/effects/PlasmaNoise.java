package com.newmaa.othtech.client.effects;

import java.nio.ByteBuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Same repeatable 64-cube as the art studies. Each renderer owns its texture and reload lifetime. */
@SideOnly(Side.CLIENT)
public final class PlasmaNoise {

    private static final int SIZE = 64;

    private PlasmaNoise() {}

    public static void upload(int texture) {
        // The unsigned shift and byte order match the approved WebGL preview.
        ByteBuffer pixels = BufferUtils.createByteBuffer(SIZE * SIZE * SIZE * 4);
        int seed = 12323;
        while (pixels.hasRemaining()) {
            seed ^= seed << 13;
            seed ^= seed >>> 17;
            seed ^= seed << 5;
            pixels.put((byte) (seed >>> 24));
        }
        pixels.flip();
        GL11.glBindTexture(GL12.GL_TEXTURE_3D, texture);
        GL12.glTexImage3D(
            GL12.GL_TEXTURE_3D,
            0,
            GL11.GL_RGBA8,
            SIZE,
            SIZE,
            SIZE,
            0,
            GL11.GL_RGBA,
            GL11.GL_UNSIGNED_BYTE,
            pixels);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
    }
}
