package com.newmaa.othtech.common.dimensions.corona;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;
import com.newmaa.othtech.common.dimensions.corona.CoronaSavedData.Site;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class CoronaLoader {

    public static Item CORE;
    public static Item LOCATOR;
    public static Block GATE;
    public static Block CREATIVE_GATE;
    public static Block RETURN_GATE;
    public static Block RELAY;
    static final String TEXTURES = OTHTechnology.MODID + ":corona/";

    private CoronaLoader() {}

    public static void preInit() {
        CORE = new ItemCoronaSignal(false);
        LOCATOR = new ItemCoronaSignal(true).setCreativeTab(CreativeTabsLoader.tabothtech);
        GATE = new BlockCorona(BlockCorona.Kind.GATE).setCreativeTab(CreativeTabsLoader.tabothtech);
        CREATIVE_GATE = new BlockCorona(BlockCorona.Kind.CREATIVE_GATE).setCreativeTab(CreativeTabsLoader.tabothtech);
        RETURN_GATE = new BlockCorona(BlockCorona.Kind.RETURN_GATE);
        RELAY = new BlockCorona(BlockCorona.Kind.RELAY);
        GameRegistry.registerItem(CORE, "corona_core");
        GameRegistry.registerItem(LOCATOR, "corona_locator");
        GameRegistry.registerBlock(GATE, "corona_gate");
        GameRegistry.registerBlock(RETURN_GATE, null, "corona_return_gate");
        GameRegistry.registerBlock(RELAY, null, "corona_relay");
        GameRegistry.registerBlock(CREATIVE_GATE, "corona_creative_gate");
        CoronaSignalPacket.register();
        InstituteEventHandler events = new InstituteEventHandler();
        MinecraftForge.EVENT_BUS.register(events);
        FMLCommonHandler.instance()
            .bus()
            .register(events);
    }

    @SideOnly(Side.CLIENT)
    public static void clientInit() {
        CoronaClientEffects effects = new CoronaClientEffects();
        MinecraftForge.EVENT_BUS.register(effects);
        FMLCommonHandler.instance()
            .bus()
            .register(effects);
    }

    static void say(EntityPlayer player, String key, Object... args) {
        player.addChatMessage(new ChatComponentTranslation("oth.corona." + key, args));
    }

    static ItemStack core(Site site) {
        ItemStack stack = new ItemStack(CORE);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("Institute", site.plan.id());
        tag.setLong("Started", site.start);
        tag.setInteger("OriginX", site.plan.x());
        tag.setInteger("OriginZ", site.plan.z());
        stack.setTagCompound(tag);
        return stack;
    }

    private static final class ItemCoronaSignal extends Item {

        private final boolean locator;

        ItemCoronaSignal(boolean locator) {
            this.locator = locator;
            String name = locator ? "locator" : "core";
            setUnlocalizedName("oth.corona." + name);
            setTextureName(TEXTURES + name);
            setMaxStackSize(1);
        }

        @Override
        public ItemStack onItemRightClick(ItemStack item, World world, EntityPlayer player) {
            if (locator && world instanceof WorldServer server && !(player instanceof FakePlayer)) {
                CoronaSites.locate(server, player, item);
            }
            return item;
        }

        @Override
        public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean held) {
            if (!locator || !held
                || world.isRemote
                || !stack.hasTagCompound()
                || !(entity instanceof EntityPlayer player)
                || player.ticksExisted % 20 != 0) return;
            NBTTagCompound tag = stack.getTagCompound();
            if (!tag.hasKey("LastTower")) return;
            Site site = CoronaSavedData.get(world).sites.get(tag.getLong("LastTower"));
            if (site == null || site.available()) return;
            // Also stop guiding other teams as soon as this signal has been extinguished.
            tag.removeTag("LastTower");
            tag.removeTag("SignalX");
            tag.removeTag("SignalZ");
            player.inventory.markDirty();
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean detailed) {
            NBTTagCompound tag = stack.getTagCompound();
            if (locator) {
                tooltip.add(StatCollector.translateToLocal("oth.corona.search"));
                tooltip.add(StatCollector.translateToLocal("oth.corona.core_filter"));
            } else if (tag != null && tag.hasKey("Institute")) {
                tooltip.add(StatCollector.translateToLocal("oth.corona.insert"));
                tooltip.add(
                    StatCollector.translateToLocalFormatted(
                        "oth.corona.origin",
                        tag.getInteger("OriginX"),
                        tag.getInteger("OriginZ")));
            } else {
                tooltip.add(StatCollector.translateToLocal("oth.corona.unbound"));
            }
        }
    }
}
