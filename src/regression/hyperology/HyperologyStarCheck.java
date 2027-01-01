package com.newmaa.othtech.common.machine.machineclass.hyperology;

import static com.newmaa.othtech.common.machine.machineclass.hyperology.ProbabilityInterference.*;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.BitSet;
import java.util.UUID;

import net.minecraft.command.CommandException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizons.modularui.api.math.Pos2d;
import com.newmaa.othtech.client.FieldAnimation;
import com.newmaa.othtech.common.machine.machineclass.WirelessAntimonyField;
import com.newmaa.othtech.common.recipemap.recipeMapFrontends.StarRecipeLayout;
import com.newmaa.othtech.common.world.RPData;
import com.newmaa.othtech.utils.ShapeLoader;

public final class HyperologyStarCheck {

    private static void require(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        for (ForgeDirection front : ForgeDirection.VALID_DIRECTIONS) if (front.offsetY == 0) structure(front);
        recipePanels();
        socketReadings();
        logTransfer();
        logPower();
        accounts();
        probability();
        particles();
        poles();
        templeField();
        beamlines();
        System.out.println("PASS: star docks, NEI panels, stages, power, RP, particle conservation and field recovery");
    }

    private static void probability() {
        require(
            RPGiveCommand.parseEighths("419840000") == OBSERVATION * EIGHTHS
                && RPGiveCommand.parseEighths("5.125") == 41
                && RPGiveCommand.parseEighths("1152921504606846975.875") == Long.MAX_VALUE,
            "RP grant units");
        for (String invalid : new String[] { "0", "-1", "0.124", "0.126", "1e5", "1152921504606846976" }) {
            try {
                RPGiveCommand.parseEighths(invalid);
                throw new AssertionError("invalid RP grant " + invalid);
            } catch (CommandException expected) {
                require("ote.command.rph.amount".equals(expected.getMessage()), "RP grant error");
            }
        }
        UUID team = UUID.randomUUID(), other = UUID.randomUUID();
        RPData data = new RPData("rp-test");
        Result saved = data.interfere(team, 7000, 128, waterWeight(1), STORE, 2000);
        long cost = OBSERVATION * EIGHTHS;
        require(
            saved.delta == 3_280_000L * EIGHTHS && OBSERVATION == 419_840_000
                && data.balance(team)
                    .signum() == 0,
            "pending income is not spendable");
        require(!data.payIfAccepted(team, cost, () -> { throw new AssertionError("unfunded input"); }), "no RP");
        data.credit(team, saved.delta);
        require(
            data.interfere(team, 5000, 1, EYE_WEIGHT, SPEND, CERTAIN).delta == -saved.delta && data.balance(team)
                .signum() == 0,
            "clarifier funds one Eye roll");
        data.credit(team, cost);
        require(!data.payIfAccepted(team, cost, () -> data.debit(team, cost)), "nested debit");
        require(
            data.balance(team)
                .longValueExact() == cost
                && data.balance(other)
                    .signum() == 0,
            "ME rollback");
        try {
            data.payIfAccepted(team, cost, () -> { throw new IllegalStateException("input aborted"); });
            throw new AssertionError("transaction swallowed failure");
        } catch (IllegalStateException expected) {
            require(
                data.balance(team)
                    .longValueExact() == cost,
                "failed input refunds RP");
        }
        require(data.payIfAccepted(team, cost, () -> true) && !data.debit(team, 1), "one observation");
        data.credit(team, cost);
        require(
            data.interfere(team, 5000, 1, EYE_WEIGHT, SPEND, CERTAIN).delta == -3_280_000L * EIGHTHS,
            "single roll");
        require(
            data.interfere(team, 7500, 64, EYE_WEIGHT, SPEND, CERTAIN).delta == -104_960_000L * EIGHTHS,
            "Eye parallels");
        Result full = data.interfere(other, CERTAIN, 64, EYE_WEIGHT, STORE, 0);
        require(
            full.after == 0 && full.delta == cost
                && data.balance(other)
                    .signum() == 0,
            "bank 100% on completion");
        data.credit(other, full.delta);
        Result buy = data.interfere(other, 0, 64, EYE_WEIGHT, SPEND, CERTAIN);
        require(
            buy.after == CERTAIN && buy.delta == -cost
                && data.balance(other)
                    .signum() == 0,
            "buy 0% to 100%");
        require(data.interfere(other, 0, 64, EYE_WEIGHT, SPEND, CERTAIN).after == 0, "no RP at 0%");
        require(
            data.interfere(team, CERTAIN, 1, 1, SPEND, CERTAIN).delta == 0
                && data.interfere(team, 0, 1, 1, STORE, 0).delta == 0
                && data.interfere(team, CERTAIN, 1, 1, OFF, 0).after == CERTAIN,
            "endpoint direction and off");
        require(
            data.interfere(team, 777, 1, 1, OFF, 0).after == 777
                && data.interfere(team, 777, 1, 1, SPEND, 0).after == 777
                && data.interfere(team, 777, 1, 1, STORE, 888).after == 777,
            "direction");
        data.credit(other, 41 * 3 + 40);
        require(
            data.interfere(other, 0, 3, 1, SPEND, CERTAIN).after == 1
                && data.interfere(other, 1000, 1, 1, SPEND, CERTAIN).after == 1000,
            "whole batch, partial balance");
        require(
            data.balance(other)
                .intValueExact() == 40 && ProbabilityInterference.particles(BigInteger.valueOf(41))
                    .equals("5.125"),
            "fractional RP");
        Result qft = data.interfere(other, 5000, 8, QFT_WEIGHT, STORE, 0);
        require(qft.delta == 205_000L * EIGHTHS, "QFT single selected output");
        data.credit(other, qft.delta);
        Result focused = data.interfere(other, 1250, 8, QFT_WEIGHT, SPEND, CERTAIN);
        require(
            focused.after == 6250 && focused.delta == -qft.delta && data.balance(other).intValueExact() == 40,
            "QFT partial boost across all actual parallels");
        int weight = 1;
        for (int tier : new int[] { 1, 2, 3, 5, 6 }) {
            require(waterWeight(tier) == weight, "water weight " + tier);
            Result sale = data.interfere(other, 7000, 128, weight, STORE, 0);
            require(sale.delta == 4_592_000L * EIGHTHS * weight && sale.parallels == 128, "water deposit");
            data.credit(other, sale.delta);
            Result purchase = data.interfere(other, 0, 128, weight, SPEND, CERTAIN);
            require(
                purchase.after == 7000 && purchase.delta == -sale.delta
                    && data.balance(other)
                        .intValueExact() == 40,
                "weighted round trip and unspent fraction");
            weight *= 2;
        }
        Result huge = data.interfere(team, 9999, Integer.MAX_VALUE, EYE_WEIGHT, STORE, 0);
        require(huge.delta == 9999L * 41 * Integer.MAX_VALUE * 128, "parallel overflow");
        data.credit(team, Long.MAX_VALUE);
        NBTTagCompound tag = new NBTTagCompound();
        data.writeToNBT(tag);
        RPData restored = new RPData("rp-test");
        restored.readFromNBT(tag);
        require(
            restored.balance(team)
                .equals(data.balance(team))
                && restored.balance(other)
                    .intValueExact() == 40,
            "world ledger reload");
        require(
            restored.interfere(team, 1, Integer.MAX_VALUE, EYE_WEIGHT, SPEND, CERTAIN).delta == -huge.delta,
            "large balance");
        for (int target : new int[] { 0, 1, 2000, 3333, 9999, CERTAIN }) {
            int wins = 0;
            for (int roll = 0; roll < CERTAIN; roll++) if (roll / 100.0f <= waterThreshold(target)) wins++;
            require(wins == target, "exact water roll: " + target);
        }
    }

    private static void templeField() {
        int threshold = HyperologyLedger.field(12);
        int max = HyperologyLedger.MAX_FIELD;
        require(FieldAnimation.templeRadius(0) == 0, "inactive field");
        float previous = 0;
        for (int tier = 9; tier <= 13; tier++) {
            float radius = FieldAnimation.templeRadius(HyperologyLedger.field(tier));
            require(radius > previous, "temple radius at tier " + tier);
            previous = radius;
        }
        require(FieldAnimation.templeAmplitude(threshold) == 0, "stable through UMV");
        require(!HyperologyLedger.isUnstable(0, 0) && !HyperologyLedger.isUnstable(threshold, threshold), "halo");
        require(
            HyperologyLedger.isUnstable(threshold + 1, 0) && HyperologyLedger.isUnstable(0, threshold + 1),
            "either live pole can ignite the GUI badge");
        double onset = FieldAnimation.templeAmplitude(threshold + 1);
        double peak = FieldAnimation.templeAmplitude(max);
        require(onset > 0 && peak > onset, "increasing instability");
        require(previous * 1.09 + Math.sqrt(3) * peak < 11, "halo clearance at full strength");
        require(
            FieldAnimation.templeRadius(Integer.MAX_VALUE) == previous
                && FieldAnimation.templeAmplitude(Integer.MAX_VALUE) == peak,
            "field cap");
    }

    private static void recipePanels() {
        for (StarRecipeLayout layout : StarRecipeLayout.values()) {
            String path = "/assets/123technology/textures/" + layout.texture + ".png";
            require(HyperologyStarCheck.class.getResource(path) != null, path);
        }
        require(
            StarRecipeLayout.select(StarPart.REACT, 0, -1, 3, 1) == StarRecipeLayout.PARTICLES,
            "neutron-only reaction");
        checkSlots(StarRecipeLayout.SPLIT, 1, 0, 0);
        checkSlots(StarRecipeLayout.SPLIT, 0, 1, 0);
        checkSlots(StarRecipeLayout.BUILD, 0, 0, 1);
        checkSlots(StarRecipeLayout.PARTICLES, 1, 2, 1);
        checkSlots(StarRecipeLayout.PRECURSOR, 2, 3, 1);
        checkSlots(StarRecipeLayout.POLYMERIZE, 4, 4, 1);
        checkSlots(StarRecipeLayout.OBSERVE, 0, 3, 1);
        for (int items = 0; items <= 4; items++) {
            for (int fluids = 0; fluids <= 4; fluids++) {
                for (int outputs = 1; outputs <= 4; outputs++) {
                    checkSlots(StarRecipeLayout.REACTION, items, fluids, outputs);
                }
            }
        }
    }

    private static void checkSlots(StarRecipeLayout layout, int items, int fluids, int outputs) {
        BitSet pixels = new BitSet();
        for (int i = 0; i < items + fluids + outputs; i++) {
            boolean input = i < items + fluids;
            Pos2d pos = input ? layout.input(i, items, fluids) : layout.output(i - items - fluids, outputs);
            int radius = input ? 9 : 11;
            boolean reaction = layout == StarRecipeLayout.PARTICLES || layout == StarRecipeLayout.PRECURSOR;
            int bottom = reaction && input ? 32 : 84;
            require(
                pos.x >= radius && pos.x + radius <= 170 && pos.y >= radius && pos.y + radius <= bottom,
                layout + " slot bounds");
            for (int y = pos.y - radius; y < pos.y + radius; y++) {
                int start = y * 170 + pos.x - radius;
                int end = start + 2 * radius;
                require(
                    pixels.get(start, end)
                        .isEmpty(),
                    layout + " overlap");
                pixels.set(start, end);
            }
        }
    }

    private static void beamlines() {
        HyperologyLedger ledger = new HyperologyLedger();
        ledger.protons = 1020;
        ledger.electrons = 120;
        ledger.neutrons = 500;
        require(
            ledger.withdrawBeam(1, 510, 510) && !ledger.withdrawBeam(1, 1, 510) && ledger.electrons == 120,
            "reserve");
        require(
            ledger.withdrawBeam(2, 500, 0) && ledger.withdrawBeam(3, 120, 0) && ledger.protons == 510,
            "independent stock");
        require(!ledger.withdrawBeam(0, 1, 0) && !ledger.withdrawBeam(3, -1, 0), "invalid export");
        require(BeamSettings.tier(1, 510, 1000, 95) == 9 && BeamSettings.tier(3, 5100, 5, 98) == 10, "source limits");
        require(
            BeamSettings.tier(2, 510, 16, 95) == 0 && BeamSettings.tier(3, 1, 51001, 100) == 0,
            "neutral and lepton caps");
        require(
            BeamSettings.tier(1, 51000, 510000, 100) == 12 && BeamSettings.tier(1, 5100000, 5100000, 100) == 13,
            "accelerated");
        require(BeamSettings.cost(13, 5100000, 503316480L) == 10066329600L, "UXV packet EU");
        for (int i = 0; i < HyperologyLedger.LANES; i++) ledger.request(HyperologyLedger.laneAccount(i), 100);
        ledger.free = 800;
        ledger.distribute();
        require(
            ledger.displayCharge(StarPart.BEAM.channel(), false) == 800
                && ledger.balance(StarPart.COLLIDE.channel()) == 0,
            "lane accounts");
        ledger.commit(HyperologyLedger.laneAccount(7));
        for (int i = 0; i < HyperologyLedger.LANES; i++) ledger.request(HyperologyLedger.laneAccount(i), 0);
        require(ledger.free == 700 && ledger.missing() == 0, "lane refund");
    }

    private static void socketReadings() {
        require(StarPart.CYCLE_TICKS == 40 && StarPart.SOCKETS == 32, "core scan");
        long[] words = new long[StarPart.STATUS_WORDS];
        StarPart[] parts = StarPart.values();
        for (int socket = 0; socket < StarPart.SOCKETS; socket++)
            StarPart.setSocketStatus(words, socket, parts[1 + socket % StarPart.MODULES], socket % 2 == 0);
        StarPart.setSocketStatus(words, 16, null, false);
        for (int socket = 0; socket < StarPart.SOCKETS; socket++) {
            int value = StarPart.socketStatus(words[socket / StarPart.SOCKETS_PER_WORD], socket);
            int expected = socket == 16 ? 0 : 1 + socket % StarPart.MODULES + (socket % 2) * StarPart.OFFLINE;
            require(value == expected, "socket status " + socket);
        }
    }

    private static void structure(ForgeDirection front) {
        ExtendedFacing facing = ExtendedFacing.of(front);
        int[] counts = { 77090, 12189, 12283, 14664, 15087, 12639, 15237, 9427, 10713 };
        int[] crowns = { 23741, 1103, 1779, 2334, 1782, 1910, 1753, 1190, 1805 };
        BitSet core = new BitSet(187 * 187 * 120);
        BitSet sockets = new BitSet();
        BitSet[] footprints = new BitSet[StarPart.DOCKS];
        int[] offset = new int[3], xyz = new int[3], abc = new int[3];
        int total = 0;
        for (StarPart part : StarPart.values()) {
            String[][] shape = ShapeLoader.loadCompressed(part.resource());
            require(shape.length == part.depth, "depth");
            if (part == StarPart.CORE) {
                temple(shape);
                checkHalls(shape, front);
            }
            for (int socket = 0; socket < (part == StarPart.CORE ? 1 : StarPart.SOCKETS); socket++) {
                int dock = socket / StarPart.SIDES_PER_DOCK;
                ExtendedFacing orientation = facing;
                if (part != StarPart.CORE) {
                    StarPart.socketOffset(socket, facing, offset);
                    orientation = ExtendedFacing.of(StarPart.socketFacing(socket, front));
                }
                int shared = 0;
                int x0 = offset[0] + front.offsetX * StarPart.CORE.front;
                int z0 = offset[2] + front.offsetZ * StarPart.CORE.front;
                if (part != StarPart.CORE) {
                    require(offset[1] == 0 && core.get(cell(x0, 18, z0)), "controller not on island");
                    if (footprints[dock] == null) footprints[dock] = new BitSet();
                }
                int count = 0, controller = 0, service = 0, trim = 0;
                boolean coil = false, frame = false;
                for (int c = 0; c < shape.length; c++) {
                    require(shape[c].length == part.height, "height");
                    for (int b = 0; b < shape[c].length; b++) {
                        String row = shape[c][b];
                        require(row.length() == part.width, "width");
                        for (int a = 0; a < row.length(); a++) {
                            char k = row.charAt(a);
                            if (k == ' ') continue;
                            require("0123456789ABCDEFHIJKLMNOP~".indexOf(k) >= 0, "palette");
                            if ((part.ordinal() < 3 || part == StarPart.BEAM))
                                require("BCEF".indexOf(k) < 0, "late material at UHV");
                            if (!part.logModule()) require("CF".indexOf(k) < 0, "UXV material at UIV");
                            if (k
                                == ((part.ordinal() < 3 || part == StarPart.BEAM) ? 'A' : part.logModule() ? 'C' : 'B'))
                                coil = true;
                            if (k
                                == ((part.ordinal() < 3 || part == StarPart.BEAM) ? '3' : part.logModule() ? 'F' : 'E'))
                                frame = true;
                            if (k == 'J') trim++;
                            if (k == '~') {
                                controller++;
                                require(a == part.a && b == part.b && c == part.c, "controller");
                            }
                            if (k == 'H') {
                                require(
                                    c == part.c && Math.abs(a - part.a) <= 8 && b < part.b && b >= part.b - 4,
                                    "front hatch panel");
                                service++;
                            }
                            abc[0] = a - part.a;
                            abc[1] = b - part.b;
                            abc[2] = c - part.c;
                            orientation.getWorldOffset(abc, xyz);
                            int x = x0 + xyz[0], y = StarPart.CORE.controllerY + offset[1] + xyz[1], z = z0 + xyz[2];
                            int pos = cell(x, y, z);
                            if (part == StarPart.CORE) {
                                // The round eaves project beyond the old bevel, well above the island decks.
                                double distance = Math.hypot(x, z);
                                if (y >= 70) require(distance <= 51, "upper temple overhang");
                                else require(distance < 49 || distance > 60, "bridge to temple");
                                core.set(pos);
                                if (k == 'P') sockets.set(pos);
                            } else {
                                require(y >= 19 && y <= 73, "tower height");
                                if (core.get(pos)) {
                                    require(sockets.get(pos) && (k == '~' || k == 'I'), "tower collision");
                                    shared++;
                                } else require(k != '~', "controller off socket");
                                footprints[dock].set(pos);
                                if (k == 'H' || k == '~') {
                                    for (int face = 0; face < c; face++)
                                        require(shape[face][b].charAt(a) == ' ', "blocked hatch");
                                }
                            }
                            count++;
                        }
                    }
                }
                require(
                    coil && frame && count == counts[part.ordinal()] && controller == 1 && service == 68,
                    "part " + part + " / " + count + " / " + service);
                require(trim == crowns[part.ordinal()], "crown casings " + part + " / " + trim);
                if (part == StarPart.CORE) require(sockets.cardinality() == 32, "socket count");
                else require(shared == 4, "misaligned tower " + part + " / " + socket);
                if (socket == 0) total += count - shared;
            }
        }
        // Unions are stronger than sampling arrangements. Even the largest extent of every possible
        // tower in one slot must avoid every possible tower in every other slot.
        for (int i = 0; i < footprints.length; i++)
            for (int j = 0; j < i; j++) require(!footprints[i].intersects(footprints[j]), "cross-island collision");
        require(total == 179297, "assembly");
        facing.getWorldOffset(new int[] { 1, 0, 0 }, offset);
        require(offset[0] == front.offsetZ && offset[2] == -front.offsetX, "local X axis " + front);
    }

    private static int cell(int x, int y, int z) {
        require(Math.abs(x) <= 93 && Math.abs(z) <= 93 && y >= 0 && y < 120, "bounds");
        return (y * 187 + z + 93) * 187 + x + 93;
    }

    private static void temple(String[][] shape) {
        StarPart core = StarPart.CORE;
        int axis = core.c + core.front, base = core.height - 1;
        require(core.width == 187 && core.depth == 187 && core.height == 120, "temple size");
        require(core.a == 93 && core.b == 100 && core.c == 72 && core.controllerY == 19 && axis == 93, "temple anchor");
        require(
            shape[core.c][core.b].substring(core.a - 9, core.a + 10)
                .equals("J99999999~99999999J"),
            "core trim");
        for (int c = core.c - 1; c >= core.c - 6; c--) {
            for (int a = core.a - 8; a <= core.a + 8; a++) {
                require(shape[c][core.b + 2].charAt(a) != ' ', "missing terrace floor");
                for (int b = core.b + 1; b >= core.b - 4; b--)
                    require(shape[c][b].charAt(a) == ' ', "obstructed terrace or hatch");
            }
        }
        int[] offset = new int[3];
        for (int socket = 0; socket < StarPart.SOCKETS; socket++) {
            StarPart.socketOffset(socket, ExtendedFacing.of(ForgeDirection.SOUTH), offset);
            int x = core.a + offset[0], c = core.c - offset[2];
            require(shape[c][base - 19].charAt(x) == 'P', "raised controller socket");
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                char expected = "5IJ".charAt(Math.max(Math.abs(dx), Math.abs(dz)));
                require(shape[c + dz][base - 18].charAt(x + dx) == expected, "gold marker");
            }
        }
        for (int i = 0; i < StarPart.DOCKS; i++) {
            StarPart.dockOffset(i, ExtendedFacing.of(ForgeDirection.SOUTH), offset);
            int x = core.a + offset[0], c = core.c - offset[2];
            require(shape[c][base - 18].charAt(x) == '5', "island marker");
            require(shape[c + 11][base - 18].charAt(x) == 'K', "island centre");
            require(shape[c + 11][base - 9].charAt(x) == '5', "island tip");
            int arm = 0;
            for (int dz = -81; dz <= 81; dz++) for (int dx = -81; dx <= 81; dx++) {
                double angle = Math.atan2(dx, -dz) - i * Math.PI / 4;
                double dist = Math.abs(Math.atan2(Math.sin(angle), Math.cos(angle))) * 78;
                if (dist < 18.5 || dist > 30.6) continue;
                if (Math.abs(Math.hypot(dx, dz) - 78) > 2.5) continue;
                if (shape[axis - dz][base - 15].charAt(core.a + dx) != ' ') {
                    require(dist < 25.2, "closed ring");
                    arm++;
                }
            }
            require(arm > 30, "missing arms");
        }
        int bottom = 49;
        int top = 73;
        require(
            shape[axis][base - bottom].charAt(core.a) == 'A' && shape[axis][base - top].charAt(core.a) == 'A',
            "opposing field tips");
        require(shape[axis][0].charAt(core.a) == 'J', "static roof");
        checkCornerSpires(shape);
        for (int c = 0; c < shape.length; c++) {
            for (int y = bottom + 1; y < top; y++) {
                String row = shape[c][base - y];
                for (int a = 0; a < row.length(); a++) {
                    // Above Y=69 the hanging corner spires flank the central opening.
                    if (y < 70 || Math.max(Math.abs(c - axis), Math.abs(a - core.a)) <= 12)
                        require(row.charAt(a) == ' ', "suspended temple clearance");
                }
            }
        }
    }

    // The two rounded bands and the eleven-block shoulder must share a vertical axis.
    private static void checkCornerSpires(String[][] shape) {
        StarPart core = StarPart.CORE;
        int axis = core.c + core.front, base = core.height - 1, center = 26;
        for (int sx : new int[] { -1, 1 }) for (int sz : new int[] { -1, 1 }) {
            for (int y : new int[] { 101, 104 }) {
                double radius = y == 101 ? 14.35 : 12.85;
                for (int dx = 0; dx <= 14; dx++) for (int dz = 0; dz <= 14; dz++) {
                    int x = core.a + sx * (center + dx), c = axis + sz * (center + dz);
                    char k = shape[c][base - y].charAt(x);
                    if (Math.hypot(dx, dz) > radius) require(k == ' ', "square corner");
                    else if (Math.hypot(dx + 1, dz) > radius || Math.hypot(dx, dz + 1) > radius)
                        require(k == 'J', "broken round cornice");
                }
            }
            for (int y = 70; y <= 89; y++) {
                int radius = Math.min(5, (y - 69) / 3);
                for (int z = 16; z <= 40; z++) for (int x = 16; x <= 40; x++) {
                    if (x + z < 40) continue;
                    char k = shape[axis + sz * z][base - y].charAt(core.a + sx * x);
                    require(k == shape[axis - z][base - y].charAt(core.a + x), "asymmetric corner spires");
                    int dx = Math.abs(x - center), dz = Math.abs(z - center);
                    if (Math.hypot(dx, dz) > radius + .35) require(k == ' ', "oversized spire");
                    if ((dx == radius && dz == 0) || (dz == radius && dx == 0)) require(k != ' ', "broken spire");
                }
            }
        }
    }

    // Flood from every lamp at once. Even after light reaches zero, keep visiting the
    // cavity to find leaks, hidden floors and any new solid infill in the shipped shape.
    private static void checkHalls(String[][] shape, ForgeDirection front) {
        StarPart core = StarPart.CORE;
        int axis = core.c + core.front, base = core.height - 1;
        int radius = 40, pad = radius + 1, width = 2 * pad + 1, layer = width * width;
        final byte solid = -2, unseen = -1, lamp = 15;
        int[] steps = { 1, -1, width, -width, layer, -layer };
        byte[] light = new byte[layer * (core.height + 2)];
        Arrays.fill(light, unseen);
        int[] queue = new int[light.length];
        int tail = 0;
        for (int y = 0; y < core.height; y++) {
            if (y != 0 && y != 49 && y != 73 && y != base)
                require(shape[axis][base - y].charAt(core.a) == ' ', "blocked hall axis");
            for (int z = -radius; z <= radius; z++) for (int x = -radius; x <= radius; x++) {
                char k = shape[axis - z][base - y].charAt(core.a + x);
                if (k == ' ') continue;
                int i = (y + 1) * layer + (z + pad) * width + x + pad;
                if ("LMNO".indexOf(k) >= 0) {
                    light[i] = lamp;
                    queue[tail++] = i;
                } else light[i] = solid;
            }
        }
        int lamps = tail;
        require(lamps == 374, "glowstone count");
        byte[] repaired = new byte[light.length];
        int[] xyz = new int[3], abc = new int[3];
        TempleLighting.visit(21 * front.offsetX, 19, 21 * front.offsetZ, front, (x, y, z, level) -> {
            xyz[0] = x;
            xyz[1] = y;
            xyz[2] = z;
            ExtendedFacing.of(front)
                .getOffsetABC(xyz, abc);
            int i = (1 - abc[1]) * layer + (pad - abc[2]) * width + abc[0] + pad;
            require(repaired[i] == 0, "duplicate lighting update");
            if (level == lamp) require(light[i] == lamp, "rotated lamp");
            else {
                boolean connected = false;
                for (int step : steps) if (repaired[i + step] == level + 1) connected = true;
                require(connected && light[i] == unseen, "lighting path through casing");
            }
            repaired[i] = (byte) level;
        });
        int floors = 0;
        for (int head = 0; head < tail; head++) {
            int i = queue[head];
            require(
                i >= layer && i < light.length - layer
                    && i % width != 0
                    && i % width != width - 1
                    && i % layer >= width
                    && i % layer < layer - width,
                "open hall");
            boolean attached = false, exposed = false;
            for (int step : steps) {
                int next = i + step;
                if (light[next] == solid) attached = true;
                else if (light[next] != lamp) exposed = true;
                if (light[next] != unseen) continue;
                light[next] = (byte) Math.max(0, light[i] - 1);
                queue[tail++] = next;
            }
            if (head < lamps) require(attached && exposed, "floating or buried lamp");
            else if ((light[i - layer] == solid || light[i - layer] == lamp) && light[i + layer] != solid
                && light[i + layer] != lamp) {
                    floors++;
                    require(light[i] >= 8 && repaired[i] == light[i], "dark hall floor");
                }
        }
        require(tail - lamps == 104101 && floors == 7647, "hall air volume or floor area");
        System.out
            .println("PASS: " + front + " four corner spires, sealed halls, 374 attached lamps, floor light >= 8");
    }

    private static void logTransfer() {
        HyperologyLedger ledger = new HyperologyLedger();
        require(!ledger.takeLog(), "empty buffer");
        StarBatch b = new StarBatch();
        b.bufferOutput = true;
        b.ticks = 1;
        b.bn = HyperologyLedger.MAX_FIELD;
        require(!b.advance(b.bn, 0) && !b.settle(ledger), "Bs cannot polymerize");
        require(ledger.storeLog() && !ledger.storeLog(), "single tank");
        require(b.advance(0, b.bn) && !b.settle(ledger) && b.active(), "pending delivery on full tank");
        require(ledger.takeLog() && b.settle(ledger) && !b.settle(ledger), "resume delivery once");
        require(ledger.logBuffer() == 9216 && ledger.takeLog() && !ledger.takeLog(), "no observation replay");
        BitSet accounts = new BitSet();
        accounts.set(HyperologyLedger.NEGATIVE);
        for (StarPart part : StarPart.values()) if (part != StarPart.CORE) {
            require(!accounts.get(part.channel()), "overlapping account");
            accounts.set(part.channel());
        }
        require(
            accounts.cardinality() == HyperologyLedger.MODULE_ACCOUNTS && StarPart.OBSERVE.channel() == 4
                && HyperologyLedger.NEGATIVE == 5
                && StarPart.POLYMERIZE.channel() == 6,
            "legacy energy accounts");
    }

    private static void logPower() {
        long polymerize = 16 * 503316480L, observe = 64 * 503316480L;
        long first = HyperologyLedger.cost(polymerize, 200, 1);
        long second = HyperologyLedger.cost(observe, 100, 1);
        require(first == 1610612736000L && second == 3221225472000L, "log0 charge");
        require(
            HyperologyLedger.duration(200, polymerize, 4 * polymerize) == 50
                && HyperologyLedger.duration(100, observe, 4 * observe - 1) == 100
                && HyperologyLedger.duration(100, observe, 4 * observe) == 25,
            "log0 multi-amp overclock");
        HyperologyLedger ledger = new HyperologyLedger();
        int channel = StarPart.OBSERVE.channel();
        ledger.request(channel, second);
        ledger.free = second - 1;
        ledger.distribute();
        require(!ledger.ready(channel) && ledger.missing() == 1, "log0 underpayment");
        ledger.free++;
        ledger.distribute();
        require(ledger.ready(channel), "log0 fully charged");
        ledger.commit(channel);
        require(!ledger.ready(channel) && ledger.free == 0 && ledger.balance(channel) == 0, "log0 billed once");
    }

    private static void accounts() {
        HyperologyLedger l = new HyperologyLedger();
        long price = HyperologyLedger.cost(31457280, 200, 1);
        require(price == 6291456000L, "UIV charge");
        l.request(0, price);
        for (int i = 0; i < 3000; i++) {
            require(!l.ready(0), "early start");
            l.free += Math.min(l.missing(), 2097152);
            l.distribute();
        }
        require(l.ready(0) && l.free == 0, "slow charging");
        l.commit(0);
        require(!l.ready(0) && l.balance(0) == 0, "replay");
        l.request(0, 100);
        l.request(4, 100);
        for (int i = 0; i < 10; i++) {
            l.free += 10;
            l.distribute();
        }
        require(l.balance(0) == 50 && l.balance(4) == 50, "sparse rotation");
        l.request(4, 0);
        l.request(4, 0);
        require(l.free == 50 && l.missing() == 0, "single refund");
        l.distribute();
        require(l.ready(0), "reuse");
        l.free = 0;
        l.refundSaved(0, Long.MAX_VALUE / 7, Long.MAX_VALUE / 7);
        require(l.free == Long.MAX_VALUE / 7 && l.balance(0) == 0, "legacy account refund");
        l.free = Long.MAX_VALUE;
        for (int i = 0; i < HyperologyLedger.CHANNELS; i++) l.refundSaved(i, Long.MAX_VALUE, Long.MAX_VALUE);
        for (int i = 0; i < HyperologyLedger.CHANNELS; i++) l.request(i, 0);
        require(l.free == Long.MAX_VALUE, "NBT overflow");
        require(
            HyperologyLedger.duration(400, 10, 160) == 25 && HyperologyLedger.duration(20, 10, 160) == 1,
            "lossless overclock");
        require(HyperologyLedger.duration(400, Long.MAX_VALUE, Long.MAX_VALUE) == 400, "overflow");
        boolean overflow = false;
        try {
            HyperologyLedger.cost(Integer.MAX_VALUE, Integer.MAX_VALUE, 65536);
        } catch (ArithmeticException expected) {
            overflow = true;
        }
        require(overflow, "overflow guard");
        require(
            HyperologyLedger.parallel(13, true) == 65536 && HyperologyLedger.parallel(13, false) == 4096,
            "parallel limits");
    }

    private static void particles() {
        HyperologyLedger l = new HyperologyLedger();
        require(
            HyperologyLedger.restoreParticles(26, true) == 26000000L
                && HyperologyLedger.restoreParticles(26000000L, false) == 26000000L
                && HyperologyLedger.restoreParticles(Long.MAX_VALUE, true) == HyperologyLedger.CAPACITY
                && HyperologyLedger.restoreParticles(-1, true) == 0,
            "inventory migration");
        require(
            BeamSettings.maximum(BeamSettings.RESERVES) * BeamSettings.RESERVE_UNIT == HyperologyLedger.CAPACITY,
            "beam reserve range");
        require(
            l.transfer(26000000L, 30000000L, 256) && l.neutrons == 7680000000L
                && l.transfer(-26000000L, -30000000L, 256),
            "parallel iron");
        require(
            l.transfer(118000000L, 176000000L, 65536) && l.transfer(-118000000L, -176000000L, 65536),
            "large particle batch");
        require(!l.transfer(Long.MAX_VALUE, 0, 2) && !l.transfer(0, Long.MIN_VALUE, 1), "overflow");
        require(!l.transfer(-1, 1, 1), "empty");
        require(l.transfer(51, 70, 256) && l.transfer(-1, 1, 51) && l.transfer(1, -1, 51), "adjust");
        require(l.transfer(-51, -70, 256) && l.protons == 0 && l.electrons == 0 && l.neutrons == 0, "conservation");
        StarBatch b = new StarBatch();
        b.ticks = 2;
        b.bs = 5100;
        b.bn = 51000000;
        b.pairs = 6;
        b.neutrons = 6;
        require(b.advance(5100, b.bn) && !b.advance(5100, 114514) && !b.advance(0, b.bn) && b.elapsed == 1, "pause");
        require(!b.settle(l) && b.advance(5100, b.bn), "resume");
        l.neutrons = HyperologyLedger.CAPACITY;
        require(!b.settle(l) && l.protons == 0, "full neutron store");
        l.neutrons = 0;
        require(b.settle(l) && !b.settle(l) && l.protons == 6 && l.neutrons == 6 && l.electrons == 6, "settle once");
    }

    private static void poles() {
        HyperologyLedger.Pole max = new HyperologyLedger.Pole(Integer.MAX_VALUE);
        require(
            max.strength == 51000000 && max.ignition == 26010000000000L && max.maintenance > Integer.MAX_VALUE,
            "UXV field");
        require(max.boron == 247095000 && max.sulfur == 13005000 && max.excited == 2601000, "fuel amounts");
        HyperologyLedger.Pole low = new HyperologyLedger.Pole(1);
        require(low.boron == 5 && low.sulfur == 1 && low.excited == 1, "rounding");
        require(new HyperologyLedger.Pole(0).maintenance == 0, "off");
        require(max.strength > WirelessAntimonyField.MAX_STRENGTH_BS, "private field");
    }
}
