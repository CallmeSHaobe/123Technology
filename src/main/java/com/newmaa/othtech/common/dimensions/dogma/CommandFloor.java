package com.newmaa.othtech.common.dimensions.dogma;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import com.newmaa.othtech.common.blocks.fluids.RossFluids;
import com.newmaa.othtech.common.dimensions.geofront.NervMachineSite;

import cpw.mods.fml.common.registry.GameRegistry;

/** Chunk-local slices compiled by scripts/ross/dogma.py. Zero preserves surrounding rock. */
final class CommandFloor {

    private static final Block[] BLOCK = new Block[128];
    private static final byte[] META = new byte[128];
    private static final byte[] COMMAND = new byte[10 * 17 * 256 * 56];
    private static final byte[] SHAFT = new byte[8 * 5 * 256 * 206];
    private static final byte[] LAB = new byte[10 * 9 * 256 * 174];
    private static final byte[] RESEARCH = new byte[20 * 11 * 256 * 88];
    private static final byte[] TERMINAL = new byte[20 * 28 * 256 * 129];
    private static final byte[] LINK = new byte[24 * 256 * 56];
    private static final byte[] BAY = new byte[8 * 12 * 256 * 144];
    private static final byte[][] BAY_PALETTE = new byte[3][128];

    static {
        material('S', Blocks.stonebrick, 0);
        material('X', Blocks.stonebrick, 2);
        material('Q', Blocks.quartz_block, 0);
        material('L', Blocks.glowstone, 0);
        material('D', Blocks.stained_hardened_clay, 7);
        material('K', Blocks.stained_hardened_clay, 15);
        material('R', Blocks.stained_hardened_clay, 14);
        material('V', Blocks.stained_hardened_clay, 5);
        material('Y', Blocks.stained_hardened_clay, 4);
        material('C', Blocks.stained_hardened_clay, 9);
        material('O', Blocks.stained_hardened_clay, 1);
        material('G', Blocks.stained_glass, 9);
        material('B', Blocks.iron_bars, 0);
        material('N', Blocks.stone_brick_stairs, 3);
        material('T', Blocks.stone_brick_stairs, 2);
        material('M', Blocks.iron_block, 0);
        material('u', Blocks.stained_hardened_clay, NervMachineSite.PAD_META); // IV socket, not a generic console
        material('o', Blocks.wooden_door, 1);
        material('t', Blocks.wooden_door, 8);
        material('r', Blocks.wool, 14);
        material('p', Blocks.wool, 10);
        material('w', Blocks.water, 0);
        material('l', RossFluids.BlockLCL, 0);
        material('i', Blocks.glass, 0);
        screen('a', 10); // lime
        screen('b', 12); // light blue
        screen('c', 13); // magenta
        screen('k', 0); // black
        screen('d', 8); // gray
        screen('f', 3); // brown
        screen('g', 6); // cyan
        screen('y', 11); // yellow
        screen('m', 1); // red
        chisel('P', "factoryblock", 13, 'S'); // decks
        chisel('A', "factoryblock", 15, 'D'); // columns
        chisel('F', "factoryblock", 14, 'X'); // rust
        chisel('H', "factoryblock", 6, 'Y'); // hazard
        chisel('W', "laboratoryblock", 11, 'S'); // walls
        chisel('I', "laboratoryblock", 15, 'D'); // consoles
        chisel('J', "laboratoryblock", 7, 'S'); // service floor
        chisel('U', "laboratoryblock", 0, 'Q'); // MAGI casing
        chisel('E', "factoryblock2", 1, 'K'); // vents
        read("cd01", 0x43443031, COMMAND);
        read("cd02", 0x43443032, SHAFT);
        read("cd03", 0x43443033, LAB);
        read("td01", 0x54443031, RESEARCH);
        read("td02", 0x54443032, TERMINAL);
        read("link", 0x4C494E4B, LINK);
        for (int bay = 0; bay < BAY_PALETTE.length; bay++) {
            byte[] palette = BAY_PALETTE[bay];
            for (int id = 0; id < palette.length; id++) palette[id] = (byte) id;
            palette['p'] = (byte) "ypm".charAt(bay);
            palette['!'] = (byte) (bay == 0 ? 'H' : '-');
            palette['?'] = (byte) (bay == 0 ? 'i' : '-');
            palette['>'] = (byte) (bay == 2 ? 'm' : '-');
            // Paired housing and accent keys: isolation valves, hydraulics, then rail brakes.
            palette['h'] = (byte) (bay == 0 ? 'A' : '-');
            palette['j'] = (byte) (bay == 0 ? 'H' : '-');
            palette['n'] = (byte) (bay == 1 ? 'E' : '-');
            palette['q'] = (byte) (bay == 1 ? 'C' : '-');
            palette['s'] = (byte) (bay == 2 ? 'A' : '-');
            palette['v'] = (byte) (bay == 2 ? 'R' : '-');
            // Each digit pixel stores a three-bit visibility mask, one bit per bay.
            for (int mask = 0; mask < 8; mask++) {
                palette['0' + mask] = (byte) ((mask & (1 << bay)) == 0 ? 'k' : "ycm".charAt(bay));
            }
        }
        read("bay1", 0x42415931, BAY);
    }

    private static void screen(char id, int dye) {
        // AntiBlock follows dye order, unlike wool.
        material(id, Blocks.wool, 15 - dye);
        chisel(id, "antiBlock", dye, id);
    }

    private static void read(String name, int magic, byte[] data) {
        String path = "/assets/123technology/structures/ross123b/" + name + ".bin.gz";
        try (InputStream stream = CommandFloor.class.getResourceAsStream(path)) {
            if (stream == null) throw new IOException("Missing " + path);
            try (DataInputStream in = new DataInputStream(new GZIPInputStream(stream))) {
                if (in.readInt() != magic) throw new IOException("Invalid " + path);
                in.readFully(data);
                if (in.read() != -1) throw new IOException("Trailing data: " + path);
                for (byte id : data) {
                    if (id < 0) throw new IOException(name + ": " + id);
                    if (data == BAY) {
                        for (byte[] palette : BAY_PALETTE) validate(name, palette[id]);
                    } else validate(name, id);
                }
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static void validate(String name, byte id) throws IOException {
        if (id != 0 && id != '-' && BLOCK[id] == null) throw new IOException(name + ": " + id);
    }

    private static void chisel(char id, String name, int meta, char fallback) {
        Block block = GameRegistry.findBlock("chisel", name);
        if (block == null || block == Blocks.air) material(id, BLOCK[fallback], META[fallback]);
        else material(id, block, meta);
    }

    private static void material(char id, Block block, int meta) {
        BLOCK[id] = block;
        META[id] = (byte) meta;
    }

    static void stamp(Block[] blocks, byte[] metadata, int cx, int cz) {
        if (cx >= -18 && cx <= -9 && cz >= -2 && cz <= 14)
            stampSlice(blocks, metadata, COMMAND, (cx + 18) * 17 + cz + 2, 192, 56);
        if (cx >= -11 && cx <= -4 && cz >= 7 && cz <= 11)
            stampSlice(blocks, metadata, SHAFT, (cx + 11) * 5 + cz - 7, 34, 206);
        if (cx >= -3 && cx <= 6 && cz >= 3 && cz <= 11)
            stampSlice(blocks, metadata, LAB, (cx + 3) * 9 + cz - 3, 34, 174);
        if (cx >= -16 && cx <= 3 && cz >= 1 && cz <= 11)
            stampSlice(blocks, metadata, RESEARCH, (cx + 16) * 11 + cz - 1, 36, 88);
        if (cx >= -16 && cx <= 3 && cz >= -26 && cz <= 1)
            stampSlice(blocks, metadata, TERMINAL, (cx + 16) * 28 + cz + 26, 3, 129);
        if (cx >= -28 && cx <= -5 && cz == 12) stampSlice(blocks, metadata, LINK, cx + 28, 131, 56);
        if (cx >= -30 && cx <= -3 && cz >= 13 && cz <= 24) {
            // Eight chunks of structure, then two untouched chunks of rock.
            int local = (cx + 30) % 10;
            if (local < 8)
                stampSlice(blocks, metadata, BAY, local * 12 + cz - 13, 64, 144, BAY_PALETTE[(cx + 30) / 10]);
        }
    }

    private static void stampSlice(Block[] blocks, byte[] metadata, byte[] data, int slot, int floor, int height) {
        stampSlice(blocks, metadata, data, slot, floor, height, null);
    }

    private static void stampSlice(Block[] blocks, byte[] metadata, byte[] data, int slot, int floor, int height,
        byte[] palette) {
        int offset = slot * 256 * height;
        for (int column = 0; column < 256; column++) {
            int base = column * 256 + floor;
            for (int h = 0; h < height; h++) {
                int id = data[offset++];
                if (id == 0) continue;
                if (palette != null) id = palette[id];
                blocks[base + h] = BLOCK[id];
                metadata[base + h] = META[id];
            }
        }
    }
}
