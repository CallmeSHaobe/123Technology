package com.newmaa.othtech.common.machine.bureau;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** The annex records the initial recommendation. An individual ruling in the body takes precedence. */
final class BureauDocket {

    enum Group {
        A,
        B,
        C
    }

    static final class Entry {

        final int reference;
        final BureauTarget machine;
        final Group initial;
        final Group decision;
        final int afterParagraph;
        final int variant;

        Entry(int reference, BureauTarget machine, Group initial, Group decision, int afterParagraph, int variant) {
            this.reference = reference;
            this.machine = machine;
            this.initial = initial;
            this.decision = decision;
            this.afterParagraph = afterParagraph;
            this.variant = variant;
        }
    }

    private BureauDocket() {}

    static List<Entry> entries(BureauNotice notice) {
        List<BureauTarget> plants = new ArrayList<>(notice.targets);
        plants.addAll(notice.retained);
        plants.addAll(notice.monitored);
        if (plants.isEmpty()) return Collections.emptyList();
        Random random = new Random(notice.id);
        Collections.shuffle(plants, random);

        // Draw distinct positions. The original list alone must never be the right answer.
        List<Integer> gaps = new ArrayList<>();
        for (int i = 5; i <= 17; i++) gaps.add(i);
        Collections.shuffle(gaps, random);
        List<Integer> rows = new ArrayList<>();
        for (int i = 0; i < plants.size(); i++) rows.add(i);
        Collections.shuffle(rows, random);
        // The first ruling must reverse a real switch requirement. A monitoring-only correction
        // would still let an operator follow the uncorrected annex and pass the review.
        if (notice.monitored.contains(plants.get(rows.get(0)))) Collections.swap(rows, 0, 1);
        int amended = 1 + random.nextInt(plants.size());
        int reference = 10 + random.nextInt(53);
        List<Entry> ordered = new ArrayList<>();
        for (int i = 0; i < plants.size(); i++) {
            BureauTarget plant = plants.get(i);
            Group decision = notice.targets.contains(plant) ? Group.A
                : notice.retained.contains(plant) ? Group.B : Group.C;
            int index = rows.indexOf(i);
            Group initial = decision;
            if (index == 0) {
                initial = decision == Group.A ? Group.B : Group.A;
            } else if (index < amended) {
                initial = Group.values()[(decision.ordinal() + 1 + random.nextInt(2)) % 3];
            }
            reference += 1 + random.nextInt(5);
            ordered.add(
                new Entry(
                    reference,
                    plant,
                    initial,
                    decision,
                    index < amended ? gaps.get(index) : 0,
                    1 + random.nextInt(3)));
        }
        return ordered;
    }
}
