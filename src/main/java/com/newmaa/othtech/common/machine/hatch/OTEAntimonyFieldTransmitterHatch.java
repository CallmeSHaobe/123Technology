package com.newmaa.othtech.common.machine.hatch;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.common.util.ForgeDirection;

import com.newmaa.othtech.common.machine.machineclass.WirelessAntimonyField;
import com.newmaa.othtech.common.machine.machineclass.WirelessAntimonyField.Reading;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEAntimonyFieldTransmitterHatch extends OTEWirelessAntimonyFieldHatch {

    private final Object source = new Object();
    private WirelessAntimonyField network;
    private boolean negative;

    public boolean negative() {
        return negative;
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer player, float x, float y, float z,
        ItemStack tool) {
        if (getBaseMetaTileEntity().isClientSide()) return;
        negative = !negative;
        disconnect();
        markDirty();
        player.addChatMessage(new ChatComponentTranslation(negative ? "ote.tm.waft.negative" : "ote.tm.waft.positive"));
    }

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        tag.setBoolean("starNegative", negative);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        negative = tag.getBoolean("starNegative");
    }

    public OTEAntimonyFieldTransmitterHatch(int id, String name, String regionalName) {
        super(id, name, regionalName, "ote.tm.waft.0", "WirelessAntimonyFieldTransmitter", "hyperology/transmitter");
    }

    private OTEAntimonyFieldTransmitterHatch(OTEAntimonyFieldTransmitterHatch prototype) {
        super(prototype);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new OTEAntimonyFieldTransmitterHatch(this);
    }

    // ===================== Wireless Field =====================

    public void broadcast(int signedBs) {
        UUID team = team();
        if (team == null || signedBs == 0) {
            disconnect();
            return;
        }
        MinecraftServer server = MinecraftServer.getServer();
        network = network(server);
        network.broadcast(source, team, getBaseMetaTileEntity().getColorization(), signedBs, server.getTickCounter());
    }

    @Override
    protected Reading reading() {
        if (network == null || team() == null) return Reading.NONE;
        return network.transmission(
            source,
            MinecraftServer.getServer()
                .getTickCounter());
    }

    public void disconnect() {
        if (network != null) network.disconnect(source);
        network = null;
    }

    @Override
    public void onColorChangeServer(byte color) {
        disconnect();
        super.onColorChangeServer(color);
    }

    @Override
    public void onDisableWorking() {
        disconnect();
        super.onDisableWorking();
    }

    @Override
    public void onRemoval() {
        disconnect();
        super.onRemoval();
    }

    @Override
    public void onUnload() {
        disconnect();
        super.onUnload();
    }
}
