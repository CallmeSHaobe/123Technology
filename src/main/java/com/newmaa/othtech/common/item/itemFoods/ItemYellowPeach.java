package com.newmaa.othtech.common.item.itemFoods;

import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;

import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class ItemYellowPeach extends ItemFood {

    public static final int HUNGER = 12;
    public static final float SATURATION = 0.6F;
    /** 速度 V：amplifier 4 = 五级 */
    public static final int SPEED_AMPLIFIER = 4;
    /** 30 秒 = 600 tick */
    public static final int EFFECT_DURATION = 30 * 20;

    public ItemYellowPeach() {
        super(HUNGER, SATURATION, false);
        this.setAlwaysEdible();
        this.setPotionEffect(Potion.moveSpeed.id, EFFECT_DURATION, SPEED_AMPLIFIER, 1.0F);
        this.setUnlocalizedName("YellowPeach");
        this.setCreativeTab(CreativeTabsLoader.tabothtech);
        this.setTextureName("123technology:YellowPeach");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(final ItemStack itemStack, final EntityPlayer player, final List toolTip,
        final boolean advancedToolTips) {
        toolTip.add(YELLOW + translateToLocal("tt.yellowPeach"));
        toolTip.add(AQUA + format("tt.yellowPeach.effect", LIGHT_PURPLE));
    }
}
