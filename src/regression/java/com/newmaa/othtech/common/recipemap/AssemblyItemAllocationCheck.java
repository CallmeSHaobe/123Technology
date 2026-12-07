package com.newmaa.othtech.common.recipemap;

import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import com.newmaa.othtech.common.recipemap.AssemblyItemAllocation.Choice;

public final class AssemblyItemAllocationCheck {

    private AssemblyItemAllocationCheck() {}

    public static void main(String[] args) {
        List<List<Choice<String>>> smd = singletonList(asList(choice("ASMD", 16, 0), choice("XSMD", 4, 1)));
        expect(singletonList("ASMD"), smd, 16, 0);
        expect(singletonList("XSMD"), smd, 0, 4);
        expect(null, smd, 15, 3); // Different items do not combine to fill one slot.

        List<Choice<String>> coolant = asList(choice("He", 1, 0), choice("NaK", 1, 1), choice("Space", 1, 2));
        expect(asList("He", "NaK", "Space"), asList(coolant, coolant, coolant), 1, 1, 1);
        expect(null, asList(coolant, coolant, coolant), 1, 1, 0);
        expect(singletonList("ASMD"), singletonList(singletonList(choice("ASMD", 16, 0, 1))), 6, 10);

        // A for the first slot looks valid but starves the last two; try B and leave A and C for them.
        List<Choice<String>> first = asList(choice("A", 4, 0), choice("B", 4, 1));
        List<Choice<String>> later = asList(choice("A", 4, 0), choice("C", 4, 2));
        expect(asList("B", "A", "C"), asList(first, later, later), 4, 4, 4);
        System.out.println("PASS: DeepSeiko alternatives preserve quantities and share inventory across slots");
    }

    private static Choice<String> choice(String input, int amount, int... matches) {
        return new Choice<>(input, amount, matches);
    }

    private static void expect(List<String> expected, List<List<Choice<String>>> slots, int... inventory) {
        int[] before = inventory.clone();
        List<String> actual = AssemblyItemAllocation.select(slots, inventory);
        if (!Objects.equals(expected, actual) || !Arrays.equals(before, inventory)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }
}
