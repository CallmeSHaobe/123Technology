package com.newmaa.othtech.common.machine.machineclass;

import static gregtech.api.enums.GTValues.V;

import com.brandon3055.draconicevolution.common.tileentities.multiblocktiles.reactor.ReactorExplosion;
import com.brandon3055.draconicevolution.common.utils.handlers.ProcessHandler;
import com.gtnewhorizons.modularui.api.screen.ModularWindow;
import com.gtnewhorizons.modularui.common.widget.DynamicPositionedColumn;
import com.gtnewhorizons.modularui.common.widget.SlotWidget;
import com.newmaa.othtech.Config;
import com.newmaa.othtech.common.machine.gui.OTHGuiBranding;

import gregtech.api.interfaces.ISecondaryDescribable;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEHatchEnergyDebug;
import gregtech.common.pollution.Pollution;
import tectech.TecTech;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;

public abstract class OTHTTMultiMachineBaseEM extends TTMultiblockBase implements ISecondaryDescribable {

    public OTHTTMultiMachineBaseEM(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public OTHTTMultiMachineBaseEM(String aName) {
        super(aName);
    }

    @Override
    protected void setProcessingLogicPower(ProcessingLogic logic) {
        // TT 的通用加仓路径直接写入 mEnergyHatches, 不会设置 GT 判断单仓 1A 限制用的标记.
        debugEnergyPresent = mEnergyHatches.stream()
            .anyMatch(MTEHatchEnergyDebug.class::isInstance);
        super.setProcessingLogicPower(logic);
    }

    @Override
    public void addGregTechLogo(ModularWindow.Builder builder) {
        OTHGuiBranding.addLegacyTecTechBranding(builder);
    }

    @Override
    protected void drawTexts(DynamicPositionedColumn screenElements, SlotWidget inventorySlot) {
        super.drawTexts(screenElements, inventorySlot);
        OTHGuiBranding.insetLegacyTecTechText(screenElements);
    }

    public void repairMachine() {
        mHardHammer = true;
        mScrewdriver = true;
        mCrowbar = true;
        mSolderingTool = true;
        mWrench = true;
    }

    @Override
    public boolean doRandomMaintenanceDamage() {
        return true;
    }

    @Override
    public void checkMaintenance() {}

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        return false;
    }

    @Override
    public final boolean shouldCheckMaintenance() {
        return false;
    }

    private boolean explosionStarted;

    private boolean allowsControllerExplosion() {
        return Config.is_TT_Boom && eDismantleBoom;
    }

    @Override
    public boolean willExplodeInRain() {
        return allowsControllerExplosion() && super.willExplodeInRain();
    }

    public final void explodeMultiblockOTH() {
        // A nearby hatch explosion can reach doExplosion before GT calls onRemoval.
        if (!allowsControllerExplosion() || explosionStarted) return;
        explosionStarted = true;
        TecTech.proxy.broadcast(
            "Multi Explode BOOM! " + getBaseMetaTileEntity()
                .getXCoord() + ' ' + getBaseMetaTileEntity().getYCoord() + ' ' + getBaseMetaTileEntity().getZCoord());
        StackTraceElement[] ste = Thread.currentThread()
            .getStackTrace();
        TecTech.proxy.broadcast("Multi Explode BOOM! " + ste[2].toString());
        extraExplosions_EM();
        Pollution.addPollution(getBaseMetaTileEntity(), 60000000);
        mInventory[1] = null;
        ProcessHandler.addProcess(
            new ReactorExplosion(
                getBaseMetaTileEntity().getWorld(),
                getBaseMetaTileEntity().getXCoord(),
                (int) getBaseMetaTileEntity().getYCoord(),
                getBaseMetaTileEntity().getZCoord(),
                (float) Math.log(getMaxInputEu())));
        getBaseMetaTileEntity().doExplosion(V[15]);
    }

    @Override
    public void onRemoval() {
        try {
            if (allowsControllerExplosion()
                && (ePowerPass && getEUVar() > V[3] || mMaxProgresstime > 0 && areChunksAroundLoaded_EM())) {
                explodeMultiblockOTH();
            }
        } finally {
            // TT's final explodeMultiblock is empty. The parent still detaches hatch watchers and icons.
            super.onRemoval();
        }
    }

    @Override
    public void doExplosion(long aExplosionPower) {
        explodeMultiblockOTH();
    }
}
