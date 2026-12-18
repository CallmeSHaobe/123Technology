package com.newmaa.othtech.common.dimensions.geofront;

import com.newmaa.othtech.common.dimensions.dogma.CentralDogmaTransit.Action;

public final class NorthTransitCheck {

    private static void expect(Action actual, Action expected) {
        if (actual != expected) throw new AssertionError(actual + " instead of " + expected);
    }

    public static void main(String[] args) {
        for (double x = -9.5; x < 11; x++) {
            NorthTransit state = new NorthTransit();
            double upper = x + 8;
            if (NorthTransit.mapX(upper, false) != x || NorthTransit.mapX(x, true) != upper)
                throw new AssertionError("lane offset");
            expect(state.sample(false, upper, 32, -505, false, true), Action.NONE);
            expect(state.sample(false, upper, 32, -504, false, true), Action.DESCEND);
            double z = NorthTransit.mapZ(-504, false);
            if (z != -1784 || NorthTransit.mapZ(z, true) != -504) throw new AssertionError("offset");
            NorthTransit back = new NorthTransit();
            expect(back.sample(true, x, 208, z, false, false), Action.NONE);
            expect(back.sample(true, x, 208, -1808, false, false), Action.ASCEND);
        }
        NorthTransit state = new NorthTransit();
        expect(state.sample(false, -2.01, 32, -504, false, true), Action.NONE);
        expect(state.sample(false, 19, 32, -504, false, true), Action.NONE);
        expect(state.sample(false, 8, 81, -504, false, true), Action.NONE);
        expect(state.sample(true, 11, 208, -1808, false, true), Action.NONE);
        expect(state.sample(false, 0, 32, -505, false, false), Action.NONE);
        expect(state.sample(false, 0, 32, -504, false, false), Action.CLOSED);
        expect(state.sample(false, 0, 32, -520, false, true), Action.NONE);
        expect(state.sample(false, 0, 32, -501, false, true), Action.DESCEND);
        expect(state.sample(true, 8, 208, -1760, true, false), Action.NONE);
        expect(state.sample(true, 8, 208, -1760, false, false), Action.NONE);
        expect(state.sample(true, 8, 208, -1760, true, false), Action.ESCAPE);
        System.out.println("North transit: 21 round trips, entry lock, direct entry and escape passed");
    }
}
