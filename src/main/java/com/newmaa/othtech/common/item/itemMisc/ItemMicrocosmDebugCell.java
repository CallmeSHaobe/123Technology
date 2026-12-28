package com.newmaa.othtech.common.item.itemMisc;

import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Stand-in for a packed cell, deliberately not an AE storage provider. */
public final class ItemMicrocosmDebugCell extends Item {

    private final String planetId;

    public ItemMicrocosmDebugCell(String name, String texture, String planetId) {
        this.planetId = planetId;
        setUnlocalizedName(name);
        setTextureName(texture);
        setCreativeTab(CreativeTabsLoader.tabothtech);
        setMaxStackSize(1);
    }

    public String planetId() {
        return planetId;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        lines.add(text("ote.mcc.debug"));
        lines.add(text("ote.mcc.controls"));
        lines.add(text("ote.mcc.cost"));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack stack, int pass) {
        return true;
    }
}
