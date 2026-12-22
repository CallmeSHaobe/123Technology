package com.newmaa.othtech.common.machine.hatch;

import net.minecraft.client.renderer.texture.IIconRegister;

import org.apache.commons.lang3.ArrayUtils;

import com.newmaa.othtech.utils.OTHLocalization;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.render.TextureFactory;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEGiantInputHatch extends MTEHatchInput {

    private static final String NAME_KEY = "ote.tn.giant_input_hatch";
    private static IIconContainer corners;

    public OTEGiantInputHatch(int id) {
        super(id, "OTHGiantInputHatch", OTHLocalization.text(NAME_KEY), VoltageIndex.UMV);
    }

    private OTEGiantInputHatch(String name, int tier, String[] description, ITexture[][][] textures) {
        super(name, tier, description, textures);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTEGiantInputHatch(mName, mTier, mDescriptionArray, mTextures);
    }

    @Override
    public String getLocalName() {
        return OTHLocalization.text(NAME_KEY);
    }

    @Override
    public int getCapacity() {
        return 2_000_000_000;
    }

    @Override
    public int getCapacityPerTank(int tier, int tanks) {
        return getCapacity() / tanks;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        super.registerIcons(register);
        corners = Textures.BlockIcons.custom("123technology:iconSetOTH/GIANT_INPUT_HATCH");
    }

    @Override
    public ITexture[] getTexturesActive(ITexture base) {
        return ArrayUtils.add(super.getTexturesActive(base), TextureFactory.of(corners));
    }

    @Override
    public ITexture[] getTexturesInactive(ITexture base) {
        return getTexturesActive(base);
    }
}
