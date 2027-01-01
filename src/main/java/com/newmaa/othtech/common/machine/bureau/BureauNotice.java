package com.newmaa.othtech.common.machine.bureau;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.ToIntFunction;

/** One immutable file per bureau. Its date, final work orders and reference locations survive a reload. */
public final class BureauNotice {

    private static final int MAX_TARGETS = 3;
    private static final int MAX_RETAINED = 2;
    final long id;
    final int serial;
    final LocalDate issued;
    final List<BureauTarget> targets;
    final List<BureauTarget> retained;
    final List<BureauTarget> monitored;
    final String data;

    private BureauNotice(long id, LocalDate issued, int serial, List<BureauTarget> plants, int stop, int keep) {
        this.id = id;
        this.serial = serial;
        this.issued = issued;
        targets = copy(plants, 0, stop);
        retained = copy(plants, stop, stop + keep);
        monitored = copy(plants, stop + keep, plants.size());
        StringBuilder value = new StringBuilder("v2;").append(issued.format(DateTimeFormatter.BASIC_ISO_DATE))
            .append(';')
            .append(serial)
            .append(';')
            .append(stop)
            .append(';')
            .append(keep)
            .append(';')
            .append(id);
        for (BureauTarget target : plants) {
            value.append(',')
                .append(target.x)
                .append(',')
                .append(target.y)
                .append(',')
                .append(target.z)
                .append(',')
                .append(target.meta);
        }
        data = value.toString();
    }

    private static List<BureauTarget> copy(List<BureauTarget> plants, int from, int to) {
        return Collections.unmodifiableList(new ArrayList<>(plants.subList(from, to)));
    }

    static BureauNotice issue(List<BureauTarget> candidates, Random random, int serial, LocalDate date) {
        // Keep at least one real control machine whenever possible. Never generate a fictitious address.
        int size = candidates.size();
        int stop = size < 2 ? size : 1 + random.nextInt(Math.min(MAX_TARGETS, size - 1));
        int keep = Math.min(MAX_RETAINED, Math.max(0, size - stop - 1));
        if (size > stop && keep == 0) keep = 1;
        int total = Math.min(size, stop + keep + 1);
        long id = random.nextLong() & Long.MAX_VALUE;
        return new BureauNotice(id == 0 ? 1 : id, date, serial, candidates.subList(0, total), stop, keep);
    }

    static BureauNotice read(String data) {
        if (data == null || data.isEmpty() || data.length() > 384) return null;
        try {
            boolean legacy = !data.startsWith("v2;");
            String[] parts = data.split(";", -1);
            if (parts.length != (legacy ? 1 : 6)) return null;
            String[] fields = parts[parts.length - 1].split(",", -1);
            if (fields.length % 4 != 1 || fields.length > 1 + (MAX_TARGETS + MAX_RETAINED + 1) * 4) return null;
            long id = Long.parseLong(fields[0]);
            int count = fields.length / 4;
            // A pre-table save has only shutdown orders. Never impose a new work permit on that case.
            int stop = legacy ? count : Integer.parseInt(parts[3]);
            int keep = legacy ? 0 : Integer.parseInt(parts[4]);
            int serial = legacy ? (int) (id % 900000) + 100000 : Integer.parseInt(parts[2]);
            if (id <= 0 || serial <= 0
                || stop < 0
                || stop > MAX_TARGETS
                || keep < 0
                || keep > MAX_RETAINED
                || count < stop + keep
                || count > stop + keep + 1
                || (stop == 0 && count > 0)) return null;
            LocalDate date = legacy ? LocalDate.now() : LocalDate.parse(parts[1], DateTimeFormatter.BASIC_ISO_DATE);
            List<BureauTarget> plants = new ArrayList<>();
            for (int i = 1; i < fields.length; i += 4) {
                int x = Integer.parseInt(fields[i]);
                int y = Integer.parseInt(fields[i + 1]);
                int z = Integer.parseInt(fields[i + 2]);
                int meta = Integer.parseInt(fields[i + 3]);
                if (y < 0 || y > 255 || meta <= 0) return null;
                plants.add(new BureauTarget(x, y, z, meta));
            }
            return new BureauNotice(id, date, serial, plants, stop, keep);
        } catch (NumberFormatException | DateTimeException ignored) {
            return null;
        }
    }

    int check(ToIntFunction<BureauTarget> inspect) {
        for (BureauTarget target : targets) {
            int failure = inspect.applyAsInt(target);
            if (failure != 0) return failure;
        }
        for (BureauTarget target : retained) {
            int state = inspect.applyAsInt(target);
            if (state != 1) return state == 0 ? 4 : state;
        }
        return 0;
    }
}
