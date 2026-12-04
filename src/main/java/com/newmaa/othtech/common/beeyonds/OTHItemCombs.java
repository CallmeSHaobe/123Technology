package com.newmaa.othtech.common.beeyonds;

import static gregtech.api.enums.Mods.*;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class OTHItemCombs extends Item {

    @SideOnly(Side.CLIENT)
    private IIcon secondIcon;

    public OTHItemCombs() {
        super();
        this.setCreativeTab(CreativeTabsLoader.tabothtech);
        this.setHasSubtypes(true);
        this.setUnlocalizedName("oth.comb");
        GameRegistry.registerItem(this, "oth.comb", OTHTechnology.MODID);
    }

    public ItemStack getStackForType(OTHCombTypes type) {
        return new ItemStack(this, 1, type.ordinal());
    }

    public ItemStack getStackForType(OTHCombTypes type, int count) {
        return new ItemStack(this, count, type.ordinal());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tabs, List list) {
        for (OTHCombTypes type : OTHCombTypes.values()) {
            if (type.mShowInList) {
                list.add(this.getStackForType(type));
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    public int getRenderPasses(int meta) {
        return 2;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister par1IconRegister) {
        this.itemIcon = par1IconRegister.registerIcon("forestry:beeCombs.0");
        this.secondIcon = par1IconRegister.registerIcon("forestry:beeCombs.1");
    }

    @Override
    public IIcon getIcon(ItemStack stack, int pass) {
        return (pass == 0) ? itemIcon : secondIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        int colour = OTHCombTypes.get(stack.getItemDamage())
            .getColours()[0];

        if (pass >= 1) {
            colour = OTHCombTypes.get(stack.getItemDamage())
                .getColours()[1];
        }

        return colour;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return OTHCombTypes.get(stack.getItemDamage())
            .getName();
    }

    public static void initCombsRecipes() {

    }

}
