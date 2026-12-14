package com.newmaa.othtech.common.dimensions.dogma;

import static com.newmaa.othtech.common.dimensions.dogma.CentralDogmaTransit.*;
import static com.newmaa.othtech.common.dimensions.dogma.CentralDogmaTransit.Action.*;

public final class CentralDogmaTransitCheck {

    private static int checks;

    private static void expect(Action expected, Action actual) {
        if (expected != actual) throw new AssertionError("#" + checks + ": " + actual + " instead of " + expected);
        checks++;
    }

    public static void main(String[] args) {
        for (double y = 12; y <= 16; y += 0.125) {
            double other = mapHeight(y, false);
            if (other != y + 228 || mapHeight(other, true) != y) throw new AssertionError("Mapping");
            CentralDogmaTransit top = new CentralDogmaTransit(), bottom = new CentralDogmaTransit();
            expect(DESCEND, top.sample(false, -77, y, 32, false, true));
            expect(NONE, top.sample(false, -78, y, 32, false, true));
            expect(NONE, bottom.sample(true, -77, other, 32, false, false));
            expect(ASCEND, bottom.sample(true, -59, other, 32, false, false));
            expect(NONE, top.sample(false, -59, y, 32, false, true));
        }
        CentralDogmaTransit a = new CentralDogmaTransit();
        expect(NONE, a.sample(false, -76, 12, 37, false, true));
        expect(NONE, a.sample(false, -76, 17, 32, false, true));
        expect(CLOSED, a.sample(false, -76, 12, 32, false, false));
        expect(NONE, a.sample(false, -76, 12, 32, false, false));
        expect(NONE, a.sample(false, -65, 12, 32, false, true));
        expect(DESCEND, a.sample(false, -79, 12, 32, false, true));
        expect(NONE, a.sample(true, -120, 240, 18, false, false));
        expect(ESCAPE, a.sample(true, -120, 240, 18, true, false));
        System.out.println("Dogma transit: " + checks + " state checks and 33 round trips passed");
    }
}
