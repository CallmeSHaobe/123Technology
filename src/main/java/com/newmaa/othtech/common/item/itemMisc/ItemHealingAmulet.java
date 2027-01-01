package com.newmaa.othtech.common.item.itemMisc;

import static com.newmaa.othtech.utils.OTHChatFormatting.GRAY;
import static com.newmaa.othtech.utils.OTHChatFormatting.GREEN;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.FoodStats;

import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;

import baubles.api.BaubleType;
import baubles.api.BaublesApi;
import baubles.api.expanded.BaubleExpandedSlots;
import baubles.api.expanded.IBaubleExpanded;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import squeek.applecore.api.AppleCoreAPI;

public final class ItemHealingAmulet extends Item implements IBaubleExpanded {

    public static final String REGISTRY_NAME = "itemHealingAmulet";
    private static final int INTERVAL = 20;
    private static final float SATURATION = 1.0F;
    private static final int REGEN_AMPLIFIER = 9; // Regeneration X
    private final Map<EntityPlayer, Integer> lastFeedTick = new WeakHashMap<>();

    public ItemHealingAmulet() {
        setMaxStackSize(1);
        setCreativeTab(CreativeTabsLoader.tabothtech);
        setUnlocalizedName(REGISTRY_NAME);
        setTextureName("123technology:" + REGISTRY_NAME);
    }

    @Override
    public BaubleType getBaubleType(ItemStack stack) {
        return BaubleType.AMULET;
    }

    @Override
    public String[] getBaubleTypes(ItemStack stack) {
        return new String[] { BaubleExpandedSlots.amuletType };
    }

    // A universal slot can hold a second copy. Only the first worn amulet supplies food.
    public static ItemStack findWorn(EntityPlayer player) {
        IInventory baubles = BaublesApi.getBaubles(player);
        if (baubles == null) return null;
        for (int i = 0; i < baubles.getSizeInventory(); i++) {
            ItemStack stack = baubles.getStackInSlot(i);
            if (stack != null && stack.getItem() instanceof ItemHealingAmulet) return stack;
        }
        return null;
    }

    private static void maintainEffects(EntityLivingBase wearer) {
        if (wearer.isPotionActive(Potion.hunger)) wearer.removePotionEffect(Potion.hunger.id);
        // At full health let our short effect expire without clearing other sources of regeneration.
        if (wearer.getHealth() >= wearer.getMaxHealth()) return;

        PotionEffect regen = wearer.getActivePotionEffect(Potion.regeneration);
        if (regen == null || regen.getAmplifier() < REGEN_AMPLIFIER
            || (regen.getAmplifier() == REGEN_AMPLIFIER && regen.getDuration() <= 5)) {
            wearer.addPotionEffect(new PotionEffect(Potion.regeneration.id, INTERVAL, REGEN_AMPLIFIER, true));
        }
    }

    @Override
    public void onWornTick(ItemStack stack, EntityLivingBase wearer) {
        if (!(wearer instanceof EntityPlayer player) || player.worldObj.isRemote || !player.isEntityAlive()) return;
        maintainEffects(player);
        int tick = player.ticksExisted;
        if (tick % INTERVAL != 0 || findWorn(player) != stack) return;
        // Baubles can tick the same player more than once, even after a slot swap.
        Integer previous = lastFeedTick.put(player, tick);
        if (previous != null && previous == tick) return;

        // addStats fires AppleCore's FoodStatsAddition, which pulls non-food nutrition toward 50%.
        FoodStats food = player.getFoodStats();
        int hunger = food.getFoodLevel();
        if (hunger < 20) {
            hunger++;
            AppleCoreAPI.mutator.setHunger(player, hunger);
        }
        float saturation = food.getSaturationLevel();
        if (saturation < hunger) AppleCoreAPI.mutator.setSaturation(player, Math.min(hunger, saturation + SATURATION));
    }

    @Override
    public boolean canEquip(ItemStack stack, EntityLivingBase wearer) {
        return wearer instanceof EntityPlayer;
    }

    @Override
    public boolean canUnequip(ItemStack stack, EntityLivingBase wearer) {
        return true;
    }

    @Override
    public void onEquipped(ItemStack stack, EntityLivingBase wearer) {
        if (!wearer.worldObj.isRemote && wearer.isEntityAlive()) maintainEffects(wearer);
    }

    @Override
    public void onUnequipped(ItemStack stack, EntityLivingBase wearer) {}

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean advanced) {
        tooltip.add(GREEN + text("tt.healingAmulet.restore"));
        tooltip.add(GRAY + text("tt.healingAmulet.flavor"));
    }
}
