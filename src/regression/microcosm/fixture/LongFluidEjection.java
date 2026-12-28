package com.newmaa.othtech.utils;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import gregtech.api.util.GTUtility.FluidId;

public final class LongFluidEjection {

    public static long capacity, transferred;

    public static Map<FluidId, Long> transfer(Map<FluidId, Long> batch, List<?> hatches, boolean simulate,
        boolean protect) {
        if (simulate || !protect || batch.size() != 1 || hatches.size() != 1) throw new AssertionError();
        Map.Entry<FluidId, Long> entry = batch.entrySet().iterator().next();
        long accepted = Math.min(capacity, entry.getValue());
        capacity -= accepted;
        transferred += accepted;
        return Collections.singletonMap(entry.getKey(), entry.getValue() - accepted);
    }
}
