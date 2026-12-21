package com.newmaa.othtech.common.machine.single;

import com.newmaa.othtech.common.OTHItemList;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.VoltageIndex;

public enum HyperologyTier {

    MV(23613, VoltageIndex.MV, 1, OTHItemList.HyperologyMV),
    HV(23614, VoltageIndex.HV, 5, OTHItemList.HyperologyHV),
    EV(23615, VoltageIndex.EV, 10, OTHItemList.HyperologyEV),
    IV(23616, VoltageIndex.IV, 25, OTHItemList.HyperologyIV),
    LuV(23617, VoltageIndex.LuV, 50, OTHItemList.HyperologyLuV),
    ZPM(23618, VoltageIndex.ZPM, 250, OTHItemList.HyperologyZPM);

    private static final String[] R = { "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X" };

    public final int id;
    public final int voltageTier;
    public final int field;
    public final OTHItemList item;

    HyperologyTier(int id, int voltageTier, int field, OTHItemList item) {
        this.id = id;
        this.voltageTier = voltageTier;
        this.field = field;
        this.item = item;
    }

    public int level() {
        return voltageTier - VoltageIndex.MV + 1;
    }

    public String romanLevel() {
        return R[level() - 1];
    }

    public static long capacity(int voltageTier) {
        return GTValues.V[voltageTier] * 1024L;
    }

    public static HyperologyTier minimum(int field, int eut) {
        for (HyperologyTier tier : values()) {
            if (tier.field >= field && GTValues.V[tier.voltageTier] >= eut) return tier;
        }
        throw new IllegalArgumentException("Unsupported Hyperology reaction: " + field + " Bs, " + eut + " EU/t");
    }
}
