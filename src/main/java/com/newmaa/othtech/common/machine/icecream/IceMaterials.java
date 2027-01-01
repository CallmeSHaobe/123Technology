package com.newmaa.othtech.common.machine.icecream;

import static com.newmaa.othtech.utils.OTHChatFormatting.DARK_BLUE;
import static com.newmaa.othtech.utils.OTHChatFormatting.DARK_GREEN;
import static com.newmaa.othtech.utils.OTHChatFormatting.GRAY;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;
import static gregtech.api.enums.Materials.*;
import static gregtech.api.enums.OrePrefixes.*;
import static gregtech.api.util.GTOreDictUnificator.get;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.common.recipemap.recipeMapFrontends.VoidNexusUpgradeFrontend;
import com.newmaa.othtech.utils.RecipeStacks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.recipe.BasicUIPropertiesBuilder;
import gregtech.api.recipe.NEIRecipePropertiesBuilder;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;
import gregtech.nei.GTNEIDefaultHandler.FixedPositionedStack;

/** One material list per permanent upgrade, shared by the controller, the commissioning panel and NEI. */
public final class IceMaterials {

    private static final String[] GRADES = { "LV", "MV", "HV", "EV" };
    private static final String[] CIRCUITS = { "circuitBasic", "circuitGood", "circuitAdvanced", "circuitData" };
    private static final ItemStack[][] COSTS = new ItemStack[36][];

    private IceMaterials() {}

    public static ItemStack certificate() {
        return OTHItemList.IceCreamCertificate.get(1);
    }

    private static int tier(int id) {
        // Four eight-node branches and a four-node service route that starts at HV.
        return id < 32 ? id % 8 / 2 : 2 + (id - 32) / 2;
    }

    /** Installation is manual. The placeholder tick and EU never represent a machine process. */
    public static final class UpgradeFrontend extends VoidNexusUpgradeFrontend {

        public UpgradeFrontend(BasicUIPropertiesBuilder ui, NEIRecipePropertiesBuilder nei) {
            super(ui, nei);
        }

        @Override
        @SideOnly(Side.CLIENT)
        protected List<String> handleNEIItemInputTooltip(List<String> tooltip, FixedPositionedStack stack) {
            int id = stack.recipe.mRecipe.mSpecialValue;
            if (matchesCircuit(stack.item, CIRCUITS[tier(id)])) {
                tooltip.add(GRAY + text("ote.icm.nei.circuits"));
            }
            return tooltip;
        }
    }

    public static List<String> describe(int id) {
        // Opening the service branch and enabling automated support record their incidents immediately.
        String evidence = id == 32 || id == 34 ? text("ote.icm.nei.auto")
            : format("ote.icm.nei.report", IceShop.fee(id));
        return Arrays.asList(
            DARK_BLUE + format("ote.icm.nei.grade", GRADES[tier(id)], text("ote.icm.node." + id)),
            format("ote.icm.nei.branch", text("ote.icm.ui.branchFull." + id / 8), id % 8 + 1, id < 32 ? 8 : 4),
            DARK_GREEN + evidence);
    }

    public static ItemStack[] costs(int id) {
        if (id < 0 || id >= COSTS.length || COSTS[id] == null) return new ItemStack[0];
        ItemStack[] stacks = COSTS[id];
        ItemStack[] copy = new ItemStack[stacks.length];
        for (int i = 0; i < stacks.length; i++) copy[i] = stacks[i].copy();
        return copy;
    }

    /** Operates on real slots from ordinary input buses. Call updateSlots after a successful commit. */
    public static boolean consume(int id, List<ItemStack> inputs, boolean simulate) {
        if (id < 0 || id >= COSTS.length || COSTS[id] == null || inputs == null) return false;
        ItemStack[] cost = COSTS[id];
        Map<ItemStack, Integer> reserved = new IdentityHashMap<>();
        // Reserve exact parts first. Only slot zero allows different items from the same circuit tier.
        for (int i = cost.length - 1; i >= 0; i--) {
            int remaining = cost[i].stackSize;
            for (ItemStack stored : inputs) {
                if (GTUtility.isStackInvalid(stored) || stored.stackSize <= 0) continue;
                if (i == 0 ? !matchesCircuit(stored, CIRCUITS[tier(id)]) : !stored.isItemEqual(cost[i])) continue;
                int previous = reserved.getOrDefault(stored, 0);
                int take = Math.min(remaining, stored.stackSize - previous);
                if (take <= 0) continue;
                reserved.put(stored, previous + take);
                remaining -= take;
                if (remaining == 0) break;
            }
            if (remaining != 0) return false;
        }
        if (!simulate) reserved.forEach((stack, amount) -> stack.stackSize -= amount);
        return true;
    }

    private static boolean matchesCircuit(ItemStack stack, String oreName) {
        for (int oreId : OreDictionary.getOreIDs(stack)) {
            if (oreName.equals(OreDictionary.getOreName(oreId))) return true;
        }
        return false;
    }

    private static void add(int id, ItemList component, ItemStack... parts) {
        String oreName = CIRCUITS[tier(id)];
        int count = 1 + id % 2;
        ItemStack[] cost = new ItemStack[2 + parts.length];
        for (ItemStack circuitStack : GTOreDictUnificator.getOres(oreName)) {
            if (GTUtility.isStackInvalid(circuitStack) || !matchesCircuit(circuitStack, oreName)) continue;
            cost[0] = GTUtility.copyAmount(count, circuitStack);
            break;
        }
        cost[1] = RecipeStacks.exact(1, component);
        System.arraycopy(parts, 0, cost, 2, parts.length);
        for (int slot = 0; slot < cost.length; slot++) {
            if (GTUtility.isStackValid(cost[slot]) && cost[slot].stackSize > 0) continue;
            OTHTechnology.LOG.error(
                "Ice cream upgrade {} unavailable: missing slot {} (circuit {}, component {})",
                id,
                slot,
                oreName,
                component);
            return;
        }
        COSTS[id] = cost;
    }

    /** Resolve only after GT registers its components, wire blocks and ore dictionary entries. */
    public static void registerUpgrades() {
        // 财务
        add(0, ItemList.Electric_Piston_LV, get(springSmall, Steel, 2));
        add(1, ItemList.Sensor_LV, get(wireFine, Copper, 8));
        add(2, ItemList.Sensor_MV, get(wireFine, Electrum, 8), get(stick, Aluminium, 2));
        add(3, ItemList.Emitter_MV, get(foil, Electrum, 8), get(plate, Aluminium, 2));
        add(4, ItemList.Robot_Arm_HV, get(springSmall, StainlessSteel, 2), get(stick, StainlessSteel, 2));
        add(5, ItemList.Conveyor_Module_HV, get(gearGtSmall, StainlessSteel, 2), get(screw, StainlessSteel, 8));
        add(6, ItemList.Sensor_EV, get(foil, Gold, 8), get(plate, Titanium, 2));
        add(7, ItemList.Emitter_EV, get(foil, Titanium, 8), get(wireFine, Gold, 8));

        // 机械
        add(8, ItemList.Electric_Motor_LV, get(gearGtSmall, Steel, 2));
        add(9, ItemList.Electric_Pump_LV, get(plate, Copper, 4));
        add(10, ItemList.Sensor_MV, get(wireGt02, Cupronickel, 2), get(plate, Invar, 2));
        add(11, ItemList.Electric_Pump_MV, get(rotor, Aluminium, 1), get(stick, Invar, 2));
        add(12, ItemList.Sensor_HV, get(stick, StainlessSteel, 2), get(wireFine, Gold, 8));
        add(13, ItemList.Electric_Pump_HV, get(rotor, StainlessSteel, 1), get(ring, StainlessSteel, 2));
        add(14, ItemList.Electric_Motor_EV, get(stick, NeodymiumMagnetic, 2), get(gearGtSmall, Titanium, 2));
        add(15, ItemList.Electric_Piston_EV, get(spring, Titanium, 2), get(ring, Titanium, 2));

        // 食品安全
        add(16, ItemList.Electric_Pump_LV, get(rotor, Bronze, 1));
        add(17, ItemList.Electric_Pump_LV, get(plate, Tin, 2));
        add(18, ItemList.Robot_Arm_MV, get(plate, Aluminium, 2), get(ring, Aluminium, 2));
        add(19, ItemList.Sensor_MV, get(foil, Gold, 8), get(ring, Aluminium, 2));
        add(20, ItemList.Sensor_HV, get(plate, StainlessSteel, 2), get(foil, Electrum, 8));
        add(21, ItemList.Emitter_HV, get(wireFine, Gold, 8), get(foil, StainlessSteel, 8));
        add(22, ItemList.Conveyor_Module_EV, get(stick, Titanium, 2), get(foil, Titanium, 8));
        add(23, ItemList.Emitter_EV, get(wireGt01, Nichrome, 4), get(plate, Titanium, 2));

        // 生产管理
        add(24, ItemList.Conveyor_Module_LV, get(stick, Steel, 4));
        add(25, ItemList.Emitter_LV, get(wireFine, Tin, 8));
        add(26, ItemList.Emitter_MV, get(foil, Aluminium, 8), get(wireFine, Copper, 8));
        add(27, ItemList.Robot_Arm_MV, get(gearGtSmall, Aluminium, 2), get(stick, Aluminium, 4));
        add(28, ItemList.Electric_Piston_HV, get(wireGt01, Kanthal, 4), get(plate, StainlessSteel, 2));
        add(29, ItemList.Sensor_HV, get(spring, StainlessSteel, 2), get(plate, StainlessSteel, 2));
        add(30, ItemList.Robot_Arm_EV, get(gearGtSmall, Titanium, 2), get(stick, Titanium, 4));
        add(31, ItemList.Sensor_EV, get(stick, NeodymiumMagnetic, 2), get(springSmall, Titanium, 2));

        // 售后工单
        add(32, ItemList.Sensor_HV, get(wireFine, Gold, 8), get(plate, StainlessSteel, 2));
        add(33, ItemList.Emitter_HV, get(wireFine, Electrum, 8), get(screw, StainlessSteel, 8));
        add(34, ItemList.Robot_Arm_EV, get(stickLong, Titanium, 2), get(gearGtSmall, Titanium, 2));
        add(35, ItemList.Sensor_EV, get(plate, Titanium, 4), get(screw, Titanium, 8));

        for (int id = 0; id < COSTS.length; id++) {
            if (COSTS[id] == null) continue;
            ItemStack[] cost = costs(id);
            Object[] inputs = new Object[cost.length + 1];
            inputs[0] = OTHItemList.IceCreamMachine.get(0);
            inputs[1] = new Object[] { CIRCUITS[tier(id)], cost[0].stackSize };
            System.arraycopy(cost, 1, inputs, 2, cost.length - 1);
            GTValues.RA.stdBuilder()
                .itemInputs(inputs)
                .duration(1)
                .eut(1)
                .specialValue(id)
                .fake()
                .disabled()
                .ignoreCollision()
                .addTo(Recipemaps.ICE_CREAM_UPGRADES);
        }
    }
}
