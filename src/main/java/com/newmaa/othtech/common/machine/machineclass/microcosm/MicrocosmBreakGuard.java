package com.newmaa.othtech.common.machine.machineclass.microcosm;

import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.event.world.BlockEvent;

import com.newmaa.othtech.common.machine.OTEMicrocosmCabinet;
import com.newmaa.othtech.common.machine.hatch.OTEMicrocosmCellBus;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

public final class MicrocosmBreakGuard {

    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent event) {
        if (event.world.isRemote || event.block != gregtech.api.GregTechAPI.sBlockMachines
            || !(event.world.getTileEntity(event.x, event.y, event.z) instanceof IGregTechTileEntity tile)) return;
        var machine = tile.getMetaTileEntity();
        if ((machine instanceof OTEMicrocosmCellBus bus && bus.locked())
            || (machine instanceof OTEMicrocosmCabinet cabinet && cabinet.hasLocks())) {
            event.setCanceled(true);
            event.getPlayer()
                .addChatMessage(new ChatComponentTranslation("ote.mcc.protected"));
        }
    }
}
