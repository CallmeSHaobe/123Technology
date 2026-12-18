package com.newmaa.othtech.common.dimensions.geofront;

import static com.newmaa.othtech.common.dimensions.RegisterDimensions.GEOFRONT_ID;
import static com.newmaa.othtech.common.dimensions.structure.ross123b.NervHeadquarters.MACHINE_Y;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.newmaa.othtech.common.dimensions.dogma.RegisterCentralDogma;

/** Fixed equipment layout, shared by the building pass, GT installation and offline previews. */
public final class NervMachineSite {

    public enum Kind {
        HAMMER,
        BENDER,
        PRESS,
        CUTTER,
        LATHE,
        EXTRUDER,
        COMPRESSOR,
        ALLOY_SMELTER,
        WIREMILL,
        ASSEMBLER,
        ENGRAVER,
        CIRCUIT_ASSEMBLER,
        POLARIZER,
        ARC_FURNACE,
        MACERATOR,
        CENTRIFUGE,
        MIXER,
        CHEMICAL_BATH,
        REACTOR,
        ELECTROLYSER,
        DISTILLERY,
        FLUID_EXTRACTOR,
        SOLIDIFIER,
        CANNER,
        RACK,
        BUFFER
    }

    private enum Bank {

        PLATES(Kind.HAMMER, Kind.BENDER, Kind.PRESS),
        SHAFTS(Kind.CUTTER, Kind.LATHE, Kind.EXTRUDER),
        CASTING(Kind.ALLOY_SMELTER, Kind.FLUID_EXTRACTOR, Kind.SOLIDIFIER),
        WELDING(Kind.COMPRESSOR, Kind.ARC_FURNACE, Kind.ASSEMBLER),
        CABLES(Kind.EXTRUDER, Kind.WIREMILL, Kind.ASSEMBLER),
        CIRCUITS(Kind.ENGRAVER, Kind.CIRCUIT_ASSEMBLER, Kind.ASSEMBLER),
        MOTORS(Kind.LATHE, Kind.POLARIZER, Kind.ASSEMBLER),
        RECOVERY(Kind.MACERATOR, Kind.CENTRIFUGE, Kind.ELECTROLYSER),
        CLEANING(Kind.MIXER, Kind.CHEMICAL_BATH, Kind.CENTRIFUGE),
        COOLANT(Kind.REACTOR, Kind.DISTILLERY, Kind.CANNER);

        final Kind[] machines;

        Bank(Kind left, Kind centre, Kind right) {
            machines = new Kind[] { left, centre, right };
        }
    }

    private static final Map<Integer, Map<Long, List<NervMachineSite>>> CHUNKS = new HashMap<>();
    public static final int PAD_META = 8;
    public final int dimension, x, y, z;
    public final Kind kind;

    static {
        Bank[] west = { Bank.SHAFTS, Bank.PLATES, Bank.CASTING, Bank.WELDING };
        Bank[] east = { Bank.CIRCUITS, Bank.CABLES, Bank.MOTORS, Bank.RECOVERY };
        for (int x : new int[] { 59, 71, 83 }) {
            for (int row = 0; row < west.length; row++) {
                int z = -24 - row * 12;
                bank(GEOFRONT_ID, -x, MACHINE_Y, z, west[row]);
                bank(GEOFRONT_ID, x, MACHINE_Y, z, east[row]);
            }
        }

        add(RegisterCentralDogma.ID, -240, 221, 100, Kind.RACK);
        add(RegisterCentralDogma.ID, -224, 221, 116, Kind.RACK);
        add(RegisterCentralDogma.ID, -208, 221, 100, Kind.RACK);
        hangar(-416, Bank.CLEANING, Bank.COOLANT);
        hangar(-256, Bank.SHAFTS, Bank.MOTORS);
        hangar(-96, Bank.WELDING, Bank.CABLES);
        laboratory(132, Bank.CLEANING, Bank.COOLANT, Bank.RECOVERY, Bank.SHAFTS, Bank.PLATES, Bank.WELDING);
        laboratory(180, Bank.CIRCUITS, Bank.CABLES, Bank.MOTORS, Bank.CIRCUITS, Bank.CABLES, Bank.MOTORS);
        Bank[] pumps = { Bank.RECOVERY, Bank.CLEANING, Bank.COOLANT, Bank.CASTING, Bank.MOTORS, Bank.CABLES };
        for (int row = 0; row < pumps.length; row++) {
            for (int x = -168; x <= -24; x += 16) bank(RegisterCentralDogma.ID, x, 6, -152 + row * 16, pumps[row]);
        }
    }

    private static void laboratory(int y, Bank... columns) {
        // One three-machine bench per floor and chunk, aligned with lab.py.
        for (int column = 0; column < columns.length; column++) {
            for (int z = 56; z <= 104; z += 16) bank(RegisterCentralDogma.ID, 8 + column * 16, y, z, columns[column]);
        }
    }

    private static void hangar(int axis, Bank west, Bank east) {
        int dim = RegisterCentralDogma.ID;
        add(dim, axis + 10, 180, 266, Kind.BUFFER);
        Bank[] service = { Bank.RECOVERY, Bank.CASTING, Bank.PLATES, Bank.SHAFTS, Bank.MOTORS, Bank.CABLES,
            Bank.CIRCUITS };
        for (int level = 0; level < service.length; level++) {
            // Match bay01.gallery: stagger the rows between pillars and across chunk boundaries.
            int y = 132 + 8 * level, offset = 16 * (level % 4);
            bank(dim, axis - 60, y, 238 + offset, west);
            bank(dim, axis + 59, y, 238 + offset, east);
            bank(dim, axis - 60, y, 318 + offset, service[level]);
            bank(dim, axis + 59, y, 318 + offset, service[service.length - 1 - level]);
        }
    }

    private static void bank(int dimension, int x, int y, int z, Bank bank) {
        for (int i = 0; i < bank.machines.length; i++) add(dimension, x + i - 1, y, z, bank.machines[i]);
    }

    private NervMachineSite(int dimension, int x, int y, int z, Kind kind) {
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.kind = kind;
    }

    private static long key(int cx, int cz) {
        return ((long) cx << 32) | (cz & 0xffffffffL);
    }

    private static void add(int dimension, int x, int y, int z, Kind kind) {
        CHUNKS.computeIfAbsent(dimension, ignored -> new HashMap<>())
            .computeIfAbsent(key(x >> 4, z >> 4), ignored -> new ArrayList<>())
            .add(new NervMachineSite(dimension, x, y, z, kind));
    }

    public static List<NervMachineSite> inChunk(int dimension, int cx, int cz) {
        Map<Long, List<NervMachineSite>> map = CHUNKS.get(dimension);
        List<NervMachineSite> sites = map == null ? null : map.get(key(cx, cz));
        return sites == null ? Collections.emptyList() : Collections.unmodifiableList(sites);
    }

    public static NervMachineSite at(int dimension, int x, int y, int z) {
        for (NervMachineSite site : inChunk(dimension, x >> 4, z >> 4))
            if (site.x == x && site.y == y && site.z == z) return site;
        return null;
    }
}
