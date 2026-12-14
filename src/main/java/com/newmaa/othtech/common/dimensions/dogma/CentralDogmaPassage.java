package com.newmaa.othtech.common.dimensions.dogma;

import static com.newmaa.othtech.common.dimensions.dogma.CentralDogmaTransit.*;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

/** Both sides use the same cross-section and chunk-local array layout. */
public final class CentralDogmaPassage {

    private CentralDogmaPassage() {}

    public static void stamp(Block[] blocks, byte[] metadata, int chunkX, int chunkZ, boolean lower) {
        int baseX = chunkX << 4, baseZ = chunkZ << 4;
        int floor = feet(lower) - 1;
        for (int x = Math.max(baseX, WEST); x <= Math.min(baseX + 15, EAST); x++) {
            int rib = (x - WEST) % 8;
            boolean gate = x == DOWN || x == UP;
            for (int z = Math.max(baseZ, Z - 5); z <= Math.min(baseZ + 15, Z + 5); z++) {
                int edge = Math.abs(z - Z);
                int index = ((x - baseX) * 16 + z - baseZ) * 256 + floor;
                for (int h = 0; h <= 7; h++) {
                    Block block = null;
                    int meta = 0;
                    if (edge == 5 || h == 7) {
                        block = rib == 0 ? Blocks.stonebrick : Blocks.stained_hardened_clay;
                        if (rib != 0) meta = 7;
                        if (h == 7 && edge == 3) {
                            block = Blocks.glowstone;
                            meta = 0;
                        } else if (gate || h == 3) {
                            block = Blocks.stained_hardened_clay;
                            meta = x == UP ? 3 : 14;
                        }
                    } else if (h == 0) {
                        block = Blocks.stonebrick;
                        if (edge == 4 || gate) {
                            block = Blocks.stained_hardened_clay;
                            meta = gate ? (x == UP ? 3 : 14) : 1;
                        }
                    }
                    blocks[index + h] = block;
                    metadata[index + h] = (byte) meta;
                }
            }
        }
    }

    static void hub(Block[] blocks, int chunkX, int chunkZ) {
        int baseX = chunkX << 4, baseZ = chunkZ << 4;
        for (int x = Math.max(-143, baseX); x < Math.min(WEST, baseX + 16); x++) {
            for (int z = Math.max(10, baseZ); z <= Math.min(54, baseZ + 15); z++) {
                int dx = Math.abs(x - EXIT_X), dz = Math.abs(z - Z);
                int index = ((x - baseX) * 16 + z - baseZ) * 256;
                boolean pad = dx <= 1 && Math.abs(z - EXIT_Z) <= 1;
                boolean stripe = (dx == 0 && z < Z && z >= EXIT_Z) || (dz == 0 && x >= EXIT_X);
                blocks[index + BOTTOM - 1] = pad ? Blocks.lapis_block
                    : stripe ? Blocks.quartz_block : Blocks.stonebrick;
                boolean edge = dx == 23 || dz == 22;
                boolean column = dx == 15 && dz == 13;
                boolean door = x == WEST - 1 && dz < 5;
                for (int h = 0; h <= 10; h++) {
                    Block block = null;
                    if ((edge && (!door || h >= 6)) || column || h == 10) {
                        block = Blocks.stonebrick;
                        if (h == 10 ? pad || dx % 6 == 0 && dz % 6 == 0 : h == 4 && (column || dx % 7 == 0)) {
                            block = Blocks.glowstone;
                        }
                    }
                    blocks[index + BOTTOM + h] = block;
                }
            }
        }
    }
}
