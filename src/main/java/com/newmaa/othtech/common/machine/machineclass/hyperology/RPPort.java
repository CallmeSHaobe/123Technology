package com.newmaa.othtech.common.machine.machineclass.hyperology;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.lazy;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;

import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.newmaa.othtech.common.machine.hatch.OTEProbabilityInterferenceHatch;

import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.TAE;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.util.GTStructureUtility;
import gregtech.api.util.GTUtility;
import gregtech.common.tileentities.machines.multi.purification.MTEPurificationUnitBase;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.MTEQuantumForceTransformer;
import tectech.thing.metaTileEntity.multi.MTEEyeOfHarmony;

/** One optional, non-I/O port. Publish only the result of a real, complete structure scan. */
public final class RPPort {

    /** A ruined batch is distinct from a valid recipe with zero chance. */
    public interface CycleFailure {

        boolean oth$cycleFailed();
    }

    public interface Host {

        RPPort oth$rpPort();

        /** Current roll in basis points, or -1 while idle. */
        int oth$currentChance();
    }

    /** The QFT's processing logic owns the roll, but only the controller survives a world reload. */
    public interface Quantum {

        int oth$lockOutput(int chance, int parallels);
    }

    private final Host controller;
    private boolean scanning;
    private int casingTexture;
    private OTEProbabilityInterferenceHatch candidate, connected;

    public RPPort(Host controller) {
        this.controller = controller;
    }

    public void begin() {
        scanning = true;
        candidate = null;
    }

    public void finish(boolean valid) {
        scanning = false;
        if (!valid) candidate = null;
        if (connected != null && connected != candidate && connected.isValid()) connected.updateTexture(0);
        connected = candidate;
        if (connected != null) {
            connected.updateTexture(casingTexture);
            connected.bind(this);
        }
        candidate = null;
    }

    private boolean accept(IGregTechTileEntity tile, int texture) {
        if (!(tile.getMetaTileEntity() instanceof OTEProbabilityInterferenceHatch hatch)) return false;
        if (!scanning) return true;
        if (candidate != null && candidate != hatch) return false;
        candidate = hatch;
        casingTexture = texture;
        return true;
    }

    public static OTEProbabilityInterferenceHatch hatch(Object controller) {
        return controller instanceof Host host ? host.oth$rpPort().connected : null;
    }

    public int currentChance(OTEProbabilityInterferenceHatch hatch) {
        if (connected != hatch || hatch == null
            || !hatch.isValid()
            || !(controller instanceof MTEMultiBlockBase machine)
            || !machine.isValid()
            || !machine.mMachine) return -1;
        return controller.oth$currentChance();
    }

    public boolean isEstimate() {
        return controller instanceof MTEPurificationUnitBase<?>;
    }

    /** Keep GT's original casing, placement order and all dedicated hatch positions intact. */
    public static <T> IStructureElement<T> attach(char key, IStructureElement<T> original) {
        if (key != 'H' && key != 'A' && key != 'B') return original;
        return lazy((T machine) -> {
            int texture = texture(machine, key);
            if (texture < 0) return original;
            return ofChain(
                original,
                GTStructureUtility.ofHatchAdder(
                    (host, tile, id) -> ((Host) host).oth$rpPort()
                        .accept(tile, id),
                    texture,
                    1));
        });
    }

    private static int texture(Object machine, char key) {
        if (machine instanceof MTEQuantumForceTransformer && key == 'H') return TAE.getIndexFromPage(0, 10);
        if (machine instanceof MTEEyeOfHarmony && key == 'H')
            return Casings.InfiniteSpacetimeEnergyBoundaryCasing.getTextureId();
        if (!(machine instanceof MTEPurificationUnitBase<?>unit)) return -1;
        int meta = switch (unit.getWaterTier()) {
            case 1 -> key == 'H' ? 5 : -1;
            case 2 -> key == 'A' ? 10 : -1;
            case 3 -> key == 'B' ? 6 : -1;
            case 5 -> key == 'B' ? 11 : -1;
            case 6 -> key == 'H' ? 12 : -1;
            default -> -1;
        };
        return meta < 0 ? -1 : GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings9, meta);
    }
}
