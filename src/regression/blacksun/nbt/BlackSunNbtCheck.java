import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StringTranslate;

import com.google.gson.Gson;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.item.itemMisc.ItemBlackSunComponent;
import com.newmaa.othtech.common.machine.OTEAntimatterBreeder;
import com.newmaa.othtech.common.machine.OTELagrangeAnnihilator;
import com.newmaa.othtech.common.machine.OTEStellarSiphon;
import com.newmaa.othtech.common.machine.OTEVacuumPolarizer;
import com.newmaa.othtech.common.machine.machineclass.OTHBlackSunMachineBase;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunConsole;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunFrame.UpgradeProbe;

import gregtech.api.structure.error.StructureError;
import gregtech.api.util.MultiblockTooltipBuilder;

/** Exercise the compiled controllers and Minecraft NBT without a world, hatches or wireless network. */
public final class BlackSunNbtCheck {

    private static String formattedLine(String template) {
        return String.format(template, "§7", "§b", "§a", "§e", "§6", "§d", "§c", "§8", "§o", "§l", "§n", "§r");
    }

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
        equal(kind != 0, machine.requiresInputHatch());
        equal(kind == 2, machine.keepsServiceInputs());
        equal(false, machine.applyConsoleControl(9, ""));
        equal(false, machine.applyConsoleControl(9, "-1"));
        equal(false, machine.applyConsoleControl(9, "00000000000001"));
        equal(true, machine.applyConsoleControl(9, "1"));
        for (int key = 0; key < 10; key++) {
            equal(false, machine.applyControl(key, -1));
            equal(false, machine.applyControl(key, Long.MAX_VALUE));
        }
        equal(true, machine.applyControl(9, 0));
        equal(false, machine.effectsEnabled());
        equal(kind != 2, machine.applyControl(0, 10));
        if (kind == 0) {
            equal(true, machine.applyConsoleControl(3, ""));
            equal(false, machine.applyConsoleControl(5, "12"));
            equal(false, machine.applyConsoleControl(5, "-1:water"));
            equal(false, machine.applyConsoleControl(5, "39321600001:water"));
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

    private static void checkComponents() {
        ItemBlackSunComponent.init();
        OTHItemList[] entries = { OTHItemList.SolarCrystalMote, OTHItemList.PhaseConjugateCore };
        int[] metadata = { 2, 11 };
        ItemBlackSunComponent item = (ItemBlackSunComponent) OTHItemList.SolarCrystalMote.getItem();
        List<ItemStack> visible = new ArrayList<>();
        item.getSubItems(item, null, visible);
        equal(entries.length, visible.size());
        for (int i = 0; i < entries.length; i++) {
            equal(item, entries[i].getItem());
            equal(metadata[i], entries[i].getMeta());
            equal(item, visible.get(i).getItem());
            equal(metadata[i], visible.get(i).getItemDamage());
        }
        // Simulate GT's non-contiguous meta-items without bootstrapping the Forge ore dictionary.
        OTHItemList[] grades = { OTHItemList.SolarCrystalChipped, OTHItemList.SolarCrystalFlawed,
            OTHItemList.SolarCrystal, OTHItemList.SolarCrystalFlawless, OTHItemList.SolarCrystalExquisite };
        Item gems = new Item() {};
        for (int i = 0; i < grades.length; i++) {
            equal(false, grades[i].hasBeenSet());
            grades[i].set(new ItemStack(gems, 1, i * 1000 + 37));
            equal(gems, grades[i].getItem());
            equal(i * 1000 + 37, grades[i].getMeta());
        }
        equal(16_777_216, OTHItemList.SolarCrystalMote.get(16_777_216).stackSize);
        equal(256, OTHItemList.SolarCrystal.get(256).stackSize);
        equal(1, OTHItemList.SolarCrystal.getInternalStack_unsafe().stackSize);
        System.out.println("Black Sun local components, separate crystal grades and oversized stacks passed");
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

    private static void checkReadout(OTHBlackSunMachineBase<?> machine, Map<String, String> lang) throws Exception {
        int kind = machine.kind();
        Method append = OTHBlackSunMachineBase.class.getDeclaredMethod("appendInfo", List.class, NBTTagCompound.class,
            boolean.class);
        append.setAccessible(true);
        NBTTagCompound data = new NBTTagCompound();
        List<String> lines = new ArrayList<>();
        append.invoke(machine, lines, data, false);
        equal(0, lines.size());
        data.setInteger("tier", 1);
        data.setString("status", "running");
        data.setInteger("parallel", 7);
        data.setString("power", kind == 2 ? "12345678901234567890" : "-12345678901234567890");
        data.setLong("backlog", 31);
        data.setDouble("mass", 3.5);
        data.setDouble("upkeep", 12.5);
        data.setLong("halfV", 13);
        NBTTagCompound batch = new NBTTagCompound();
        batch.setLong("a", 3000000001L);
        batch.setLong("b", 3);
        batch.setLong("retain", 41);
        data.setTag("batch", batch);
        String[] markers = { "hud.fluids", "seed", "hud.life", "hud.depth" };
        for (boolean detail : new boolean[] { false, true }) {
            lines.clear();
            append.invoke(machine, lines, data, detail);
            equal(true, lines.get(0).contains(lang.get("oth.blacksun.status.running")));
            equal(kind != 2, lines.get(0).contains("7×"));
            if (kind == 1) equal(true, lines.get(0).contains(lang.get("ote.tm.saba.setting.4")));
            equal(true, lines.get(1).contains("12,345,678,901,234,567,890"));
            equal(true, lines.get(1).contains(lang.get("oth.blacksun.hud." + (kind == 2 ? "produce" : "draw"))));
            equal(true, lines.get(2).contains(lang.get("oth.blacksun." + markers[kind])));
            String all = String.join("\n", lines);
            if (kind != 1) equal(true, all.contains(lang.get("oth.blacksun.hud.total")));
            equal(true, all.contains("3,000,000,001 L"));
            equal(true, lines.get(lines.size() - 1).endsWith("31 L"));
            if (kind == 1) equal(detail, all.contains("41 L"));
            if (kind == 2) {
                equal(true, all.contains("12.50 L/s"));
                equal(detail, all.contains("35.00 L/s"));
            }
            if (kind == 3) equal(true, all.contains("6.5 V") && all.contains("1.5 V"));
        }
    }

    private static void checkTooltips(OTHBlackSunMachineBase<?>[] machines, String locale) throws Exception {
        Map<String, String> lang;
        try (InputStream stream = Files.newInputStream(Paths.get("src/main/resources/assets/123technology/lang", locale + ".lang"))) {
            lang = StringTranslate.parseLangFile(stream);
        }
        StringTranslate.replaceWith(lang);
        String[] sizes = { "21x21-53x41", "75x67x92", "97x115x59", "23x65x41" };
        String[] ids = { "sdmsa", "saba", "sclac", "vpr" };
        for (int i = 0; i < machines.length; i++) {
            OTHBlackSunMachineBase<?> machine = machines[i];
            checkReadout(machine, lang);
            // Both methods belong on the concrete OTE, not in the test parent or shared machine base.
            Method create = machine.getClass().getDeclaredMethod("createTooltip");
            create.setAccessible(true);
            MultiblockTooltipBuilder tt = (MultiblockTooltipBuilder) create.invoke(machine);
            String[] build = (String[]) machine.getClass().getDeclaredMethod("getStructureDescription", ItemStack.class)
                .invoke(machine, new Object[] { null });
            String prefix = "ote.tm." + ids[i] + ".";
            String[] info = tt.getInformation();
            equal(true, info[0].contains(lang.get(prefix + "0")));
            int row = 1;
            while (lang.containsKey(prefix + row)) {
                String line = formattedLine(lang.get(prefix + row));
                equal("---".equals(line) ? " " : line, info[row]);
                row++;
            }
            equal(EnumChatFormatting.GRAY + lang.get("oth.hint.blacksun.wireless"), info[row + 1]);
            String structure = String.join("\n", tt.getStructureInformation());
            equal(true, EnumChatFormatting.getTextWithoutFormattingCodes(structure).contains(sizes[i]));
            String name = lang.get("ote.tn." + ids[i]);
            equal(true, structure.contains(name));
            equal(true, build[0].endsWith(name));
            String construction = "ote.cm." + ids[i] + ".";
            int hint = 1;
            while (lang.containsKey(construction + (hint - 1))) {
                equal(formattedLine(lang.get(construction + (hint - 1))), build[hint]);
                equal(true, structure.contains(build[hint++]));
            }
            equal(EnumChatFormatting.RED + lang.get("oth.hint.blacksun.tier_lock"), build[hint++]);
            equal(EnumChatFormatting.GRAY + lang.get("oth.hint.blacksun.ports"), build[hint++]);
            equal(EnumChatFormatting.GRAY + lang.get(i == 0 ? "ote.cm.sdmsa.build" : "oth.hint.blacksun.build"), build[hint++]);
            equal(true, structure.contains(lang.get(i == 0 ? "ote.cm.sdmsa.input" : "oth.hint.blacksun.input")));
            equal(i == 2, structure.contains(lang.get("ote.cm.sclac.seed_bus")));
            if (i == 2) equal(lang.get("ote.cm.sclac.seed_bus"), build[hint++]);
            equal(hint, build.length);
        }
        System.out.println("Black Sun controller tooltips, build hints and readouts passed: " + locale);
    }

    public static void main(String[] args) throws Exception {
        checkComponents();
        checkConsole();
        OTHBlackSunMachineBase<?>[] prototypes = { new OTEStellarSiphon(23600, "OTEStellarSiphon", "test"),
            new OTEAntimatterBreeder(23601, "OTEAntimatterBreeder", "test"),
            new OTELagrangeAnnihilator(23602, "OTELagrangeAnnihilator", "test"),
            new OTEVacuumPolarizer(23603, "OTEVacuumPolarizer", "test") };
        checkTooltips(prototypes, "en_US");
        checkTooltips(prototypes, "zh_CN");
        for (int i = 0; i < prototypes.length; i++) {
            equal(i, prototypes[i].kind());
            checkSave(prototypes[i], i);
            checkControls(placed(prototypes[i]), i);
            checkUpgrades(placed(prototypes[i]));
            System.out.println("Black Sun NBT, controls and upgrades passed: " + prototypes[i].getClass().getSimpleName());
        }
    }
}
