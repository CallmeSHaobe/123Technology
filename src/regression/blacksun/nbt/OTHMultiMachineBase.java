package com.newmaa.othtech.common.machine.machineclass;

import net.minecraft.nbt.NBTTagCompound;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

/** Test-only parent. GT's real superclass needs a running Forge LaunchClassLoader. */
public abstract class OTHMultiMachineBase<T> implements IMetaTileEntity {

    protected final String mName;

    protected OTHMultiMachineBase(String name) {
        mName = name;
    }

    protected OTHMultiMachineBase(int id, String name, String regional) {
        this(name);
    }

    public void saveNBTData(NBTTagCompound tag) {}

    public void loadNBTData(NBTTagCompound tag) {}

    public void setItemNBT(NBTTagCompound tag) {}

    public IGregTechTileEntity getBaseMetaTileEntity() {
        return null;
    }
}
