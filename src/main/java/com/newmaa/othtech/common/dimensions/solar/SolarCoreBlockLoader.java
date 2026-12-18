package com.newmaa.othtech.common.dimensions.solar;

import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.BRICKS;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.BUDS;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.CRYSTAL_ORE;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.DOUBLE_SLAB;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.FIELD_GENERATOR;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.FLORA;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.HOT_ROCK;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.LARGE_CLUSTER;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.MOTHER_ROCK;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.PILLAR;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.ROCK;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.SLAB;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.SOLAR_ORE;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.STAIRS;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.register;

import java.util.ArrayList;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemSlab;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;
import com.newmaa.othtech.common.materials.OTHMaterials;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.util.GTUtility;

public final class SolarCoreBlockLoader {

    static int crystalRenderId;

    private SolarCoreBlockLoader() {}

    static void registerBlocks() {
        ROCK = register("rock", new BlockSolarRock());
        HOT_ROCK = register("hot_rock", new BlockSolarRock());
        BRICKS = register("bricks", new BlockSolarRock());
        PILLAR = register("pillar", new BlockSolarPillar());
        STAIRS = register("stairs", new BlockSolarStairs());
        SLAB = new BlockSolarSlab(false);
        DOUBLE_SLAB = new BlockSolarSlab(true);
        GameRegistry.registerBlock(SLAB, ItemBlockSolarSlab.class, "solarworld_slab");
        GameRegistry.registerBlock(DOUBLE_SLAB, ItemBlockSolarSlab.class, "solarworld_double_slab");
        SOLAR_ORE = register("solaron_ore", new SolarOres.BlockSolarOre());
        CRYSTAL_ORE = register("crystal_ore", new SolarOres.BlockSolarOre());
        MOTHER_ROCK = register("mother_rock", new BlockSolarMotherRock());
        LARGE_CLUSTER = register("large_cluster", new BlockSolarCrystal(-1));
        FIELD_GENERATOR = register("field_generator", new BlockSolarField());
        for (int i = 0; i < BUDS.length; i++) {
            BUDS[i] = register("bud_" + i, new BlockSolarCrystal(i)).setCreativeTab(null);
        }
        String[] names = { "corona_bloom", "luminous_moss", "marrow_vine", "magnetic_branch", "core_lotus" };
        for (int i = 0; i < names.length; i++) FLORA[i] = register(names[i], new BlockSolarFlora(i));
    }

    static void registerBuildingRecipes() {
        GameRegistry.addShapedRecipe(new ItemStack(BRICKS, 4), "RR", "RR", 'R', new ItemStack(ROCK));
        GameRegistry.addShapedRecipe(new ItemStack(PILLAR), "B", "B", 'B', new ItemStack(BRICKS));
        GameRegistry.addShapedRecipe(new ItemStack(STAIRS, 4), "B  ", "BB ", "BBB", 'B', new ItemStack(BRICKS));
        GameRegistry.addShapedRecipe(new ItemStack(SLAB, 6), "BBB", 'B', new ItemStack(BRICKS));
    }

    static class BlockSolarRock extends Block {

        BlockSolarRock() {
            super(Material.rock);
            setHardness(5F);
            setResistance(30F);
            setHarvestLevel("pickaxe", 3);
        }
    }

    private static final class BlockSolarPillar extends BlockRotatedPillar {

        BlockSolarPillar() {
            super(Material.rock);
            setHardness(5F);
            setResistance(30F);
        }

        @Override
        @SideOnly(Side.CLIENT)
        protected IIcon getSideIcon(int meta) {
            return blockIcon;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister register) {
            super.registerBlockIcons(register);
            field_150164_N = register.registerIcon(getTextureName() + "_top");
        }
    }

    private static final class BlockSolarStairs extends BlockStairs {

        BlockSolarStairs() {
            super(BRICKS, 0);
        }
    }

    private static final class BlockSolarSlab extends BlockSlab {

        BlockSolarSlab(boolean full) {
            super(full, Material.rock);
            setLightLevel(1F);
            setHardness(5F);
            setResistance(30F);
            setBlockName("oth.solarworld.slab");
            setBlockTextureName("123technology:solarworld/bricks");
            setCreativeTab(full ? null : CreativeTabsLoader.tabothtech);
        }

        @Override
        public String func_150002_b(int meta) {
            return getUnlocalizedName();
        }

        @Override
        public Item getItemDropped(int meta, Random rng, int fortune) {
            return Item.getItemFromBlock(SLAB);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public Item getItem(World world, int x, int y, int z) {
            return Item.getItemFromBlock(SLAB);
        }
    }

    public static final class ItemBlockSolarSlab extends ItemSlab {

        public ItemBlockSolarSlab(Block block) {
            super(block, (BlockSlab) SLAB, (BlockSlab) DOUBLE_SLAB, block == DOUBLE_SLAB);
        }
    }

    private static final class BlockSolarField extends BlockSolarRock {

        @Override
        public void onBlockAdded(World world, int x, int y, int z) {
            if (!world.isRemote && SolarCoreLoader.isCore(world)) SolarFieldSavedData.get(world)
                .set(x, y, z, false, true);
        }

        @Override
        public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
            if (!world.isRemote && SolarCoreLoader.isCore(world)) SolarFieldSavedData.get(world)
                .set(x, y, z, false, false);
            super.breakBlock(world, x, y, z, block, meta);
        }
    }

    private static final class BlockSolarMotherRock extends BlockSolarRock {

        private static final int[] MINUTES = { 5, 10, 15, 30 };

        BlockSolarMotherRock() {
            setTickRandomly(true);
        }

        @Override
        public boolean canSilkHarvest(World world, EntityPlayer player, int x, int y, int z, int meta) {
            return true;
        }

        @Override
        public Item getItemDropped(int meta, Random rng, int fortune) {
            return Item.getItemFromBlock(ROCK);
        }

        @Override
        public void updateTick(World world, int x, int y, int z, Random rng) {
            if (world.isRemote || !SolarCoreLoader.isCore(world)) return;
            for (ForgeDirection face : ForgeDirection.VALID_DIRECTIONS) {
                int u = x + face.offsetX;
                int v = y + face.offsetY;
                int w = z + face.offsetZ;
                if (v < 0 || v > 255 || !world.blockExists(u, v, w)) continue;
                Block old = world.getBlock(u, v, w);
                int next = 0;
                if (!world.isAirBlock(u, v, w)) {
                    if (world.getBlockMetadata(u, v, w) != face.ordinal()) continue;
                    if (old == BUDS[0]) next = 1;
                    else if (old == BUDS[1]) next = 2;
                    else if (old == BUDS[2]) next = 3;
                    else continue;
                }
                // Vanilla chooses three random blocks per 16^3 section per tick. Roll each face independently.
                if (rng.nextInt(3 * 1200 * MINUTES[next]) < 4096) {
                    world.setBlock(u, v, w, BUDS[next], face.ordinal(), 3);
                }
            }
        }
    }

    private static final class BlockSolarCrystal extends Block {

        private final int stage;

        BlockSolarCrystal(int stage) {
            super(Material.glass);
            this.stage = stage;
            setHardness(2F);
            setStepSound(soundTypeGlass);
            setLightOpacity(0);
            setBlockBoundsForItemRender();
        }

        @Override
        public int getRenderType() {
            return crystalRenderId;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister register) {
            super.registerBlockIcons(register);
            SolarCrystalRenderer.registerFacets(register);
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
        public boolean canSilkHarvest(World world, EntityPlayer player, int x, int y, int z, int meta) {
            return false;
        }

        @Override
        public void setBlockBoundsForItemRender() {
            bounds(ForgeDirection.UP);
        }

        @Override
        public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
            bounds(stage < 0 ? ForgeDirection.UP : ForgeDirection.getOrientation(world.getBlockMetadata(x, y, z)));
        }

        private void bounds(ForgeDirection dir) {
            float inset = stage < 0 ? 0.09F : 0.32F - 0.05F * stage;
            float height = stage < 0 ? 0.96F : 0.24F + 0.17F * stage;
            setBlockBounds(
                min(dir.offsetX, inset, height),
                min(dir.offsetY, inset, height),
                min(dir.offsetZ, inset, height),
                1 - min(-dir.offsetX, inset, height),
                1 - min(-dir.offsetY, inset, height),
                1 - min(-dir.offsetZ, inset, height));
        }

        private static float min(int offset, float inset, float height) {
            return offset > 0 ? 0F : offset < 0 ? 1F - height : inset;
        }

        @Override
        public void onNeighborBlockChange(World world, int x, int y, int z, Block block) {
            if (stage < 0 || world.isRemote) return;
            int meta = world.getBlockMetadata(x, y, z);
            ForgeDirection dir = ForgeDirection.getOrientation(meta);
            if (world.getBlock(x - dir.offsetX, y - dir.offsetY, z - dir.offsetZ) != MOTHER_ROCK) {
                dropBlockAsItem(world, x, y, z, meta, 0);
                world.setBlockToAir(x, y, z);
            }
        }

        @Override
        public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
            ArrayList<ItemStack> drops = new ArrayList<>();
            if (stage >= 0) {
                OTHItemList crystal = switch (stage) {
                    case 0 -> OTHItemList.SolarCrystalChipped;
                    case 1 -> OTHItemList.SolarCrystalFlawed;
                    default -> OTHItemList.SolarCrystal;
                };
                drops.add(crystal.get(stage == 3 ? 4 : 1));
            } else {
                drops.add(OTHItemList.SolarCrystal.get(8 + world.rand.nextInt(9)));
                if (world.rand.nextBoolean())
                    drops.add(OTHItemList.SolarCrystalFlawless.get(1 + world.rand.nextInt(2)));
                if (world.rand.nextInt(20) == 0) drops.add(OTHItemList.SolarCrystalExquisite.get(1));
                ItemStack dust = OTHMaterials.SolarCoreCrystal.getDust(4 + world.rand.nextInt(5));
                if (!GTUtility.isStackValid(dust)) throw new IllegalStateException("Missing GT form for crystalDust");
                drops.add(dust);
            }
            return drops;
        }
    }

    private static final class BlockSolarFlora extends Block {

        private final int kind;

        BlockSolarFlora(int kind) {
            super(Material.glass);
            this.kind = kind;
            setHardness(0.45F);
            setStepSound(soundTypeGlass);
            setBlockBounds(0.08F, 0F, 0.08F, 0.92F, kind == 1 ? 0.3F : 1F, 0.92F);
        }

        @Override
        public int getRenderType() {
            return 1;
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
        public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
            return null;
        }

        @Override
        public boolean canPlaceBlockAt(World world, int x, int y, int z) {
            if (kind == 2 && world.getBlock(x, y + 1, z) == this) return true;
            return kind == 2 ? world.isSideSolid(x, y + 1, z, ForgeDirection.DOWN)
                : world.isSideSolid(x, y - 1, z, ForgeDirection.UP);
        }

        @Override
        public void onNeighborBlockChange(World world, int x, int y, int z, Block block) {
            if (!world.isRemote && !canPlaceBlockAt(world, x, y, z)) {
                dropBlockAsItem(world, x, y, z, 0, 0);
                world.setBlockToAir(x, y, z);
            }
        }
    }
}
