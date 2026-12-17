package com.newmaa.othtech.common.dimensions.dogma;

import static com.newmaa.othtech.common.dimensions.dogma.CentralDogmaTransit.*;
import static com.newmaa.othtech.common.dimensions.dogma.CentralDogmaTransit.Action.*;

public final class CentralDogmaTransitCheck {

    private static int checks;

    private static void expect(Action expected, Action actual) {
        if (expected != actual) throw new AssertionError("#" + checks + ": " + actual + " instead of " + expected);
        checks++;
    }

    private static void checkCurtain(boolean lower) {
        int y = feet(lower), x = curtainX(lower);
        if (x != (lower ? -59 : -77) || !insideTunnel(lower, x, y, 28)
            || !insideTunnel(lower, x, y + 5.99, 36.99)
            || insideTunnel(lower, x, y + 6, Z)
            || insideTunnel(lower, x, y - 0.01, Z)
            || insideTunnel(lower, x, y, 27.99)
            || insideTunnel(lower, x, y, 37)
            || insideTunnel(lower, WEST - 0.01, y, Z)
            || insideTunnel(lower, EAST + 1, y, Z)
            || insideTunnel(lower, EXIT_X, BOTTOM, EXIT_Z)) throw new AssertionError("Curtain bounds");
        int direction = lower ? 1 : -1;
        int line = lower ? UP : DOWN;
        if ((x - line) * direction <= 0 || (line - curtainX(!lower)) * direction <= 0)
            throw new AssertionError("Curtain across arrival route");
        CentralDogmaTransit route = new CentralDogmaTransit();
        expect(NONE, route.sample(lower, line - direction * 0.01, y, Z, false, true));
        expect(lower ? ASCEND : DESCEND, route.sample(lower, line, y, Z, false, true));
    }

    public static void main(String[] args) {
        checkCurtain(false);
        checkCurtain(true);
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
