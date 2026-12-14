package com.newmaa.othtech.common.render.eva;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;

import javax.imageio.ImageIO;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.Pbuffer;
import org.lwjgl.opengl.PixelFormat;

import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiAction;

/** Check the packaged Ayanami mesh using the same pose sampler as the NPC. */
public final class AyanamiPortraitGlCheck {

    private static final int SIZE = 448;

    private AyanamiPortraitGlCheck() {}

    public static void main(String[] args) throws Exception {
        AyanamiModel model;
        try (InputStreamReader reader = new InputStreamReader(
            resource(AyanamiModel.ANIMATION),
            StandardCharsets.UTF_8)) {
            model = new AyanamiModel(resource(AyanamiModel.MESH), reader);
        }
        Pbuffer context = new Pbuffer(SIZE, SIZE, new PixelFormat().withDepthBits(24), null);
        try {
            context.makeCurrent();
            GL11.glViewport(0, 0, SIZE, SIZE);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
            GL11.glClearColor(.17F, .19F, .23F, 1);
            int skin = texture(AyanamiModel.TEXTURE);
            FloatBuffer mesh = BufferUtils.createFloatBuffer(model.floatCount());
            AyanamiVertexBuffer body = new AyanamiVertexBuffer(mesh, true);
            BufferedImage strip = new BufferedImage(4 * SIZE, 2 * SIZE, BufferedImage.TYPE_INT_RGB);
            AyanamiAction[] poses = { AyanamiAction.STANDING, AyanamiAction.STANDING, AyanamiAction.WAVE,
                AyanamiAction.STANDING, AyanamiAction.NOD, AyanamiAction.HUG_KNEES, AyanamiAction.DOWNED,
                AyanamiAction.STANDING, AyanamiAction.STANDING, AyanamiAction.STANDING, AyanamiAction.STANDING,
                AyanamiAction.STANDING, AyanamiAction.AWAKENING, AyanamiAction.AWAKENING, AyanamiAction.AWAKENING,
                AyanamiAction.AWAKENING, AyanamiAction.EXAMINE_ITEM, AyanamiAction.EXAMINE_ITEM,
                AyanamiAction.EXAMINE_ITEM, AyanamiAction.EXAMINE_ITEM };
            BufferedImage events = new BufferedImage(4 * SIZE, 3 * SIZE, BufferedImage.TYPE_INT_RGB);
            int[] ticks = { 0, 0, 20, 0, 12, 50, 42, 0, 0, 0, 0, 0, 12, 33, 47, 62, 5, 17, 24, 34 };
            for (int view = 0; view < poses.length; view++) {
                GL11.glMatrixMode(GL11.GL_PROJECTION);
                GL11.glLoadIdentity();
                if (view < 2 || view >= 8 && view < 12) GL11.glOrtho(-.29, .29, 1.30, 1.88, -3, 3);
                else GL11.glOrtho(-1.06, 1.06, -.1, 2.02, -3, 3);
                GL11.glMatrixMode(GL11.GL_MODELVIEW);
                GL11.glLoadIdentity();
                GL11.glRotatef(view < 3 || view >= 8 && view < 12 ? 180 : view >= 12 ? 212 : 140, 0, 1, 0);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
                model.reset();
                AyanamiPose.apply(
                    model,
                    poses[view],
                    ticks[view],
                    0,
                    view == 3 ? .7F : view == 7 ? 1 : 0,
                    0,
                    0,
                    view == 1 ? 1 : 0,
                    0);
                if (view >= 8 && view < 12) model
                    .track(view == 8 ? 2 : view == 9 ? -2 : 0, view == 10 ? 3.5 : view == 11 ? 0 : 1.6, -2, 0, 1, 1);
                model.bake(mesh);
                body.changed();
                body.draw();
                ByteBuffer image = BufferUtils.createByteBuffer(SIZE * SIZE * 4);
                GL11.glReadPixels(0, 0, SIZE, SIZE, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, image);
                int left = 0, right = 0;
                for (int y = SIZE - 1; y >= 0; y--) {
                    for (int x = 0; x < SIZE; x++) {
                        int r = image.get() & 255, g = image.get() & 255, b = image.get() & 255;
                        image.get();
                        (view < 8 ? strip : events).setRGB(
                            view % 4 * SIZE + x,
                            (view < 8 ? view : view - 8) / 4 * SIZE + y,
                            (r << 16) | (g << 8) | b);
                        if (y > 185 && y < 325 && r > 85 && r > g * 2 && r > b * 1.4) {
                            if (x < SIZE / 2) left++;
                            else right++;
                        }
                    }
                }
                if (view == 1 ? left + right != 0 : view == 0 && Math.min(left, right) < 80) {
                    throw new AssertionError("Wrong iris visibility: " + view + " " + left + "/" + right);
                }
            }
            if (GL11.glGetError() != GL11.GL_NO_ERROR) throw new AssertionError("Ayanami GL failure");
            File file = new File(args[0]);
            file.getParentFile()
                .mkdirs();
            ImageIO.write(strip, "png", file);
            ImageIO.write(events, "png", new File(file.getParentFile(), "Ayanami-events.png"));
            GL11.glDeleteTextures(skin);
            checkStatue(file.getParentFile());
            System.out.println("Ayanami: real textured VBO, blink and poses verified: " + file);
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
            return upload(image);
        }
    }

    private static void checkStatue(File dir) throws Exception {
        try (InputStreamReader reader = new InputStreamReader(resource(AyanamiStatue.FILE), StandardCharsets.UTF_8)) {
            AyanamiStatue statue = new AyanamiStatue(reader);
            int tex = upload(statue.image);
            BufferedImage views = new BufferedImage(3 * SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glLoadIdentity();
            GL11.glOrtho(-1.04, 1.04, -.12, 1.96, -3, 3);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            for (int i = 0; i < 3; i++) {
                GL11.glLoadIdentity();
                GL11.glRotatef(4, 1, 0, 0);
                GL11.glRotatef(i == 0 ? 180 : i == 1 ? 103 : 345, 0, 1, 0);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
                statue.draw(AyanamiAction.STANDING, 0);
                ByteBuffer pixels = BufferUtils.createByteBuffer(SIZE * SIZE * 4);
                GL11.glReadPixels(0, 0, SIZE, SIZE, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
                int count = 0, leftShoe = 0, rightShoe = 0;
                for (int y = SIZE - 1; y >= 0; y--) for (int x = 0; x < SIZE; x++) {
                    int r = pixels.get() & 255, g = pixels.get() & 255, b = pixels.get() & 255;
                    pixels.get();
                    views.setRGB(i * SIZE + x, y, (r << 16) | (g << 8) | b);
                    if (i == 0 && y > SIZE * .89 && r == 255 && g == 255 && b == 255) {
                        if (x < SIZE / 2) leftShoe++;
                        else rightShoe++;
                    }
                    if (b > 100) count++;
                }
                if (i == 0 && Math.min(leftShoe, rightShoe) < 250) throw new AssertionError("Missing white shoe layer");
                if (count < 5000 || GL11.glGetError() != GL11.GL_NO_ERROR)
                    throw new AssertionError("Missing standing block");
            }
            GL11.glDeleteTextures(tex);
            ImageIO.write(views, "png", new File(dir, "Ayanami-statue.png"));
        }
    }

    private static int upload(BufferedImage image) {
        int width = image.getWidth(), height = image.getHeight();
        ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 4);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int color = image.getRGB(x, y);
                pixels.put((byte) (color >> 16))
                    .put((byte) (color >> 8))
                    .put((byte) color)
                    .put((byte) (color >>> 24));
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
