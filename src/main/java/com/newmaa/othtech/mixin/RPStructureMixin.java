package com.newmaa.othtech.mixin;

import java.util.List;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.newmaa.othtech.common.machine.machineclass.hyperology.RPPort;
import com.newmaa.othtech.utils.OTHLocalization;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.structure.error.StructureError;
import gregtech.common.tileentities.machines.multi.purification.MTEPurificationUnitClarifier;
import gregtech.common.tileentities.machines.multi.purification.MTEPurificationUnitFlocculation;
import gregtech.common.tileentities.machines.multi.purification.MTEPurificationUnitOzonation;
import gregtech.common.tileentities.machines.multi.purification.MTEPurificationUnitPlasmaHeater;
import gregtech.common.tileentities.machines.multi.purification.MTEPurificationUnitUVTreatment;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.MTEQuantumForceTransformer;
import tectech.thing.metaTileEntity.multi.MTEEyeOfHarmony;

@Mixin(
    value = { MTEEyeOfHarmony.class, MTEPurificationUnitClarifier.class, MTEPurificationUnitOzonation.class,
        MTEPurificationUnitFlocculation.class, MTEPurificationUnitPlasmaHeater.class,
        MTEPurificationUnitUVTreatment.class, MTEQuantumForceTransformer.class },
    remap = false)
public abstract class RPStructureMixin implements RPPort.Host {

    @Unique
    private final RPPort oth$port = new RPPort(this);

    @Override
    public RPPort oth$rpPort() {
        return oth$port;
    }

    @ModifyArg(
        method = "<clinit>",
        at = @At(
            value = "INVOKE",
            target = "Lcom/gtnewhorizon/structurelib/structure/StructureDefinition$Builder;addElement(CLcom/gtnewhorizon/structurelib/structure/IStructureElement;)Lcom/gtnewhorizon/structurelib/structure/StructureDefinition$Builder;"),
        index = 1,
        require = 1)
    private static IStructureElement<?> oth$withPort(char key, IStructureElement<?> original) {
        return RPPort.attach(key, original);
    }

    @Inject(method = "checkMachine", at = @At("HEAD"), require = 1)
    private void oth$begin(IGregTechTileEntity tile, ItemStack stack, List<StructureError> errors, CallbackInfo ci) {
        oth$port.begin();
    }

    @Inject(method = "checkMachine", at = @At("RETURN"), require = 1)
    private void oth$finish(IGregTechTileEntity tile, ItemStack stack, List<StructureError> errors, CallbackInfo ci) {
        oth$port.finish(errors.isEmpty());
    }

    @ModifyArg(
        method = "createTooltip",
        at = @At(
            value = "INVOKE",
            target = "Lgregtech/api/util/MultiblockTooltipBuilder;addStructureInfo(Ljava/lang/String;)Lgregtech/api/util/MultiblockTooltipBuilder;",
            ordinal = 0),
        require = 1)
    private String oth$hint(String separator) {
        return OTHLocalization.text(this instanceof RPPort.Quantum ? "ote.cm.rph.qft" : "ote.cm.rph.1");
    }
}
