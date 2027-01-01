package com.newmaa.othtech.common.item.itemMisc;

import static com.newmaa.othtech.utils.OTHChatFormatting.DARK_GRAY;
import static com.newmaa.othtech.utils.OTHChatFormatting.GREEN;
import static com.newmaa.othtech.utils.OTHChatFormatting.RED;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Collectible copy. The claim flag and the original inspection record stay with the controller. */
public final class ItemIceCreamCertificate extends Item {

    public ItemIceCreamCertificate() {
        setUnlocalizedName("othIceCertificate");
        setTextureName("123technology:ice_cream_certificate");
        setCreativeTab(CreativeTabsLoader.tabothtech);
        setMaxStackSize(1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        lines.add(RED + text("ote.icm.cert.issuer"));
        for (int i = 0; i < 4; i++) lines.add(text("ote.icm.cert." + i));
        lines.add(GREEN + text("ote.icm.cert.4"));
        lines.add(DARK_GRAY + text("ote.icm.cert.5"));
    }
}
