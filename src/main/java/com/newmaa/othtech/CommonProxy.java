package com.newmaa.othtech;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import com.newmaa.othtech.common.blocks.BlockRocketRender;
import com.newmaa.othtech.common.dialogue.AyanamiDialogueNetwork;
import com.newmaa.othtech.common.dimensions.ross123b.Ross123bBiomeMigration;
import com.newmaa.othtech.common.dimensions.ross123b.Ross123bSpawnHandler;
import com.newmaa.othtech.common.entity.EntityAyanami;
import com.newmaa.othtech.common.entity.EntityLoader;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiHostileTargeting;
import com.newmaa.othtech.common.entity.droneclass.DroneChunkLoader;
import com.newmaa.othtech.common.item.ItemLoader;
import com.newmaa.othtech.common.machine.machineclass.hyperology.RPGiveCommand;
import com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmReviewCommand;
import com.newmaa.othtech.common.machine.single.WarpTaintSavedData;
import com.newmaa.othtech.event.EventEvaPlugCrash;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLLoadCompleteEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import gregtech.api.enums.Mods;

public class CommonProxy {

    public void openMusicPlayer(net.minecraft.item.ItemStack stack, boolean quick) {}

    public boolean playingMusic(java.util.UUID id) {
        return false;
    }

    public static final Block RocketRenderBlock = new BlockRocketRender();

    public void preInit(FMLPreInitializationEvent event) {
        DroneChunkLoader.register(
            cpw.mods.fml.common.Loader.instance()
                .getIndexedModList()
                .get(OTHTechnology.MODID)
                .getMod());
    }

    public void init(FMLInitializationEvent event) {
        new EntityLoader();
        AyanamiDialogueNetwork.register();
        com.newmaa.othtech.common.machine.icecream.IceShopFront.register();
        com.newmaa.othtech.network.music.PortablePlayerNetwork.register();
        com.newmaa.othtech.network.music.BroadcastNetwork.register();
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new EventEvaPlugCrash());
        MinecraftForge.EVENT_BUS.register(new AyanamiHostileTargeting());
        MinecraftForge.EVENT_BUS.register(new Ross123bSpawnHandler());
        MinecraftForge.EVENT_BUS.register(new Ross123bBiomeMigration());
        ItemLoader.itemTrueEndOfReincarnation.registerEvents();
        if (Mods.Thaumcraft.isModLoaded()) WarpTaintSavedData.register();
    }

    public void postInit(FMLPostInitializationEvent event) {}

    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new EventEvaPlugCrash.Command());
        event.registerServerCommand(new MicrocosmReviewCommand());
        event.registerServerCommand(new RPGiveCommand());
    }

    public Object createAyanamiHandGui(EntityPlayer player, EntityAyanami npc) {
        return null;
    }

    public void spawnEva00Smoke(World world, boolean dense, double x, double y, double z, double vx, double vy,
        double vz) {}

    public void queueAyanamiReply(int dimension, int entityId, String text) {}

    public void queueAyanamiLocalReply(int dimension, int entityId, String key) {}

    public void queueAyanamiAmbientReply(int dimension, int entityId, String text, boolean localize) {}

    public void onLoadComplete(FMLLoadCompleteEvent event) {}
}
