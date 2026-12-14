package com.newmaa.othtech.common.dimensions.geofront;

import net.minecraft.block.Block;
import net.minecraft.world.World;

import com.newmaa.othtech.common.dimensions.ChunkProviderUnderground;
import com.newmaa.othtech.common.dimensions.structure.ross123b.RossGeoFront;

final class ChunkProviderGeoFront extends ChunkProviderUnderground {

    ChunkProviderGeoFront(World world) {
        super(world);
    }

    @Override
    protected void generate(Block[] blocks, byte[] metadata, int x, int z) {
        RossGeoFront.stamp(blocks, metadata, x, z, world.getSeed());
        NorthPassage.stamp(blocks, metadata, x, z, true);
    }
}
