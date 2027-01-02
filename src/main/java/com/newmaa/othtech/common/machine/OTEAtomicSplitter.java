package com.newmaa.othtech.common.machine;

import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEAtomicSplitter extends OTEStarProcessor<OTEAtomicSplitter> {

    // ===================== Constructors =====================
    public OTEAtomicSplitter(int id, String name, String local) {
        super(id, name, local, StarPart.SPLIT, OTEAtomicSplitter.class);
    }

    private OTEAtomicSplitter(OTEAtomicSplitter prototype) {
        super(prototype);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTEAtomicSplitter(this);
    }

}
