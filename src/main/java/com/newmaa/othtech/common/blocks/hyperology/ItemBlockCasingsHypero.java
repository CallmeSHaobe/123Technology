package com.newmaa.othtech.common.blocks.hyperology;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

public final class ItemBlockCasingsHypero extends ItemBlock {

    public ItemBlockCasingsHypero(Block block) {
        super(block);
        setHasSubtypes(true);
    }

    @Override
    public int getMetadata(int damage) {
        return damage;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return "tile." + BlockCasingsHypero.NAME + "." + stack.getItemDamage();
    }
}
