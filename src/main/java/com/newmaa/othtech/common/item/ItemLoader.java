package com.newmaa.othtech.common.item;

import static net.minecraft.item.ItemArmor.ArmorMaterial.DIAMOND;

import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;

import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;
import com.newmaa.othtech.common.item.itemArmor.ItemAmethystJetpack;
import com.newmaa.othtech.common.item.itemArmor.ItemHelmTallHatLaodeng;
import com.newmaa.othtech.common.item.itemArmor.ItemPoweredElytra;
import com.newmaa.othtech.common.item.itemFoods.IngotHotDog;
import com.newmaa.othtech.common.item.itemFoods.ItemBrain;
import com.newmaa.othtech.common.item.itemFoods.ItemLeekBox;
import com.newmaa.othtech.common.item.itemFoods.ItemSpoiledRice;
import com.newmaa.othtech.common.item.itemFoods.ItemTST;
import com.newmaa.othtech.common.item.itemFoods.ItemWhiteRice;
import com.newmaa.othtech.common.item.itemFoods.ItemYellowPeach;
import com.newmaa.othtech.common.item.itemFoods.ItemZhangww;
import com.newmaa.othtech.common.item.itemMisc.ItemComputeCenter;
import com.newmaa.othtech.common.item.itemMisc.ItemDeepSeikoToken;
import com.newmaa.othtech.common.item.itemMisc.ItemDeepSeikoTokenSilver;
import com.newmaa.othtech.common.item.itemMisc.ItemHealingAmulet;
import com.newmaa.othtech.common.item.itemMisc.ItemMicrocosmDebugCell;
import com.newmaa.othtech.common.item.itemMisc.ItemNuclearBlastBattery;
import com.newmaa.othtech.common.item.itemMisc.ItemPortableMusicPlayer;
import com.newmaa.othtech.common.item.itemMisc.ItemPsionicStabilizer;
import com.newmaa.othtech.common.item.itemMisc.ItemRiceSingularity;
import com.newmaa.othtech.common.item.itemMisc.ItemSpacetimeCoolingCore;
import com.newmaa.othtech.common.item.itemMisc.ItemSuicideDrone;
import com.newmaa.othtech.common.item.itemMisc.ItemTrueEndOfReincarnation;
import com.newmaa.othtech.common.item.itemMisc.ItemVoidPotential;
import com.newmaa.othtech.common.item.itemSpawnEgg.ItemDogSpawnEgg;
import com.newmaa.othtech.common.item.itemTools.Dasima;
import com.newmaa.othtech.common.item.itemTools.ItemRecord;
import com.newmaa.othtech.common.item.itemTools.ItemSunLighter;
import com.newmaa.othtech.common.item.itemWeapons.ItemLonginus;
import com.newmaa.othtech.common.item.itemWeapons.ItemNukeThrowable;
import com.newmaa.othtech.common.item.itemWeapons.ItemPositronCannon;
import com.newmaa.othtech.common.item.itemWeapons.ShikanokoNoko;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;

@SuppressWarnings("SameParameterValue")
public class ItemLoader {

    public static Item itemZhangww = new ItemZhangww();
    public static Item ingotHotDog = new IngotHotDog();
    public static Item itemLeekBox = new ItemLeekBox();
    public static Item Dasima = new Dasima();
    public static Item ShikanokoNoko = new ShikanokoNoko();
    public static Item itemSunLighter = new ItemSunLighter();
    public static Item itemNukeThrowable = new ItemNukeThrowable();
    public static Item itemPositronCannon = new ItemPositronCannon();
    public static Item itemTST = new ItemTST();
    public static Item RecordPRKA = new ItemRecord("PRK_A");
    public static Item itemBrain = new ItemBrain();
    public static Item itemHelmTallHatLaodeng = new ItemHelmTallHatLaodeng(DIAMOND, 0, "HelmTallHatLaodeng");
    public static Item itemWhiteRice = new ItemWhiteRice();
    public static Item itemSpoiledRice = new ItemSpoiledRice();
    public static Item itemYellowPeach = new ItemYellowPeach();
    public static Item itemDeepSeikoToken = new ItemDeepSeikoToken();
    public static Item itemDeepSeikoTokenSilver = new ItemDeepSeikoTokenSilver();
    public static Item itemComputeCenter = new ItemComputeCenter();
    public static Item itemRiceSingularity = new ItemRiceSingularity();
    public static Item itemSpacetimeCoolingCore = new ItemSpacetimeCoolingCore();
    public static Item itemPsionicStabilizer = new ItemPsionicStabilizer();
    public static final Item itemMicrocosmDebugCell = new ItemMicrocosmDebugCell(
        "MicrocosmDebugCell",
        "ender_eye",
        null);
    public static final Item itemMicrocosmDebugCeres = new ItemMicrocosmDebugCell(
        "MicrocosmDebugCeres",
        "magma_cream",
        "Ce");
    public static final Item itemMicrocosmDebugProteus = new ItemMicrocosmDebugCell(
        "MicrocosmDebugProteus",
        "snowball",
        "Pr");
    public static Item itemVoidPotential = new ItemVoidPotential();
    public static final ItemTrueEndOfReincarnation itemTrueEndOfReincarnation = new ItemTrueEndOfReincarnation();
    public static Item dogSpawnEgg = new ItemDogSpawnEgg();
    public static Item suicideDronePig = new ItemSuicideDrone(
        "SuicideDronePig",
        ItemSuicideDrone.PIG,
        2F,
        16F,
        24F,
        "ote.drone.tooltip.pig");
    public static Item suicideDroneAngelica = new ItemSuicideDrone(
        "SuicideDroneAngelica",
        ItemSuicideDrone.ANGELICA,
        8F,
        64F,
        64F,
        "ote.drone.tooltip.angelica");
    public static Item suicideDroneNuclear = new ItemSuicideDrone(
        "SuicideDroneNuclear",
        ItemSuicideDrone.NUCLEAR,
        64F,
        512F,
        128F,
        "ote.drone.tooltip.nuclear");
    public static Item suicideDroneNvidia = new ItemSuicideDrone(
        "SuicideDroneNvidia",
        ItemSuicideDrone.NVIDIA,
        48F,
        384F,
        112F,
        "ote.drone.tooltip.nvidia");

    public ItemLoader(FMLPreInitializationEvent event) {
        OTHItemList.Zhangww.set(registryAndCallback(itemZhangww, "itemZhangww"));
        OTHItemList.ingotHotDog.set(registryAndCallback(ingotHotDog, "ingotHotDog"));
        OTHItemList.Dasima.set(registryAndCallback(Dasima, "Dasima"));
        OTHItemList.ShikanokoNoko.set(registryAndCallback(ShikanokoNoko, "ShikanokoNoko"));
        OTHItemList.SunLighter.set(registryAndCallback(itemSunLighter, "itemSunLighter"));
        Item chives = new ItemFood(1, 0.3F, false).setUnlocalizedName("Chives")
            .setCreativeTab(CreativeTabsLoader.tabothtech)
            .setTextureName("123technology:Chives");
        OTHItemList.Chives.set(registryAndCallback(chives, "Chives"));
        OTHItemList.LeekBox.set(registryAndCallback(itemLeekBox, "itemLeekBox"));
        OTHItemList.NukeThrowable.set(registryAndCallback(itemNukeThrowable, "itemNukeThrowable"));
        OTHItemList.PositronCannon.set(registryAndCallback(itemPositronCannon, "itemPositronCannon"));
        OTHItemList.PortableMusicPlayer
            .set(registryAndCallback(new ItemPortableMusicPlayer(), "itemPortableMusicPlayer"));
        OTHItemList.Longinus.set(registryAndCallback(new ItemLonginus(), ItemLonginus.REGISTRY_NAME));
        if (Loader.isModLoaded("Baubles|Expanded") && Loader.isModLoaded("AppleCore")) {
            HealingAmuletRegistration.register();
        }
        OTHItemList.AmethystJetpack
            .set(registryAndCallback(new ItemAmethystJetpack(), ItemAmethystJetpack.REGISTRY_NAME));
        if (Loader.isModLoaded("etfuturum")) {
            OTHItemList.PoweredElytra
                .set(registryAndCallback(new ItemPoweredElytra(), ItemPoweredElytra.REGISTRY_NAME));
        }
        OTHItemList.RecordPRKA.set(registryAndCallback(RecordPRKA, "attackingBattle"));
        OTHItemList.itemTST.set(registryAndCallback(itemTST, "itemTST"));
        OTHItemList.Brains.set(registryAndCallback(itemBrain, "BrainsHuman"));
        OTHItemList.Tallhat.set(registryAndCallback(itemHelmTallHatLaodeng, "HelmTallHatLaodeng"));
        OTHItemList.WhiteRice.set(registryAndCallback(itemWhiteRice, "WhiteRice"));
        OTHItemList.SpoiledRice.set(registryAndCallback(itemSpoiledRice, "SpoiledRice"));
        OTHItemList.YellowPeach.set(registryAndCallback(itemYellowPeach, "YellowPeach"));
        OTHItemList.DeepSeikoToken.set(registryAndCallback(itemDeepSeikoToken, "DeepSeikoToken"));
        OTHItemList.DeepSeikoTokenSilver.set(registryAndCallback(itemDeepSeikoTokenSilver, "DeepSeikoTokenSilver"));
        OTHItemList.ComputeCenter.set(registryAndCallback(itemComputeCenter, "ComputeCenter"));
        OTHItemList.RiceSingularity.set(registryAndCallback(itemRiceSingularity, "RiceSingularity"));
        OTHItemList.LogPrecursor.set(
            registryAndCallback(
                new Item().setUnlocalizedName("logPrecursor")
                    .setTextureName("123technology:logPrecursor")
                    .setCreativeTab(CreativeTabsLoader.tabothtech),
                "logPrecursor"));
        OTHItemList.SpacetimeCoolingCore.set(registryAndCallback(itemSpacetimeCoolingCore, "SpacetimeCoolingCore"));
        OTHItemList.PsionicStabilizer.set(registryAndCallback(itemPsionicStabilizer, "PsionicStabilizer"));
        OTHItemList.MicrocosmDebugCell.set(registryAndCallback(itemMicrocosmDebugCell, "MicrocosmDebugCell"));
        OTHItemList.MicrocosmDebugCeres.set(registryAndCallback(itemMicrocosmDebugCeres, "MicrocosmDebugCeres"));
        OTHItemList.MicrocosmDebugProteus.set(registryAndCallback(itemMicrocosmDebugProteus, "MicrocosmDebugProteus"));
        OTHItemList.VoidPotential.set(registryAndCallback(itemVoidPotential, "VoidPotential"));
        OTHItemList.TrueEndOfReincarnation
            .set(registryAndCallback(itemTrueEndOfReincarnation, "TrueEndOfReincarnation"));
        ItemNuclearBlastBattery.init();

        OTHItemList.SuicideDronePig.set(registryAndCallback(suicideDronePig, "suicideDronePig"));
        OTHItemList.SuicideDroneAngelica.set(registryAndCallback(suicideDroneAngelica, "suicideDroneAngelica"));
        OTHItemList.SuicideDroneNuclear.set(registryAndCallback(suicideDroneNuclear, "suicideDroneNuclear"));
        OTHItemList.SuicideDroneNvidia.set(registryAndCallback(suicideDroneNvidia, "suicideDroneNvidia"));

        OTHItemList.DogYellowSpawnEgg.set(registryAndCallback(dogSpawnEgg, "dogSpawnEgg"));
        OTHItemList.DogRedSpawnEgg.set(new ItemStack(dogSpawnEgg, 1, ItemDogSpawnEgg.META_RED));
        OTHItemList.DogBlueSpawnEgg.set(new ItemStack(dogSpawnEgg, 1, ItemDogSpawnEgg.META_BLUE));
    }

    // Keep the JVM from resolving IBaubleExpanded when verifying ItemLoader without Baubles.
    private static final class HealingAmuletRegistration {

        static void register() {
            OTHItemList.HealingAmulet
                .set(registryAndCallback(new ItemHealingAmulet(), ItemHealingAmulet.REGISTRY_NAME));
        }
    }

    private static ItemStack registryAndCallback(Item item, String name) {
        return registryAndCallback(item, name, 0);
    }

    private static ItemStack registryAndCallback(Item item, String name, int aMeta) {
        GameRegistry.registerItem(item, name);
        return new ItemStack(item, 1, aMeta);
    }

}
