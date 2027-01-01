package com.newmaa.othtech.common.machine.machineclass;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.newmaa.othtech.OTHTechnology;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

/** Opt-in, server-thread creative construction for large, fixed-casing OTE pieces. */
public final class OTHCreativeBuild {

    private static final long BUDGET_NS = 5_000_000L;
    private static final int MAX_PLACEMENTS = 2048;
    private static final int SLICE_STEPS = 64;
    private static final OTHCreativeBuild INSTANCE = new OTHCreativeBuild();
    private final Deque<Task<?>> tasks = new ArrayDeque<>();

    private OTHCreativeBuild() {}

    public static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    @FunctionalInterface
    public interface Placement<T> {

        void place(IStructureElement<T> element, World world, int x, int y, int z, ItemStack trigger);
    }

    /** Return false for synchronous previews, including BlockRenderer's non-remote dummy world. */
    public static <T extends OTHMultiMachineBase<T>> boolean submit(T machine, ItemStack trigger, String piece, int a,
        int b, int c, Placement<T> placement) {
        World world = machine.getBaseMetaTileEntity()
            .getWorld();
        if (!(world instanceof WorldServer) || world.isRemote || GregTechAPI.isDummyWorld(world)) return false;
        for (Task<?> task : INSTANCE.tasks) {
            if (task.machine == machine) return true;
        }
        INSTANCE.tasks.addLast(new Task<>(machine, trigger, piece, a, b, c, placement));
        return true;
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (!event.world.isRemote) tasks.removeIf(task -> task.world == event.world);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || tasks.isEmpty()) return;
        long start = System.nanoTime();
        int remaining = MAX_PLACEMENTS;
        // A slow task goes to the back. Probe an unloaded target at most once per server tick.
        Deque<Task<?>> waiting = new ArrayDeque<>();
        while (!tasks.isEmpty() && remaining > 0 && System.nanoTime() - start < BUDGET_NS) {
            Task<?> task = tasks.removeFirst();
            try {
                if (!task.valid()) continue;
                boolean blocked = false;
                for (int step = 0; step < SLICE_STEPS && remaining > 0; step++) {
                    if (task.cursor.finished() || System.nanoTime() - start >= BUDGET_NS) break;
                    int result = task.step();
                    if (result < 0) {
                        blocked = true;
                        break;
                    }
                    remaining -= result;
                }
                if (task.cursor.finished()) task.machine.setStructureUpdateTime(1);
                else if (blocked) waiting.addLast(task);
                else tasks.addLast(task);
            } catch (RuntimeException e) {
                OTHTechnology.LOG
                    .error("Creative construction stopped at " + task.x + ", " + task.y + ", " + task.z, e);
            }
        }
        tasks.addAll(waiting);
    }

    private static final class Task<T extends OTHMultiMachineBase<T>> {

        final T machine;
        final IGregTechTileEntity base;
        final World world;
        final int x, y, z;
        final ExtendedFacing facing;
        final CreativeBuildCursor<T> cursor;
        final ItemStack trigger;
        final Placement<T> placement;
        final int[] xyz = new int[3];

        Task(T machine, ItemStack trigger, String piece, int a, int b, int c, Placement<T> placement) {
            this.machine = machine;
            base = machine.getBaseMetaTileEntity();
            world = base.getWorld();
            x = base.getXCoord();
            y = base.getYCoord();
            z = base.getZCoord();
            facing = machine.getExtendedFacing();
            cursor = new CreativeBuildCursor<>(
                machine.getStructureDefinition()
                    .getStructureFor(piece),
                a,
                b,
                c);
            this.trigger = trigger == null ? null : trigger.copy();
            this.placement = placement;
        }

        boolean valid() {
            return machine.isValid() && machine.getBaseMetaTileEntity() == base
                && base.getWorld() == world
                && machine.getExtendedFacing() == facing
                && base.getXCoord() == x
                && base.getYCoord() == y
                && base.getZCoord() == z
                && world.blockExists(x, y, z)
                && world.getTileEntity(x, y, z) == base;
        }

        // -1 waits at the same coordinate, 0 skips, 1 spends one placement from the shared budget.
        int step() {
            IStructureElement<T> element = cursor.current(facing, xyz);
            int placed = 0;
            if (!element.isNavigating()) {
                int px = x + xyz[0], py = y + xyz[1], pz = z + xyz[2];
                if (py >= 0 && py < world.getHeight()) {
                    if (!world.blockExists(px, py, pz)) return -1;
                    // check() may register hatches. Only opt in pieces with exact, pure casing predicates.
                    if (world.getTileEntity(px, py, pz) == null && (world.isAirBlock(px, py, pz)
                        || !element.couldBeValid(machine, world, px, py, pz, trigger))) {
                        placement.place(element, world, px, py, pz, trigger);
                        placed = 1;
                    }
                }
            }
            cursor.advance();
            return placed;
        }
    }
}
