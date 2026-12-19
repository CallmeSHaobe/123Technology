package com.newmaa.othtech.common.item.itemMisc;

import java.util.List;
import java.util.UUID;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;
import com.newmaa.othtech.common.music.device.PortablePlayerPower;
import com.newmaa.othtech.utils.OTHLocalization;

import baubles.api.BaubleType;
import baubles.api.expanded.BaubleExpandedSlots;
import baubles.api.expanded.IBaubleExpanded;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.api.item.ElectricItem;
import ic2.api.item.IElectricItemManager;
import ic2.api.item.ISpecialElectricItem;

@Optional.Interface(modid = "Baubles|Expanded", iface = "baubles.api.expanded.IBaubleExpanded")
public final class ItemPortableMusicPlayer extends Item implements ISpecialElectricItem, IBaubleExpanded {

    @SideOnly(Side.CLIENT)
    private IIcon active;

    public ItemPortableMusicPlayer() {
        setMaxStackSize(1);
        setCreativeTab(CreativeTabsLoader.tabothtech);
        setUnlocalizedName("itemPortableMusicPlayer");
        setTextureName("123technology:itemPortableMusicPlayer");
    }

    public boolean canProvideEnergy(ItemStack stack) {
        return false;
    }

    public Item getChargedItem(ItemStack stack) {
        return this;
    }

    public Item getEmptyItem(ItemStack stack) {
        return this;
    }

    public double getMaxCharge(ItemStack stack) {
        return PortablePlayerPower.CAPACITY;
    }

    public int getTier(ItemStack stack) {
        return 1;
    }

    public double getTransferLimit(ItemStack stack) {
        return 32;
    }

    public IElectricItemManager getManager(ItemStack stack) {
        return ElectricItem.rawManager;
    }

    @Override
    @Optional.Method(modid = "Baubles|Expanded")
    public BaubleType getBaubleType(ItemStack stack) {
        return BaubleType.BELT;
    }

    @Override
    public String[] getBaubleTypes(ItemStack stack) {
        return new String[] { BaubleExpandedSlots.universalType };
    }

    @Override
    public boolean canEquip(ItemStack stack, EntityLivingBase wearer) {
        return true;
    }

    @Override
    public boolean canUnequip(ItemStack stack, EntityLivingBase wearer) {
        return true;
    }

    // The existing server lease follows the device, including while it changes slots.
    @Override
    public void onWornTick(ItemStack stack, EntityLivingBase wearer) {}

    @Override
    public void onEquipped(ItemStack stack, EntityLivingBase wearer) {}

    @Override
    public void onUnequipped(ItemStack stack, EntityLivingBase wearer) {}

    public static UUID id(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemPortableMusicPlayer) || !stack.hasTagCompound())
            return null;
        NBTTagCompound nbt = stack.getTagCompound();
        return nbt.hasKey("othPlayerHi", 4) && nbt.hasKey("othPlayerLo", 4)
            ? new UUID(nbt.getLong("othPlayerHi"), nbt.getLong("othPlayerLo"))
            : null;
    }

    public static UUID assign(ItemStack stack) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        UUID id = UUID.randomUUID();
        stack.getTagCompound()
            .setLong("othPlayerHi", id.getMostSignificantBits());
        stack.getTagCompound()
            .setLong("othPlayerLo", id.getLeastSignificantBits());
        return id;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) OTHTechnology.proxy.openMusicPlayer(stack, player.isSneaking());
        return stack;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        super.registerIcons(r);
        active = r.registerIcon("123technology:itemPortableMusicPlayer_on");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconIndex(ItemStack stack) {
        return OTHTechnology.proxy.playingMusic(id(stack)) ? active : itemIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        return getIconIndex(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        lines.add(OTHLocalization.text("oth.music.tooltip"));
        lines.add(OTHLocalization.text("oth.music.wearable"));
        lines.add("LV  |  " + (int) ElectricItem.manager.getCharge(stack) + " / 100000 EU  |  1 EU/t");
    }
}
