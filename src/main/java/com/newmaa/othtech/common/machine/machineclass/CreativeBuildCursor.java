package com.newmaa.othtech.common.machine.machineclass;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.structure.IStructureElement;

/** Resumable traversal of StructureLib's compiled piece, in the same order as iterateV2. */
final class CreativeBuildCursor<T> {

    private final IStructureElement<T>[] elements;
    private final int[] origin;
    private final int[] abc;
    private int index;

    CreativeBuildCursor(IStructureElement<T>[] elements, int a, int b, int c) {
        this.elements = elements;
        origin = new int[] { -a, -b, -c };
        abc = origin.clone();
    }

    boolean finished() {
        return index == elements.length;
    }

    // Reading the current position does not consume it. An unloaded target can be retried next tick.
    IStructureElement<T> current(ExtendedFacing facing, int[] xyz) {
        IStructureElement<T> element = elements[index];
        if (!element.isNavigating()) facing.getWorldOffset(abc, xyz);
        return element;
    }

    void advance() {
        IStructureElement<T> element = elements[index++];
        if (element.isNavigating()) {
            abc[0] = (element.resetA() ? origin[0] : abc[0]) + element.getStepA();
            abc[1] = (element.resetB() ? origin[1] : abc[1]) + element.getStepB();
            abc[2] = (element.resetC() ? origin[2] : abc[2]) + element.getStepC();
        } else {
            abc[0]++;
        }
    }
}
