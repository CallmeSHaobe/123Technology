package com.newmaa.othtech.common.machine;

import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEAtomicConstructor extends OTEStarProcessor<OTEAtomicConstructor> {

    // ===================== Constructors =====================
    public OTEAtomicConstructor(int id, String name, String local) {
        super(id, name, local, StarPart.BUILD, OTEAtomicConstructor.class);
    }

    private OTEAtomicConstructor(OTEAtomicConstructor prototype) {
        super(prototype);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTEAtomicConstructor(this);
    }

}
