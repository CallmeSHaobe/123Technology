package com.newmaa.othtech.common.blocks.antimonia;

import static com.newmaa.othtech.common.blocks.antimonia.AntimoniaBlocks.*;
import static com.newmaa.othtech.common.creativetab.CreativeTabsLoader.tabothtech;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class BlockAntimonias extends Block {

    private static final String[] NAMES = { "Stone", "Grass", "Dirt", "Sand" };
    private static final String[] TEXTURES = { "blockAntistone", "blockAntimorass", "blockAntirt", "blockAntisand" };
    private static final float[] HARDNESS = { 300F, 100F, 3F, 0.5F };
    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    BlockAntimonias() {
        super(Material.rock);
        setBlockName("AntimoniaStone");
        setCreativeTab(tabothtech);
        setHardness(HARDNESS[STONE]);
        setHarvestLevel("pickaxe", 5, STONE);
        setHarvestLevel("shovel", 5, GRASS);
        setHarvestLevel("shovel", 5, DIRT);
        setHarvestLevel("shovel", 0, SAND);
    }

    private static int variant(int meta) {
        return meta >= 0 && meta < NAMES.length ? meta : STONE;
    }

    @Override
    public float getBlockHardness(World world, int x, int y, int z) {
        return HARDNESS[variant(world.getBlockMetadata(x, y, z))];
    }

    @Override
    public float getExplosionResistance(Entity entity, World world, int x, int y, int z, double ex, double ey,
        double ez) {
        return getBlockHardness(world, x, y, z);
    }

    @Override
    public boolean isReplaceableOreGen(World world, int x, int y, int z, Block target) {
        return target == this && world.getBlockMetadata(x, y, z) == STONE;
    }

    @Override
    public int damageDropped(int meta) {
        return variant(meta);
    }

    @Override
    public int getDamageValue(World world, int x, int y, int z) {
        return damageDropped(world.getBlockMetadata(x, y, z));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        icons = new IIcon[TEXTURES.length];
        for (int i = 0; i < icons.length; i++) {
            icons[i] = register.registerIcon("123technology:antimonia/" + TEXTURES[i]);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return icons[variant(meta)];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(net.minecraft.item.Item item, CreativeTabs tab, List list) {
        for (int meta = 0; meta < NAMES.length; meta++) list.add(new ItemStack(item, 1, meta));
    }

    public static final class Item extends ItemBlock {

        public Item(Block block) {
            super(block);
            setHasSubtypes(true);
        }

        @Override
        public int getMetadata(int damage) {
            return variant(damage);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIconFromDamage(int damage) {
            return blockAntimonias.getIcon(1, damage);
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            return "tile.Antimonia" + NAMES[variant(stack.getItemDamage())];
        }
    }
}
