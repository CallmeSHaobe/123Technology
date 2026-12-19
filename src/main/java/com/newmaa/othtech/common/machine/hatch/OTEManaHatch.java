package com.newmaa.othtech.common.machine.hatch;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import com.newmaa.othtech.common.materials.AbstractSanctumContent;
import com.newmaa.othtech.utils.OTHLocalization;

import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import vazkii.botania.common.block.tile.mana.TilePool;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEManaHatch extends MTEHatchInput {

    private static final int MANA_PER_LITRE = 10;
    private static final int LITRES_PER_TICK = 50;
    private boolean returnToPool;

    public OTEManaHatch(int id, String name, String regionalName) {
        super(id, name, regionalName, 9);
    }

    private OTEManaHatch(String name, int tier, String[] description, ITexture[][][] textures) {
        super(name, tier, description, textures);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTEManaHatch(mName, mTier, mDescriptionArray, mTextures);
    }

    @Override
    public int getCapacity() {
        return 100_000;
    }

    @Override
    public boolean isFluidInputAllowed(FluidStack stack) {
        return stack != null && stack.getFluid() != null && stack.getFluid() == AbstractSanctumContent.getManaFluid();
    }

    @Override
    public void onPostTick(IGregTechTileEntity tile, long tick) {
        super.onPostTick(tile, tick);
        if (tile.isClientSide() || !tile.isAllowedToWork()) return;
        if (!(tile.getTileEntityAtSideAndDistance(tile.getFrontFacing(), 1) instanceof TilePool pool)) return;
        // Only settle whole litres actually transferred, including at the tank and pool limits.
        if (returnToPool) {
            if (!isFluidInputAllowed(getFluid())) return;
            int limit = Math.min(LITRES_PER_TICK, pool.getAvailableSpaceForMana() / MANA_PER_LITRE);
            if (limit <= 0) return;
            FluidStack drained = drain(limit, true);
            if (drained != null) pool.recieveMana(drained.amount * MANA_PER_LITRE);
        } else {
            int limit = Math.min(LITRES_PER_TICK, pool.getCurrentMana() / MANA_PER_LITRE);
            if (limit <= 0 || getFluidAmount() >= getCapacity()) return;
            FluidStack mana = AbstractSanctumContent.getManaStack(limit);
            if (mana == null) return;
            int filled = fill(mana, true);
            if (filled > 0) pool.recieveMana(-filled * MANA_PER_LITRE);
        }
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer player, float x, float y, float z,
        ItemStack tool) {
        if (getBaseMetaTileEntity().isClientSide()) return;
        returnToPool = !returnToPool;
        getBaseMetaTileEntity().markDirty();
        player.addChatMessage(new ChatComponentTranslation(returnToPool ? "ote.tm.mnh.mode.1" : "ote.tm.mnh.mode.0"));
    }

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        tag.setBoolean("returnToPool", returnToPool);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        returnToPool = tag.getBoolean("returnToPool");
    }

    @Override
    public String[] getDescription() {
        return new String[] { OTHLocalization.text("ote.tm.mnh.0"), OTHLocalization.text("ote.tm.mnh.1"),
            OTHLocalization.text("ote.tm.mnh.2") };
    }
}
