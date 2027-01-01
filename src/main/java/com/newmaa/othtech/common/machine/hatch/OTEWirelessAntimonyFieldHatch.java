package com.newmaa.othtech.common.machine.hatch;

import static com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyTooltip.signature;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.common.util.ForgeDirection;

import com.newmaa.othtech.common.machine.machineclass.OTHSingleMachineBase;
import com.newmaa.othtech.common.machine.machineclass.WirelessAntimonyField;
import com.newmaa.othtech.common.machine.machineclass.WirelessAntimonyField.Reading;

import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.common.misc.spaceprojects.SpaceProjectManager;

abstract class OTEWirelessAntimonyFieldHatch extends MTEHatch {

    private static final Map<MinecraftServer, WirelessAntimonyField> NETWORKS = new WeakHashMap<>();
    private final String tooltipKey;
    private final String signatureName;
    private final ITexture front;
    private final ITexture activeFront;
    private int structureCasing;

    OTEWirelessAntimonyFieldHatch(int id, String name, String regionalName, String tooltipKey, String signatureName,
        String folder) {
        super(id, name, regionalName, VoltageIndex.ZPM, 0, new String[0]);
        this.tooltipKey = tooltipKey;
        this.signatureName = signatureName;
        front = OTHSingleMachineBase.othFrontOverlay(folder, false);
        activeFront = OTHSingleMachineBase.othFrontOverlay(folder, true);
    }

    OTEWirelessAntimonyFieldHatch(OTEWirelessAntimonyFieldHatch prototype) {
        super(prototype.mName, prototype.mTier, 0, prototype.mDescriptionArray, prototype.mTextures);
        tooltipKey = prototype.tooltipKey;
        signatureName = prototype.signatureName;
        front = prototype.front;
        activeFront = prototype.activeFront;
    }

    // ===================== Wireless Field =====================

    protected final UUID team() {
        if (!isValid()) return null;
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (!base.isServerSide() || !base.isAllowedToWork()) return null;
        UUID owner = base.getOwnerUuid();
        return owner == null ? null : SpaceProjectManager.getLeader(owner);
    }

    protected static WirelessAntimonyField network(MinecraftServer server) {
        return NETWORKS.computeIfAbsent(server, ignored -> new WirelessAntimonyField());
    }

    protected abstract Reading reading();

    @Override
    public boolean onRightclick(IGregTechTileEntity base, EntityPlayer player) {
        if (base.isServerSide()) {
            Reading field = reading();
            player
                .addChatMessage(new ChatComponentTranslation("ote.tm.waf.reading", field.antimonyBs, field.niobiumBn));
        }
        return true;
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        super.onPostTick(base, tick);
        if (!base.isServerSide()) return;
        // GT 在一次结构复检中先清仓再重新挂接。只同步最终外壳，避免每次复检闪回 ZPM。
        updateTexture(structureCasing);
        if (tick % 10 == 0) base.setActive(reading().hasField());
    }

    // ===================== Standard Overrides =====================

    @Override
    public ConnectionType getConnectionType() {
        return ConnectionType.WIRELESS;
    }

    @Override
    public boolean isFacingValid(ForgeDirection facing) {
        return facing != null && facing != ForgeDirection.UNKNOWN;
    }

    @Override
    public boolean isValidSlot(int slot) {
        return false;
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity base, int slot, ForgeDirection side, ItemStack stack) {
        return false;
    }

    @Override
    public boolean allowPullStack(IGregTechTileEntity base, int slot, ForgeDirection side, ItemStack stack) {
        return false;
    }

    @Override
    public String[] getDescription() {
        return new String[] { YELLOW + text(tooltipKey), signature(signatureName) };
    }

    // ===================== Textures =====================

    // 0 让 MTEHatch 使用本仓的 ZPM 机械方块。只由当前结构赋值，不沿用存档中的旧机壳。
    public final void setStructureCasing(int texture) {
        structureCasing = texture;
    }

    @Override
    public ITexture[] getTexturesActive(ITexture baseTexture) {
        return new ITexture[] { baseTexture, activeFront };
    }

    @Override
    public ITexture[] getTexturesInactive(ITexture baseTexture) {
        return new ITexture[] { baseTexture, front };
    }
}
