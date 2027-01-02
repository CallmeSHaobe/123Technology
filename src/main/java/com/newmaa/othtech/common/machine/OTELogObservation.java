package com.newmaa.othtech.common.machine;

import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

@IMetaTileEntity.SkipGenerateDescription
public final class OTELogObservation extends OTEStarProcessor<OTELogObservation> {

    // ===================== Constructors =====================
    public OTELogObservation(int id, String name, String local) {
        super(id, name, local, StarPart.OBSERVE, OTELogObservation.class);
    }

    private OTELogObservation(OTELogObservation prototype) {
        super(prototype);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTELogObservation(this);
    }

}
