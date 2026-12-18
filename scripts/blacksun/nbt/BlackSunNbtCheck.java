import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import net.minecraft.nbt.NBTTagCompound;

import com.google.gson.Gson;
import com.newmaa.othtech.machine.OTEAntimatterBreeder;
import com.newmaa.othtech.machine.OTELagrangeAnnihilator;
import com.newmaa.othtech.machine.OTEStellarSiphon;
import com.newmaa.othtech.machine.OTEVacuumPolarizer;
import com.newmaa.othtech.machine.machineclass.OTHBlackSunMachineBase;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunConsole;
import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunFrame.UpgradeProbe;

import gregtech.api.structure.error.StructureError;

/** Exercise the compiled controllers and Minecraft NBT without a world, hatches or wireless network. */
public final class BlackSunNbtCheck {

    private static final String KEY = "oth.blackSun.process";
    private static final String[] MACHINE_KEYS = { "target exactParallel demand shares",
        "stock active activeLimit reflux seedTarget rateLimit channels idle frozen mediumCredit mediumType "
            + "normalCarry stableCarry fraction fatigue",
        "mass voidFraction maintenanceCredit blendRecipe blendPhase", "halfV" };
    private static final int[][] CONTROLS = { { 3, 5, 1, 0, 1, 0, 0, 0, 0 }, { 4, 2, 8, 1, 5, 11, 0, 0, 0 },
        { 0, 1, 7, 4, 2, 9, 7, 6, 4 }, { 8, 9, 7, 6, 0, 0, 0, 0, 0 } };

    private BlackSunNbtCheck() {}

    private static void equal(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) throw new AssertionError(expected + " != " + actual);
    }

    private static NBTTagCompound legacy(int kind) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("tier", kind == 2 ? 2 : 1);
        t.setInteger("remaining", 17);
        t.setInteger("paused", 8);
        t.setInteger("retry", 0);
        t.setInteger("batchParallel", 23);
        t.setBoolean("effects", false);
        t.setString("batchPower", kind == 2 ? "1234567890123456789012345" : "-1234567890123456789012345");
        t.setIntArray("controls", CONTROLS[kind].clone());
        for (String key : "pending reserved lastBatch lastFlows shares demand".split(" ")) {
            NBTTagCompound data = new NBTTagCompound();
            if (key.equals("shares")) data.setDouble("a", 0.875);
            else data.setLong("a", 3000000000L + key.length());
            t.setTag(key, data);
        }
        t.setString("target", "a");
        t.setBoolean("frozen", true);
        t.setLong("stock", 3200000001L);
        t.setLong("halfV", 3200000001L);
        t.setLong("active", 0);
        for (String key : "activeLimit seedTarget rateLimit reflux".split(" ")) t.setLong(key, 65432L);
        for (String key : "exactParallel channels idle mediumType normalCarry stableCarry blendRecipe blendPhase"
            .split(" ")) t.setInteger(key, 3);
        for (String key : "mass fatigue mediumCredit voidFraction fraction maintenanceCredit".split(" "))
            t.setDouble(key, 0.375);
        return t;
    }

    private static OTHBlackSunMachineBase<?> placed(OTHBlackSunMachineBase<?> prototype) {
        OTHBlackSunMachineBase<?> machine = (OTHBlackSunMachineBase<?>) prototype.newMetaEntity(null);
        equal(prototype.getClass(), machine.getClass());
        return machine;
    }

    private static NBTTagCompound roundTrip(OTHBlackSunMachineBase<?> prototype, NBTTagCompound process) {
        OTHBlackSunMachineBase<?> machine = placed(prototype);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag(KEY, process.copy());
        tag.setString("oth.blackSun.verifiedFrame", "proof");
        tag.setByteArray("oth.blackSun.verifiedPorts", new byte[] { 1, 2 });
        NBTTagCompound binding = new NBTTagCompound();
        binding.setBoolean("port", true);
        tag.setTag("oth.blackSun.serviceBinding", binding);
        machine.loadNBTData(tag);
        NBTTagCompound saved = new NBTTagCompound();
        machine.saveNBTData(saved);
        NBTTagCompound item = new NBTTagCompound();
        machine.setItemNBT(item);
        equal(saved.getCompoundTag(KEY), item.getCompoundTag(KEY));
        for (String key : "verifiedFrame verifiedPorts serviceBinding".split(" ")) {
            equal(true, saved.hasKey("oth.blackSun." + key));
            equal(false, item.hasKey("oth.blackSun." + key));
        }
        return saved.getCompoundTag(KEY);
    }

    private static void checkSave(OTHBlackSunMachineBase<?> prototype, int kind) {
        NBTTagCompound expected = legacy(kind);
        NBTTagCompound saved = roundTrip(prototype, expected);
        for (int i = 0; i < MACHINE_KEYS.length; i++) {
            if (i != kind) for (String key : MACHINE_KEYS[i].split(" ")) expected.removeTag(key);
        }
        equal(expected, saved);
        equal(saved, roundTrip(prototype, saved));

        for (String key : "batchPower retry exactParallel seedTarget channels active frozen".split(" "))
            expected.removeTag(key);
        saved = roundTrip(prototype, expected);
        equal(0, saved.getInteger("remaining"));
        equal(17, saved.getInteger("retry"));
        if (kind == 1) {
            equal(16, saved.getInteger("channels"));
            equal(3200000001L, saved.getLong("active"));
        }
        expected.setInteger("retry", 4);
        expected.setIntArray("controls", new int[] { 100, -2 });
        saved = roundTrip(prototype, expected);
        equal(4, saved.getInteger("retry"));
        int[] controls = saved.getIntArray("controls");
        equal(9, controls.length);
        equal(10, controls[0]);
        equal(0, controls[1]);
        if (kind == 1) {
            equal(2, controls[4]);
            equal(6, controls[5]);
        }
        if (kind == 3) equal(9, controls[2]);
    }

    private static void checkControls(OTHBlackSunMachineBase<?> machine, int kind) {
        for (int key = 0; key < 10; key++) {
            equal(false, machine.applyControl(key, -1));
            equal(false, machine.applyControl(key, Long.MAX_VALUE));
        }
        equal(true, machine.applyControl(9, 0));
        equal(false, machine.effectsEnabled());
        equal(kind != 2, machine.applyControl(0, 10));
        if (kind == 0) {
            equal(false, machine.applyControl(1, 65));
            equal(true, machine.applyControl(1, 64));
        } else if (kind == 1) {
            equal(false, machine.applyControl(2, 1));
            equal(false, machine.applyControl(8, 0));
            equal(true, machine.applyControl(8, 16));
        } else if (kind == 2) {
            equal(false, machine.applyControl(1, 1));
            equal(false, machine.applyControl(5, 1));
            NBTTagCompound input = new NBTTagCompound();
            input.setTag(KEY, legacy(kind));
            machine.loadNBTData(input);
            equal(true, machine.applyControl(3, 0));
            equal(0, machine.controlSnapshot()[6]);
            equal(false, machine.applyControl(6, 1));
        } else {
            equal(false, machine.applyControl(2, 6));
            equal(false, machine.applyControl(3, 7));
            equal(true, machine.applyControl(2, 5));
        }
    }

    private static void upgrade(OTHBlackSunMachineBase<?> machine, int tier, boolean partial, boolean core,
        int present, int expected, String calls) {
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagCompound process = new NBTTagCompound();
        process.setInteger("tier", tier);
        tag.setTag(KEY, process);
        machine.loadNBTData(tag);
        StringBuilder trace = new StringBuilder();
        List<StructureError> errors = new ArrayList<>();
        int candidate = machine.checkUpgrade(new UpgradeProbe() {
            public boolean partial() {
                return partial;
            }

            public boolean hasCore() {
                trace.append('C');
                return core;
            }

            public boolean required(int index) {
                trace.append('R').append(index);
                return (present & (1 << index)) != 0;
            }

            public boolean probe(int index) {
                trace.append('P').append(index);
                return (present & (1 << index)) != 0;
            }
        }, errors);
        equal(expected, candidate);
        equal(calls, trace.toString());
        equal(machine.kind() == 1 && tier > 0 && !core ? 1 : 0, errors.size());
        equal(tier, machine.tier()); // The frame commits only after the hatch check succeeds.
    }

    private static void checkUpgrades(OTHBlackSunMachineBase<?> machine) {
        int base = 1, uxv = 2, max = 4;
        switch (machine.kind()) {
            case 0:
                upgrade(machine, 0, false, false, uxv, 1, "P1");
                upgrade(machine, 0, true, false, uxv, 0, "");
                upgrade(machine, 1, false, false, 0, -1, "R1");
                break;
            case 1:
                upgrade(machine, 0, false, false, 0, 0, "C");
                upgrade(machine, 0, false, true, 0, 1, "C");
                upgrade(machine, 0, true, true, 0, 0, "C");
                upgrade(machine, 1, false, false, 0, -1, "C");
                break;
            case 2:
                upgrade(machine, 0, false, false, uxv | max, 2, "P1P2");
                upgrade(machine, 0, false, false, max, 0, "P1");
                upgrade(machine, 1, true, false, uxv | max, 1, "R1");
                upgrade(machine, 2, false, false, uxv, -1, "R1R2");
                upgrade(machine, 2, false, false, max, -1, "R1");
                break;
            case 3:
                upgrade(machine, 0, false, false, base, 0, "P1R0");
                upgrade(machine, 0, false, false, uxv, 1, "P1");
                upgrade(machine, 0, true, false, base, 0, "R0");
                upgrade(machine, 1, false, false, base, -1, "R1");
                break;
        }
    }

    private static void checkConsole() {
        Gson json = new Gson();
        BlackSunConsole.State state = new BlackSunConsole.State();
        state.power = "-1234567890123456789012345";
        state.sources = new String[] { "a", "b" };
        state.rates = new long[] { 1, 2 };
        state.demands = new long[] { 0, 1000000000000L };
        state.outputs = new long[] { 0, 3000000001L };
        BlackSunConsole.State decoded = BlackSunConsole.decode(json.toJson(state));
        equal(state.power, decoded.power);
        equal("b", decoded.sources[1]);
        equal(state.demands[1], decoded.demands[1]);
        equal(state.outputs[1], decoded.outputs[1]);
        state.rates = new long[] { 1 };
        equal(0, BlackSunConsole.decode(json.toJson(state)).sources.length);
        equal("0", BlackSunConsole.decode("{").power);
    }

    public static void main(String[] args) {
        checkConsole();
        OTHBlackSunMachineBase<?>[] prototypes = { new OTEStellarSiphon(23600, "OTEStellarSiphon", "test"),
            new OTEAntimatterBreeder(23601, "OTEAntimatterBreeder", "test"),
            new OTELagrangeAnnihilator(23602, "OTELagrangeAnnihilator", "test"),
            new OTEVacuumPolarizer(23603, "OTEVacuumPolarizer", "test") };
        for (int i = 0; i < prototypes.length; i++) {
            equal(i, prototypes[i].kind());
            checkSave(prototypes[i], i);
            checkControls(placed(prototypes[i]), i);
            checkUpgrades(placed(prototypes[i]));
            System.out.println("Black Sun NBT, controls and upgrades passed: " + prototypes[i].getClass().getSimpleName());
        }
    }
}
