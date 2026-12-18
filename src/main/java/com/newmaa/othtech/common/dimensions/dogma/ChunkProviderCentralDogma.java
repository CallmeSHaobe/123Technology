package com.newmaa.othtech.common.dimensions.dogma;

import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import com.newmaa.othtech.common.dimensions.ChunkProviderUnderground;

final class ChunkProviderCentralDogma extends ChunkProviderUnderground {

    ChunkProviderCentralDogma(World world) {
        super(world);
    }

    @Override
    protected void generate(Block[] blocks, byte[] metadata, int x, int z) {
        Arrays.fill(blocks, Blocks.stone);
        for (int column = 0; column < blocks.length; column += 256) {
            blocks[column] = blocks[column + 255] = Blocks.bedrock;
        }
        CommandFloor.stamp(blocks, metadata, x, z);
        CentralDogmaPassage.hub(blocks, x, z);
        CentralDogmaPassage.stamp(blocks, metadata, x, z, true);
    }
}
