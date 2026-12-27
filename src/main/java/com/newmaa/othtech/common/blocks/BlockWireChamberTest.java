package com.newmaa.othtech.common.blocks;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.blocks.te.WireChamberTestTile;

/** Retained for saves containing the old test pedestal. */
public final class BlockWireChamberTest extends BlockContainer {

    public static final String NAME = "wire_chamber_test";

    public BlockWireChamberTest() {
        super(Material.iron);
        setBlockName(OTHTechnology.MODID + "." + NAME);
        setBlockTextureName(OTHTechnology.MODID + ":" + NAME);
        setStepSound(soundTypeMetal);
        setHardness(0.5F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new WireChamberTestTile();
    }
}
