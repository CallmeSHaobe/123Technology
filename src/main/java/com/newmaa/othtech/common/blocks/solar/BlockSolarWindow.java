package com.newmaa.othtech.common.blocks.solar;

import net.minecraft.block.material.Material;
import net.minecraft.world.IBlockAccess;

import com.newmaa.othtech.OTHTechnology;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Render the observation windows separately so the metal casings stay opaque. */
final class BlockSolarWindow extends BlockSolarStructure {

    BlockSolarWindow() {
        super(Material.glass);
        setBlockName("solarCrystalWindow");
        setBlockTextureName(OTHTechnology.MODID + ":solar/solar_crystal_window");
        setStepSound(soundTypeGlass);
        setLightOpacity(0);
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        return world.getBlock(x, y, z) != this && super.shouldSideBeRendered(world, x, y, z, side);
    }
}
