package com.newmaa.othtech.common.item.itemsHelper;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.newmaa.othtech.common.item.ItemRegister;
import com.newmaa.othtech.utils.MetaItemStackUtils;
import com.newmaa.othtech.utils.OTHLocalization;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class ItemAdder extends ItemAdder_Basic {

    public static final Set<Integer> MetaSet = new HashSet<>();
    public static final Map<Integer, String[]> MetaItemTooltipsMap = new HashMap<>();

    private static final Map<Integer, Supplier<String>> localizedTooltips = new HashMap<>();

    public final String unlocalizedName;

    public ItemAdder(String aName, String aMetaName, CreativeTabs aCreativeTabs) {
        super(aName, aMetaName, aCreativeTabs);
        this.unlocalizedName = aMetaName;
    }

    /**
     * The method about creating Items with ItemStack form by Meta Item System.
     * Use this method to create Items at ItemList.
     *
     * @param aName The name of your creating item.
     * @param aMeta The MetaValue of your creating item.
     * @return Return the Item with ItemStack form you create.
     */
    public static ItemStack initItem(String aName, int aMeta) {

        return MetaItemStackUtils.initMetaItemStack(aName, aMeta, BasicItems.MetaItem, MetaSet);

    }

    public static ItemStack initItem(String aName, int aMeta, String[] tooltips) {

        if (tooltips != null) {
            MetaItemStackUtils.metaItemStackTooltipsAdd(MetaItemTooltipsMap, aMeta, tooltips);
        }

        return initItem(aName, aMeta);

    }

    public static ItemStack initLocalizedItem(String name, int meta, Supplier<String> tooltip) {
        localizedTooltips.put(meta, tooltip);
        return initItem(name, meta);
    }

    // region Overrides

    @Override
    public String getUnlocalizedName(ItemStack aItemStack) {
        return this.unlocalizedName + "." + aItemStack.getItemDamage();
    }

    @Override
    public String getUnlocalizedName() {
        return this.unlocalizedName;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister iconRegister) {
        super.registerIcons(iconRegister);
        this.itemIcon = iconRegister.registerIcon("123technology:MetaItem/0");
        for (int meta : MetaSet) {
            if (meta >= 66 && meta <= 70) {
                ItemStaticDataClientOnly.iconsMap01.put(meta, iconRegister.registerIcon("minecraft:paper"));
                continue;
            }
            String texture = meta == ItemRegister.PRIMITIVE_RARE_EARTH_CATALYST_META
                ? "miscutils:science/general/MetaItem1/22"
                : "123technology:MetaItem/" + meta;
            ItemStaticDataClientOnly.iconsMap01.put(meta, iconRegister.registerIcon(texture));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int aMetaData) {
        return ItemStaticDataClientOnly.iconsMap01.containsKey(aMetaData)
            ? ItemStaticDataClientOnly.iconsMap01.get(aMetaData)
            : ItemStaticDataClientOnly.iconsMap01.get(0);
    }

    @SideOnly(Side.CLIENT)
    @Override
    @SuppressWarnings({ "unchecked" })
    public void addInformation(ItemStack aItemStack, EntityPlayer p_77624_2_, List theTooltipsList,
        boolean p_77624_4_) {
        int meta = aItemStack.getItemDamage();
        if (meta == ItemRegister.UNIVERSAL_ARMOR_PLATE_META) {
            theTooltipsList.add(OTHLocalization.text("MetaItemOTH.34.tooltip"));
        }
        Supplier<String> tooltip = localizedTooltips.get(meta);
        if (tooltip != null) theTooltipsList.add(tooltip.get());
        if (null != MetaItemTooltipsMap.get(meta)) {
            String[] tooltips = MetaItemTooltipsMap.get(meta);
            theTooltipsList.addAll(Arrays.asList(tooltips));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item aItem, CreativeTabs aCreativeTabs, List aList) {
        for (int Meta : MetaSet) {
            aList.add(new ItemStack(BasicItems.MetaItem, 1, Meta));
        }
    }
    // endregion
}
