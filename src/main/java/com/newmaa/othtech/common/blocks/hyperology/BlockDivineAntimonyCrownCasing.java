package com.newmaa.othtech.common.blocks.hyperology;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;

import gregtech.api.GregTechAPI;

/** The first hyperology block already uses all sixteen metadata values. */
public final class BlockDivineAntimonyCrownCasing extends Block {

    static final String NAME = "divineAntimonyCrownCasing";

    BlockDivineAntimonyCrownCasing() {
        super(Material.iron);
        setBlockName(NAME);
        setBlockTextureName(OTHTechnology.MODID + ":hyperology/divine_antimony_crown");
        setCreativeTab(CreativeTabsLoader.tabothtech);
        setHardness(9.0F);
        setResistance(20.0F);
        setStepSound(soundTypeMetal);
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
