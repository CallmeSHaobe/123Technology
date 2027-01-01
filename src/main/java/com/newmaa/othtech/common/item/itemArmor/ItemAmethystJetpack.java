package com.newmaa.othtech.common.item.itemArmor;

import static com.newmaa.othtech.utils.OTHChatFormatting.GOLD;
import static com.newmaa.othtech.utils.OTHChatFormatting.GRAY;
import static com.newmaa.othtech.utils.OTHChatFormatting.GREEN;
import static com.newmaa.othtech.utils.OTHChatFormatting.RED;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraftforge.common.ISpecialArmor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;

import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.api.item.ElectricItem;
import ic2.api.item.IElectricItem;
import ic2.api.util.IKeyboard;
import ic2.api.util.Keys;
import ic2.core.IC2;

public final class ItemAmethystJetpack extends ItemArmor implements IElectricItem, ISpecialArmor {

    public static final String REGISTRY_NAME = "itemAmethystJetpack";
    private static final int CAPACITY = 300_000;
    private static final int FLIGHT_COST = 10;
    private static final int HOVER_COST = 9;
    private static final int BOOST_COST = 30;
    private static final String HOVER = "hoverMode";
    private static final String SWITCH_HELD = "hoverSwitchHeld";

    public ItemAmethystJetpack() {
        super(ArmorMaterial.DIAMOND, 0, 1);
        setUnlocalizedName(REGISTRY_NAME);
        setTextureName("123technology:" + REGISTRY_NAME);
        setCreativeTab(CreativeTabsLoader.tabothtech);
        setMaxDamage(27);
        setNoRepair();
        MinecraftForge.EVENT_BUS.register(this);
    }

    private boolean equipped(EntityLivingBase wearer) {
        ItemStack chest = wearer.getEquipmentInSlot(3);
        return chest != null && chest.getItem() == this;
    }

    // Check the chest slot at impact, independently of charge and flight controls.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onFall(LivingFallEvent event) {
        if (equipped(event.entityLiving)) event.setCanceled(true);
    }

    // Some blocks and mods deal fall damage directly without posting LivingFallEvent.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onFallDamage(LivingAttackEvent event) {
        if ("fall".equals(event.source.getDamageType()) && equipped(event.entityLiving)) event.setCanceled(true);
    }

    private static boolean isHovering(ItemStack stack) {
        return stack.hasTagCompound() && stack.getTagCompound()
            .getBoolean(HOVER);
    }

    private static void updateHoverSwitch(EntityPlayer player, ItemStack stack, boolean pressed) {
        NBTTagCompound tag = stack.getTagCompound();
        if (pressed == (tag != null && tag.getBoolean(SWITCH_HELD))) return;
        if (!pressed) {
            tag.removeTag(SWITCH_HELD);
            return;
        }
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        boolean hover = !tag.getBoolean(HOVER);
        tag.setBoolean(HOVER, hover);
        tag.setBoolean(SWITCH_HELD, true);
        player.addChatMessage(new ChatComponentTranslation(hover ? "tt.amethystJetpack.on" : "tt.amethystJetpack.off"));
    }

    @Override
    public void onArmorTick(World world, EntityPlayer player, ItemStack stack) {
        if (player.getCurrentArmor(2) != stack || player.capabilities.isFlying || player.isRiding()) return;
        IKeyboard keys = Keys.instance;
        if (keys == null) return;
        boolean jump = keys.isJumpKeyDown(player);
        if (!world.isRemote) updateHoverSwitch(player, stack, jump && keys.isModeSwitchKeyDown(player));

        boolean hover = isHovering(stack);
        if (!jump && (!hover || player.onGround)) return;
        boolean forward = keys.isForwardKeyDown(player);
        boolean sneak = keys.isSneakKeyDown(player);
        boolean creative = player.capabilities.isCreativeMode;
        double charge = creative ? CAPACITY : ElectricItem.manager.getCharge(stack);
        int cost = hover ? HOVER_COST : FLIGHT_COST;
        if (charge < cost) return;
        boolean verticalInput = hover && jump != sneak;
        boolean boost = (forward || verticalInput) && keys.isBoostKeyDown(player) && charge >= cost + BOOST_COST;
        if (boost) cost += BOOST_COST;

        // Only the server spends EU. Predict the same movement locally, at any altitude.
        if (!world.isRemote) {
            if (!creative && !player.onGround
                && ElectricItem.manager.discharge(stack, cost, Integer.MAX_VALUE, true, false, false) < cost) return;
            IC2.platform.resetPlayerInAirTime(player);
        }
        double power = Math.min(1.0, charge / (CAPACITY * 0.02));
        if (forward) {
            float extra = boost ? (hover ? 0.04F : 0.05F) : 0.0F;
            float thrust = hover ? 0.582F : 0.204F;
            player.moveFlying(0, (float) ((thrust + extra) * power), 0.02F + extra);
        }
        double target = 0.6;
        if (hover) {
            double speed = boost ? 0.30 : 0.15;
            target = verticalInput ? (jump ? speed : -speed) : 0;
        }
        // Approach the hover target without cancelling existing upward momentum in one tick.
        double previous = player.motionY;
        player.motionY = Math.min(previous + 0.17 * power, Math.max(previous, target));
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return "123technology:textures/armor/amethyst_jetpack_1.png";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tab, List<ItemStack> items) {
        ItemStack full = new ItemStack(this);
        ElectricItem.manager.charge(full, CAPACITY, Integer.MAX_VALUE, true, false);
        items.add(full);
        items.add(new ItemStack(this, 1, getMaxDamage()));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean advanced) {
        boolean hover = isHovering(stack);
        tooltip.add(
            GOLD + format(hover ? "tt.amethystJetpack.hoverOn" : "tt.amethystJetpack.hoverOff", hover ? GREEN : RED));
        tooltip.add(GRAY + text("tt.amethystJetpack.charge"));
        tooltip.add(GREEN + text("tt.amethystJetpack.fall"));
    }

    @Override
    public double getMaxCharge(ItemStack stack) {
        return CAPACITY;
    }

    @Override
    public int getTier(ItemStack stack) {
        return 2;
    }

    @Override
    public double getTransferLimit(ItemStack stack) {
        return 500;
    }

    @Override
    public boolean canProvideEnergy(ItemStack stack) {
        return false;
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
    public ArmorProperties getProperties(EntityLivingBase entity, ItemStack stack, DamageSource source, double damage,
        int slot) {
        // Match vanilla chestplate protection without treating the EU bar as armor durability.
        if (source.isUnblockable()) return new ArmorProperties(0, 0, 0);
        return new ArmorProperties(0, damageReduceAmount / 25.0, Integer.MAX_VALUE);
    }

    @Override
    public int getArmorDisplay(EntityPlayer player, ItemStack stack, int slot) {
        return damageReduceAmount;
    }

    @Override
    public void damageArmor(EntityLivingBase entity, ItemStack stack, DamageSource source, int damage, int slot) {}

    @Override
    public int getItemEnchantability() {
        return 0;
    }

    @Override
    public boolean getIsRepairable(ItemStack stack, ItemStack material) {
        return false;
    }
}
