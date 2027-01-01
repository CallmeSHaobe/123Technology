package com.newmaa.othtech.common.machine;

import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

@IMetaTileEntity.SkipGenerateDescription
public final class OTELogPolymerization extends OTEStarProcessor<OTELogPolymerization> {

    // ===================== Constructors =====================
    public OTELogPolymerization(int id, String name, String local) {
        super(id, name, local, StarPart.POLYMERIZE, OTELogPolymerization.class);
    }

    private OTELogPolymerization(OTELogPolymerization prototype) {
        super(prototype);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTELogPolymerization(this);
    }

}
