package com.newmaa.othtech.common.machine.bureau;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.Function;

import net.minecraft.world.ChunkPosition;

/** One loaded chunk's latest confirmed emissions. Never retain a machine, its world, or its chunk. */
final class BureauEmissions<T> {

    private static final int WINDOW = 600;
    private final Map<T, Map<T, Sample>> outlets = new WeakHashMap<>();
    private final Function<T, ChunkPosition> position;

    BureauEmissions(Function<T, ChunkPosition> position) {
        this.position = position;
    }

    void record(T machine, T outlet, long tick) {
        // A shared muffler may serve more than one controller. Keep a separate timestamp per pair.
        outlets.computeIfAbsent(outlet, key -> new WeakHashMap<>())
            .put(machine, new Sample(tick, position.apply(machine), position.apply(outlet)));
    }

    void collect(long tick, BiConsumer<T, T> accept) {
        Iterator<Map.Entry<T, Map<T, Sample>>> ports = outlets.entrySet()
            .iterator();
        while (ports.hasNext()) {
            Map.Entry<T, Map<T, Sample>> port = ports.next();
            T outlet = port.getKey();
            ChunkPosition at = position.apply(outlet);
            Map<T, Sample> sources = port.getValue();
            sources.entrySet()
                .removeIf(entry -> {
                    T machine = entry.getKey();
                    Sample sample = entry.getValue();
                    if (tick < sample.tick || tick - sample.tick >= WINDOW
                        || !sample.outlet.equals(at)
                        || !sample.machine.equals(position.apply(machine))) return true;
                    accept.accept(machine, outlet);
                    return false;
                });
            if (sources.isEmpty()) ports.remove();
        }
    }

    private static final class Sample {

        final long tick;
        final ChunkPosition machine;
        final ChunkPosition outlet;

        Sample(long tick, ChunkPosition machine, ChunkPosition outlet) {
            this.tick = tick;
            this.machine = machine;
            this.outlet = outlet;
        }
    }
}
