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
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;
import com.newmaa.othtech.common.item.itemsHelper.BlackSunTooltips;
import com.newmaa.othtech.common.materials.OTHMaterials;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;

/** Stable local metadata. Crystal grades deliberately have no automatic ore-dictionary conversions. */
public final class ItemBlackSunComponent extends Item {

    private static final String[] NAMES = { "solaronDust", "solaronIngot", "crystalMote", "chipped", "flawed",
        "crystal", "flawless", "exquisite", "crystalDust", "crushed", "purified", "conjugate", "solaronCrushed",
        "solaronPurified", "solaronPlate", "solaronFrame" };
    public static final String[] FLUIDS = { "solaron", "excited", "degenerate", "superstable", "void", "polar",
        "condensate" };
    // The two solar fluids and Nullity already have full-colour animated sprites.
    private static final int[] COLORS = { 0xffffff, 0xffffff, 0x8673ff, 0xcb64ff, 0xffffff, 0x39eed5, 0xff6277 };
    private static ItemBlackSunComponent instance;
    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    private ItemBlackSunComponent() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setCreativeTab(CreativeTabsLoader.tabothtech);
    }

    public static void init() {
        instance = new ItemBlackSunComponent();
        GameRegistry.registerItem(instance, "blackSunComponents");
        for (int i = 0; i < FLUIDS.length; i++) {
            final int color = COLORS[i];
            Fluid f = new Fluid("oth.blacksun." + FLUIDS[i]) {

                @Override
                public int getColor() {
                    return 0xff000000 | color;
                }
            };
            f.setLuminosity(i == 4 ? 0 : 10)
                .setTemperature(temperatureKelvin(FLUIDS[i]));
            if (!FluidRegistry.registerFluid(f)) throw new IllegalStateException("Duplicate fluid " + f.getName());
            if (i == 0) {
                OTHMaterials.Solaron.mStandardMoltenFluid = f;
                Materials.FLUID_MAP.put(f, OTHMaterials.Solaron);
            }
        }
    }

    private static int temperatureKelvin(String fluid) {
        return switch (fluid) {
            case "solaron" -> 12_000_000;
            case "excited" -> 15_000_000;
            case "degenerate" -> 20_000_000;
            case "condensate" -> 10_000_000;
            default -> 300;
        };
    }

    private static boolean isLocalPart(int meta) {
        return (meta >= 2 && meta <= 7) || meta == 11;
    }

    // Registering even a GT association for a legacy stack makes NEI list it as a recipe alternative.
    private static ItemStack generatedForm(int meta) {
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

    public static ItemStack part(int meta, int count) {
        if (isLocalPart(meta)) return new ItemStack(instance, count, meta);
        if (meta < 0 || meta >= 15) throw new IllegalArgumentException("Invalid Black Sun component " + meta);
        ItemStack form = generatedForm(meta);
        if (!GTUtility.isStackValid(form)) throw new IllegalStateException("Missing GT form for " + NAMES[meta]);
        return GTUtility.copyAmount(count, form);
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean held) {
        if (world.isRemote || isLocalPart(stack.getItemDamage())
            || !(entity instanceof EntityPlayer player)
            || slot < 0
            || slot >= player.inventory.mainInventory.length
            || player.inventory.mainInventory[slot] != stack) return;
        ItemStack form = generatedForm(stack.getItemDamage());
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
        for (int i = 0; i < NAMES.length; i++) {
            if (isLocalPart(i)) items.add(part(i, 1));
        }
    }
}
