package com.newmaa.othtech.common.machine.machineclass.microcosm;

import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;

import com.newmaa.othtech.common.item.itemMisc.ItemMicrocosmDebugCell;

import appeng.api.AEApi;
import appeng.util.item.AEItemStackType;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.metatileentity.implementations.MTEHatchOutputBus;
import gregtech.api.util.GTUtility;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.tileentities.machines.MTEHatchInputBusME;
import gregtech.common.tileentities.machines.MTEHatchInputME;
import gtneioreplugin.plugin.block.BlockDimensionDisplay;
import gtneioreplugin.plugin.block.ModBlocks;
import tectech.TecTech;
import tectech.recipe.EyeOfHarmonyRecipe;
import tectech.thing.CustomItemList;
import tectech.thing.casing.TTCasingsContainer;

public final class MicrocosmManifest {

    enum Part {

        EYE(1),
        SPACE(896),
        TIME(534),
        ACCELERATION(168),
        COMPRESSION(138),
        STABILITY(48),
        BOUNDARY(31),
        PLANET(1),
        ARRAY(8637, true),
        CIRCUIT(1, true),
        // Legacy cells keep their original signature. These ports are no longer required.
        BUS_IN(1, true),
        TANK_IN(2, true),
        BUS_OUT(1, true),
        TANK_OUT(1, true);

        final int count;
        final boolean optional;

        Part(int count) {
            this(count, false);
        }

        Part(int count, boolean optional) {
            this.optional = optional;
            this.count = count;
        }

        boolean accepts(long actual) {
            return actual >= 0 && actual <= count && (optional || actual == count);
        }
    }

    private final long[] counts = new long[Part.values().length];
    private final int[] fields = { -1, -1, -1 };
    private final TreeMap<String, Long> contents = new TreeMap<>();
    private final List<IChatComponent> errors = new ArrayList<>();
    private final long[][] tiers = new long[3][9];
    private int circuit;
    private EyeOfHarmonyRecipe recipe;
    private boolean debug;

    private MicrocosmManifest() {}

    public static MicrocosmManifest read(ItemStack cell) {
        MicrocosmManifest result = new MicrocosmManifest();
        try {
            if (cell == null || cell.stackSize != 1) result.error("empty");
            else if (cell.getItem() instanceof ItemMicrocosmDebugCell preset) result.debugPreset(preset.planetId());
            else result.inspect(cell.copy());
        } catch (RuntimeException badCell) {
            result.error("unreadable");
        }
        if (result.recipe != null && result.fields[1] < result.recipe.getSpacetimeCasingTierRequired())
            result.error("tier", result.fields[1] + 1, result.recipe.getSpacetimeCasingTierRequired() + 1);
        return result;
    }

    private void debugPreset(String fixedPlanet) {
        debug = true;
        java.util.Arrays.fill(fields, 8);
        counts[Part.ARRAY.ordinal()] = 1;
        // Only the original T9 preset may fall back to another planet.
        String[] candidates = fixedPlanet == null ? new String[] { "An", "Ho", "Mh", "Np" }
            : new String[] { fixedPlanet };
        for (String id : candidates) {
            if (!(ModBlocks.getBlock(id) instanceof BlockDimensionDisplay planet)
                || (fixedPlanet == null && planet.getDimensionRocketTier() != 9)) continue;
            recipe = TecTech.eyeOfHarmonyRecipeStorage.recipeLookUp(new ItemStack(planet));
            if (recipe != null) {
                contents.put("debug:" + id, 1L);
                return;
            }
        }
        error("noPlanet");
    }

    @SuppressWarnings("unchecked")
    private void inspect(ItemStack copy) {
        var channel = AEItemStackType.ITEM_STACK_TYPE;
        appeng.api.storage.IMEInventoryHandler<appeng.api.storage.data.IAEItemStack> inventory = AEApi.instance()
            .registries()
            .cell()
            .getCellInventory(copy, null, channel);
        if (inventory == null) {
            error("unreadable");
            return;
        }
        for (var entry : inventory.getAvailableItems(channel.createList())) {
            ItemStack stack = entry.getItemStack();
            long amount = entry.getStackSize();
            if (amount <= 0 || !safeTags(stack)) {
                error("unsupported", stack.getDisplayName(), amount);
                continue;
            }
            // Preserve a physical identity even if a planet recipe disappears during a paid batch.
            String key = Item.itemRegistry.getNameForObject(stack.getItem()) + "@" + stack.getItemDamage();
            contents.merge(key, amount, Math::addExact);
            Part part = identify(stack);
            if (part == null) {
                error("unsupported", stack.getDisplayName(), amount);
                continue;
            }
            int field = part.ordinal() - Part.ACCELERATION.ordinal();
            if (field >= 0 && field < tiers.length) tiers[field][stack.getItemDamage()] += amount;
            counts[part.ordinal()] = Math.addExact(counts[part.ordinal()], amount);
        }
        for (Part part : Part.values()) {
            long actual = counts[part.ordinal()];
            if (!part.accepts(actual)) {
                error(
                    "count",
                    new ChatComponentTranslation("ote.mcc.part." + part.name()),
                    actual,
                    part.count,
                    part.count - actual);
            }
        }
    }

    public List<String> checklist() {
        List<String> rows = new ArrayList<>();
        if (debug) rows.add(text("ote.mcc.debug"));
        else for (Part part : Part.values()) {
            long actual = counts[part.ordinal()];
            boolean legacy = part.ordinal() >= Part.BUS_IN.ordinal();
            if (legacy && actual == 0) continue;
            String label = text("ote.mcc.part." + part.name());
            String detail = "";
            int field = part.ordinal() - Part.ACCELERATION.ordinal();
            if (field >= 0 && field < tiers.length) {
                for (int i = 0; i < 9; i++) if (tiers[field][i] > 0) detail += "  T" + (i + 1) + " ×" + tiers[field][i];
            }
            if (part == Part.PLANET && recipe != null) detail = "  " + recipe.getRecipeTriggerItem()
                .getDisplayName();
            if (part == Part.CIRCUIT && actual > 0) detail = "  #" + circuit;
            rows.add(label + "  " + actual + " / " + (part.optional ? "0-" : "") + part.count + detail);
        }
        for (var error : errors) rows.add("§c" + error.getUnformattedText());
        return rows;
    }

    private static boolean safeTags(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || tag.hasNoTags()) return true;
        if (!tag.hasKey("display", 10) || tag.func_150296_c()
            .size() != 1) return false;
        NBTTagCompound display = tag.getCompoundTag("display");
        return display.hasKey("Name", 8) && display.func_150296_c()
            .size() == 1;
    }

    private Part identify(ItemStack stack) {
        int meta = stack.getItemDamage();
        Block block = Block.getBlockFromItem(stack.getItem());
        if (stack.isItemEqual(CustomItemList.Machine_Multi_EyeOfHarmony.get(1))) return Part.EYE;
        if (stack.isItemEqual(CustomItemList.astralArrayFabricator.get(1))) return Part.ARRAY;
        if (stack.isItemEqual(Casings.InfiniteSpacetimeEnergyBoundaryCasing.toStack(1))) return Part.BOUNDARY;
        if (block == TTCasingsContainer.sBlockCasingsBA0)
            return meta == 11 ? Part.SPACE : meta == 10 ? Part.TIME : null;
        if (block == TTCasingsContainer.TimeAccelerationFieldGenerator) return field(0, meta, Part.ACCELERATION);
        if (block == TTCasingsContainer.SpacetimeCompressionFieldGenerators) return field(1, meta, Part.COMPRESSION);
        if (block == TTCasingsContainer.StabilisationFieldGenerators) return field(2, meta, Part.STABILITY);
        if (GTUtility.isAnyIntegratedCircuit(stack) && meta >= 0 && meta <= 24) {
            circuit = meta;
            return Part.CIRCUIT;
        }
        var machine = ItemMachines.getMetaTileEntity(stack);
        if (machine instanceof MTEHatchInputBus && !(machine instanceof MTEHatchInputBusME)
            && !(machine instanceof gregtech.common.tileentities.machines.IDualInputHatch)) return Part.BUS_IN;
        if (machine instanceof MTEHatchInput && !(machine instanceof MTEHatchInputME)) return Part.TANK_IN;
        if (machine instanceof MTEHatchOutputBus) return Part.BUS_OUT;
        if (machine instanceof MTEHatchOutput) return Part.TANK_OUT;
        var match = TecTech.eyeOfHarmonyRecipeStorage.recipeLookUp(stack);
        if (match == null || !match.getRecipeTriggerItem()
            .isItemEqual(stack)) return null;
        recipe = match;
        return Part.PLANET;
    }

    private Part field(int index, int meta, Part part) {
        if (meta < 0 || meta > 8) return null;
        if (fields[index] != -1 && fields[index] != meta)
            error("mixed", new ChatComponentTranslation("ote.mcc.part." + part.name()), fields[index] + 1, meta + 1);
        fields[index] = meta;
        return part;
    }

    private void error(String key, Object... args) {
        errors.add(new ChatComponentTranslation("ote.mcc." + key, args));
    }

    public List<IChatComponent> errors() {
        return errors;
    }

    public boolean valid() {
        return recipe != null && errors.isEmpty();
    }

    public boolean debug() {
        return debug;
    }

    public String signature() {
        return contents.toString();
    }

    // Recipe access deep-copies all outputs. Cache only the four displayed amounts for this preview.
    private long[] dashboardFluids;

    long[] dashboardFluids() {
        if (dashboardFluids == null) {
            var targets = new net.minecraftforge.fluids.FluidStack[] { Materials.RawStarMatter.getFluid(1),
                Materials.BlackDwarfMatter.getMolten(1), Materials.WhiteDwarfMatter.getMolten(1),
                Materials.Universium.getMolten(1) };
            long[] amounts = new long[targets.length];
            for (var entry : recipe.getOutputFluids()) {
                for (int i = 0; i < targets.length; i++) {
                    if (entry.fluidStack.isFluidEqual(targets[i])) amounts[i] = Math.addExact(amounts[i], entry.amount);
                }
            }
            dashboardFluids = amounts;
        }
        return dashboardFluids;
    }

    public MicrocosmPlan plan() {
        return plan(circuit);
    }

    public int circuit() {
        return circuit;
    }

    public MicrocosmPlan plan(int level) {
        return plan(level, true);
    }

    MicrocosmPlan plan(int level, boolean cabinetBonus) {
        if (!valid()) throw new IllegalStateException();
        return new MicrocosmPlan(
            recipe,
            fields[0],
            fields[1],
            fields[2],
            (int) counts[Part.ARRAY.ordinal()],
            level,
            debug,
            cabinetBonus);
    }
}
