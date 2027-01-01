package com.newmaa.othtech.common.machine.icecream;

/** Part numbers deliberately match the upgrade bits. Covers and tools refer to the same mounting points. */
public final class IceServiceGuide {

    private IceServiceGuide() {}

    /** The currently actionable part takes precedence over the site of the original fault. */
    public static int target(int fault, boolean jammed) {
        switch (fault) {
            case 1:
            case 2:
                return 8;
            case 3:
            case 4:
            case 6:
            case 16:
            case 19:
            case 20:
            case 21:
                return 14;
            case 5:
            case 15:
            case 22:
            case 23:
            case 24:
            case 25:
                return 12;
            case 7:
            case 8:
                return 9;
            case 9:
            case 10:
            case 12:
                return 10;
            case 11:
            case 13:
            case 14:
                return 11;
            case 17:
            case 18:
                return 15;
            default:
                return jammed ? 0 : -1;
        }
    }

    public static boolean fieldRepair(int fault) {
        return fault >= 2 && fault <= 6 || fault == 20 || fault == 24;
    }

    /** Only electrical controls may be operated directly, never the paid tool steps. */
    public static int control(int fault) {
        switch (fault) {
            case 7:
                return 150;
            case 9:
            case 19:
            case 22:
                return 151;
            case 10:
                return 152;
            case 16:
                return 155;
            case 21:
                return 158;
            case 18:
                return 159;
            default:
                return -1;
        }
    }

    public static boolean canForce(int fault, boolean broken, boolean mixing) {
        if (broken || fault == 19 || fault == 20) return mixing;
        return fault == 9 || fault == 10 || fault == 12 || fault == 15 || fault == 16;
    }

    /** A commission in progress is not a report. The warranty and service nodes have their own screen. */
    public static long highlighted(long installed, long evidence, int dailyPart) {
        long candidates = evidence & ~installed & 0xffffffffL;
        long result = 0;
        while (candidates != 0) {
            int id = Long.numberOfTrailingZeros(candidates);
            if ((id != 8 || dailyPart == 0) && IceShop.prerequisite(installed, id)) result |= 1L << id;
            candidates &= candidates - 1;
        }
        return result;
    }

    public static int nextInBranch(long installed, int branch) {
        int id = branch * 8;
        int last = Math.min(id + 7, IceShop.NODES - 1);
        while (id < last && (installed & (1L << id)) != 0) id++;
        return id;
    }
}
