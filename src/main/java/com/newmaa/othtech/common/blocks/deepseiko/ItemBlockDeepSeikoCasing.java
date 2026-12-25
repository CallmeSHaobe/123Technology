package com.newmaa.othtech.common.blocks.deepseiko;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

public class ItemBlockDeepSeikoCasing extends ItemBlock {

    public ItemBlockDeepSeikoCasing(Block block) {
        super(block);
        this.setHasSubtypes(true);
    }

    @Override
    public int getMetadata(int damage) {
        return DeepSeikoCasingMeta.canonical(damage);
    }

    @Override
    public int getDamage(ItemStack stack) {
        return DeepSeikoCasingMeta.canonical(super.getDamage(stack));
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return "tile.dsCasing." + stack.getItemDamage();
    }
}
