package com.newmaa.othtech.common.item.itemMisc;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;
import com.newmaa.othtech.common.item.itemsHelper.BlackSunTooltips;
import com.newmaa.othtech.common.materials.OTHMaterials;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;

/** Stable local metadata. Crystal grades deliberately have no automatic ore-dictionary conversions. */
public final class ItemBlackSunComponent extends Item {

    private static final String[] NAMES = { "solaronDust", "solaronIngot", "crystalMote", "chipped", "flawed",
        "crystal", "flawless", "exquisite", "crystalDust", "crushed", "purified", "conjugate", "solaronCrushed",
        "solaronPurified", "solaronPlate", "solaronFrame" };
    private final OTHItemList[] components = new OTHItemList[NAMES.length];
    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    private ItemBlackSunComponent() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setCreativeTab(CreativeTabsLoader.tabothtech);
    }

    public static void init() {
        ItemBlackSunComponent instance = new ItemBlackSunComponent();
        GameRegistry.registerItem(instance, "blackSunComponents");
        instance.bind(2, OTHItemList.SolarCrystalMote);
        instance.bind(3, OTHItemList.SolarCrystalChipped);
        instance.bind(4, OTHItemList.SolarCrystalFlawed);
        instance.bind(5, OTHItemList.SolarCrystal);
        instance.bind(6, OTHItemList.SolarCrystalFlawless);
        instance.bind(7, OTHItemList.SolarCrystalExquisite);
        instance.bind(11, OTHItemList.PhaseConjugateCore);
    }

    private void bind(int meta, OTHItemList entry) {
        components[meta] = entry.set(new ItemStack(this, 1, meta));
    }

    // Registering even a GT association for a legacy stack makes NEI list it as a recipe alternative.
    private static ItemStack legacyReplacement(int meta) {
        return switch (meta) {
            case 0 -> GTOreDictUnificator.get(OrePrefixes.dust, OTHMaterials.Solaron, 1);
            case 1 -> GTOreDictUnificator.get(OrePrefixes.ingot, OTHMaterials.Solaron, 1);
            case 8 -> GTOreDictUnificator.get(OrePrefixes.dust, OTHMaterials.SolarCoreCrystal, 1);
            case 9 -> GTOreDictUnificator.get(OrePrefixes.crushed, OTHMaterials.SolarCoreCrystal, 1);
            case 10 -> GTOreDictUnificator.get(OrePrefixes.crushedPurified, OTHMaterials.SolarCoreCrystal, 1);
            case 12 -> GTOreDictUnificator.get(OrePrefixes.crushed, OTHMaterials.Solaron, 1);
            case 13 -> GTOreDictUnificator.get(OrePrefixes.crushedPurified, OTHMaterials.Solaron, 1);
            case 14 -> GTOreDictUnificator.get(OrePrefixes.plate, OTHMaterials.Solaron, 1);
            default -> null; // The retired frame (15) has no GT equivalent.
        };
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean held) {
        int meta = stack.getItemDamage();
        if (world.isRemote || meta < 0
            || meta >= components.length
            || components[meta] != null
            || !(entity instanceof EntityPlayer player)
            || slot < 0
            || slot >= player.inventory.mainInventory.length
            || player.inventory.mainInventory[slot] != stack) return;
        ItemStack form = legacyReplacement(meta);
        if (!GTUtility.isStackValid(form)) return;
        form.stackSize = stack.stackSize;
        if (stack.hasTagCompound()) form.setTagCompound(
            (NBTTagCompound) stack.getTagCompound()
                .copy());
        player.inventory.setInventorySlotContents(slot, form);
        player.inventory.markDirty();
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        int meta = stack.getItemDamage();
        return "item.oth.blacksun." + (meta >= 0 && meta < NAMES.length ? NAMES[meta] : "unknown");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> lines, boolean detailed) {
        int meta = stack.getItemDamage();
        if (meta >= 0 && meta < NAMES.length) BlackSunTooltips.append(lines, NAMES[meta]);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        icons = new IIcon[NAMES.length];
        for (int i = 0; i < icons.length; i++) icons[i] = register.registerIcon("123technology:blacksun/" + NAMES[i]);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int meta) {
        return icons[meta >= 0 && meta < icons.length ? meta : 0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubItems(Item item, CreativeTabs tab, List items) {
        for (OTHItemList component : components) {
            if (component != null) items.add(component.get(1));
        }
    }
}
