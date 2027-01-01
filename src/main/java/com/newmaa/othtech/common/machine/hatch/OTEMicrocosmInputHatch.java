package com.newmaa.othtech.common.machine.hatch;

import static com.newmaa.othtech.utils.OTHLocalization.text;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_ME_INPUT_FLUID_HATCH;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_ME_INPUT_FLUID_HATCH_ACTIVE;

import java.util.EnumSet;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import appeng.api.networking.GridFlags;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.MachineSource;
import appeng.api.util.AECableType;
import appeng.me.GridAccessException;
import appeng.me.helpers.AENetworkProxy;
import appeng.me.helpers.IGridProxyable;
import appeng.util.Platform;
import appeng.util.item.AEFluidStack;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.render.TextureFactory;

// No generic input tank or stocking inventory. Only the cabinet requests a measured withdrawal.
@IMetaTileEntity.SkipGenerateDescription
public final class OTEMicrocosmInputHatch extends MTEHatch {

    private AENetworkProxy network;

    public OTEMicrocosmInputHatch(int id, String name, String regionalName) {
        super(id, name, regionalName, 8, 0, new String[0]);
    }

    private OTEMicrocosmInputHatch(String name, int tier, String[] description, ITexture[][][] textures) {
        super(name, tier, 0, description, textures);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new OTEMicrocosmInputHatch(mName, mTier, mDescriptionArray, mTextures);
    }

    @Override
    public String[] getDescription() {
        return new String[] { text("ote.tt.mcc.input.0"), text("ote.tt.mcc.input.1") };
    }

    // ===================== AE network =====================

    @Override
    public AENetworkProxy getProxy() {
        if (network == null && getBaseMetaTileEntity() instanceof IGridProxyable host) {
            network = new AENetworkProxy(host, "proxy", getStackForm(1), true);
            network.setFlags(GridFlags.REQUIRE_CHANNEL);
            network.setValidSides(EnumSet.of(getBaseMetaTileEntity().getFrontFacing()));
        }
        return network;
    }

    @Override
    public void onFirstTick(IGregTechTileEntity tile) {
        super.onFirstTick(tile);
        getProxy().onReady();
    }

    @Override
    public void onFacingChange() {
        if (network != null) network.setValidSides(EnumSet.of(getBaseMetaTileEntity().getFrontFacing()));
    }

    @Override
    public AECableType getCableConnectionType(ForgeDirection side) {
        return side == getBaseMetaTileEntity().getFrontFacing() ? AECableType.SMART : AECableType.NONE;
    }

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        getProxy().writeToNBT(tag);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        if (tag.hasKey("proxy")) getProxy().readFromNBT(tag);
    }

    @Override
    public void onPostTick(IGregTechTileEntity tile, long tick) {
        super.onPostTick(tile, tick);
        if (tile.isServerSide() && tick % 20 == 0) tile.setActive(online());
    }

    public boolean online() {
        if (!isValid() || !getBaseMetaTileEntity().isAllowedToWork()) return false;
        var proxy = getProxy();
        if (!proxy.isReady()) proxy.onReady();
        return proxy.isActive();
    }

    public int pull(FluidStack fluid, int amount) {
        if (!online() || amount <= 0) return 0;
        try {
            var proxy = getProxy();
            var request = AEFluidStack.create(fluid);
            request.setStackSize(amount);
            var result = Platform.poweredExtraction(
                proxy.getEnergy(),
                proxy.getStorage()
                    .getFluidInventory(),
                request,
                new MachineSource((IActionHost) getBaseMetaTileEntity()));
            if (result == null) return 0;
            if (result.getStackSize() < 0 || result.getStackSize() > amount
                || !fluid.isFluidEqual(result.getFluidStack()))
                throw new IllegalStateException("Invalid ME extraction");
            return (int) result.getStackSize();
        } catch (GridAccessException offline) {
            return 0;
        }
    }

    // ===================== Textures =====================

    @Override
    public boolean isFacingValid(ForgeDirection side) {
        return side != null && side != ForgeDirection.UNKNOWN;
    }

    @Override
    public ITexture[] getTexturesActive(ITexture base) {
        return new ITexture[] { base, TextureFactory.of(OVERLAY_ME_INPUT_FLUID_HATCH_ACTIVE) };
    }

    @Override
    public ITexture[] getTexturesInactive(ITexture base) {
        return new ITexture[] { base, TextureFactory.of(OVERLAY_ME_INPUT_FLUID_HATCH) };
    }
}
