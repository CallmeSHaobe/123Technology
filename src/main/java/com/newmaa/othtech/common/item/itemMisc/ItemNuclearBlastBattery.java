package com.newmaa.othtech.common.item.itemMisc;

import java.util.List;
import java.util.Locale;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;

import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;
import com.newmaa.othtech.common.machine.machineclass.NuclearBlastCalculator;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.items.MetaGeneratedItem;
import ic2.api.item.ElectricItem;
import ic2.api.item.IElectricItem;
import ic2.api.item.IElectricItemManager;
import ic2.api.item.ISpecialElectricItem;

/** A normal one-amp battery except for the controller's explicit overcharge path. */
public final class ItemNuclearBlastBattery extends Item implements ISpecialElectricItem, IElectricItemManager {

    private static final String CHARGE_KEY = "NuclearBlastEU";

    ItemNuclearBlastBattery() {
        setUnlocalizedName("NuclearBlastBattery");
        setTextureName("123technology:nuclear_blast_battery_mark");
        setCreativeTab(CreativeTabsLoader.tabothtech);
        // Damage identifies the tier. Only NBT changes when the battery charges or discharges.
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(1);
    }

    public static void init() {
        ItemNuclearBlastBattery battery = new ItemNuclearBlastBattery();
        GameRegistry.registerItem(battery, "NuclearBlastBattery");
        for (NuclearBlastBatteryTier tier : NuclearBlastBatteryTier.values()) {
            tier.item.set(tier.stack(battery));
        }
    }

    private NuclearBlastBatteryTier tierOf(ItemStack stack) {
        if (stack == null || stack.getItem() != this) return null;
        return NuclearBlastBatteryTier.fromMeta(stack.getItemDamage());
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        NuclearBlastBatteryTier tier = tierOf(stack);
        return tier == null ? super.getUnlocalizedName(stack) : getUnlocalizedName() + GTValues.VN[tier.voltageTier];
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List items) {
        for (NuclearBlastBatteryTier tier : NuclearBlastBatteryTier.values()) {
            items.add(tier.stack(item));
        }
    }

    private static long storedEU(ItemStack stack) {
        return stack.hasTagCompound() ? Math.max(
            0L,
            stack.getTagCompound()
                .getLong(CHARGE_KEY))
            : 0L;
    }

    private static void setStoredEU(ItemStack stack, long amount) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        stack.getTagCompound()
            .setLong(CHARGE_KEY, amount);
    }

    public void chargeFromBlast(ItemStack stack, long recoveredEU) {
        NuclearBlastBatteryTier tier = tierOf(stack);
        if (tier == null || stack.stackSize != 1 || recoveredEU <= 0) return;
        long stored = storedEU(stack);
        long room = NuclearBlastCalculator.chargeRoom(stored, tier.capacityEU, true);
        setStoredEU(stack, stored + Math.min(recoveredEU, room));
    }

    @Override
    public double charge(ItemStack stack, double amount, int sourceTier, boolean ignoreLimit, boolean simulate) {
        NuclearBlastBatteryTier tier = tierOf(stack);
        if (tier == null || stack.stackSize != 1 || sourceTier < tier.voltageTier || !(amount > 0)) return 0;
        long stored = storedEU(stack);
        long room = NuclearBlastCalculator.chargeRoom(stored, tier.capacityEU, false);
        long accepted = Math.min(room, limit(tier.voltageTier, amount, ignoreLimit));
        if (!simulate && accepted > 0) setStoredEU(stack, stored + accepted);
        return accepted;
    }

    @Override
    public double discharge(ItemStack stack, double amount, int sinkTier, boolean ignoreLimit, boolean externally,
        boolean simulate) {
        NuclearBlastBatteryTier tier = tierOf(stack);
        if (tier == null || stack.stackSize != 1 || sinkTier < tier.voltageTier || !(amount > 0)) return 0;
        long stored = storedEU(stack);
        long sent = Math.min(stored, limit(tier.voltageTier, amount, ignoreLimit));
        if (!simulate && sent > 0) setStoredEU(stack, stored - sent);
        return sent;
    }

    private static long limit(int tier, double amount, boolean ignoreLimit) {
        return ignoreLimit ? (long) amount : Math.min(GTValues.V[tier], (long) amount);
    }

    @Override
    public double getCharge(ItemStack stack) {
        return tierOf(stack) == null ? 0 : storedEU(stack);
    }

    @Override
    public double getMaxCharge(ItemStack stack) {
        NuclearBlastBatteryTier tier = tierOf(stack);
        return tier == null ? 0 : tier.capacityEU;
    }

    @Override
    public double getTransferLimit(ItemStack stack) {
        NuclearBlastBatteryTier tier = tierOf(stack);
        return tier == null ? 0 : GTValues.V[tier.voltageTier];
    }

    @Override
    public int getTier(ItemStack stack) {
        NuclearBlastBatteryTier tier = tierOf(stack);
        return tier == null ? Integer.MAX_VALUE : tier.voltageTier;
    }

    @Override
    public IElectricItemManager getManager(ItemStack stack) {
        return this;
    }

    @Override
    public boolean canProvideEnergy(ItemStack stack) {
        return tierOf(stack) != null && stack.stackSize == 1;
    }

    @Override
    public Item getChargedItem(ItemStack stack) {
        return this;
    }

    @Override
    public Item getEmptyItem(ItemStack stack) {
        return this;
    }

    @Override
    public boolean canUse(ItemStack stack, double amount) {
        return amount >= 0 && canProvideEnergy(stack) && storedEU(stack) >= amount;
    }

    @Override
    public boolean use(ItemStack stack, double amount, EntityLivingBase entity) {
        if (!canProvideEnergy(stack) || !(amount >= 0)) return false;
        if (entity instanceof EntityPlayer player && player.capabilities.isCreativeMode) return true;
        chargeFromArmor(stack, entity);
        if (!canUse(stack, amount)) return false;
        if (amount > 0) setStoredEU(stack, storedEU(stack) - (long) Math.ceil(amount));
        return true;
    }

    @Override
    public void chargeFromArmor(ItemStack stack, EntityLivingBase entity) {
        NuclearBlastBatteryTier tier = tierOf(stack);
        if (tier == null || entity == null || entity.worldObj.isRemote || stack.stackSize != 1) return;
        for (int slot = 1; slot <= 4; ++slot) {
            long room = tier.capacityEU - storedEU(stack);
            if (room <= 0) break;
            ItemStack armor = entity.getEquipmentInSlot(slot);
            if (armor == null || armor == stack
                || !(armor.getItem() instanceof IElectricItem source)
                || !source.canProvideEnergy(armor)
                || source.getTier(armor) < tier.voltageTier) continue;
            double offered = ElectricItem.manager.discharge(armor, room, Integer.MAX_VALUE, true, true, false);
            charge(stack, offered, tier.voltageTier, true, false);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean advanced) {
        NuclearBlastBatteryTier tier = tierOf(stack);
        if (tier != null) tooltip.add(String.format(Locale.ROOT, "%,d / %,d EU", storedEU(stack), tier.capacityEU));
    }

    @Override
    public String getToolTip(ItemStack stack) {
        // IC2's NEI handler would append a second line after addInformation.
        return null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderPasses(int meta) {
        return 2;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconIndex(ItemStack stack) {
        return getIcon(stack, 0);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int meta) {
        return batteryIcon(NuclearBlastBatteryTier.fromMeta(meta), 0);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int meta, int pass) {
        return pass == 0 ? getIconFromDamage(meta) : itemIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        return pass == 0 && stack != null ? batteryIcon(tierOf(stack), storedEU(stack)) : itemIcon;
    }

    @SideOnly(Side.CLIENT)
    private IIcon batteryIcon(NuclearBlastBatteryTier tier, long charge) {
        if (tier == null) return itemIcon;
        // Use GT's current atlas entries so resource reloads and texture packs still work.
        ItemList battery = tier.iconSource;
        if (!battery.hasBeenSet()) return itemIcon;
        ItemStack reference = battery.get(1L);
        if (reference == null || !(reference.getItem() instanceof MetaGeneratedItem meta)) return itemIcon;
        int index = reference.getItemDamage() - meta.mOffset;
        if (meta.mIconList == null || index < 0 || index >= meta.mIconList.length) return itemIcon;
        IIcon[] icons = meta.mIconList[index];
        long capacityEU = tier.capacityEU;
        int frame = charge == 0 ? 1 : charge >= capacityEU ? 8 : 7 - (int) ((capacityEU - charge) * 6 / capacityEU);
        return icons != null && frame < icons.length && icons[frame] != null ? icons[frame] : itemIcon;
    }
}
