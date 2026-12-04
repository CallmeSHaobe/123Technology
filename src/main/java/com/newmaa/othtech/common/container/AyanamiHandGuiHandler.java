package com.newmaa.othtech.common.container;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.entity.EntityAyanami;

import cpw.mods.fml.common.network.IGuiHandler;

public final class AyanamiHandGuiHandler implements IGuiHandler {

    public static final int GUI_ID = 1;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == GUI_ID && world.getEntityByID(x) instanceof EntityAyanami npc && npc.canOpenHandMenu(player)) {
            return new ContainerAyanamiHand(player, npc);
        }
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == GUI_ID && world.getEntityByID(x) instanceof EntityAyanami npc) {
            return OTHTechnology.proxy.createAyanamiHandGui(player, npc);
        }
        return null;
    }
}
