package com.newmaa.othtech.common.machine.machineclass.hyperology;

import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;

/** The display order is independent of the saved energy channel and the physical dock. */
public enum StarPart {

    CORE("hgm", "OTEHyperologyGodMachine", -1, 187, 120, 187, 21, 19),
    SPLIT("hasp", "OTEAtomicSplitter", 0, 25, 39, 23),
    BUILD("haco", "OTEAtomicConstructor", 1, 25, 39, 23),
    REACT("hfhr", "OTEFinalHyperologyReactor", 2, 25, 47, 25),
    EMIT("hscf", "OTESupercriticalFieldEmitter", 3, 25, 49, 23),
    POLYMERIZE("hpol", "OTELogPolymerization", 6, 27, 53, 27),
    OBSERVE("hlog", "OTELogObservation", 4, 27, 55, 23),
    BEAM("hbbm", "OTEBeamlineBackflow", 7, 25, 43, 25),
    COLLIDE("hpcm", "OTEParticleCollider", 8, 25, 51, 27);

    public static final int MODULES = values().length - 1;
    public static final int DOCK_Y = 19;
    private static final int DOCK_FRONT = 11;
    // Local X points right from the front. Z points towards the player. Start at the rear and go clockwise.
    private static final int[][] ISLANDS = { { 0, -78 }, { 55, -55 }, { 78, 0 }, { 55, 55 }, { 0, 78 }, { -55, 55 },
        { -78, 0 }, { -55, -55 } };
    public static final int DOCKS = ISLANDS.length;
    // Front, right, back and left, as seen by a player facing the core.
    private static final int[][] SIDES = { { 0, 1 }, { 1, 0 }, { 0, -1 }, { -1, 0 } };
    public static final int SIDES_PER_DOCK = SIDES.length;
    public static final int SOCKETS = DOCKS * SIDES_PER_DOCK;
    public static final int CYCLE_TICKS = 40;

    public final String key;
    public final int front, a, b, c, width, height, depth, controllerY;
    private final int channel;
    private final String shapeName;

    StarPart(String key, String shapeName, int channel, int width, int height, int depth) {
        this(key, shapeName, channel, width, height, depth, DOCK_FRONT, 0);
    }

    StarPart(String key, String shapeName, int channel, int width, int height, int depth, int front, int controllerY) {
        this.key = key;
        this.shapeName = shapeName;
        this.channel = channel;
        this.width = width;
        this.height = height;
        this.depth = depth;
        this.front = front;
        this.controllerY = controllerY;
        a = width / 2;
        b = height - 1 - controllerY;
        c = depth / 2 - front;
    }

    // Transient GUI words only. Four ordinal bits and one offline flag per socket.
    public static final int OFFLINE = 16, TYPE_MASK = OFFLINE - 1;
    private static final int SOCKET_BITS = 5, SOCKET_MASK = OFFLINE | TYPE_MASK;
    public static final int SOCKETS_PER_WORD = Long.SIZE / SOCKET_BITS;
    public static final int STATUS_WORDS = (SOCKETS + SOCKETS_PER_WORD - 1) / SOCKETS_PER_WORD;

    public static int socketStatus(long word, int socket) {
        return (int) (word >>> (SOCKET_BITS * (socket % SOCKETS_PER_WORD))) & SOCKET_MASK;
    }

    public static void setSocketStatus(long[] words, int socket, StarPart module, boolean linked) {
        int index = socket / SOCKETS_PER_WORD, shift = SOCKET_BITS * (socket % SOCKETS_PER_WORD);
        long value = module == null ? 0 : module.ordinal() | (linked ? 0 : OFFLINE);
        words[index] = (words[index] & ~((long) SOCKET_MASK << shift)) | (value << shift);
    }

    public static void dockOffset(int dock, ExtendedFacing facing, int[] xyz) {
        socketOffset(dock * SIDES_PER_DOCK, facing, xyz);
    }

    public static void socketOffset(int socket, ExtendedFacing facing, int[] xyz) {
        int[] center = ISLANDS[socket / SIDES_PER_DOCK], side = SIDES[socket % SIDES_PER_DOCK];
        facing.getWorldOffset(
            new int[] { center[0] + side[0] * DOCK_FRONT, CORE.controllerY - DOCK_Y,
                CORE.front - side[1] * DOCK_FRONT - center[1] },
            xyz);
    }

    public static ForgeDirection socketFacing(int socket, ForgeDirection front) {
        int[] side = SIDES[socket % SIDES_PER_DOCK];
        int x = side[0] * front.offsetZ + side[1] * front.offsetX;
        int z = side[1] * front.offsetZ - side[0] * front.offsetX;
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS)
            if (direction.offsetX == x && direction.offsetZ == z) return direction;
        return ForgeDirection.UNKNOWN;
    }

    public String resource() {
        return "/assets/123technology/structures/ote/" + shapeName + "_shapeMain.shape.gz";
    }

    public int channel() {
        return channel;
    }

    public boolean logModule() {
        return this == POLYMERIZE || this == OBSERVE;
    }
}
