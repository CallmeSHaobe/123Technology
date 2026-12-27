package com.newmaa.othtech.common.machine.machineclass;

import java.util.UUID;

import com.newmaa.othtech.common.machine.machineclass.WirelessAntimonyField.Reading;

public final class WirelessAntimonyFieldCheck {

    private static void expect(Reading field, int bs, int bn) {
        if (field.antimonyBs != bs || field.niobiumBn != bn || field.hasField() != (bs > 0 || bn > 0)) {
            throw new AssertionError(
                "Expected " + bs + " Bs, " + bn + " Bn, got " + field.antimonyBs + " Bs, " + field.niobiumBn + " Bn");
        }
    }

    public static void main(String[] args) {
        WirelessAntimonyField network = new WirelessAntimonyField();
        UUID team = new UUID(0, 1);
        UUID other = new UUID(0, 2);
        byte unpainted = -1;
        byte blue = 11;
        Object a = new Object();
        Object b = new Object();
        Object c = new Object();

        network.broadcast(a, team, unpainted, 51, 10);
        network.broadcast(b, team, unpainted, -114_514, 10);
        network.broadcast(c, team, unpainted, 114_514, 10);
        expect(network.transmission(a, 10), 51, 0);
        expect(
            network.transmission(a, 10)
                .strongestWith(network.transmission(b, 10)),
            51,
            114_514);
        expect(network.receive(team, unpainted, 10), 114_514, 114_514);
        expect(network.receive(team, blue, 10), 0, 0);
        expect(network.receive(other, unpainted, 10), 0, 0);
        expect(network.receive(null, unpainted, 10), 0, 0);
        expect(new WirelessAntimonyField().receive(team, unpainted, 10), 0, 0);

        network.disconnect(c);
        expect(network.receive(team, unpainted, 10), 51, 114_514);
        network.broadcast(a, team, blue, -1, 10);
        expect(network.receive(team, unpainted, 10), 0, 114_514);
        expect(network.receive(team, blue, 10), 0, 1);
        expect(network.receive(team, blue, 11), 0, 1);
        network.broadcast(a, other, blue, 51, 11);
        expect(network.receive(team, blue, 11), 0, 0);
        expect(network.receive(other, blue, 11), 51, 0);
        expect(network.receive(team, unpainted, 12), 0, 0);
        expect(network.transmission(b, 12), 0, 0);

        for (int invalid : new int[] { 0, 114_515, -114_515, Integer.MIN_VALUE, Integer.MAX_VALUE }) {
            network.broadcast(a, other, blue, 51, 12);
            network.broadcast(a, other, blue, invalid, 12);
            expect(network.receive(other, blue, 12), 0, 0);
        }
        network.broadcast(a, null, blue, 51, 12);
        expect(network.transmission(a, 12), 0, 0);
        network.broadcast(a, team, blue, 1, Integer.MAX_VALUE);
        expect(network.receive(team, blue, Integer.MIN_VALUE), 1, 0);
        expect(network.receive(team, blue, Integer.MIN_VALUE + 1), 0, 0);
        System.out.println("Wireless antimony field checks passed");
    }
}
