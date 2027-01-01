package com.newmaa.othtech.common.machine.bureau;

import java.util.Collections;

import net.minecraft.nbt.NBTTagCompound;

/** Exercise the output plan without loading a world, registries or a GregTech machine. */
public final class BureauOutputsCheck {

    private BureauOutputsCheck() {}

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        partialFill();
        gasSlots();
        rewardLedger();
        System.out.println("Bureau output checks passed.");
    }

    private static void partialFill() {
        int[] writes = { 0 };
        Runnable mark = () -> writes[0]++;
        require(BureauOutputs.acceptedFill(1230, 17, mark) == 17, "partial smog debit");
        require(writes[0] == 1, "partial fill not marked dirty");
        require(BureauOutputs.acceptedFill(1230, 0, mark) == 0, "full tank");
        require(BureauOutputs.acceptedFill(1230, 1230, mark) == 1230, "complete fill");
        require(BureauOutputs.acceptedFill(1230, -1, mark) == 0, "negative receipt");
        require(BureauOutputs.acceptedFill(1230, 1231, mark) == 1230, "excess receipt");
        require(writes[0] == 1, "redundant tank update");
    }

    private static void gasSlots() {
        // All combinations of locked, full and shared candidates, including the optional third hatch.
        for (int h = 0; h < 8; h++) {
            for (int c = 0; c < 8; c++) {
                int chosen = BureauOutputs.hydrogenSlot(h, c);
                boolean possible = false;
                for (int i = 1; i <= 4; i *= 2) {
                    if ((h & i) != 0 && (c == 0 || (c & ~i) != 0)) possible = true;
                }
                require((chosen != 0) == possible, "allocation " + h + "/" + c);
                if (!possible) continue;
                require(Integer.bitCount(chosen) == 1 && (h & chosen) != 0, "invalid hydrogen slot");
                require(c == 0 || (c & ~chosen) != 0, "shared hatch overbooked");
            }
        }
    }

    private static void rewardLedger() {
        BureauOutputs outputs = new BureauOutputs();
        NBTTagCompound save = new NBTTagCompound();
        require(!outputs.pending(), "empty on creation");
        require(outputs.rewardProblem(Collections.emptyList(), Collections.emptyList()) == 1, "missing bus");
        require(!outputs.pending(), "preflight issued rewards");
        outputs.beginReward();
        require(!outputs.deliver(Collections.emptyList(), Collections.emptyList()), "voided on missing bus");
        require(outputs.fillSmog(Collections.emptyList(), 1230) == 0, "smog during settlement");
        outputs.save(save);
        NBTTagCompound due = save.getCompoundTag("BureauRewards");
        require(due.getBoolean("Ingots"), "missing metals");
        require(due.getInteger("Hydrogen") == 123 && due.getInteger("Chlorine") == 123, "gas amounts");

        // A reload after a partial receipt must not award the metals or previously delivered gas twice.
        due.setBoolean("Ingots", false);
        due.setInteger("Hydrogen", 0);
        due.setInteger("Chlorine", 17);
        BureauOutputs reloaded = new BureauOutputs();
        reloaded.load(save);
        reloaded.beginReward();
        reloaded.save(save);
        due = save.getCompoundTag("BureauRewards");
        require(!due.getBoolean("Ingots") && due.getInteger("Hydrogen") == 0, "repeated payout");
        require(due.getInteger("Chlorine") == 17, "lost partial receipt");
        due.setInteger("Hydrogen", Integer.MAX_VALUE);
        due.setInteger("Chlorine", -1);
        reloaded.load(save);
        reloaded.save(save);
        due = save.getCompoundTag("BureauRewards");
        require(due.getInteger("Hydrogen") == 123 && due.getInteger("Chlorine") == 0, "invalid saved amounts");
        reloaded.load(new NBTTagCompound());
        reloaded.save(save);
        require(!reloaded.pending() && !save.hasKey("BureauRewards"), "stale payout");
    }
}
