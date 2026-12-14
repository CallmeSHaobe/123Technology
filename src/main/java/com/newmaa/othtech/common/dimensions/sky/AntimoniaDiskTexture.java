package com.newmaa.othtech.common.dimensions.sky;

import java.nio.ByteBuffer;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.OTHTechnology;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 全部锑星天空共用一个纹理。重载后在下次真正绘制时才重新上传。 */
@SideOnly(Side.CLIENT)
final class AntimoniaDiskTexture implements IResourceManagerReloadListener {

    private static final int WIDTH = 512;
    private static final int HEIGHT = 256;
    private int texture;
    private boolean registered;
    private boolean failed;

    boolean bind(Minecraft mc) {
        if (failed) return false;
        try {
            if (!registered && mc.getResourceManager() instanceof IReloadableResourceManager manager) {
                manager.registerReloadListener(this);
                registered = true;
            }
            if (texture == 0) {
                texture = GL11.glGenTextures();
                if (texture == 0) throw new IllegalStateException("No texture ID available");
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
                upload();
            } else {
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            }
            return true;
        } catch (RuntimeException e) {
            release();
            failed = true;
            OTHTechnology.LOG.warn("Antimonia: using vertex colours until the next resource reload", e);
            return false;
        }
    }

    @Override
    public void onResourceManagerReload(IResourceManager manager) {
        release();
        failed = false;
    }

    private void release() {
        if (texture != 0) GL11.glDeleteTextures(texture);
        texture = 0;
    }

    private static void upload() {
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexImage2D(
            GL11.GL_TEXTURE_2D,
            0,
            GL11.GL_RGBA8,
            WIDTH,
            HEIGHT,
            0,
            GL11.GL_RGBA,
            GL11.GL_UNSIGNED_BYTE,
            pixels());
        if (GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH) != WIDTH) {
            throw new IllegalStateException("Accretion disk texture upload failed");
        }
    }

    // U 沿轨道首尾相接，V 沿半径；细丝在不同尺度上起伏，不依赖外部资源包。
    private static ByteBuffer pixels() {
        Random random = new Random(0xA771L);
        double[] phases = new double[6];
        for (int i = 0; i < phases.length; i++) phases[i] = random.nextDouble() * Math.PI * 2;
        ByteBuffer data = BufferUtils.createByteBuffer(WIDTH * HEIGHT * 4);
        for (int y = 0; y < HEIGHT; y++) {
            double v = Math.PI * 2 * y / HEIGHT;
            for (int x = 0; x < WIDTH; x++) {
                double u = Math.PI * 2 * x / WIDTH;
                double ripple = v + 0.035 * Math.sin(3 * u + 4 * v + phases[0])
                    + 0.012 * Math.sin(11 * u - 9 * v + phases[1]);
                double light = 0.66 + 0.18 * Math.sin(17 * ripple + 2 * u + phases[2])
                    + 0.14 * Math.sin(39 * ripple - 4 * u + phases[3])
                    + 0.10 * Math.sin(79 * ripple + 7 * u + phases[4])
                    + 0.13 * Math.cos(5 * u + 8 * v + phases[5]);
                byte value = (byte) (255 * Math.min(1.0, light));
                data.put(value)
                    .put(value)
                    .put(value)
                    .put((byte) 255);
            }
        }
        data.flip();
        return data;
    }
}
