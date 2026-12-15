package com.newmaa.othtech.machine.machineclass.blacksun;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ObjIntConsumer;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.alignment.enumerable.Flip;
import com.gtnewhorizon.structurelib.alignment.enumerable.Rotation;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.newmaa.othtech.common.item.itemMisc.ItemBlackSunComponent;
import com.newmaa.othtech.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunStructure.Layout;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunStructure.Piece;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunStructure.Port;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.HatchElement;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchEnergyDebug;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.metatileentity.implementations.MTEHatchInputBusDebug;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.structure.StructureChecker;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.structure.error.StructureErrors;

/** The confirmed tier belongs to the controller. Incomplete construction never decreases it. */
public final class BlackSunFrame<T extends OTHMultiMachineBase<T>> {

    private static final String SERVICE_BINDING = "oth.blackSun.serviceBinding";
    private static final String VERIFIED_FRAME = "oth.blackSun.verifiedFrame";
    private static final String VERIFIED_PORTS = "oth.blackSun.verifiedPorts";
    private static final byte INPUT = 1;
    private static final byte OUTPUT = 2;
    private static final byte DEBUG_CORE = 3;
    private static final int RECHECK_INTERVAL = 100;

    final T machine;
    private final BlackSunStructure<T> structure;
    int tier;
    private String verifiedFrame = "";
    private byte[] verifiedPorts = new byte[0];
    private boolean lastSlottedCore;
    private int previewTier = -1;
    private final Map<String, WeakReference<MTEHatchInput>> serviceInputs = new HashMap<>();

    public BlackSunFrame(T machine, BlackSunStructure<T> structure) {
        this.machine = machine;
        this.structure = structure;
    }

    public void save(NBTTagCompound tag) {
        // Tile only: a dropped controller keeps its tier, never its proof of assembly.
        if (!verifiedFrame.isEmpty()) {
            tag.setString(VERIFIED_FRAME, verifiedFrame);
            tag.setByteArray(VERIFIED_PORTS, verifiedPorts);
        }
        if (!serviceInputs.isEmpty()) {
            NBTTagCompound bindings = new NBTTagCompound();
            for (String key : serviceInputs.keySet()) bindings.setBoolean(key, true);
            tag.setTag(SERVICE_BINDING, bindings);
        }
    }

    public void load(NBTTagCompound tag) {
        verifiedFrame = tag.getString(VERIFIED_FRAME);
        verifiedPorts = tag.getByteArray(VERIFIED_PORTS);
        serviceInputs.clear();
        for (Object key : tag.getCompoundTag(SERVICE_BINDING)
            .func_150296_c()) {
            serviceInputs.put(key.toString(), null);
        }
    }

    public static IAlignmentLimits alignmentLimits() {
        return (direction, rotation, flip) -> direction.offsetY == 0 && rotation == Rotation.NORMAL
            && flip == Flip.NONE;
    }

    int kind() {
        return structure.layout()
            .index();
    }

    int highestTier() {
        return structure.highestTier();
    }

    private boolean hasSlottedCore() {
        ItemStack slot = machine.getControllerSlot();
        return structure.layout() == Layout.BREEDER && slot != null
            && slot.stackSize > 0
            && slot.isItemEqual(ItemBlackSunComponent.part(11, 1));
    }

    private static boolean debugCore(MTEHatchInputBusDebug bus) {
        if (!bus.isValid() || !bus.getBaseMetaTileEntity()
            .isAllowedToWork()) return false;
        // GT's Debug bus exposes its physical circuit after the phantom slots, not at getCircuitSlot().
        for (int i = 0; i < bus.getSizeInventory() - 1; i++) {
            ItemStack item = bus.getStackInSlot(i);
            if (item != null && item.stackSize > 0 && item.isItemEqual(ItemBlackSunComponent.part(11, 1))) return true;
        }
        return false;
    }

    boolean hasDebugPower() {
        for (var hatch : machine.mEnergyHatches) {
            if (hatch instanceof MTEHatchEnergyDebug && hatch.isValid()
                && hatch.getBaseMetaTileEntity()
                    .isAllowedToWork())
                return true;
        }
        return false;
    }

    private static boolean isSeed(ItemStack stack) {
        return stack != null && stack.stackSize > 0 && ItemList.Black_Hole_Opener.isStackEqual(stack, false, true);
    }

    /** Select now, consume only when the fluid and energy transaction succeeds in this same tick. */
    Runnable ignitionSeed() {
        if (isSeed(machine.getControllerSlot()))
            return () -> machine.decrStackSize(machine.getControllerSlotIndex(), 1);
        for (MTEHatchInputBus bus : machine.mInputBusses) {
            if (!bus.isValid() || !bus.getBaseMetaTileEntity()
                .isAllowedToWork()) continue;
            boolean debug = bus instanceof MTEHatchInputBusDebug;
            int slots = bus.getSizeInventory() - (debug ? 1 : 0);
            for (int i = 0; i < slots; i++) {
                if (!debug && !bus.isValidSlot(i)) continue;
                if (!isSeed(bus.getStackInSlot(i))) continue;
                if (debug) return () -> {};
                int slot = i;
                return () -> bus.decrStackSize(slot, 1);
            }
        }
        return null;
    }

    public void onPreTick(IGregTechTileEntity base, long tick) {
        if (!base.isServerSide()) return;
        // Disconnected islands do not necessarily propagate GT block updates to the controller.
        if (tick == 1 || hasSlottedCore() != lastSlottedCore
            || Math.floorMod(tick + 31L * base.getXCoord() + base.getZCoord(), RECHECK_INTERVAL) == 0) {
            machine.checkStructure(true, base);
        }
    }

    public void checkMachine(IGregTechTileEntity base, List<StructureError> errors) {
        lastSlottedCore = hasSlottedCore();
        boolean preview = GregTechAPI.isDummyWorld(base.getWorld());
        Inspection scan = new Inspection(base, errors, !preview && verifiedFrame.equals(frameKey(base)));
        int candidate = scan.detectTier(errors);
        if (candidate < 0) {
            if (errors.isEmpty()) errors.add(StructureErrorRegistry.UNKNOWN_STRUCTURE_ERROR);
        } else {
            if (!scan.has(INPUT) && structure.layout() != Layout.SIPHON) {
                errors.add(StructureErrors.missingHatch(HatchElement.InputHatch));
            }
            if (!scan.has(OUTPUT)) errors.add(StructureErrors.missingHatch(HatchElement.OutputHatch));
        }
        if (!errors.isEmpty()) {
            if (!preview && !verifiedFrame.isEmpty()) {
                verifiedFrame = "";
                verifiedPorts = new byte[0];
                base.markDirty();
            }
            restoreServiceHatches(scan.ports);
            return;
        }

        if (tier != candidate) {
            tier = candidate;
            base.markDirty();
        }
        if (!preview) {
            String key = frameKey(base);
            if (!verifiedFrame.equals(key) || !Arrays.equals(verifiedPorts, scan.roles)) {
                verifiedFrame = key;
                verifiedPorts = scan.roles;
                base.markDirty();
            }
        }
        if (structure.layout() == Layout.ANNIHILATOR && !preview) {
            Map<String, WeakReference<MTEHatchInput>> current = scan.unloadedInputs;
            for (InstalledPort port : scan.ports) {
                if (port.base.getMetaTileEntity() instanceof MTEHatchInput input) {
                    current.put(port.binding(), new WeakReference<>(input));
                }
            }
            if (!current.keySet()
                .equals(serviceInputs.keySet())) base.markDirty();
            serviceInputs.clear();
            serviceInputs.putAll(current);
        }
        for (InstalledPort port : scan.ports) {
            var hatch = port.base.getMetaTileEntity();
            if (hatch instanceof MTEHatchInput) {
                machine.addInputHatchToMachineList(port.base, port.texture);
            } else if (hatch instanceof MTEHatchOutput) {
                machine.addOutputHatchToMachineList(port.base, port.texture);
            } else if (hatch instanceof MTEHatchInputBus) {
                machine.addInputBusToMachineList(port.base, port.texture);
            } else if (hatch instanceof MTEHatchEnergyDebug) {
                machine.addEnergyInputToMachineList(port.base, port.texture);
            }
        }
        machine.repairMachine();
    }

    private String frameKey(IGregTechTileEntity base) {
        return positionKey(base.getWorld(), base.getXCoord(), base.getYCoord(), base.getZCoord())
            + machine.getExtendedFacing()
                .name()
            + "/"
            + kind()
            + "/"
            + tier;
    }

    private static String positionKey(World world, int x, int y, int z) {
        return world.provider.dimensionId + "/" + x + "/" + y + "/" + z + "/";
    }

    /** One pass over the required frame. Optional upgrade probes always use a separate strict checker. */
    private final class Inspection extends StructureChecker<T> {

        private final IGregTechTileEntity base;
        private final List<InstalledPort> ports = new ArrayList<>();
        private final Map<String, WeakReference<MTEHatchInput>> unloadedInputs = new HashMap<>();
        private final byte[] roles = new byte[structure.panel()
            .size()];
        private final boolean verified;
        private boolean partial;

        Inspection(IGregTechTileEntity base, List<StructureError> errors, boolean sameFrame) {
            super(machine, false, errors);
            this.base = base;
            verified = sameFrame && verifiedPorts.length == roles.length;
            inspectPanel();
        }

        @Override
        public boolean blockNotLoaded(IStructureElement<T> element, World world, int x, int y, int z, int a, int b,
            int c) {
            // World.blockExists also returns false outside the build height.
            if (!verified || y < 0 || y >= world.getHeight()) {
                return super.blockNotLoaded(element, world, x, y, z, a, b, c);
            }
            partial = true;
            return true;
        }

        private int detectTier(List<StructureError> errors) {
            if (!matches(structure.piece(0), false)) return -1;
            if (structure.layout() == Layout.BREEDER) {
                boolean core = lastSlottedCore || has(DEBUG_CORE);
                if (tier > 0 && !core) {
                    errors.add(StructureErrors.of("oth.blacksun.missing_core"));
                    return -1;
                }
                return core && !partial ? 1 : tier;
            }
            if (structure.layout() == Layout.POLARIZER) {
                if (tier == 0 && !partial && matches(structure.core(1), true)) return 1;
                return matches(structure.core(tier), false) ? tier : -1;
            }
            for (int i = 1; i <= tier; i++) {
                if (!matches(structure.piece(i), false)) return -1;
            }
            if (partial) return tier;
            int candidate = tier;
            while (candidate < structure.highestTier() && matches(structure.piece(candidate + 1), true)) {
                candidate++;
            }
            return candidate;
        }

        private boolean matches(Piece piece, boolean upgrade) {
            StructureChecker<T> check = upgrade ? new StructureChecker<>(machine, false, null) : this;
            structure.definition()
                .iterate(
                    piece.name,
                    base.getWorld(),
                    machine.getExtendedFacing(),
                    base.getXCoord(),
                    base.getYCoord(),
                    base.getZCoord(),
                    piece.a,
                    piece.b,
                    piece.c,
                    check);
            return check.success;
        }

        private boolean has(byte role) {
            for (byte value : roles) {
                if (value == role) return true;
            }
            return false;
        }

        private void inspectPanel() {
            World world = base.getWorld();
            int[] xyz = new int[3];
            List<Port> panel = structure.panel();
            for (int i = 0; i < panel.size(); i++) {
                Port port = panel.get(i);
                machine.getExtendedFacing()
                    .getWorldOffset(new int[] { port.a, port.b, 0 }, xyz);
                int x = base.getXCoord() + xyz[0];
                int y = base.getYCoord() + xyz[1];
                int z = base.getZCoord() + xyz[2];
                if (!world.blockExists(x, y, z)) {
                    // Remember only the role at this exact slot. Never transact with an unloaded hatch.
                    if (verified) {
                        partial = true;
                        roles[i] = verifiedPorts[i];
                        if (roles[i] == INPUT && structure.layout() == Layout.ANNIHILATOR) {
                            String prefix = positionKey(world, x, y, z);
                            for (String key : serviceInputs.keySet()) {
                                if (key.startsWith(prefix)) unloadedInputs.put(key, null);
                            }
                        }
                    }
                    continue;
                }
                TileEntity tile = world.getTileEntity(x, y, z);
                if (!(tile instanceof IGregTechTileEntity hatch) || hatch.isDead()
                    || !structure.accepts(hatch.getMetaTileEntity())) continue;
                ports.add(new InstalledPort(hatch, port.texture));
                var meta = hatch.getMetaTileEntity();
                if (meta instanceof MTEHatchInput) roles[i] = INPUT;
                else if (meta instanceof MTEHatchOutput) roles[i] = OUTPUT;
                else if (structure.layout() == Layout.BREEDER && meta instanceof MTEHatchInputBusDebug bus
                    && debugCore(bus)) roles[i] = DEBUG_CORE;
            }
        }
    }

    private static final class InstalledPort {

        final IGregTechTileEntity base;
        final int texture;

        InstalledPort(IGregTechTileEntity base, int texture) {
            this.base = base;
            this.texture = texture;
        }

        String binding() {
            return positionKey(base.getWorld(), base.getXCoord(), base.getYCoord(), base.getZCoord())
                + base.getMetaTileID()
                + "/"
                + base.getOwnerUuid();
        }
    }

    private void restoreServiceHatches(List<InstalledPort> ports) {
        if (structure.layout() != Layout.ANNIHILATOR || serviceInputs.isEmpty()) return;
        // GT clears hatch lists before every check. A damaged core may maintain itself only from previously
        // paired, still installed inputs. Never rediscover arbitrary neighbouring inventories on a failed check.
        for (InstalledPort port : ports) {
            if (!(port.base.getMetaTileEntity() instanceof MTEHatchInput input)) continue;
            String key = port.binding();
            if (!serviceInputs.containsKey(key)) continue;
            WeakReference<MTEHatchInput> previous = serviceInputs.get(key);
            if (previous != null && previous.get() != input) continue;
            // clearHatches already removed this controller's icon. Another owner may use the same machine item.
            if (input.getMachineCraftingIcon() != null) continue;
            if (previous == null) serviceInputs.put(key, new WeakReference<>(input));
            machine.mInputHatches.add(input);
        }
    }

    private int target(ItemStack trigger) {
        if (structure.layout() == Layout.BREEDER) return 0;
        if (structure.layout() == Layout.POLARIZER) return 1;
        return selectedTier(trigger);
    }

    private int selectedTier(ItemStack trigger) {
        return Math.min(structure.highestTier(), Math.max(tier, trigger == null ? 0 : trigger.stackSize - 1));
    }

    /** BlockRenderer uses one-based hologram stack sizes, including for upgrades with no new blocks. */
    public final int describeBlueprints(ObjIntConsumer<ItemStack> upgrade) {
        if (structure.layout() == Layout.BREEDER) upgrade.accept(ItemBlackSunComponent.part(11, 1), 2);
        else structure.describeUpgrades(upgrade);
        return structure.highestTier() + 1;
    }

    /** The breeder's upgrade is installed in the controller slot. It has no block position to count. */
    public final ItemStack getPreviewSlotItem() {
        return structure.layout() == Layout.BREEDER && previewTier == 1 ? ItemBlackSunComponent.part(11, 1) : null;
    }

    private Piece buildStep(ItemStack trigger, int step) {
        if (step == 1 && structure.layout() == Layout.POLARIZER) return structure.core(selectedTier(trigger));
        return structure.piece(step);
    }

    @FunctionalInterface
    public interface CreativeBuilder {

        boolean build(String piece, ItemStack trigger, boolean hintsOnly, int a, int b, int c);
    }

    @FunctionalInterface
    public interface SurvivalBuilder {

        int build(String piece, ItemStack trigger, int a, int b, int c, int budget, ISurvivalBuildEnvironment env,
            boolean check, boolean recheck);
    }

    public void construct(ItemStack trigger, boolean hintsOnly, CreativeBuilder builder) {
        for (int i = 0; i <= target(trigger); i++) {
            Piece p = buildStep(trigger, i);
            builder.build(p.name, trigger, hintsOnly, p.a, p.b, p.c);
        }
    }

    public int survivalConstruct(ItemStack trigger, int elementBudget, ISurvivalBuildEnvironment env,
        CreativeBuilder creative, SurvivalBuilder survival) {
        if (GregTechAPI.isDummyWorld(
            machine.getBaseMetaTileEntity()
                .getWorld())) {
            // TrackedDummyWorld flags even identical writes as changes. BR retries until a pass writes nothing.
            int requested = selectedTier(trigger);
            if (previewTier != requested) {
                construct(trigger, false, creative);
                previewTier = requested;
            }
            return -1;
        }
        for (int i = 0; i <= target(trigger); i++) {
            Piece p = buildStep(trigger, i);
            int built = survival.build(p.name, trigger, p.a, p.b, p.c, elementBudget, env, false, true);
            if (built >= 0) return built;
        }
        return -1;
    }
}
