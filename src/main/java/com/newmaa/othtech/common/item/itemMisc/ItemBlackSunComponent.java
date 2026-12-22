package com.newmaa.othtech.common.item.itemMisc;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;
import com.newmaa.othtech.common.item.itemsHelper.BlackSunTooltips;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The two components without GT forms retain their original metadata. Other slots are unused. */
public final class ItemBlackSunComponent extends Item {

    private static final int MOTE = 2;
    private static final int CONJUGATE = 11;

    @SideOnly(Side.CLIENT)
    private IIcon moteIcon;
    @SideOnly(Side.CLIENT)
    private IIcon conjugateIcon;

    private ItemBlackSunComponent() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setCreativeTab(CreativeTabsLoader.tabothtech);
    }

    public static void init() {
        ItemBlackSunComponent instance = new ItemBlackSunComponent();
        GameRegistry.registerItem(instance, "blackSunComponents");
        OTHItemList.SolarCrystalMote.set(new ItemStack(instance, 1, MOTE));
        OTHItemList.PhaseConjugateCore.set(new ItemStack(instance, 1, CONJUGATE));
    }

    private static String key(int meta) {
        return switch (meta) {
            case MOTE -> "crystalMote";
            case CONJUGATE -> "conjugate";
            default -> null;
        };
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        String name = key(stack.getItemDamage());
        return name == null ? super.getUnlocalizedName(stack) : "item.oth.blacksun." + name;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> lines, boolean detailed) {
        String name = key(stack.getItemDamage());
        if (name != null) BlackSunTooltips.append(lines, name);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        moteIcon = register.registerIcon("123technology:blacksun/" + key(MOTE));
        conjugateIcon = register.registerIcon("123technology:blacksun/" + key(CONJUGATE));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int meta) {
        return switch (meta) {
            case MOTE -> moteIcon;
            case CONJUGATE -> conjugateIcon;
            default -> null;
        };
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubItems(Item item, CreativeTabs tab, List items) {
        items.add(OTHItemList.SolarCrystalMote.get(1));
        items.add(OTHItemList.PhaseConjugateCore.get(1));
    }
}
