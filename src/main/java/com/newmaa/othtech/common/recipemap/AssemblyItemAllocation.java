package com.newmaa.othtech.common.recipemap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Selects one alternative per slot, reserving against the same inventory for all slots. */
final class AssemblyItemAllocation {

    private AssemblyItemAllocation() {}

    static <T> List<T> select(List<List<Choice<T>>> slots, int[] inventory) {
        Integer[] order = new Integer[slots.size()];
        for (int i = 0; i < order.length; i++) order[i] = i;
        // Only backtrack over choices that are actually present, starting with the most constrained slots.
        Arrays.sort(
            order,
            Comparator.comparingInt(
                slot -> slots.get(slot)
                    .size()));
        List<T> chosen = new ArrayList<>(Collections.nCopies(order.length, null));
        return select(slots, order, 0, inventory.clone(), chosen) ? chosen : null;
    }

    private static <T> boolean select(List<List<Choice<T>>> slots, Integer[] order, int depth, int[] stock,
        List<T> chosen) {
        if (depth == order.length) return true;
        int slot = order[depth];
        for (Choice<T> choice : slots.get(slot)) {
            int[] used = new int[choice.matches.length];
            int remaining = choice.amount;
            for (int j = 0; j < choice.matches.length && remaining > 0; j++) {
                int index = choice.matches[j];
                used[j] = Math.min(remaining, stock[index]);
                stock[index] -= used[j];
                remaining -= used[j];
            }
            if (remaining == 0) {
                chosen.set(slot, choice.input);
                if (select(slots, order, depth + 1, stock, chosen)) return true;
            }
            for (int j = 0; j < used.length; j++) stock[choice.matches[j]] += used[j];
        }
        return false;
    }

    static final class Choice<T> {

        final T input;
        final int amount;
        final int[] matches;

        Choice(T input, int amount, int... matches) {
            this.input = input;
            this.amount = amount;
            this.matches = matches;
        }
    }
}
