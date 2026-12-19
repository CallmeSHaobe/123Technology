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

    private boolean explodedThisTick = false;

    public final void explodeMultiblockOTH() {
        if (explodedThisTick) {
            return;
        }
        if (Config.is_TT_Boom) {
            TecTech.proxy.broadcast(
                "Multi Explode BOOM! " + getBaseMetaTileEntity().getXCoord()
                    + ' '
                    + getBaseMetaTileEntity().getYCoord()
                    + ' '
                    + getBaseMetaTileEntity().getZCoord());
            StackTraceElement[] ste = Thread.currentThread()
                .getStackTrace();
            TecTech.proxy.broadcast("Multi Explode BOOM! " + ste[2].toString());
            explodedThisTick = true;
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
    }

    @Override
    public void onRemoval() {
        try {
            if (ePowerPass && getEUVar() > V[3]
                || eDismantleBoom && mMaxProgresstime > 0 && areChunksAroundLoaded_EM()) {
                explodeMultiblockOTH();
            }
        } finally {
            // TT's final explodeMultiblock is empty. The parent still detaches hatch watchers and icons.
            super.onRemoval();
        }
    }

    @Override
    public void doExplosion(long aExplosionPower) {
        if (Config.is_TT_Boom) {
            explodeMultiblockOTH();
            super.doExplosion(aExplosionPower);
        }
    }
}
