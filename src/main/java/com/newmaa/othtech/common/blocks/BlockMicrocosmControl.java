package com.newmaa.othtech.common.blocks;

import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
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

/** Passive casing. Only the controller owns the live display, even across chunk boundaries. */
public final class BlockMicrocosmControl extends Block {

    private static final String NAME = "microcosmControl";
    public static final BlockMicrocosmControl INSTANCE = new BlockMicrocosmControl();

    private BlockMicrocosmControl() {
        super(Material.iron);
        setBlockName(NAME);
        setCreativeTab(CreativeTabsLoader.tabothtech);
        setStepSound(soundTypeMetal);
        setHardness(9F);
        setResistance(20F);
        setHarvestLevel("pickaxe", 2);
    }

    public static void initialize() {
        GameRegistry.registerBlock(INSTANCE, Item.class, NAME);
        GregTechAPI.registerMachineBlock(INSTANCE, 1);
        OTHItemList.MicrocosmControl.set(new ItemStack(INSTANCE));
    }

    public static final class Item extends ItemBlock {

        public Item(Block block) {
            super(block);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack stack, EntityPlayer player, List<String> lines, boolean detailed) {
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
        tiles = new IIcon[16];
        for (int i = 0; i < tiles.length; i++) {
            tiles[i] = registry.registerIcon(OTHTechnology.MODID + ":microcosm/control/" + i);
        }
        blockIcon = tiles[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        // Vanilla cube UVs. Bits in texture space are left, right, top and bottom.
        ForgeDirection right = switch (side) {
            case 2 -> ForgeDirection.WEST;
            case 4 -> ForgeDirection.SOUTH;
            case 5 -> ForgeDirection.NORTH;
            default -> ForgeDirection.EAST;
        };
        ForgeDirection down = side < 2 ? ForgeDirection.SOUTH : ForgeDirection.DOWN;
        int mask = 0;
        if (world.getBlock(x - right.offsetX, y, z - right.offsetZ) == this) mask |= 1;
        if (world.getBlock(x + right.offsetX, y, z + right.offsetZ) == this) mask |= 2;
        if (world.getBlock(x, y - down.offsetY, z - down.offsetZ) == this) mask |= 4;
        if (world.getBlock(x, y + down.offsetY, z + down.offsetZ) == this) mask |= 8;
        return tiles[mask];
    }
}
