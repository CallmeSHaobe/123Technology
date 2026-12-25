package com.newmaa.othtech.common.dimensions.corona;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.BitSet;
import java.util.zip.GZIPInputStream;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import com.newmaa.othtech.common.blocks.antimonia.AntimoniaBlocks;
import com.newmaa.othtech.common.dimensions.corona.CoronaSavedData.Site;

/** No live-world scan: fixed cells and ordered transitions are compiled from the approved pair. */
final class InstituteTemplate {

    private static final String RESOURCE = "/assets/123technology/corona/institute.bin.gz";
    private static final Part[] PARTS = new Part[224];
    private static final Part[] LEGACY = new Part[224];
    private static final Block[] BLOCKS = new Block[256];
    private static final byte[] META = new byte[256];

    static {
        try (InputStream resource = InstituteTemplate.class.getResourceAsStream(RESOURCE)) {
            if (resource == null) throw new IOException("Missing " + RESOURCE);
            try (var input = new DataInputStream(new BufferedInputStream(new GZIPInputStream(resource)))) {
                if (input.readInt() != 0x56494932) throw new IOException("Unknown Institute VII format");
                int size = input.readUnsignedByte();
                for (int i = 0; i < size; i++) {
                    String name = input.readUTF();
                    Block block = Block.getBlockFromName(name);
                    if (block == null || (block == Blocks.air && i != 0)) throw new IOException("Unknown " + name);
                    BLOCKS[i] = block;
                    META[i] = input.readByte();
                }
                for (int i = 0; i < LEGACY.length; i++) LEGACY[i] = new Part(input);
                System.arraycopy(LEGACY, 0, PARTS, 0, LEGACY.length);
                // Only the four southern stair chunks need a second pair of blueprints.
                for (int n = input.readUnsignedByte(); n > 0; n--) {
                    PARTS[input.readUnsignedByte()] = new Part(input);
                }
            }
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    private InstituteTemplate() {}

    private static Part part(Site site, int slot) {
        return site.splitStairs ? PARTS[slot] : LEGACY[slot];
    }

    private static final class Part {

        final int[] fixed;
        final short[] time;
        final int[] change;

        Part(DataInputStream in) throws IOException {
            fixed = new int[in.readUnsignedShort()];
            change = new int[in.readUnsignedShort()];
            time = new short[change.length];
            for (int i = 0; i < fixed.length; i++) fixed[i] = in.readUnsignedShort() << 8 | in.readUnsignedByte();
            for (int i = 0; i < change.length; i++) {
                time[i] = in.readShort();
                change[i] = in.readInt();
            }
        }
    }

    private static void put(Block[] blocks, byte[] metadata, int addr, int state) {
        int index = addr + CoronaSites.BASE;
        blocks[index] = state == 0 ? null : BLOCKS[state];
        metadata[index] = META[state];
    }

    static void stamp(Block[] blocks, byte[] metadata, Site site, int slot, long age) {
        Part part = part(site, slot);
        Block rock = AntimoniaBlocks.blockAntimonias;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int dx = (slot % 16 - 8) * 16 + x;
                int dz = (slot / 16 - 7) * 16 + z;
                int base = x << 12 | z << 8;
                // Seal the perimeter against LCL, leaving the three basement levels clear.
                int top = Math.abs(dx) > 82 || Math.abs(dz) > 77 ? CoronaSites.GROUND : CoronaSites.BASE;
                Arrays.fill(blocks, base + 2, base + top, rock);
                Arrays.fill(metadata, base + 2, base + top, AntimoniaBlocks.STONE);
            }
        }
        for (int cell : part.fixed) put(blocks, metadata, cell >>> 8, cell & 255);
        int done = 0;
        for (int i = 0; i < part.change.length; i++) {
            int cell = part.change[i];
            int addr = cell >>> 16;
            int before = cell >>> 8 & 255;
            if (age >= part.time[i]) {
                put(blocks, metadata, addr, cell & 255);
                done++;
            } else if (age < 0 || !CoronaLoader.isRelay(BLOCKS[before], META[before])) {
                put(blocks, metadata, addr, before);
            }
        }
        site.cursor[slot] = done;
    }

    static boolean pending(Site site, int slot) {
        return site.cursor[slot] < part(site, slot).change.length;
    }

    static boolean due(Site site, int slot, long age) {
        return pending(site, slot) && part(site, slot).time[site.cursor[slot]] <= age;
    }

    static void advance(World world, Chunk chunk, Site site, int slot) {
        int step = site.cursor[slot]++;
        int change = part(site, slot).change[step];
        int address = change >>> 16;
        int before = change >>> 8 & 255;
        int after = change & 255;
        BitSet edits = site.edits.get(slot);
        if (CoronaLoader.isRelay(BLOCKS[before], META[before]) || (edits != null && edits.get(address))) return;
        int x = address >> 12;
        int y = (address & 255) + CoronaSites.BASE;
        int z = address >> 8 & 15;
        if (chunk.getBlock(x, y, z) != BLOCKS[before] || chunk.getBlockMetadata(x, y, z) != META[before]
            || BLOCKS[before].hasTileEntity(META[before])) return;
        // The chunk has already been checked for residency. No drops, explosions or neighbour cascade.
        world.setBlock((chunk.xPosition << 4) + x, y, (chunk.zPosition << 4) + z, BLOCKS[after], META[after], 2);
    }
}
