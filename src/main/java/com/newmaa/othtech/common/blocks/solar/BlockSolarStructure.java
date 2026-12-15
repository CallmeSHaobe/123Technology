package com.newmaa.othtech.common.blocks.solar;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;

import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;

import gregtech.api.GregTechAPI;

abstract class BlockSolarStructure extends Block {

    BlockSolarStructure(Material material) {
        super(material);
        setLightLevel(1F);
        setCreativeTab(CreativeTabsLoader.tabothtech);
        setHardness(9.0F);
        setResistance(20.0F);
        setHarvestLevel("pickaxe", 2);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        GregTechAPI.causeMachineUpdate(world, x, y, z);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        GregTechAPI.causeMachineUpdate(world, x, y, z);
        super.breakBlock(world, x, y, z, block, meta);
    }
}
