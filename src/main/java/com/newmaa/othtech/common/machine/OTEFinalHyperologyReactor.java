package com.newmaa.othtech.common.machine;

import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEFinalHyperologyReactor extends OTEStarProcessor<OTEFinalHyperologyReactor> {

    // ===================== Constructors =====================
    public OTEFinalHyperologyReactor(int id, String name, String local) {
        super(id, name, local, StarPart.REACT, OTEFinalHyperologyReactor.class);
    }

    private OTEFinalHyperologyReactor(OTEFinalHyperologyReactor prototype) {
        super(prototype);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTEFinalHyperologyReactor(this);
    }

}
