package com.newmaa.othtech.common.item;

import static com.newmaa.othtech.common.item.itemsHelper.BasicItems.MetaItem;
import static com.newmaa.othtech.common.item.itemsHelper.ItemAdder.initItem;
import static com.newmaa.othtech.common.item.itemsHelper.ItemAdder.initLocalizedItem;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;
import static com.newmaa.othtech.utils.TextHandler.texter;

import net.minecraft.item.Item;

import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.utils.ModsEnum;

import cpw.mods.fml.common.registry.GameRegistry;

public class ItemRegister {

    public static final int UNIVERSAL_ARMOR_PLATE_META = 34;
    public static final int PRIMITIVE_RARE_EARTH_CATALYST_META = 65;

    public static void registryItems() {
        Item[] itemsToReg = { MetaItem };

        for (Item item : itemsToReg) {
            GameRegistry.registerItem(item, item.getUnlocalizedName());
        }

    }

    public static void registryItemContainers() {
        OTHItemList.dustIrOsSmM.set(initLocalizedItem("dustIrOsSmM", 0, () -> GRAY + text("tt.123")));
        OTHItemList.dustLookNEIM.set(initItem("dustLookNEIM", 1, new String[] { texter("nei", "tt.nei") }));
        OTHItemList.dustSnAsM.set(initItem("dustSnAsM", 2, new String[] { texter("snas", "tt.snas") }));
        OTHItemList.ingotDogM.set(initItem("ingotDogM", 3, new String[] { texter("dog", "tt.dog") }));
        OTHItemList.ingotSnAsM.set(initItem("ingotSnAsM", 5, new String[] { texter("snas", "tt.snas") }));
        OTHItemList.boardCasimirM.set(initLocalizedItem("boardCasimirM", 6, () -> GREEN + text("tt.boardCasimir")));
        OTHItemList.boardTransM.set(initLocalizedItem("boardTransM", 7, () -> GREEN + text("tt.boardTrans")));
        OTHItemList.capTransM.set(initLocalizedItem("capTransM", 8, () -> GREEN + text("tt.capTrans")));
        OTHItemList.dioTransM.set(initLocalizedItem("dioTransM", 9, () -> GREEN + text("tt.dioTrans")));
        OTHItemList.energyHatchSpacetimeM
            .set(initLocalizedItem("energyHatchSpacetimeM", 10, () -> GREEN + text("tt.energyHatchSpacetime")));
        OTHItemList.finCasimirM.set(initLocalizedItem("finCasimirM", 11, () -> GREEN + text("tt.finCasimir")));
        OTHItemList.induTransM.set(initLocalizedItem("induTransM", 12, () -> GREEN + text("tt.induTrans")));
        OTHItemList.beeISAM.set(initLocalizedItem("beeISAM", 13, () -> GRAY + format("tt.beeISA", GREEN)));
        OTHItemList.beeMagM.set(initLocalizedItem("beeMagM", 14, () -> GOLD + text("tt.beeMag")));
        OTHItemList.itemEnqingM.set(
            initLocalizedItem(
                "itemEnqingM",
                15,
                () -> YELLOW + BOLD + format("tt.itemEnqing", DARK_RED + BOLD, YELLOW + BOLD)));
        OTHItemList.leCasimirM.set(initLocalizedItem("leCasimirM", 16, () -> GREEN + text("tt.leCasimir")));
        OTHItemList.resTransM.set(initLocalizedItem("resTransM", 17, () -> GREEN + text("tt.resTrans")));
        OTHItemList.glassSingularityM
            .set(initLocalizedItem("glassSingularityM", 18, () -> DARK_PURPLE + BOLD + text("tt.glassSingularity")));
        OTHItemList.machineSingularityM
            .set(initLocalizedItem("machineSingularityM", 19, () -> GREEN + BOLD + text("tt.machineSingularity")));
        OTHItemList.socCosmicM.set(
            initLocalizedItem(
                "socCosmicM",
                20,
                () -> DARK_RED + ITALIC + format("tt.socCosmic", AQUA + BOLD + ITALIC, DARK_RED + ITALIC)));
        OTHItemList.socInfM.set(
            initLocalizedItem(
                "socInfM",
                21,
                () -> GRAY + OBFUSCATED + format("tt.socInf", BLUE + BOLD, GRAY + OBFUSCATED)));
        OTHItemList.socNorM.set(initLocalizedItem("socNorM", 22, () -> RED + BOLD + text("tt.socNor")));
        OTHItemList.transTransM.set(initLocalizedItem("transTransM", 23, () -> GREEN + text("tt.transTrans")));
        OTHItemList.slicedBrains
            .set(initItem("slicedBrains", 25, new String[] { texter("slicedBrains", "tt.slicedBrains") }));
        OTHItemList.encapsulatedBranins
            .set(initItem("wrapBrains", 26, new String[] { texter("wrapBrains", "tt.wrapBrains") }));
        OTHItemList.ExoticEntanglementComputationArray.set(initItem("Exotic Entanglement Computation Array", 30));
        OTHItemList.ExoticEntanglementResolverArray.set(initItem("Exotic Entanglement Resolver Array", 31));
        OTHItemList.AlephExoticComputationMatrix.set(initItem("\"Aleph\" Exotic Computation Matrix", 32));
        OTHItemList.AlephExoticResolverCore.set(initItem("\"Aleph\" Exotic Resolver Core", 33));
        OTHItemList.UniversalArmorPlate.set(initItem("Universal Armor Plate", UNIVERSAL_ARMOR_PLATE_META));
        OTHItemList.AntimoniaPlanetDust
            .set(initItem("antimoniaPlanetDust", 64, new String[] { texter("antimoniaPlanetDust", "tt.ani") }));
        OTHItemList.PrimitiveRareEarthCatalyst
            .set(initItem("Primitive Rare Earth Catalyst", PRIMITIVE_RARE_EARTH_CATALYST_META));
        // Reserved identities only: no ore dictionary aliases or production recipes.
        if (!ModsEnum.TwistSpaceTechnology.isModLoaded()) {
            OTHItemList.PlaceholderNeuron.set(initItem("Placeholder Neuron", 66));
            OTHItemList.PlaceholderBoard.set(initItem("Placeholder Board", 67));
            OTHItemList.PlaceholderSail.set(initItem("Placeholder Sail", 68));
            OTHItemList.PlaceholderFrame.set(initItem("Placeholder Frame", 69));
            OTHItemList.PlaceholderProof.set(initItem("Placeholder Proof", 70));
        }

    }
}
