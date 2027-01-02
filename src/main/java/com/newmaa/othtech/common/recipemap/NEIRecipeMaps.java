package com.newmaa.othtech.common.recipemap;

import net.minecraft.nbt.NBTTagCompound;

import com.newmaa.othtech.common.machine.bureau.BureauRecipes;
import com.newmaa.othtech.common.machine.icecream.IceServingRecipes;
import com.newmaa.othtech.common.machine.mint.MintRecipes;

import cpw.mods.fml.common.event.FMLInterModComms;

public class NEIRecipeMaps {

    static final String SIPHON = "otht.recipe.black_sun_siphon";
    static final String BREEDER = "otht.recipe.black_sun_breeder";
    static final String ANNIHILATOR = "otht.recipe.black_sun_annihilator";
    static final String POLARIZER = "otht.recipe.black_sun_polarizer";
    static final String ICE_CREAM_UPGRADES = "otht.recipe.ice_cream_upgrades";

    public static void IMCSender() {
        sendCatalyst("otht.recipe.COC", "gregtech:gt.blockmachines:23539");
        sendCatalyst("otht.recipe.MCA", "gregtech:gt.blockmachines:23549");
        sendCatalyst("bw.recipe.cal", "gregtech:gt.blockmachines:23549");
        sendCatalyst("otht.recipe.RCY", "gregtech:gt.blockmachines:23519");
        sendCatalyst("otht.recipe.void_nexus_upgrades", "gregtech:gt.blockmachines:23591");
        sendCatalyst(BureauRecipes.KEY, "gregtech:gt.blockmachines:23702");
        sendCatalyst(IceServingRecipes.KEY, "gregtech:gt.blockmachines:23703");
        sendCatalyst(ICE_CREAM_UPGRADES, "gregtech:gt.blockmachines:23703");
        sendCatalyst(MintRecipes.KEY, "gregtech:gt.blockmachines:23704");
        sendCatalyst("mobsinfo.mobhandler", "gregtech:gt.blockmachines:23536");
        sendCatalyst("otht.recipe.DeepSeikoAL", "gregtech:gt.blockmachines:23529");
        sendCatalyst("otht.recipe.DeepSeikoBEC", "gregtech:gt.blockmachines:23529");
        sendCatalyst("otht.recipe.DeepSeikoUpgrade", "gregtech:gt.blockmachines:23529");
        sendCatalyst(SIPHON, "gregtech:gt.blockmachines:23600");
        sendCatalyst(BREEDER, "gregtech:gt.blockmachines:23601");
        sendCatalyst(ANNIHILATOR, "gregtech:gt.blockmachines:23602");
        sendCatalyst(POLARIZER, "gregtech:gt.blockmachines:23603");
    }

    private static void sendCatalyst(String aName, String aStack, int aPriority) {
        NBTTagCompound aNBT = new NBTTagCompound();
        aNBT.setString("handlerID", aName);
        aNBT.setString("itemName", aStack);
        aNBT.setInteger("priority", aPriority);
        FMLInterModComms.sendMessage("NotEnoughItems", "registerCatalystInfo", aNBT);
    }

    private static void sendCatalyst(String aName, String aStack) {
        sendCatalyst(aName, aStack, 0);
    }
}
