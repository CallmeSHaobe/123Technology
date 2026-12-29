package com.newmaa.othtech.common.machine.machineclass.hyperology;

import java.util.Arrays;

import net.minecraft.init.Blocks;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.newmaa.othtech.utils.ShapeLoader;

/** Vanilla can skip light propagation when a build crosses into unloaded chunks. */
public final class TempleLighting {

    private static final int RADIUS = 40, CENTER = RADIUS + 1, WIDTH = 2 * CENTER + 1, LAYER = WIDTH * WIDTH;
    private static final int[] PATHS = paths(ShapeLoader.loadCompressed(StarPart.CORE.resource()));

    private TempleLighting() {}

    // Cache shortest paths to standing spaces, ordered from the lamps out. A lamp can already
    // be at 15 even when vanilla stopped partway along its path to the floor.
    private static int[] paths(String[][] shape) {
        StarPart core = StarPart.CORE;
        int[] steps = { 1, -1, WIDTH, -WIDTH, LAYER, -LAYER };
        byte[] light = new byte[LAYER * (core.height + 2)];
        int[] queue = new int[light.length];
        int tail = 0;
        for (int y = 0; y < core.height; y++) for (int z = -RADIUS; z <= RADIUS; z++) {
            String row = shape[core.depth / 2 - z][core.height - 1 - y];
            for (int x = -RADIUS; x <= RADIUS; x++) {
                int i = (y + 1) * LAYER + (z + CENTER) * WIDTH + x + CENTER;
                char k = row.charAt(core.a + x);
                if ("LMNO".indexOf(k) >= 0) {
                    light[i] = 15;
                    queue[tail++] = i;
                } else if (k == ' ') light[i] = -1;
            }
        }
        int lamps = tail;
        for (int head = 0; head < tail; head++) {
            int i = queue[head];
            if (light[i] == 8) break;
            for (int step : steps) {
                int next = i + step;
                if (light[next] != -1) continue;
                light[next] = (byte) (light[i] - 1);
                queue[tail++] = next;
            }
        }
        boolean[] needed = new boolean[light.length];
        for (int head = tail - 1; head >= lamps; head--) {
            int i = queue[head];
            if (light[i - LAYER] == 0 || light[i - LAYER] == 15) needed[i] = true;
            if (!needed[i]) continue;
            for (int step : steps) if (light[i + step] == light[i] + 1) {
                needed[i + step] = true;
                break;
            }
        }
        int count = 0;
        for (int head = 0; head < tail; head++) {
            int i = queue[head];
            if (head < lamps || needed[i]) queue[count++] = (i << 4) | light[i];
        }
        return Arrays.copyOf(queue, count);
    }

    @FunctionalInterface
    interface Target {

        void visit(int x, int y, int z, int level);
    }

    static void visit(int x, int y, int z, ForgeDirection front, Target target) {
        // Paths are measured from the temple floor, while callers supply the terrace controller.
        y -= StarPart.CORE.controllerY;
        for (int entry : PATHS) {
            int i = entry >>> 4, level = entry & 15;
            int dx = i % WIDTH - CENTER, dz = i / WIDTH % WIDTH - CENTER - StarPart.CORE.front;
            target.visit(
                x + dx * front.offsetZ + dz * front.offsetX,
                y + i / LAYER - 1,
                z - dx * front.offsetX + dz * front.offsetZ,
                level);
        }
    }

    public static boolean repair(World world, int x, int y, int z, ForgeDirection front) {
        int centerX = x - StarPart.CORE.front * front.offsetX;
        int centerZ = z - StarPart.CORE.front * front.offsetZ;
        // The extra margin is vanilla's light update radius. Never force-load a chunk.
        if (!world.doChunksNearChunkExist(centerX, y, centerZ, RADIUS + 18)) return false;
        visit(x, y, z, front, (wx, wy, wz, level) -> {
            if (world.getSavedLightValue(EnumSkyBlock.Block, wx, wy, wz) >= level) return;
            if (world.getBlock(wx, wy, wz) == (level == 15 ? Blocks.glowstone : Blocks.air))
                world.updateLightByType(EnumSkyBlock.Block, wx, wy, wz);
        });
        return true;
    }
}
