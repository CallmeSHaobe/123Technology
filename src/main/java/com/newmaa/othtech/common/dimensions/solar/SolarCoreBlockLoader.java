package com.newmaa.othtech.common.dimensions.solar;

import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.BRICKS_META;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.DOUBLE_SLAB;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.FIELD_GENERATOR;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.FLORA;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.LARGE_CLUSTER;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.MOTHER_ROCK_META;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.PILLAR;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.ROCK;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.SLAB;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.STAIRS;
import static com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader.register;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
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
        ROCK = register("rock", new BlockSolarRock(), ItemBlockSolarVariant.class);
        PILLAR = register("pillar", new BlockSolarPillar());
        STAIRS = register("stairs", new BlockSolarStairs());
        SLAB = new BlockSolarSlab(false);
        DOUBLE_SLAB = new BlockSolarSlab(true);
        GameRegistry.registerBlock(SLAB, ItemBlockSolarSlab.class, "solarworld_slab");
        GameRegistry.registerBlock(DOUBLE_SLAB, ItemBlockSolarSlab.class, "solarworld_double_slab");
        LARGE_CLUSTER = register("large_cluster", new BlockSolarCrystal());
        FIELD_GENERATOR = register("field_generator", new BlockSolarField());
        FLORA = register("flora", new BlockSolarFlora(), ItemBlockSolarVariant.class);
    }

    static void registerBuildingRecipes() {
        ItemStack bricks = new ItemStack(ROCK, 1, BRICKS_META);
        GameRegistry.addShapedRecipe(new ItemStack(ROCK, 4, BRICKS_META), "RR", "RR", 'R', new ItemStack(ROCK));
        GameRegistry.addShapedRecipe(new ItemStack(PILLAR), "B", "B", 'B', bricks);
        GameRegistry.addShapedRecipe(new ItemStack(STAIRS, 4), "B  ", "BB ", "BBB", 'B', bricks);
        GameRegistry.addShapedRecipe(new ItemStack(SLAB, 6), "BBB", 'B', bricks);
    }

    private abstract static class BlockSolarVariant extends Block {

        private final String[] names;
        @SideOnly(Side.CLIENT)
        private IIcon[] icons;

        BlockSolarVariant(Material material, String... names) {
            super(material);
            this.names = names;
        }

        final int validMeta(int meta) {
            return meta >= 0 && meta < names.length ? meta : 0;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister register) {
            icons = new IIcon[names.length];
            for (int i = 0; i < names.length; i++) {
                icons[i] = register.registerIcon("123technology:solarworld/" + names[i]);
            }
            blockIcon = icons[0];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            return icons[validMeta(meta)];
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({ "unchecked", "rawtypes" })
        public void getSubBlocks(Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < names.length; i++) list.add(new ItemStack(item, 1, i));
        }

        @Override
        public int damageDropped(int meta) {
            return validMeta(meta);
        }

        @Override
        public int getDamageValue(World world, int x, int y, int z) {
            return validMeta(world.getBlockMetadata(x, y, z));
        }
    }

    public static final class ItemBlockSolarVariant extends ItemBlock {

        private final BlockSolarVariant variant;

        public ItemBlockSolarVariant(Block block) {
            super(block);
            variant = (BlockSolarVariant) block;
            setHasSubtypes(true);
        }

        @Override
        public int getMetadata(int damage) {
            return variant.validMeta(damage);
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            return "tile.oth.solarworld." + variant.names[getMetadata(stack.getItemDamage())];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIconFromDamage(int damage) {
            return variant.getIcon(1, getMetadata(damage));
        }
    }

    private static final class BlockSolarRock extends BlockSolarVariant {

        BlockSolarRock() {
            super(Material.rock, "rock", "hot_rock", "bricks", "mother_rock");
            setHardness(5F);
            setResistance(30F);
            setHarvestLevel("pickaxe", 3);
        }

        @Override
        public int damageDropped(int meta) {
            // Silk Touch uses the subtype from createStackedBlock, ordinary mining strips the mother rock.
            return meta == MOTHER_ROCK_META ? 0 : validMeta(meta);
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
            super(ROCK, BRICKS_META);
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

    private static final class BlockSolarField extends Block {

        BlockSolarField() {
            super(Material.rock);
            setHardness(5F);
            setResistance(30F);
            setHarvestLevel("pickaxe", 3);
        }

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

    private static final class BlockSolarCrystal extends Block {

        BlockSolarCrystal() {
            super(Material.glass);
            setHardness(2F);
            setStepSound(soundTypeGlass);
            setLightOpacity(0);
            setBlockBounds(0.09F, 0F, 0.09F, 0.91F, 0.96F, 0.91F);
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
        public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
            ArrayList<ItemStack> drops = new ArrayList<>();
            drops.add(OTHItemList.SolarCrystal.get(8 + world.rand.nextInt(9)));
            if (world.rand.nextBoolean()) drops.add(OTHItemList.SolarCrystalFlawless.get(1 + world.rand.nextInt(2)));
            if (world.rand.nextInt(20) == 0) drops.add(OTHItemList.SolarCrystalExquisite.get(1));
            ItemStack dust = OTHMaterials.SolarCoreCrystal.getDust(4 + world.rand.nextInt(5));
            if (!GTUtility.isStackValid(dust)) throw new IllegalStateException("Missing GT form for crystalDust");
            drops.add(dust);
            return drops;
        }
    }

    private static final class BlockSolarFlora extends BlockSolarVariant {

        private static final int MOSS = 1, VINE = 2;

        BlockSolarFlora() {
            super(Material.glass, "corona_bloom", "luminous_moss", "marrow_vine", "magnetic_branch", "core_lotus");
            setHardness(0.45F);
            setStepSound(soundTypeGlass);
        }

        @Override
        public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
            boolean moss = world.getBlockMetadata(x, y, z) == MOSS;
            setBlockBounds(0.08F, 0F, 0.08F, 0.92F, moss ? 0.3F : 1F, 0.92F);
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
            if (world.getBlock(x, y, z) == this) return supported(world, x, y, z, world.getBlockMetadata(x, y, z));
            return supported(world, x, y, z, 0) || supported(world, x, y, z, VINE);
        }

        @Override
        public boolean canReplace(World world, int x, int y, int z, int side, ItemStack stack) {
            // World.canPlaceEntityOnSide supplies the actual item before ItemBlock places it.
            if (stack == null) return canPlaceBlockAt(world, x, y, z);
            return supported(world, x, y, z, validMeta(stack.getItemDamage()));
        }

        private boolean supported(World world, int x, int y, int z, int meta) {
            if (meta != VINE) return world.isSideSolid(x, y - 1, z, ForgeDirection.UP);
            return (world.getBlock(x, y + 1, z) == this && world.getBlockMetadata(x, y + 1, z) == VINE)
                || world.isSideSolid(x, y + 1, z, ForgeDirection.DOWN);
        }

        @Override
        public void onNeighborBlockChange(World world, int x, int y, int z, Block block) {
            if (world.isRemote) return;
            int meta = world.getBlockMetadata(x, y, z);
            if (!supported(world, x, y, z, meta)) {
                dropBlockAsItem(world, x, y, z, meta, 0);
                world.setBlockToAir(x, y, z);
            }
        }
    }
}
