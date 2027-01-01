package com.newmaa.othtech.client.effects;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;

import javax.imageio.ImageIO;

/** The production projection and hit test, including the invisible parts behind both removable shells. */
public final class IceServiceViewCheck {

    // IceWorkbenchFrame samples one texel at the centre of each logical workbench pixel.
    private static final int SCALE = 3, WIDTH = 162 * SCALE, HEIGHT = 139 * SCALE;
    private static final int FRONT = 30, REAR = -145, ELEVATION = 14;
    private static final long ALL = (1L << 36) - 1;

    private IceServiceViewCheck() {}

    public static void main(String[] args) throws IOException {
        run();
        if (args.length > 0) export(Paths.get(args[0]));
    }

    public static void run() {
        for (int id = 1; id <= IceServiceTextures.count(); id++) {
            int[] sprite = IceServiceTextures.get(id);
            check(sprite != null && sprite.length == 256 && Arrays.stream(sprite).anyMatch(c -> c < 0),
                "Missing GregTech texture " + id);
        }
        checkGearMesh();
        IceServiceView view = new IceServiceView(WIDTH, HEIGHT);
        check(view.pixels().length == WIDTH * HEIGHT, "ARGB buffer length");
        check(view.pick(-1, 0) == -1 && view.pick(WIDTH, 1) == -1 && view.pick(1, HEIGHT) == -1, "outside hit");
        check(view.marker(-1) == null && view.marker(36) == null && view.marker(0) == null, "empty marker");
        check(view.render(0, 0, 23, 12, -1, -1, 0), "initial frame");
        int[] first = view.pixels().clone();
        check(!view.render(0, 0, 23, 12, -1, -1, 0), "unchanged frame must not upload");
        view.invalidate();
        check(view.render(0, 0, 23, 12, -1, -1, 0), "resource reload must rebuild unchanged geometry");
        check(view.render(0, 0, 24, 12, -1, -1, 0), "turntable cache");
        check(!Arrays.equals(first, view.pixels()), "yaw did not change image");
        check(view.render(0, 0, 24, 13, -1, -1, 0), "elevation cache");
        check(view.render(0, 1, 24, 13, -1, -1, 0), "installation cache");
        check(view.render(1, 1, 24, 13, -1, -1, 0), "layer cache");
        check(view.render(0, 0, 23, 12, -1, -1, 0), "restore");
        check(Arrays.equals(first, view.pixels()), "turning back changed original image");
        inspectLayers(view, 0);
        inspectLayers(view, ALL);
        // Neither the sensor nor its motor may protrude through the front of a closed cartridge.
        view.render(1, ALL, 0, 0, -1, -1, 0);
        for (int y = HEIGHT / 5; y < HEIGHT * 2 / 5; y++) {
            for (int x = WIDTH / 3; x <= WIDTH * 2 / 3; x++) {
                int hit = view.pick(x, y);
                check(hit != 8 && hit != 10, "retrofit protrudes through the cylinder cover");
            }
        }
        checkUpgrades(view);
        checkHighlights(view);
        System.out.println("Service view passed: three layers, 36 hit targets, 72 upgrade comparisons, occlusion and tints.");
    }

    /** Match the actual right-hand gear to its GT cutout, including the axle hole and every tooth. */
    private static void checkGearMesh() {
        int[] mask = IceServiceTextures.get(IceServiceTextures.GEAR >>> 24);
        int exposed = 0;
        for (int p = 0; p < 256; p++) {
            if (mask[p] >= 0) continue;
            if (p % 16 == 0 || mask[p - 1] >= 0) exposed++;
            if (p % 16 == 15 || mask[p + 1] >= 0) exposed++;
            if (p < 16 || mask[p - 16] >= 0) exposed++;
            if (p >= 240 || mask[p + 16] >= 0) exposed++;
        }
        float[] gear = new float[2];
        int[] edges = new int[1];
        IceServiceModel.build(2, 0, (part, color, ax, ay, az, bx, by, bz, cx, cy, cz, dx, dy, dz) -> {
            if (part != 10) return;
            if ((color >>> 24) == (IceServiceTextures.GEAR >>> 24)) {
                gear[0] = az;
                gear[1] = (bx - ax) / 8;
            }
            if (gear[1] <= 0 || Math.max(az, cz) != gear[0]) return;
            if (Math.abs(Math.abs(az - cz) - gear[1]) < .0001f) edges[0]++;
        });
        check(exposed > 0 && edges[0] == exposed, "GT gear relief does not follow the opaque edges");
    }

    private static void inspectLayers(IceServiceView view, long installed) {
        for (int layer = 0; layer <= 2; layer++) {
            boolean removable = false;
            for (int yaw : new int[] { 32, FRONT, REAR, 0, 90, 180, -90, 35 }) {
                int pitch = yaw == 32 ? 18 : yaw == FRONT || yaw == REAR ? ELEVATION : 8;
                view.render(layer, installed, yaw, pitch, -1, -1, 0);
                int[] count = new int[38];
                for (int i = 0; i < view.pixels().length; i++) {
                    int x = i % WIDTH, y = i / WIDTH;
                    int hit = view.pick(x, y);
                    int pixel = view.pixels()[i];
                    check(hit >= -2 && hit < 36, "unknown hit");
                    if (pixel == 0) {
                        check(hit == -1, "empty space selected a component");
                    } else {
                        check(pixel >>> 24 == 255, "unexpected alpha");
                        check(x > 0 && y > 0 && x + 1 < WIDTH && y + 1 < HEIGHT, "cropped model");
                        count[hit + 2]++;
                    }
                }
                check(Arrays.stream(count).sum() > 1000, "empty view");
                for (int id = -2; id < 36; id++) {
                    if (id == -1) continue;
                    int[] mark = view.marker(id);
                    check((mark != null) == (count[id + 2] != 0), "hidden marker " + id);
                    if (mark != null) check(view.pick(mark[0], mark[1]) == id, "marker points through another surface");
                }
                if (count[0] == 0 || removable) continue;
                check(new Sample(view, -2).area > 0, "cover cannot be clicked in layer " + layer);
                removable = true;
                for (int id = 0; id < 36; id++) {
                    if (count[id + 2] != 0) continue;
                    int[] old = view.pixels().clone();
                    view.render(layer, installed, yaw, pitch, -1, id, 0);
                    int[] guide = view.marker(-2);
                    check(guide != null && view.pick(guide[0], guide[1]) == -2, "missing cover guide");
                    check(view.marker(id) == null, "hidden fault must stay unselectable");
                    int changed = 0;
                    for (int p = 0; p < old.length; p++) {
                        if (old[p] == view.pixels()[p]) continue;
                        check(view.pick(p % WIDTH, p / WIDTH) == -2, "cover guide leaked through frame");
                        changed++;
                    }
                    check(changed > 0, "no guidance for hidden part");
                    break;
                }
            }
            check(removable == (layer < 2), "incorrect cover layer " + layer);
        }
    }

    /** Ignore unrelated parts when measuring the visible effect of a single upgrade. */
    private static final class Sample {

        private final int[] rgb = new int[WIDTH / SCALE * (HEIGHT / SCALE)];
        private final boolean[] hit = new boolean[rgb.length];
        private int area;

        Sample(IceServiceView view, int part) {
            int n = 0;
            for (int y = SCALE / 2; y < HEIGHT; y += SCALE) {
                for (int x = SCALE / 2; x < WIDTH; x += SCALE) {
                    rgb[n] = view.pixels()[y * WIDTH + x];
                    hit[n] = view.pick(x, y) == part;
                    if (hit[n]) area++;
                    n++;
                }
            }
        }

        int changed(Sample other) {
            int count = 0;
            for (int i = 0; i < rgb.length; i++) {
                if ((hit[i] || other.hit[i]) && rgb[i] != other.rgb[i]) count++;
            }
            return count;
        }
    }

    private static Sample locate(IceServiceView view, int id, long installed) {
        float yaw = IceServiceModel.yaw(id);
        // Match the actual Locate action. Never rescue a hidden part by changing the pitch.
        view.render(2, installed, yaw, 8, -1, -1, 0);
        String label = "part " + id + " at yaw " + yaw + " pitch 8, upgrades " + Long.toHexString(installed);
        int[] marker = view.marker(id);
        check(marker != null && view.pick(marker[0], marker[1]) == id, "blocked " + label);
        Sample sample = new Sample(view, id);
        check(sample.area >= 36, "small UI hit for " + label);
        return sample;
    }

    private static void checkUpgrades(IceServiceView view) {
        int minArea = Integer.MAX_VALUE, minChange = Integer.MAX_VALUE;
        int smallest = -1, leastChanged = -1;
        for (int id = 0; id < 36; id++) {
            long bit = 1L << id;
            for (long base : new long[] { 0, ALL ^ bit }) {
                Sample before = locate(view, id, base);
                Sample after = locate(view, id, base | bit);
                int changed = before.changed(after);
                check(changed >= 9, "invisible upgrade " + id + " from " + Long.toHexString(base));
                if (Math.min(before.area, after.area) < minArea) {
                    minArea = Math.min(before.area, after.area);
                    smallest = id;
                }
                if (changed < minChange) {
                    minChange = changed;
                    leastChanged = id;
                }
            }
        }
        System.out.println("Workbench 162x139: smallest hit area " + minArea + " UI pixels (part " + smallest
            + "), smallest upgrade difference " + minChange + " UI pixels (part " + leastChanged + ").");
    }

    private static void checkHighlights(IceServiceView view) {
        int id = 0;
        float yaw = IceServiceModel.yaw(id);
        view.render(2, 0, yaw, 8, -1, -1, 0);
        int[] point = view.marker(id);
        check(view.render(2, 0, yaw, 8, -1, -1, 1L << id), "availability cache");
        checkTint(view, id, 0xFF51B9FF);
        check(view.render(2, 0, yaw, 8, id, -1, 1L << id), "selection cache");
        checkTint(view, id, 0xFFAAFFDC);
        check(view.render(2, 0, yaw, 8, id, id, 1L << id), "fault cache");
        checkTint(view, id, 0xFFFF963B);
        checkTint(view, id, 0xFF51B9FF);
        check(Arrays.equals(point, view.marker(id)), "highlight moved the hit target");
    }

    private static void checkTint(IceServiceView view, int id, int argb) {
        int[] image = view.pixels();
        for (int p = 0; p < image.length; p++) {
            if (image[p] == argb && view.pick(p % WIDTH, p / WIDTH) == id) return;
        }
        throw new AssertionError("missing component outline " + Integer.toHexString(argb));
    }

    /** Six unmarked, fully installed views. The comparison sheets use identical front and rear cameras. */
    private static void export(Path directory) throws IOException {
        Files.createDirectories(directory);
        IceServiceView view = new IceServiceView(WIDTH, HEIGHT);
        BufferedImage sheet = new BufferedImage(WIDTH * 3, HEIGHT * 2, BufferedImage.TYPE_INT_RGB);
        for (int layer = 0; layer <= 2; layer++) {
            BufferedImage comparison = new BufferedImage(WIDTH * 2, HEIGHT * 2, BufferedImage.TYPE_INT_RGB);
            for (int row = 0; row < 2; row++) {
                int yaw = row == 0 ? FRONT : REAR;
                view.render(layer, ALL, yaw, ELEVATION, -1, -1, 0);
                BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
                image.setRGB(0, 0, WIDTH, HEIGHT, view.pixels(), 0, WIDTH);
                String name = (row == 0 ? "front-" : "rear-") + layer + ".png";
                ImageIO.write(image, "png", directory.resolve(name).toFile());
                place(sheet, view.pixels(), layer, row);
                if (layer == 0) continue;
                place(comparison, view.pixels(), 1, row);
                view.render(layer, 0, yaw, ELEVATION, -1, -1, 0);
                place(comparison, view.pixels(), 0, row);
            }
            if (layer != 0) {
                String name = layer == 2 ? "service-upgrades.png" : "service-open-upgrades.png";
                ImageIO.write(comparison, "png", directory.resolve(name).toFile());
            }
        }
        ImageIO.write(sheet, "png", directory.resolve("service-views.png").toFile());
        IceServiceView detail = new IceServiceView(WIDTH * 2, HEIGHT * 2);
        detail.render(2, ALL, 47, 12, -1, -1, 0);
        BufferedImage core = new BufferedImage(WIDTH * 2, HEIGHT * 2, BufferedImage.TYPE_INT_RGB);
        int[] argb = detail.pixels().clone();
        for (int p = 0; p < argb.length; p++) if (argb[p] == 0) argb[p] = 0x151A25;
        core.setRGB(0, 0, WIDTH * 2, HEIGHT * 2, argb, 0, WIDTH * 2);
        ImageIO.write(core, "png", directory.resolve("service-core.png").toFile());
    }

    private static void place(BufferedImage sheet, int[] pixels, int column, int row) {
        for (int i = 0; i < pixels.length; i++) {
            int color = pixels[i] == 0 ? 0x151A25 : pixels[i];
            sheet.setRGB(column * WIDTH + i % WIDTH, row * HEIGHT + i / WIDTH, color);
        }
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
