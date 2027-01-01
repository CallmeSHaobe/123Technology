package com.newmaa.othtech.common.machine.bureau;

import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;

/** Rebuild at reading time so a change of language never changes the orders or their positions. */
public final class BureauNoticeText {

    private static final String PAPER = "ote.eb.paper.";
    private static final String BODY = "ote.eb.doc.";

    private BureauNoticeText() {}

    public static String office(int tier) {
        return text("ote.eb.tier." + tier);
    }

    public static long id(String data) {
        BureauNotice notice = BureauNotice.read(data);
        return notice == null ? 0 : notice.id;
    }

    public static String number(String data, boolean letter) {
        BureauNotice notice = BureauNotice.read(data);
        if (notice != null) return number(notice.issued, notice.serial, letter);
        String[] receipt = receipt(data);
        return receipt == null ? "" : number(LocalDate.parse(receipt[1]), Integer.parseInt(receipt[2]), letter);
    }

    private static String number(LocalDate issued, int serial, boolean letter) {
        String sequence = letter ? String.format(Locale.ROOT, "%04d", serial) : Integer.toString(serial);
        return composed(format(PAPER + "number", issued.getYear(), sequence));
    }

    public static String title(String data) {
        if (receipt(data) != null) return text(PAPER + "receipt");
        BureauNotice notice = BureauNotice.read(data);
        if (notice == null) return text(PAPER + "open");
        return text(PAPER + (notice.targets.isEmpty() ? "direct" : "title"));
    }

    public static List<String> paragraphs(String data) {
        return paragraphs(data, BureauDistrict.MIN_TIER);
    }

    public static List<String> paragraphs(String data, int tier) {
        String[] receipt = receipt(data);
        if (receipt != null) {
            // A receipt can outlive its district. Do not stamp today's tier on a closed case.
            return Arrays.asList(
                composed(text(PAPER + "to")),
                indent(format(PAPER + "finding", receipt[3], receipt[4])),
                indent(text(PAPER + "settled")));
        }
        BureauNotice notice = BureauNotice.read(data);
        int span = BureauDistrict.span(tier);
        String scope = format(PAPER + "scope", office(tier), span, span * span);
        if (notice == null) return Arrays.asList(composed(scope), composed(text(PAPER + "empty")));
        List<String> result = new ArrayList<>();
        result.add(composed(text(PAPER + "to")));
        result.add(indent(scope));
        if (notice.targets.isEmpty()) result.add(indent(text(PAPER + "reason")));
        else {
            result.add(indent(text(BODY + "intro")));
            List<BureauDocket.Entry> rows = BureauDocket.entries(notice);
            int section = 0;
            for (int i = 1; i <= 21; i++) {
                if (i == 1 || i == 5 || i == 9 || i == 14 || i == 18) {
                    result.add(composed(text(BODY + "section." + ++section)));
                }
                if (i == 9) {
                    result.add(indent(text(PAPER + "groups")));
                    result.add(indent(text(PAPER + "priority")));
                }
                result.add(indent(text(BODY + i)));
                for (BureauDocket.Entry row : rows) {
                    if (row.afterParagraph == i) {
                        result.add(indent(format(PAPER + "ruling." + row.decision + "." + row.variant, row.reference)));
                    }
                }
            }
        }
        return result;
    }

    public static List<String> appendix(String data) {
        BureauNotice notice = BureauNotice.read(data);
        if (notice == null) return Collections.emptyList();
        List<String> result = new ArrayList<>();
        for (BureauDocket.Entry row : BureauDocket.entries(notice)) {
            BureauTarget t = row.machine;
            result.add(format(PAPER + "row", row.reference, row.initial, machineName(t.meta)));
            result.add("X " + t.x + "     Y " + t.y + "     Z " + t.z);
        }
        return result;
    }

    public static boolean heading(String value) {
        for (int n = 1; n <= 5; n++) {
            if (value.equals(composed(text(BODY + "section." + n)))) return true;
        }
        return false;
    }

    public static String signingDate(String data, boolean letter) {
        String[] receipt = receipt(data);
        if (receipt != null) return date(LocalDate.parse(receipt[5]), letter);
        BureauNotice notice = BureauNotice.read(data);
        return notice == null ? "" : date(notice.issued, letter);
    }

    static String date(LocalDate day, boolean letter) {
        String month = letter ? day.getMonth()
            .getDisplayName(TextStyle.FULL, Locale.US) : Integer.toString(day.getMonthValue());
        return format(PAPER + "date", day.getYear(), month, day.getDayOfMonth());
    }

    private static String[] receipt(String data) {
        if (data == null || !data.startsWith("done;")) return null;
        String[] fields = data.split(";", -1);
        if (fields.length != 6) return null;
        try {
            LocalDate.parse(fields[1]);
            Integer.parseInt(fields[2]);
            Integer.parseInt(fields[3]);
            Integer.parseInt(fields[4]);
            LocalDate.parse(fields[5]);
            return fields;
        } catch (DateTimeParseException | NumberFormatException ignored) {
            return null;
        }
    }

    private static String indent(String value) {
        return "    " + composed(value);
    }

    /** Typeset this document only. Locale resources retain the project's ASCII punctuation convention. */
    public static String composed(String value) {
        if (value.isEmpty() || Character.UnicodeScript.of(value.codePointAt(0)) != Character.UnicodeScript.HAN) {
            return value;
        }
        return value.replace(". ", "。")
            .replace(".", "。")
            .replace(", ", "，")
            .replace(": ", "：")
            .replace(":", "：")
            .replace("[", "〔")
            .replace("]", "〕")
            .replaceFirst("^([一二三四五])。", "$1、");
    }

    private static String machineName(int meta) {
        IMetaTileEntity[] registry = GregTechAPI.METATILEENTITIES;
        if (meta < registry.length && registry[meta] != null) {
            // The vanilla formatting helper is stripped on dedicated servers.
            return registry[meta].getLocalName()
                .replaceAll("§.", "");
        }
        return "GT #" + meta;
    }
}
