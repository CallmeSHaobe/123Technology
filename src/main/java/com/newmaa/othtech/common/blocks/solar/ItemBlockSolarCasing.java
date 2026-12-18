package com.newmaa.othtech.common.blocks.solar;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

import com.newmaa.othtech.common.item.itemsHelper.BlackSunTooltips;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class ItemBlockSolarCasing extends ItemBlock {

    public ItemBlockSolarCasing(Block block) {
        super(block);
        setHasSubtypes(true);
    }

    @Override
    public int getMetadata(int damage) {
        return SolarCasing.validMeta(damage);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> lines, boolean detailed) {
        BlackSunTooltips.append(lines, "casing." + getMetadata(stack.getItemDamage()));
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return "tile.solarCasing." + getMetadata(stack.getItemDamage());
    }
}
