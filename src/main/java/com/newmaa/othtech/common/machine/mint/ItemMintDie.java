package com.newmaa.othtech.common.machine.mint;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.newmaa.othtech.OTHTechnology;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The GT credit mold remains a separate, native GT item. */
final class ItemMintDie extends Item {

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    ItemMintDie() {
        setUnlocalizedName(MintDieIds.NAME);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        int slot = MintDieIds.slot(stack.getItemDamage());
        return slot == 0 ? super.getUnlocalizedName(stack) : "item." + MintDieIds.NAME + slot;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        icons = new IIcon[MintDieIds.COUNT];
        for (int meta = 0; meta < icons.length; meta++) {
            icons[meta] = register.registerIcon(OTHTechnology.MODID + ":mint/die_" + MintDieIds.slot(meta));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int meta) {
        return icons != null && MintDieIds.slot(meta) > 0 ? icons[meta] : null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubItems(Item item, CreativeTabs tab, List entries) {
        for (int meta = 0; meta < MintDieIds.COUNT; meta++) entries.add(new ItemStack(this, 1, meta));
    }
}
