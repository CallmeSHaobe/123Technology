package com.newmaa.othtech.common.item.itemFoods;

import static com.newmaa.othtech.common.machine.icecream.IceOrder.SHOP_FLAVORS;
import static com.newmaa.othtech.utils.OTHChatFormatting.GRAY;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.ItemList;
import thaumcraft.common.lib.potions.PotionWarpWard;

/** One item with permanent metadata: twelve ice creams, then three ice pops. */
public final class ItemIceDessert extends ItemFood {

    public static final String NAME = "othIceDessert";
    private static final int LOG_ICE_POP = 12;

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemIceDessert() {
        // Vanilla restores hunger * modifier * 2 saturation points.
        super(6, 0.5F, false);
        setUnlocalizedName(NAME);
        setHasSubtypes(true);
        setMaxDamage(0);
        setAlwaysEdible();
        setCreativeTab(CreativeTabsLoader.tabothtech);
    }

    private static boolean valid(int meta) {
        return meta >= 0 && meta < SHOP_FLAVORS;
    }

    private static boolean usesOriginalNutrition(ItemStack stack) {
        int meta = stack.getItemDamage();
        return meta == LOG_ICE_POP || !valid(meta);
    }

    @Override
    public int func_150905_g(ItemStack stack) {
        return usesOriginalNutrition(stack) ? 4 : super.func_150905_g(stack);
    }

    @Override
    public float func_150906_h(ItemStack stack) {
        return usesOriginalNutrition(stack) ? 0.4F : super.func_150906_h(stack);
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        int meta = stack.getItemDamage();
        return super.getUnlocalizedName() + "." + (valid(meta) ? meta : "unknown");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister registry) {
        icons = new IIcon[SHOP_FLAVORS];
        for (int i = 0; i < icons.length; i++) {
            icons[i] = registry.registerIcon(OTHTechnology.MODID + ":icecream/" + i);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int meta) {
        return icons[valid(meta) ? meta : 0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tab, List entries) {
        for (int meta = 0; meta < SHOP_FLAVORS; meta++) entries.add(new ItemStack(item, 1, meta));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        int meta = stack.getItemDamage();
        if (valid(meta)) lines.add(GRAY + text("ote.icm.treat." + meta));
    }

    @Override
    protected void onFoodEaten(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return;
        switch (stack.getItemDamage()) {
            case 0:
                // The joke stays in the eater's own chat.
                player.addChatMessage(
                    new ChatComponentTranslation(
                        "chat.type.text",
                        player.getCommandSenderName(),
                        new ChatComponentTranslation("ote.icm.treat.biebie")));
                break;
            case 1:
                // Red Dog only promises an ingot on the wrapper.
                break;
            case 2:
                give(player, ItemList.Hatch_Energy_LV.get(2));
                break;
            case 3:
                effect(player, Potion.jump, 12, world.rand.nextInt(3));
                break;
            case 4:
                // The Chive Pocket tops off both bars after the normal serving.
                player.getFoodStats()
                    .addStats(20, 1F);
                break;
            case 5:
                effect(player, Potion.digSpeed, 15, 1);
                break;
            case 6:
                effect(player, Potion.nightVision, 30, 0);
                break;
            case 7:
                effect(player, Potion.moveSpeed, 12, 0);
                effect(player, Potion.digSpeed, 12, 0);
                effect(player, Potion.jump, 12, 0);
                break;
            case 8:
                world.playSoundAtEntity(player, OTHTechnology.MODID + ":machines.abstract_sanctum", 1.0F, 1.0F);
                break;
            case 9:
                effect(player, Potion.digSpeed, 5, 113);
                break;
            case 10:
                effect(player, Potion.resistance, 20, 0);
                break;
            case 11:
                effect(player, Potion.fireResistance, 30, 0);
                break;
            case LOG_ICE_POP:
                give(player, new ItemStack(Items.stick));
                break;
            case 13:
                effect(player, PotionWarpWard.instance, 12, 0);
                break;
            case 14:
                effect(player, Potion.moveSpeed, 12, 1);
                break;
            default:
                break;
        }
    }

    private static void effect(EntityPlayer player, Potion potion, int seconds, int amplifier) {
        player.addPotionEffect(new PotionEffect(potion.id, 20 * seconds, amplifier));
    }

    private static int count(EntityPlayer player, ItemStack reward) {
        int found = 0;
        for (ItemStack stack : player.inventory.mainInventory) {
            if (stack != null && stack.isItemEqual(reward) && ItemStack.areItemStackTagsEqual(stack, reward)) {
                found += stack.stackSize;
            }
        }
        return found;
    }

    private static void give(EntityPlayer player, ItemStack reward) {
        // In creative, vanilla reports success and zeros the remainder even when there is no room.
        int expected = player.capabilities.isCreativeMode ? count(player, reward) + reward.stackSize : 0;
        player.inventory.addItemStackToInventory(reward);
        if (expected > 0) reward.stackSize = expected - count(player, reward);
        if (reward.stackSize > 0) player.entityDropItem(reward, 0);
    }
}
