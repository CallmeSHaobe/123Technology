package com.newmaa.othtech.common.machine.icecream;

import java.util.function.BooleanSupplier;
import java.util.function.IntPredicate;

import net.minecraft.nbt.NBTTagCompound;

/** One physical controller owns this ledger. Inventory is never copied into it. */
public final class IceShop {

    public static final int NODES = 36;
    public static final long ALL = (1L << NODES) - 1;
    public final IceOrder order = new IceOrder();
    public final IceMechanics mechanics = new IceMechanics();
    public long upgrades, incidents, reports;
    public boolean opened, issued, paused;
    public int pending = -1;
    public int revision = 1;
    public int result;
    private int rating;
    private int subject;

    public void changed() {
        revision = revision == Integer.MAX_VALUE ? 1 : revision + 1;
        result = 0;
    }

    public boolean has(int id) {
        return valid(id) && (upgrades & (1L << id)) != 0;
    }

    public boolean graduated() {
        return upgrades == ALL;
    }

    public int level(int branch) {
        return Long.bitCount(upgrades & (0xffL << (8 * branch)));
    }

    private static boolean valid(int node) {
        return node >= 0 && node < NODES;
    }

    public static boolean prerequisite(long mask, int node) {
        if (!valid(node) || (mask & (1L << node)) != 0) return false;
        if (node == 32) return Long.bitCount(mask & ALL) >= 18;
        if (node == 35) return mask == (1L << 35) - 1;
        return (node < 32 && node % 8 == 0) || (mask & (1L << (node - 1))) != 0;
    }

    public static int fee(int node) {
        if (!valid(node)) return 0;
        return 32 << (node < 32 ? (node % 8) / 2 : node - 32);
    }

    public boolean evidence(int node) {
        return valid(node) && ((incidents | reports) & (1L << node)) != 0;
    }

    public void record(int node) {
        if (!valid(node) || has(node) || (incidents & (1L << node)) != 0) return;
        incidents |= 1L << node;
        if (pending == node) cancel();
        changed();
    }

    public boolean commission(int node) {
        if (pending != -1 || !prerequisite(upgrades, node) || evidence(node)) return false;
        pending = node;
        paused = false;
        changed();
        return true;
    }

    public boolean cancel() {
        if (pending < 0) return false;
        pending = -1;
        // Leave the cash on the bus until a player explicitly releases it for business.
        paused = true;
        changed();
        return true;
    }

    public boolean collect(IntPredicate debit) {
        if (pending < 0) return false;
        if (evidence(pending) || !prerequisite(upgrades, pending)) return cancel();
        if (!debit.test(fee(pending))) return false;
        reports |= 1L << pending;
        pending = -1;
        changed();
        return true;
    }

    /** All prerequisites and payment are checked on the same server thread as the inventory mutation. */
    public boolean install(int node, BooleanSupplier payMaterials) {
        if (node == 8 && mechanics.dailyPart != 0) return false;
        if (!prerequisite(upgrades, node) || !evidence(node) || !payMaterials.getAsBoolean()) return false;
        upgrades |= 1L << node;
        changed();
        if (Long.bitCount(upgrades) == 18) record(32); // The manufacturer has voided the warranty.
        if (node == 33) record(34); // The automatic ticket went straight back to its submitter.
        order.upgraded(this, node);
        mechanics.upgraded(this, node);
        return true;
    }

    public int serviceTask() {
        if (has(32) && !has(33) && !evidence(33)) return 1;
        if (has(34) && !has(35) && !evidence(35)) return 2;
        return 0;
    }

    public boolean feedback(int value) {
        int task = serviceTask();
        if (task == 0 || value < 1 || value > 5) return false;
        if (task == 1) subject = value;
        if (task == 2) rating = value;
        record(task == 1 ? 33 : 35);
        return true;
    }

    public void save(NBTTagCompound tag, boolean moving) {
        NBTTagCompound shop = new NBTTagCompound();
        shop.setLong("Nodes", upgrades);
        shop.setLong("Incidents", incidents);
        shop.setLong("Reports", reports);
        shop.setBoolean("Opened", opened);
        shop.setBoolean("Issued", issued);
        shop.setInteger("Rating", rating);
        shop.setInteger("Subject", subject);
        shop.setBoolean("Paused", paused);
        if (!moving && pending >= 0) shop.setInteger("Pending", pending);
        shop.setInteger("Revision", revision);
        NBTTagCompound orders = new NBTTagCompound();
        order.save(orders);
        shop.setTag("Order", orders);
        NBTTagCompound repair = new NBTTagCompound();
        mechanics.save(repair);
        shop.setTag("Repair", repair);
        tag.setTag("IceShop", shop);
    }

    public void load(NBTTagCompound tag) {
        if (!tag.hasKey("IceShop", 10)) return;
        NBTTagCompound shop = tag.getCompoundTag("IceShop");
        upgrades = shop.getLong("Nodes") & ALL;
        incidents = shop.getLong("Incidents") & ALL;
        reports = shop.getLong("Reports") & ALL;
        opened = shop.getBoolean("Opened");
        issued = shop.getBoolean("Issued");
        rating = shop.getInteger("Rating");
        subject = shop.getInteger("Subject");
        paused = shop.getBoolean("Paused");
        int candidate = shop.hasKey("Pending") ? shop.getInteger("Pending") : -1;
        pending = prerequisite(upgrades, candidate) && !evidence(candidate) ? candidate : -1;
        revision = Math.max(1, shop.getInteger("Revision"));
        if (shop.hasKey("Order", 10)) order.load(shop.getCompoundTag("Order"));
        if (shop.hasKey("Repair", 10)) mechanics.load(shop.getCompoundTag("Repair"));
        changed();
    }
}
