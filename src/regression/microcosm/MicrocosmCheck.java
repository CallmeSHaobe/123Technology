package com.newmaa.othtech.common.machine.machineclass.microcosm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntUnaryOperator;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fluids.FluidRegistry;

import com.newmaa.othtech.utils.LongFluidAmounts;

import gregtech.api.util.GTUtility.FluidId;

public final class MicrocosmCheck {

    private static final FluidId WATER = FluidId.create(FluidRegistry.WATER);
    private static final UUID OWNER = UUID.randomUUID(), OP = UUID.randomUUID();

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    public static void main(String[] args) throws ReflectiveOperationException {
        int required = 0;
        for (MicrocosmManifest.Part part : MicrocosmManifest.Part.values()) {
            check(part.accepts(part.count));
            check(!part.accepts(part.count + 1L));
            if (!part.accepts(0)) required += part.count;
        }
        check(required == 1817);
        check(!MicrocosmManifest.Part.COMPRESSION.accepts(137));
        check(MicrocosmManifest.Part.TANK_IN.accepts(0) && MicrocosmManifest.Part.TANK_IN.accepts(2));
        renderModes();
        sharedGrid();
        MicrocosmProductionCheck.run();
        for (long amount : new long[] { 0, 17, Integer.MAX_VALUE }) reconcileItem(amount);
        damagedRecords();
        for (String op : new String[] { "DEBIT", "CREDIT", "DRAIN", "RETURN", "FLUID", "FAILURE" }) {
            reconcile(op, 0);
            reconcile(op, 1);
            if (!op.equals("CREDIT") && !op.equals("DEBIT")) reconcile(op, 60);
        }
        for (int ticks : new int[] { 1, 10, 200, 400, 29054, 100000, Integer.MAX_VALUE }) {
            EnumSet<MicrocosmAnimation.Stage> stages = EnumSet.noneOf(MicrocosmAnimation.Stage.class);
            for (double t : new double[] { 0, Math.min(42, ticks * .35), ticks - Math.min(30, ticks * .2), ticks }) {
                MicrocosmAnimation frame = MicrocosmAnimation.sample(t, ticks, 8);
                check(frame.fraction >= 0 && frame.fraction <= 1);
                stages.add(frame.stage);
            }
            check(stages.size() == 4);
        }
        check(MicrocosmAnimation.sample(50, 900, 8).variation != MicrocosmAnimation.sample(210, 900, 8).variation);
        System.out.println("Microcosm: 8 cycles, 6 array counts x 25 OC levels, NBT, 7 review operations and animation passed");
    }

    private static NBTTagCompound batch(String phase, int column) {
        NBTTagCompound n = new MicrocosmCycle().save();
        n.setString("binding", "column-" + column);
        n.setString("signature", "cell-" + column);
        n.setString("phase", phase);
        n.setBoolean("enabled", true);
        n.setString("owner", OWNER.toString());
        n.setLong("batch", 42);
        n.setInteger("duration", 400);
        n.setInteger("parallels", 8);
        n.setString("cost", "99999999999999999999999");
        n.setString("refund", "88888888888888888888888");
        return n;
    }

    private static void renderModes() {
        NBTTagCompound controller = new NBTTagCompound();
        MicrocosmRenderMode mode = MicrocosmRenderMode.load(controller);
        check(mode == MicrocosmRenderMode.NATIVE);
        NBTTagCompound first = new MicrocosmCycle().save();
        check(!first.hasKey("renderMode"));
        controller.setTag("mccColumn0", first);
        NBTTagCompound second = new NBTTagCompound();
        second.setInteger("renderMode", 2);
        controller.setTag("mccColumn1", second);
        for (int i = 0; i < 3; i++) {
            first.setInteger("renderMode", i);
            check(MicrocosmRenderMode.load(controller).id == i);
        }
        check(mode.togglePower().toggleStyle().togglePower() == MicrocosmRenderMode.CABINET);
        for (MicrocosmRenderMode state : MicrocosmRenderMode.values()) {
            check(state.togglePower().enabled != state.enabled && state.togglePower().custom == state.custom);
            check(state.toggleStyle().enabled == state.enabled && state.toggleStyle().custom != state.custom);
            state.save(controller);
            check(MicrocosmRenderMode.load(controller) == state);
        }
        controller.setInteger("mccRenderMode", -1);
        check(MicrocosmRenderMode.load(controller) == MicrocosmRenderMode.NATIVE);
    }

    private static void sharedGrid() {
        long need = 260046848000L;
        long[] stock = { 992000 };
        IntUnaryOperator pull = limit -> {
            int taken = (int) Math.min(stock[0], limit);
            stock[0] -= taken;
            return taken;
        };
        List<Map<FluidId, Long>> columns = new ArrayList<>();
        for (int i = 0; i < 8; i++) columns.add(new LinkedHashMap<>());
        for (int round = 0; round < 130; round++) {
            if (round == 1) {
                check(stock[0] == 0 && columns.get(0).get(WATER) == 992000);
                for (int i = 1; i < 8; i++) check(columns.get(i).isEmpty());
                stock[0] += 8 * need;
            }
            for (int j = 0; j < 8; j++) {
                int i = (j + round) % 8;
                Map<FluidId, Long> buffer = columns.get(i);
                MicrocosmCycle.reserve(buffer, WATER, need, pull, pull);
                if (round == 60) {
                    NBTTagCompound n = batch("COLLECT", i);
                    n.setTag("reserved", LongFluidAmounts.writeToNBT(buffer));
                    MicrocosmCycle cycle = new MicrocosmCycle();
                    cycle.load(n);
                    check(n.equals(cycle.save()));
                    columns.set(i, LongFluidAmounts.readFromNBT(cycle.save().getTagList("reserved", 10)));
                }
            }
        }
        for (Map<FluidId, Long> buffer : columns) check(buffer.get(WATER) == need);
        check(stock[0] == 992000);
    }

    private static void reconcile(String op, long amount) {
        boolean energy = op.equals("DEBIT") || op.equals("CREDIT");
        boolean input = op.equals("DRAIN") || op.equals("RETURN") || op.equals("DEBIT");
        NBTTagCompound n = batch(energy || op.equals("DRAIN") ? op : "WRITE", 1);
        NBTTagCompound p = new NBTTagCompound();
        p.setLong("batch", 42);
        p.setString("op", op);
        p.setLong("limit", energy ? 1 : 60);
        p.setLong("before", energy ? 0 : 60);
        if (!energy) p.setTag("fluid", WATER.writeToNBT());
        if (input || op.equals("FLUID")) n.setTag(input ? "reserved" : "fluids",
            LongFluidAmounts.writeToNBT(Collections.singletonMap(WATER, 60L)));
        if (op.equals("FAILURE")) n.setLong("failure", 60);
        if (op.equals("CREDIT")) n.setInteger("progress", 400);
        n.setTag("pending", p);
        MicrocosmCycle cycle = new MicrocosmCycle();
        NBTTagCompound stale = (NBTTagCompound) n.copy();
        stale.getCompoundTag("pending").setLong("batch", 41);
        cycle.load(stale);
        check(cycle.save().getString("phase").equals("FROZEN"));
        cycle.load(n);
        check(!cycle.running());
        check(cycle.decide(OWNER, OP, 0, 41, op, amount, false, id -> {}).equals("denied"));
        check(cycle.decide(OWNER, OP, 0, 42, op, 61, false, id -> {}).equals("denied"));
        check(cycle.decide(OP, OP, 0, 42, op, amount, false, id -> {}).equals("denied"));
        check(cycle.decide(OWNER, OP, 0, 42, op, -1, false, id -> {}).equals("denied"));
        check(cycle.decide(OWNER, OP, 1, 42, op, amount, false, id -> {}).equals("confirm"));
        check(cycle.decide(OWNER, OWNER, 2, 42, op, amount, true, id -> {}).equals("denied"));
        check(cycle.decide(OWNER, OP, 3, 42, op, amount, false, id -> {}).equals("confirm"));
        check(cycle.decide(OWNER, OP, 204, 42, op, amount, true, id -> {}).equals("denied"));
        check(cycle.decide(OWNER, OP, 205, 42, op, amount, false, id -> {}).equals("confirm"));
        cycle.load(cycle.save());
        check(cycle.decide(OWNER, OP, 3, 42, op, amount, true, id -> {}).equals("denied"));
        check(cycle.decide(OWNER, OP, 4, 42, op, amount, false, id -> {}).equals("confirm"));
        check(cycle.decide(OWNER, OP, 5, 42, op, amount, true, id -> {}).equals("done"));
        check(cycle.decide(OWNER, OP, 6, 42, op, amount, true, id -> {}).equals("denied"));
        NBTTagCompound out = cycle.save();
        check(!out.hasKey("pending") && out.getBoolean("release"));
        if (energy) {
            check(cycle.running() == (op.equals("DEBIT") ? amount == 1 : amount == 0));
            check(out.hasKey("reserved") == (op.equals("DEBIT") && amount == 0));
        } else if (op.equals("FAILURE")) check(out.getLong("failure") == 60 - amount);
        else check(LongFluidAmounts.readFromNBT(out.getTagList(input ? "reserved" : "fluids", 10))
            .getOrDefault(WATER, 0L) == (op.equals("DRAIN") ? 60 + amount : 60 - amount));
        cycle.load(out);
        check(cycle.save().equals(out));
    }

    private static NBTTagCompound interruptedItem() {
        NBTTagCompound n = batch("WRITE", 1);
        ItemStack stack = new ItemStack(Items.feather, 1, 7);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("origin", "column-1");
        stack.setTagCompound(tag);
        NBTTagCompound entry = stack.writeToNBT(new NBTTagCompound());
        entry.setLong("quantity", 5_000_000_000L);
        NBTTagList list = new NBTTagList();
        list.appendTag(entry);
        n.setTag("items", list);
        NBTTagCompound p = new NBTTagCompound();
        p.setString("op", "ITEM");
        p.setLong("batch", 42);
        p.setLong("limit", Integer.MAX_VALUE);
        p.setLong("before", entry.getLong("quantity"));
        p.setTag("item", stack.copy().writeToNBT(new NBTTagCompound()));
        n.setTag("pending", p);
        return n;
    }

    private static void reconcileItem(long amount) {
        MicrocosmCycle cycle = new MicrocosmCycle();
        NBTTagCompound n = interruptedItem();
        cycle.load(n);
        check(cycle.decide(OWNER, OP, 0, 42, "ITEM", 2147483648L, false, id -> {}).equals("denied"));
        check(cycle.decide(OWNER, OP, 0, 42, "ITEM", amount, false, id -> {}).equals("confirm"));
        check(cycle.decide(OWNER, OP, 1, 42, "ITEM", amount ^ 1L, true, id -> {}).equals("denied"));
        check(cycle.decide(OWNER, OP, 2, 42, "ITEM", amount, true, id -> {}).equals("denied"));
        check(cycle.decide(OWNER, OP, 3, 42, "ITEM", amount, false, id -> {}).equals("confirm"));
        check(cycle.decide(OWNER, OP, 203, 42, "ITEM", amount, true, id -> {}).equals("done"));
        check(cycle.decide(OWNER, OP, 204, 42, "ITEM", amount, true, id -> {}).equals("denied"));
        cycle.load(cycle.save());
        NBTTagCompound out = cycle.save();
        check(out.getBoolean("release") && !out.hasKey("pending") && out.getString("phase").equals("OUTPUT"));
        NBTTagCompound expected = n.getTagList("items", 10).getCompoundTagAt(0);
        expected.setLong("quantity", 5_000_000_000L - amount);
        check(out.getTagList("items", 10).getCompoundTagAt(0).equals(expected));
    }

    private static void frozen(NBTTagCompound n) {
        MicrocosmCycle cycle = new MicrocosmCycle();
        cycle.load(n);
        check(cycle.evidence().isEmpty());
        NBTTagCompound expected = (NBTTagCompound) n.copy();
        expected.setString("phase", "FROZEN");
        check(cycle.save().equals(expected));
    }

    private static void damagedRecords() {
        NBTTagCompound n = interruptedItem();
        n.getCompoundTag("pending").getCompoundTag("item").getCompoundTag("tag").setString("origin", "column-2");
        frozen(n);
        n = interruptedItem();
        n.getCompoundTag("pending").setTag("fluid", WATER.writeToNBT());
        frozen(n);
        n = batch("CREDIT", 2);
        n.setInteger("progress", 400);
        NBTTagCompound missingBefore = new NBTTagCompound();
        missingBefore.setLong("batch", 42);
        missingBefore.setString("op", "CREDIT");
        missingBefore.setLong("limit", 1);
        n.setTag("pending", missingBefore);
        frozen(n);
        n = batch("RUN", 2);
        NBTTagList wrongType = new NBTTagList();
        wrongType.appendTag(new net.minecraft.nbt.NBTTagString("not a fluid"));
        n.setTag("fluids", wrongType);
        frozen(n);
        n = batch("OUTPUT", 2);
        n.setString("items", "invalid list");
        frozen(n);
        n = batch("COLLECT", 2);
        n.setString("reserved", "invalid list");
        frozen(n);
        n = batch("RETURN", 2);
        n.setTag("reserved", LongFluidAmounts.writeToNBT(Collections.singletonMap(WATER, 60L)));
        frozen(n);
        for (String phase : new String[] { "DRAIN", "WRITE", "DEBIT", "CREDIT" }) frozen(batch(phase, 1));
    }
}
