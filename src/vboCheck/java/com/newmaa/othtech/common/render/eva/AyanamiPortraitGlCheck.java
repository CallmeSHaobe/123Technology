package com.newmaa.othtech.common.render.eva;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

import javax.imageio.ImageIO;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.Pbuffer;
import org.lwjgl.opengl.PixelFormat;

/** Render the actual PX40 streams and atlases, not a Blender preview or a synthetic triangle. */
public final class AyanamiPortraitGlCheck {

    private static final int SIZE = 448;

    private AyanamiPortraitGlCheck() {}

    public static void main(String[] args) throws Exception {
        AyanamiPortrait portrait = AyanamiPortrait.read(resource(AyanamiPortrait.RESOURCE));
        AyanamiExpression expression = AyanamiExpression.read(resource(AyanamiExpression.RESOURCE));
        Pbuffer context = new Pbuffer(SIZE, SIZE, new PixelFormat().withDepthBits(24), null);
        try {
            context.makeCurrent();
            GL11.glViewport(0, 0, SIZE, SIZE);
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glLoadIdentity();
            GL11.glOrtho(-.218, .218, 1.49, 1.926, -1, 1);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glLoadIdentity();
            GL11.glRotatef(180, 0, 1, 0);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glClearColor(.17F, .19F, .23F, 1);
            int skin = texture(AyanamiPortrait.TEXTURE), ink = texture(AyanamiExpression.TEXTURE);
            FloatBuffer mesh = BufferUtils.createFloatBuffer(portrait.rigid.length + portrait.drape.length);
            mesh.put(portrait.rigid)
                .put(portrait.drape)
                .flip();
            AyanamiVertexBuffer hair = new AyanamiVertexBuffer(mesh, false);
            FloatBuffer sample = BufferUtils.createFloatBuffer(expression.floatCount());
            AyanamiVertexBuffer face = new AyanamiVertexBuffer(sample, true);
            BufferedImage strip = new BufferedImage(3 * SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
            int[] lipPixels = new int[3];
            for (int view = 0; view < 3; view++) {
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, skin);
                hair.draw();
                sample.clear();
                expression.sample(sample, 0, 0, 0, 0, view == 1 ? 1 : 0, 0, view == 2 ? 28 : -1);
                sample.flip();
                face.changed();
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, ink);
                face.draw();
                ByteBuffer image = BufferUtils.createByteBuffer(SIZE * SIZE * 4);
                GL11.glReadPixels(0, 0, SIZE, SIZE, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, image);
                int left = 0, right = 0;
                for (int y = SIZE - 1; y >= 0; y--) {
                    for (int x = 0; x < SIZE; x++) {
                        int r = image.get() & 255, g = image.get() & 255, b = image.get() & 255;
                        image.get();
                        strip.setRGB(view * SIZE + x, y, (r << 16) | (g << 8) | b);
                        if (y > 202 && y < 250 && r > 85 && r > g * 2 && r > b * 1.4) {
                            if (x < SIZE / 2) left++;
                            else right++;
                        }
                        if (y > 296 && y < 320 && x > 202 && x < 246 && g < 115) lipPixels[view]++;
                    }
                }
                if (view == 1 ? left + right != 0 : Math.min(left, right) < 80) {
                    throw new AssertionError("Wrong iris visibility: " + view + " " + left + "/" + right);
                }
            }
            if (lipPixels[0] == 0 || lipPixels[2] <= lipPixels[0] * 2) throw new AssertionError("No mouth animation");
            if (GL11.glGetError() != GL11.GL_NO_ERROR) throw new AssertionError("PX40 GL failure");
            File file = new File(args[0]);
            file.getParentFile()
                .mkdirs();
            ImageIO.write(strip, "png", file);
            GL11.glDeleteTextures(skin);
            GL11.glDeleteTextures(ink);
            System.out.println("PX40: real textured VBO, blink and speech verified: " + file);
        } finally {
            AyanamiVertexBuffer.releaseAll();
            context.destroy();
        }
    }

    private static InputStream resource(String path) {
        return AyanamiPortraitGlCheck.class.getResourceAsStream("/assets/123technology/" + path);
    }

    private static int texture(String path) throws Exception {
        try (InputStream input = resource(path)) {
            BufferedImage image = ImageIO.read(input);
            int width = image.getWidth(), height = image.getHeight();
            ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 4);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int color = image.getRGB(x, y);
                    pixels.put((byte) (color >> 16))
                        .put((byte) (color >> 8))
                        .put((byte) color)
                        .put((byte) 255);
                }
            }
            pixels.flip();
            int id = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexImage2D(
                GL11.GL_TEXTURE_2D,
                0,
                GL11.GL_RGBA,
                width,
                height,
                0,
                GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE,
                pixels);
            return id;
        }
    }
}
