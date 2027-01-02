package com.newmaa.othtech;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.particle.EntitySmokeFX;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.IModelCustom;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.newmaa.othtech.client.AngelicaStartupReload;
import com.newmaa.othtech.client.AyanamiDialogueClient;
import com.newmaa.othtech.client.CosmicSoCRenderer;
import com.newmaa.othtech.client.OTEEntangledFluidRenderer;
import com.newmaa.othtech.client.OTEMaterialRenderEffects;
import com.newmaa.othtech.client.OTEVoidNexusClientEffects;
import com.newmaa.othtech.client.PoweredElytraSpeedHud;
import com.newmaa.othtech.client.PoweredElytraTrail;
import com.newmaa.othtech.client.SpeakingStoneClient;
import com.newmaa.othtech.client.effects.IceShopRenderer;
import com.newmaa.othtech.client.music.ambient.RossMusicController;
import com.newmaa.othtech.client.music.output.BackgroundMusicClient;
import com.newmaa.othtech.client.music.portable.PortablePlayerClient;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.blocks.deepseiko.TEDeepSeikoHolo;
import com.newmaa.othtech.common.blocks.fluids.BlackSunFluids;
import com.newmaa.othtech.common.blocks.fluids.LiquidSmog;
import com.newmaa.othtech.common.blocks.fluids.RossFluids;
import com.newmaa.othtech.common.blocks.te.OTEEva00EntryPlug;
import com.newmaa.othtech.common.dimensions.sky.RossFogHandler;
import com.newmaa.othtech.common.dimensions.sky.SkyProviderHandler;
import com.newmaa.othtech.common.entity.EntityAyanami;
import com.newmaa.othtech.common.entity.EntityDogBlue;
import com.newmaa.othtech.common.entity.EntityDogRed;
import com.newmaa.othtech.common.entity.EntityDogYellow;
import com.newmaa.othtech.common.entity.EntityEva00EntryPlug;
import com.newmaa.othtech.common.entity.EntityFakePlayer;
import com.newmaa.othtech.common.entity.EntityLonginus;
import com.newmaa.othtech.common.entity.EntityNukeThrowable;
import com.newmaa.othtech.common.entity.EntityPositronShot;
import com.newmaa.othtech.common.entity.EntitySuicideDrone;
import com.newmaa.othtech.common.item.ItemLoader;
import com.newmaa.othtech.common.item.itemArmor.ItemHelmTallHatRender;
import com.newmaa.othtech.common.item.itemBlock.ItemModelAsukaRender;
import com.newmaa.othtech.common.item.itemBlock.ItemModelAyanamiRender;
import com.newmaa.othtech.common.item.itemBlock.ItemModelTallHatRender;
import com.newmaa.othtech.common.item.itemMisc.ItemSuicideDrone;
import com.newmaa.othtech.common.item.itemWeapons.RenderPositronCannon;
import com.newmaa.othtech.common.machine.OTEHyperologyPart;
import com.newmaa.othtech.common.machine.OTEMicrocosmCabinet;
import com.newmaa.othtech.common.machine.machineclass.OTHBlackSunMachineBase;
import com.newmaa.othtech.common.materials.OTHMaterials;
import com.newmaa.othtech.common.render.eva.RenderAyanamiEntity;
import com.newmaa.othtech.common.render.eva.RenderAyanamiModel;
import com.newmaa.othtech.common.render.eva.RenderEva00EntryPlug;
import com.newmaa.othtech.common.render.eva.RenderEva00EntryPlugTile;
import com.newmaa.othtech.common.render.eva.RenderLonginus;
import com.newmaa.othtech.common.render.eva.RenderLonginusItem;
import com.newmaa.othtech.common.render.eva.RenderPositronShot;
import com.newmaa.othtech.common.render.misc.RenderDogColored;
import com.newmaa.othtech.common.render.misc.RenderDrone;
import com.newmaa.othtech.common.render.misc.RenderPlayer;
import com.newmaa.othtech.common.render.misc.RenderRiceBowl;
import com.newmaa.othtech.common.render.misc.RenderRocketRenderOTH;
import com.newmaa.othtech.common.render.misc.RenderSuicideDrone;

import codechicken.nei.api.API;
import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gregtech.api.enums.GTValues;

public class ClientProxy extends CommonProxy {

    @Override
    public void openMusicPlayer(net.minecraft.item.ItemStack stack, boolean quick) {
        PortablePlayerClient.instance.open(stack, quick);
    }

    @Override
    public boolean playingMusic(java.util.UUID id) {
        return PortablePlayerClient.instance != null && PortablePlayerClient.instance.playing(id);
    }

    public static IModelCustom objHelmetRaw;
    public static ModelBiped objHelmetModel;

    private IIcon lclFluidStillIcon;
    private IIcon lclFluidFlowingIcon;

    public void register_event(Object obj) {
        FMLCommonHandler.instance()
            .bus()
            .register(obj);
        MinecraftForge.EVENT_BUS.register(obj);
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        PortablePlayerClient.configure(
            event.getModConfigurationDirectory()
                .toPath());
        SkyProviderHandler sky = new SkyProviderHandler();
        this.register_event(sky);
        this.register_event(new RossFogHandler());
        MinecraftForge.EVENT_BUS.register(this);
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        if (!GTValues.DEVENV) {
            // Keep saved cells registered. NEI enumerates items independently of creative tabs.
            for (Item cell : new Item[] { ItemLoader.itemMicrocosmDebugCell, ItemLoader.itemMicrocosmDebugCeres,
                ItemLoader.itemMicrocosmDebugProteus }) {
                cell.setCreativeTab(null);
                API.hideItem(new ItemStack(cell));
            }
        }
        if (OTHMaterials.OTHAxonium != null) {
            OTHMaterials.OTHAxonium.renderer = new gregtech.common.render.items.InfinityRenderer();
        }
        com.newmaa.othtech.common.dimensions.corona.CoronaLoader.clientInit();
        com.newmaa.othtech.client.effects.MachineEffects.init();
        MinecraftForge.EVENT_BUS.register(new IceShopRenderer());
        OTHBlackSunMachineBase.registerFronts();
        OTEHyperologyPart.registerFronts();
        OTEMicrocosmCabinet.registerCabinetTextures();
        new RenderRocketRenderOTH();

        new ItemModelAyanamiRender();
        new ItemModelAsukaRender();
        new ItemModelTallHatRender();

        registerRenderers();
        MinecraftForgeClient.registerItemRenderer(OTHItemList.socCosmicM.getItem(), new CosmicSoCRenderer());
        MinecraftForgeClient.registerItemRenderer(OTHItemList.PositronCannon.getItem(), new RenderPositronCannon());
        MinecraftForgeClient.registerItemRenderer(OTHItemList.Longinus.getItem(), new RenderLonginusItem());
        MinecraftForgeClient.registerItemRenderer(OTHItemList.SuicideDronePig.getItem(), new RenderDrone(1));
        MinecraftForgeClient.registerItemRenderer(OTHItemList.SuicideDroneAngelica.getItem(), new RenderDrone(2));
        MinecraftForgeClient
            .registerItemRenderer(OTHItemList.SuicideDroneNuclear.getItem(), new RenderDrone(ItemSuicideDrone.NUCLEAR));
        MinecraftForgeClient
            .registerItemRenderer(OTHItemList.SuicideDroneNvidia.getItem(), new RenderDrone(ItemSuicideDrone.NVIDIA));
        RenderingRegistry.registerEntityRenderingHandler(EntityFakePlayer.class, new RenderPlayer());

        OTEMaterialRenderEffects.install();
        OTEEntangledFluidRenderer.register();
        OTEVoidNexusClientEffects.install();
        SpeakingStoneClient.install();
        register_event(new BackgroundMusicClient(PortablePlayerClient.install()));
        register_event(new RossMusicController());
        com.newmaa.othtech.client.music.portable.BroadcastClient.install();
        AyanamiDialogueClient.install();
        if (Loader.isModLoaded("angelica") && !Boolean.getBoolean("oth.disableAngelicaStartupReload")) {
            register_event(new AngelicaStartupReload());
        }
        if (Loader.isModLoaded("etfuturum")) {
            MinecraftForge.EVENT_BUS.register(new PoweredElytraSpeedHud());
            FMLCommonHandler.instance()
                .bus()
                .register(new PoweredElytraTrail());
        }

        ClientRegistry.bindTileEntitySpecialRenderer(TEDeepSeikoHolo.class, new RenderRiceBowl());

        RenderingRegistry
            .registerEntityRenderingHandler(EntityDogYellow.class, new RenderDogColored(RenderDogColored.YELLOW));
        RenderingRegistry
            .registerEntityRenderingHandler(EntityDogRed.class, new RenderDogColored(RenderDogColored.RED));
        RenderingRegistry
            .registerEntityRenderingHandler(EntityDogBlue.class, new RenderDogColored(RenderDogColored.BLUE));
        RenderingRegistry.registerEntityRenderingHandler(
            EntityNukeThrowable.class,
            new RenderSnowball(ItemLoader.itemNukeThrowable));
        RenderingRegistry.registerEntityRenderingHandler(EntityAyanami.class, new RenderAyanamiEntity());
        RenderingRegistry.registerEntityRenderingHandler(EntityLonginus.class, new RenderLonginus());
        RenderingRegistry.registerEntityRenderingHandler(EntityEva00EntryPlug.class, new RenderEva00EntryPlug());
        ClientRegistry.bindTileEntitySpecialRenderer(OTEEva00EntryPlug.class, new RenderEva00EntryPlugTile());
        RenderingRegistry.registerEntityRenderingHandler(EntityPositronShot.class, new RenderPositronShot());
        RenderingRegistry.registerEntityRenderingHandler(EntitySuicideDrone.class, new RenderSuicideDrone());

    }

    @SubscribeEvent
    public void onBlackSunFluidStitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() == 1) OTEMaterialRenderEffects.registerIcons(event.map);
        if (event.map.getTextureType() != 0) return;
        com.newmaa.othtech.client.effects.ShaderPackStatus.invalidate();
        com.newmaa.othtech.client.effects.BlackSunClientEffects.invalidate();
        IceShopRenderer.invalidate();
        BlackSunFluids.registerIcons(event.map);
        LiquidSmog.INSTANCE.setIcons(event.map.registerIcon("gregtech:fluids/fluid.autogenerated"));
    }

    @SubscribeEvent
    public void onTextureStitch(TextureStitchEvent.Post event) {
        if (event.map.getTextureType() == 1) OTEMaterialRenderEffects.reloadIcons();
    }

    @SubscribeEvent
    public void releaseAyanamiBuffers(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() == 0) RenderAyanamiModel.releaseVertexBuffers();
    }

    @SubscribeEvent
    public void registerLclFluidIcons(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 0) return;
        // GT/NEI and the raw ocean use grayscale sprites; the original orange block is precolored.
        lclFluidStillIcon = event.map.registerIcon("123technology:antimonia/stillLCLTintable");
        lclFluidFlowingIcon = event.map.registerIcon("123technology:antimonia/flowingLCLTintable");
    }

    @SubscribeEvent
    public void applyLclFluidIcons(TextureStitchEvent.Post event) {
        if (event.map.getTextureType() != 0) return;
        // Bind both providers before world sync, and refresh the current default on resource reload.
        bindLclIcons(RossFluids.legacyLCL);
        bindLclIcons(FluidRegistry.getFluid("lcl"));
        if (OTHMaterials.LCL != null) bindLclIcons(OTHMaterials.LCL.mFluid);
        if (OTHMaterials.RawLCL != null) bindLclIcons(OTHMaterials.RawLCL.mFluid);
    }

    private void bindLclIcons(Fluid fluid) {
        if (fluid != null) fluid.setIcons(lclFluidStillIcon, lclFluidFlowingIcon);
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        super.postInit(event);
    }

    @Override
    public Object createAyanamiHandGui(EntityPlayer player, EntityAyanami npc) {
        return new com.newmaa.othtech.client.GuiAyanamiHand(player, npc);
    }

    @Override
    public void spawnEva00Smoke(World world, boolean dense, double x, double y, double z, double vx, double vy,
        double vz) {
        Minecraft mc = Minecraft.getMinecraft();
        if (world != mc.theWorld || mc.renderViewEntity == null
            || mc.effectRenderer == null
            || mc.renderViewEntity.getDistanceSq(x, y, z) > 80D * 80D
            || mc.gameSettings.particleSetting == 2
            || (mc.gameSettings.particleSetting == 1 && world.rand.nextInt(3) == 0)) return;
        // Vanilla world.spawnParticle limits smoke to 16 blocks; the event can land 55 blocks away.
        mc.effectRenderer.addEffect(new EntitySmokeFX(world, x, y, z, vx, vy, vz, dense ? 6F : 3F));
    }

    @Override
    public void queueAyanamiReply(int dimension, int entityId, String text) {
        AyanamiDialogueClient.enqueueReply(dimension, entityId, text);
    }

    @Override
    public void queueAyanamiLocalReply(int dimension, int entityId, String key) {
        AyanamiDialogueClient.enqueueLocalReply(dimension, entityId, key);
    }

    @Override
    public void queueAyanamiAmbientReply(int dimension, int entityId, String text, boolean localize) {
        AyanamiDialogueClient.enqueueAmbientReply(dimension, entityId, text, localize);
    }

    public void registerRenderers() {
        MinecraftForgeClient
            .registerItemRenderer(OTHItemList.Tallhat.getItem(), new ItemHelmTallHatRender(objHelmetRaw));
    }
}
