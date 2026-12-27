package com.newmaa.othtech.common.machine.machineclass;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-thread only. Each transmitter refreshes its signed field once per powered tick. */
public final class WirelessAntimonyField {

    public static final int MAX_STRENGTH_BS = 114_514;

    public static final class Reading {

        public static final Reading NONE = new Reading(0, 0);
        public final int antimonyBs;
        public final int niobiumBn;

        private Reading(int antimonyBs, int niobiumBn) {
            this.antimonyBs = antimonyBs;
            this.niobiumBn = niobiumBn;
        }

        public boolean hasField() {
            return antimonyBs > 0 || niobiumBn > 0;
        }

        public Reading strongestWith(Reading other) {
            if (!other.hasField()) return this;
            if (!hasField()) return other;
            return new Reading(Math.max(antimonyBs, other.antimonyBs), Math.max(niobiumBn, other.niobiumBn));
        }
    }

    private static final class Signal {

        final UUID team;
        final byte color;
        final int strengthBs;
        final int tick;

        Signal(UUID team, byte color, int strengthBs, int tick) {
            this.team = team;
            this.color = color;
            this.strengthBs = strengthBs;
            this.tick = tick;
        }
    }

    // Tokens have no reference back to a hatch, chunk or world.
    private final Map<Object, Signal> signals = new HashMap<>();
    private int lastTick;

    public void broadcast(Object source, UUID team, byte color, int strengthBs, int tick) {
        expire(tick);
        if (team == null || strengthBs == 0 || strengthBs < -MAX_STRENGTH_BS || strengthBs > MAX_STRENGTH_BS) {
            disconnect(source);
            return;
        }
        signals.put(source, new Signal(team, color, strengthBs, tick));
    }

    public void disconnect(Object source) {
        signals.remove(source);
    }

    public Reading transmission(Object source, int tick) {
        expire(tick);
        Signal signal = signals.get(source);
        return signal == null ? Reading.NONE
            : new Reading(Math.max(0, signal.strengthBs), Math.max(0, -signal.strengthBs));
    }

    public Reading receive(UUID team, byte color, int tick) {
        expire(tick);
        if (team == null || signals.isEmpty()) return Reading.NONE;
        int antimony = 0;
        int niobium = 0;
        for (Signal signal : signals.values()) {
            if (signal.color != color || !team.equals(signal.team)) continue;
            // Multiple ports on one generator must not multiply its field.
            antimony = Math.max(antimony, signal.strengthBs);
            niobium = Math.max(niobium, -signal.strengthBs);
        }
        return new Reading(antimony, niobium);
    }

    private void expire(int tick) {
        if (tick == lastTick) return;
        lastTick = tick;
        // A receiver may tick before its generator. Explicit disconnects take effect immediately.
        signals.values()
            .removeIf(signal -> signal.tick != tick && signal.tick != tick - 1);
    }
}
