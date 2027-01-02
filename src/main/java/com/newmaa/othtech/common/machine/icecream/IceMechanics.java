package com.newmaa.othtech.common.machine.icecream;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.objects.GTHashSet;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;

/** The mechanical interlock is independent of GT maintenance and the till's daily quota. */
public final class IceMechanics {

    // ===================== Interlock and inspection =====================

    // Stable fault IDs for the panel and the saved repair step. IDs 1..6 are daily parts.
    private static final int WARM = 7, COOLING = 8, FROZEN = 9, STOPPED = 10;
    static final int THAWED = 11, STUCK = 12, WATER = 13, OPEN_VALVE = 14, FOAM = 15, BACKFLOW = 17;
    private static final int OVERLOAD = 16, RESET = 18;
    private static final int GEAR = 19, CHANGE_GEAR = 20, JOG = 21;
    private static final int PROBE = 22, REWIRE = 24;
    static final int DRAIN_PROBE = 23, ZERO = 25;
    private static final int IDLE_FROST_TICKS = 120, COOL_TICKS = 60, REST_TICKS = 200;

    public int dailyPart;
    private long inspectionDay = -1;
    private int state;
    private int cooling;
    private int idle;
    private int consecutive;
    private int previousProgress = -1;
    private boolean checkedLoad;
    private boolean frozenGear;
    private int discarded;

    public int fault() {
        return dailyPart != 0 ? dailyPart : state;
    }

    public boolean blocked() {
        return fault() != 0;
    }

    private static boolean mixing(IceShop s) {
        return s.order.busy() && s.order.progress < IceOrder.DURATION;
    }

    /** Called before accepting payment or advancing the existing batch. */
    public boolean tick(IceShop s, long day, Random rng) {
        boolean changed = false;
        if (!s.order.busy() && inspectionDay != day) {
            boolean first = !s.opened && inspectionDay < 0;
            inspectionDay = day;
            if (dailyPart == 0 && !s.has(8) && (first || rng.nextInt(100) < 65)) {
                dailyPart = rng.nextInt(100) < 40 ? 2 + rng.nextInt(5) : 1;
                s.record(8);
            }
            if (state == 0 && s.level(1) == 1) trip(s, WARM, 9);
            changed = true;
        }
        if (dailyPart != 0) return changed;
        if (state == COOLING && --cooling <= 0) {
            state = 0;
            return true;
        }
        if (blocked() || s.graduated()) return changed;

        int level = s.level(1);
        if (!mixing(s)) {
            previousProgress = -1;
            if (s.order.busy()) return changed;
            if (idle < REST_TICKS) idle++;
            if (idle == REST_TICKS) consecutive = 0;
            if (level >= 2 && level <= 4 && idle >= IDLE_FROST_TICKS) return frost(s, level);
            return changed;
        }

        // Count starts, not ticks spent paused at the same progress. Short gaps between batches keep the load.
        idle = 0;
        int progress = s.order.progress;
        if (previousProgress < 0 || progress < previousProgress) {
            consecutive = Math.min(3, consecutive + 1);
            checkedLoad = false;
        }
        previousProgress = progress;
        if (checkedLoad || progress < IceOrder.DURATION / 2) return changed;
        checkedLoad = true;
        if (level >= 2 && level <= 4 && consecutive >= 3) return frost(s, level);
        if (level == 5) return trip(s, FOAM, 13);
        if (level >= 6 && consecutive >= 2) {
            if (level == 6) return trip(s, OVERLOAD, 14);
            if (level == 7) return trip(s, BACKFLOW, 15);
            return trip(s, RESET, -1);
        }
        return changed;
    }

    private boolean frost(IceShop s, int level) {
        if (level == 2) return trip(s, FROZEN, 10);
        if (level == 3) return trip(s, WATER, 11);
        return trip(s, OPEN_VALVE, 12);
    }

    private boolean trip(IceShop s, int fault, int node) {
        state = fault;
        idle = consecutive = 0;
        if (node >= 0) s.record(node);
        return true;
    }

    /** A retrofit can automate a pending procedure. It cannot replace broken physical components. */
    public void upgraded(IceShop s, int node) {
        if (node == 35 && state == RESET) state = 0;
        if (node < 8 || node > 15 || frozenGear || state >= GEAR) return;
        idle = consecutive = cooling = 0;
        state = 0;
        if (node == 8) trip(s, WARM, 9);
    }

    // ===================== Panel operations =====================

    public boolean act(IceShop s, int action) {
        if (dailyPart != 0) return false;
        switch (action) {
            case 150:
                if (state != WARM) return false;
                cooling = COOL_TICKS;
                state = COOLING;
                return true;
            case 151:
                if (state == FROZEN) state = STOPPED;
                else if (state == GEAR) state = frozenGear ? STOPPED : CHANGE_GEAR;
                else if (state == PROBE) state = DRAIN_PROBE;
                else return false;
                return true;
            case 152:
                if (state != STOPPED) return false;
                state = THAWED;
                return true;
            case 155:
                if (state != OVERLOAD) return false;
                state = 0;
                return true;
            case 156:
                return forceForward(s);
            case 158:
                if (state != JOG) return false;
                state = 0;
                return true;
            case 159:
                if (state != RESET) return false;
                state = 0;
                return true;
            default:
                return false;
        }
    }

    private boolean forceForward(IceShop s) {
        // Metal enters the mix only when an already damaged transmission is driven under load.
        if (mixing(s) && (frozenGear || state == GEAR || state == CHANGE_GEAR || s.order.contaminated())) {
            s.order.scrap(s);
            s.order.clean(s);
            discarded++;
            return true;
        }
        if (frozenGear) return false;
        if (state == FROZEN || state == STOPPED || state == STUCK || state == OVERLOAD) {
            frozenGear = state == FROZEN || state == STOPPED;
            state = GEAR;
            return true;
        }
        if (state != FOAM) return false;
        state = PROBE;
        return true;
    }

    // ===================== Hotbar tools =====================

    public boolean useTool(IceShop s, int action, int part, EntityPlayer player, int slot, ItemStack expected) {
        return operateTool(
            s,
            action,
            part,
            () -> spendSlot(player.inventory, slot, expected, tool -> spendTool(player, action, tool)));
    }

    /** Work on a copy of the server stack. A rejected payment leaves the hotbar and selected hand untouched. */
    static boolean spendSlot(InventoryPlayer inventory, int slot, ItemStack expected, Predicate<ItemStack> use) {
        if (slot < 0 || slot >= 9 || expected == null || inventory.getItemStack() != null) return false;
        ItemStack source = inventory.getStackInSlot(slot);
        if (source == null || source.stackSize <= 0 || !ItemStack.areItemStacksEqual(source, expected)) return false;
        ItemStack result = source.copy();
        if (!use.test(result)) return false;
        inventory.setInventorySlotContents(slot, result.stackSize > 0 ? result : null);
        return true;
    }

    private static boolean spendTool(EntityPlayer player, int action, ItemStack tool) {
        if (action == 161 || action == 162) {
            if (!ItemList.Duct_Tape.isStackEqual(tool, false, true)) return false;
            tool.stackSize--;
            return true;
        }
        GTHashSet tools = switch (action) {
            case 153, 154 -> GregTechAPI.sWrenchList;
            case 157 -> GregTechAPI.sScrewdriverList;
            case 160 -> GregTechAPI.sSoftMalletList;
            default -> null;
        };
        return tools != null && GTUtility.isStackInList(tool, tools) && wear(player, tools, tool);
    }

    /** Called only for manual operations. Retrofits never request or consume a player's tool. */
    boolean operateTool(IceShop s, int action, int part, BooleanSupplier pay) {
        int required = IcePanel.toolAction(fault(), s.order.jammed, part);
        if (required < 0 || action != required || !pay.getAsBoolean()) return false;
        switch (action) {
            case 153:
                if (state == THAWED) state = frozenGear ? CHANGE_GEAR : STUCK;
                else state = state == DRAIN_PROBE ? REWIRE : 0;
                return true;
            case 154:
            case 157:
                state = 0;
                return true;
            case 160:
                state = 0;
                s.order.clean(s);
                return true;
            case 161:
                dailyPart = 0;
                return true;
            case 162:
                return s.order.tape();
            default:
                throw new IllegalStateException("Unknown ice cream tool action " + action);
        }
    }

    private static boolean wear(EntityPlayer player, GTHashSet tools, ItemStack tool) {
        int charge = tools == GregTechAPI.sScrewdriverList ? 200 : 1000;
        return GTModHandler.damageOrDechargeItem(tool, 1, charge, player);
    }

    // ===================== Field service =====================

    private static ItemStack part(int id) {
        return switch (id) {
            case 2 -> GTOreDictUnificator.get(OrePrefixes.screw, Materials.Iron, 1L);
            case 3 -> GTOreDictUnificator.get(OrePrefixes.screw, Materials.Steel, 1L);
            case 4 -> GTOreDictUnificator.get(OrePrefixes.gearGtSmall, Materials.Iron, 1L);
            case 5 -> GTOreDictUnificator.get(OrePrefixes.wireFine, Materials.Copper, 1L);
            case 6 -> ItemList.Electric_Motor_LV.get(1);
            default -> throw new IllegalArgumentException("Invalid service part " + id);
        };
    }

    /** Reserve individual units, including a pair of screws split over two slots, before touching the tool. */
    private static boolean repair(EntityPlayer player, GTHashSet tools, List<ItemStack> inputs, int... parts) {
        ItemStack tool = player.getHeldItem();
        if (!GTUtility.isStackInList(tool, tools)) return false;
        Map<ItemStack, Integer> consumption = new IdentityHashMap<>();
        for (int id : parts) {
            ItemStack requested = part(id);
            boolean found = false;
            for (ItemStack stack : inputs) {
                if (stack == null || !GTUtility.areStacksEqual(stack, requested, true)) continue;
                int reserved = consumption.getOrDefault(stack, 0);
                if (stack.stackSize <= reserved) continue;
                consumption.put(stack, reserved + 1);
                found = true;
                break;
            }
            if (!found) return false;
        }
        if (!wear(player, tools, tool)) return false;
        consumption.forEach((stack, amount) -> stack.stackSize -= amount);
        player.inventory.markDirty();
        return true;
    }

    /** Port order viewed from the street: left front/rear, then right front/rear. */
    public boolean service(IceShop s, int port, EntityPlayer player, List<ItemStack> inputs) {
        ItemStack held = player.getHeldItem();
        if (held == null || held.stackSize < 1) return false;
        if (port == 0 && (dailyPart == 1 || s.order.jammed) && ItemList.Duct_Tape.isStackEqual(held, false, true)) {
            player.inventory.decrStackSize(player.inventory.currentItem, 1);
            if (dailyPart == 1) dailyPart = 0;
            else s.order.tape();
            return true;
        }
        if (dailyPart != 0) {
            int target = dailyPart == 2 ? 0 : dailyPart == 5 ? 1 : 2;
            if (port != target || dailyPart == 1) return false;
            GTHashSet tool = dailyPart == 4 || dailyPart == 6 ? GregTechAPI.sWrenchList : GregTechAPI.sScrewdriverList;
            if (!repair(player, tool, inputs, dailyPart)) return false;
            dailyPart = 0;
            return true;
        }
        if (port == 3 && state == STUCK && repair(player, GregTechAPI.sSoftMalletList, inputs)) {
            state = 0;
            s.order.clean(s);
            return true;
        }
        if (port == 2 && state == CHANGE_GEAR && repair(player, GregTechAPI.sWrenchList, inputs, 4, 3, 3)) {
            frozenGear = false;
            state = JOG;
            return true;
        }
        if (port == 1 && state == REWIRE && repair(player, GregTechAPI.sScrewdriverList, inputs, 5)) {
            state = ZERO;
            s.order.clean(s);
            return true;
        }
        return false;
    }

    public void panel(int[] data, int offset) {
        int code = fault();
        data[offset] = code;
        data[offset + 1] = dailyPart;
        data[offset + 2] = cooling;
        data[offset + 3] = code == STOPPED || code == THAWED
            || code == STUCK
            || code == CHANGE_GEAR
            || code == DRAIN_PROBE
            || code == REWIRE ? 1 : 0;
        data[offset + 4] = discarded;
        data[offset + 5] = code == 0 && previousProgress >= 0 ? 120 : 0;
        data[offset + 6] = code == FROZEN || code == OVERLOAD ? 16 : data[offset + 5] > 0 ? 2 : 0;
        data[offset + 7] = frozenGear ? 1 : 0;
    }

    // ===================== NBT =====================

    public void save(NBTTagCompound n) {
        n.setLong("Day", inspectionDay);
        n.setInteger("Part", dailyPart);
        n.setInteger("Step", state);
        n.setInteger("Chill", cooling);
        n.setInteger("Idle", idle);
        n.setInteger("Consecutive", consecutive);
        n.setInteger("Progress", previousProgress);
        n.setBoolean("LoadTest", checkedLoad);
        n.setBoolean("FrozenGear", frozenGear);
        n.setInteger("Discarded", discarded);
    }

    public void load(NBTTagCompound n) {
        inspectionDay = n.hasKey("Day") ? n.getLong("Day") : -1;
        dailyPart = n.getInteger("Part");
        state = n.getInteger("Step");
        cooling = n.getInteger("Chill");
        idle = n.getInteger("Idle");
        consecutive = n.getInteger("Consecutive");
        previousProgress = n.hasKey("Progress") ? n.getInteger("Progress") : -1;
        checkedLoad = n.getBoolean("LoadTest");
        frozenGear = n.getBoolean("FrozenGear");
        discarded = n.getInteger("Discarded");
    }
}
