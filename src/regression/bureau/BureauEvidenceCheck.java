package com.newmaa.othtech.common.machine.bureau;

import static net.minecraft.world.ChunkCoordIntPair.chunkXZ2Int;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import net.minecraft.world.ChunkPosition;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.ChunkProviderServer;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Check the evidence window and the installed GT emission call sites without booting Forge. */
public final class BureauEvidenceCheck {

    private static final String GT_IMPL = "gregtech/api/metatileentity/implementations/";
    private static final String POLLUTION = "gregtech/common/pollution/Pollution";
    private static final String DIRECT = "addPollution(Lgregtech/api/interfaces/tileentity/IGregTechTileEntity;I)V";

    private BureauEvidenceCheck() {}

    public static void main(String[] args) throws IOException, URISyntaxException {
        checkDistricts();
        checkLedger();
        checkGregTech();
        System.out.println("Bureau evidence checks passed.");
    }

    private static void checkDistricts() {
        // A bare provider has no world or loader. A lookup must never try to generate missing chunks.
        int x = -11, z = 3;
        for (int tier = 1; tier <= 6; tier++) {
            int radius = 1 << (tier - 1);
            ChunkProviderServer provider = new ChunkProviderServer(null, null, null);
            Set<Chunk> expected = new HashSet<>();
            expected.add(addChunk(provider, x, z));
            for (int sign : new int[] { -1, 1 }) {
                expected.add(addChunk(provider, x + sign * radius, z - sign * radius));
                addChunk(provider, x + sign * (radius + 1), z);
                addChunk(provider, x, z + sign * (radius + 1));
            }
            addChunk(provider, x - radius, z - radius).isChunkLoaded = false;
            Set<Chunk> actual = new HashSet<>();
            BureauEvidence.visitLoaded(provider, x, z, tier, c -> require(actual.add(c), "duplicate chunk"));
            require(actual.equals(expected), "loaded district at tier " + tier);
            // During unload the list and index can temporarily disagree. Exercise the coordinate lookup too.
            provider.loadedChunks.clear();
            actual.clear();
            BureauEvidence.visitLoaded(provider, x, z, tier, c -> require(actual.add(c), "duplicate lookup"));
            require(actual.equals(expected), "indexed district at tier " + tier);
            require(provider.loadedChunkHashMap.getNumHashElements() == 8, "inspection loaded a chunk");
        }
    }

    private static Chunk addChunk(ChunkProviderServer provider, int x, int z) {
        Chunk chunk = new Chunk(null, x, z);
        chunk.isChunkLoaded = true;
        provider.loadedChunks.add(chunk);
        provider.loadedChunkHashMap.add(chunkXZ2Int(x, z), chunk);
        return chunk;
    }

    private static void checkLedger() {
        BureauEmissions<Part> log = new BureauEmissions<>(part -> part.position);
        Part remote = new Part(33, 5, -9);
        Part local = new Part(-4, 64, -9);
        Part first = new Part(-8, 255, -9);
        Part second = new Part(-6, 0, -9);
        Part replacement = new Part(-8, 255, -9);
        log.record(remote, first, 1);
        log.record(remote, first, 5);
        log.record(remote, second, 4);
        log.record(local, first, 3);
        log.record(local, local, 1);

        Set<Part> machines = new HashSet<>();
        Set<Part> ports = new HashSet<>();
        log.collect(600, (machine, outlet) -> {
            machines.add(machine);
            if (machine != outlet) ports.add(outlet);
        });
        require(machines.size() == 2 && ports.size() == 2, "shared outlet or duplicate machine");
        require(!ports.contains(replacement), "new tile inherited a former tile's evidence");
        require(count(log, 600) == 4, "missing pair or duplicate timestamp");
        require(count(log, 601) == 3, "direct emission did not expire at 600 ticks");
        require(count(log, 603) == 2, "shared port timestamp leaked between machines");
        second.position = new ChunkPosition(-7, 0, -9);
        require(count(log, 603) == 1, "moved outlet");
        require(count(log, 604) == 1, "latest emission must refresh the window");
        remote.position = null;
        require(count(log, 604) == 0, "detached controller");
        log.record(local, first, 800);
        require(count(log, 700) == 0, "clock reversal");
    }

    private static int count(BureauEmissions<Part> log, int tick) {
        int[] pairs = { 0 };
        log.collect(tick, (machine, outlet) -> pairs[0]++);
        return pairs[0];
    }

    private static void checkGregTech() throws IOException, URISyntaxException {
        int vents = 0;
        for (MethodNode method : read(GT_IMPL + "MTEMultiBlockBase").methods) {
            if ("polluteEnvironment(I)Z".equals(method.name + method.desc)) {
                vents += calls(method, GT_IMPL + "MTEHatchMuffler",
                    "polluteEnvironment(Lgregtech/api/metatileentity/MetaTileEntity;I)Z");
            }
        }
        require(vents == 2, "GT single/split muffler paths changed");
        boolean direct = false;
        for (MethodNode method : read(POLLUTION).methods) {
            if (DIRECT.equals(method.name + method.desc)) direct = true;
        }
        require(direct, "GT direct pollution hook disappeared");
        int brick = 0;
        for (MethodNode method : read("gregtech/common/tileentities/machines/multi/MTEBrickedBlastFurnace").methods) {
            brick += calls(method, POLLUTION, DIRECT);
        }
        require(brick > 0, "brick blast furnace no longer uses the direct emission path");
    }

    private static ClassNode read(String name) throws IOException, URISyntaxException {
        // GT ships a multi-release jar. Read its Java 8 base entry even on a newer verification JVM (ASM 5).
        String path = name + ".class";
        URL resource = BureauEvidenceCheck.class.getResource("/" + path);
        require(resource != null, "missing " + name);
        JarURLConnection connection = (JarURLConnection) resource.openConnection();
        try (ZipFile jar = new ZipFile(new File(connection.getJarFileURL().toURI()))) {
            ZipEntry entry = jar.getEntry(path);
            require(entry != null, "missing Java 8 class " + name);
            try (InputStream stream = jar.getInputStream(entry)) {
                ClassNode node = new ClassNode();
                new ClassReader(stream).accept(node, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG);
                return node;
            }
        }
    }

    private static int calls(MethodNode method, String owner, String selector) {
        int count = 0;
        for (AbstractInsnNode node : method.instructions.toArray()) {
            if (!(node instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode) node;
            if (owner.equals(call.owner) && selector.equals(call.name + call.desc)) count++;
        }
        return count;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Part {

        ChunkPosition position;

        Part(int x, int y, int z) {
            position = new ChunkPosition(x, y, z);
        }
    }
}
