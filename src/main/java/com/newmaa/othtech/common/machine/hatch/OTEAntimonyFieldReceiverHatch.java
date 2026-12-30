package com.newmaa.othtech.common.machine.hatch;

import java.util.UUID;

import net.minecraft.server.MinecraftServer;

import com.newmaa.othtech.common.machine.machineclass.WirelessAntimonyField.Reading;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEAntimonyFieldReceiverHatch extends OTEWirelessAntimonyFieldHatch {

    public OTEAntimonyFieldReceiverHatch(int id, String name, String regionalName) {
        super(id, name, regionalName, "ote.tm.wafr.0", "WirelessAntimonyFieldWokReceiver", "hyperology/receiver");
    }

    private OTEAntimonyFieldReceiverHatch(OTEAntimonyFieldReceiverHatch prototype) {
        super(prototype);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new OTEAntimonyFieldReceiverHatch(this);
    }

    @Override
    public Reading reading() {
        UUID team = team();
        if (team == null) return Reading.NONE;
        MinecraftServer server = MinecraftServer.getServer();
        return network(server).receive(team, getBaseMetaTileEntity().getColorization(), server.getTickCounter());
    }
}
