package com.newmaa.othtech.machine;

import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunController;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

public final class OTEBlackSun extends BlackSunController {

    public OTEBlackSun(int id, String name, String regional, int kind) {
        super(id, name, regional, kind);
    }

    private OTEBlackSun(String name, int kind) {
        super(name, kind);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new OTEBlackSun(mName, kind);
    }
}
