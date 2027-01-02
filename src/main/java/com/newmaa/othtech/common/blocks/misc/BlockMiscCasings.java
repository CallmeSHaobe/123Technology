package com.newmaa.othtech.common.blocks.misc;

import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;

/** Both variants are passive machine casings. Their metadata is part of the save format. */
public final class BlockMiscCasings extends Block {

    public static final String NAME = "miscCasings";
    public static final int DIVINE_ANTIMONY_CROWN = 0;
    public static final int MICROCOSM_CONTROL = 1;
    public static final BlockMiscCasings INSTANCE = new BlockMiscCasings();

    private BlockMiscCasings() {
        super(Material.iron);
        setBlockName(NAME);
        setBlockTextureName(OTHTechnology.MODID + ":hyperology/divine_antimony_crown");
        setCreativeTab(CreativeTabsLoader.tabothtech);
        setStepSound(soundTypeMetal);
        setHardness(9F);
        setResistance(20F);
        setHarvestLevel("pickaxe", 2);
    }

    public static void initialize() {
        GameRegistry.registerBlock(INSTANCE, Item.class, NAME);
        GregTechAPI.registerMachineBlock(INSTANCE, (1 << DIVINE_ANTIMONY_CROWN) | (1 << MICROCOSM_CONTROL));
        OTHItemList.DivineAntimonyCrownCasing.set(new ItemStack(INSTANCE, 1, DIVINE_ANTIMONY_CROWN));
        OTHItemList.MicrocosmControl.set(new ItemStack(INSTANCE, 1, MICROCOSM_CONTROL));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(net.minecraft.item.Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, DIVINE_ANTIMONY_CROWN));
        list.add(new ItemStack(item, 1, MICROCOSM_CONTROL));
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    public int getDamageValue(World world, int x, int y, int z) {
        return world.getBlockMetadata(x, y, z);
    }

    public static final class Item extends ItemBlock {

        public Item(Block block) {
            super(block);
            setHasSubtypes(true);
        }

        @Override
        public int getMetadata(int damage) {
            return damage;
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            return stack.getItemDamage() == MICROCOSM_CONTROL ? "tile.microcosmControl"
                : "tile.divineAntimonyCrownCasing";
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIconFromDamage(int damage) {
            return INSTANCE.getIcon(1, damage);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack stack, EntityPlayer player, List<String> lines, boolean detailed) {
            if (stack.getItemDamage() == MICROCOSM_CONTROL)
                lines.add(DARK_PURPLE + text("ote.tt.mcc.control.0") + RESET);
        }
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

    @SideOnly(Side.CLIENT)
    private IIcon[] tiles;

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister registry) {
        super.registerBlockIcons(registry);
        tiles = new IIcon[16];
        for (int i = 0; i < tiles.length; i++) {
            tiles[i] = registry.registerIcon(OTHTechnology.MODID + ":microcosm/control/" + i);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return meta == MICROCOSM_CONTROL ? tiles[0] : blockIcon;
    }

    @SideOnly(Side.CLIENT)
    private boolean isControl(IBlockAccess world, int x, int y, int z) {
        return world.getBlock(x, y, z) == this && world.getBlockMetadata(x, y, z) == MICROCOSM_CONTROL;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        if (world.getBlockMetadata(x, y, z) != MICROCOSM_CONTROL) return blockIcon;
        // Vanilla cube UVs. Bits in texture space are left, right, top and bottom.
        ForgeDirection right = switch (side) {
            case 2 -> ForgeDirection.WEST;
            case 4 -> ForgeDirection.SOUTH;
            case 5 -> ForgeDirection.NORTH;
            default -> ForgeDirection.EAST;
        };
        ForgeDirection down = side < 2 ? ForgeDirection.SOUTH : ForgeDirection.DOWN;
        int mask = 0;
        if (isControl(world, x - right.offsetX, y, z - right.offsetZ)) mask |= 1;
        if (isControl(world, x + right.offsetX, y, z + right.offsetZ)) mask |= 2;
        if (isControl(world, x, y - down.offsetY, z - down.offsetZ)) mask |= 4;
        if (isControl(world, x, y + down.offsetY, z + down.offsetZ)) mask |= 8;
        return tiles[mask];
    }
}
