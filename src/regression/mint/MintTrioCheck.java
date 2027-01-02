package com.newmaa.othtech.common.machine.mint;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Random;
import java.util.function.IntPredicate;

import net.minecraft.nbt.NBTTagCompound;

import com.newmaa.othtech.common.machine.bureau.BureauCycle;
import com.newmaa.othtech.common.machine.bureau.BureauDistrict;
import com.newmaa.othtech.common.machine.bureau.BureauNoticeText;
import com.newmaa.othtech.common.machine.bureau.BureauTarget;
import com.newmaa.othtech.common.machine.icecream.IceOrder;
import com.newmaa.othtech.common.machine.icecream.IceShop;
import com.newmaa.othtech.utils.ShapeLoader;

/** Offline integration of the three production models. The GT buses and loaded chunks are fixture boundaries. */
public final class MintTrioCheck {

    private static final String MACHINE = "src/main/java/com/newmaa/othtech/common/machine/";
    private static final String ASSETS = "/assets/123technology/";

    private MintTrioCheck() {}

    public static void run() throws Exception {
        String loader = source("MachineLoader");
        BureauTarget office = place(loader, "OTEEnvironmentalBureau", 23702, "ote.tn.eb", -11, -4);
        BureauTarget shop = place(loader, "OTEIceCreamMachine", 23703, "ote.tn.icm", 21, -1);
        BureauTarget bank = place(loader, "OTECounterfeitMint", 23704, "ote.tn.mint", -5, 11);
        require(office.x == 0 && office.z == 0 && shop.x == 24 && shop.z == 0 && bank.x == 5 && bank.z == 17,
            "controller positions in the nine-chunk district");
        paymentBindings();
        cancelOrder();
        sale(shop, bank, 2);
        sale(bank, shop, 1);
        interruptedEnforcement(shop, bank);
        System.out.println("Mint trio: LV refund, EV 256 GT gold -> 128/256 cups, inspection and power loss passed");
    }

    private static String source(String name) throws IOException {
        return new String(Files.readAllBytes(Paths.get(MACHINE + name + ".java")), StandardCharsets.UTF_8)
            .replaceAll("\\s+", "");
    }

    /** Check the GT bindings without initializing ItemList outside Forge. */
    private static void paymentBindings() throws IOException {
        String mint = source("mint/MintItems");
        String shop = source("OTEIceCreamMachine");
        require(mint.contains("RecipeStacks.exact(1,ItemList.Credit_Greg_Gold)") && mint.contains("gold.stackSize=count;"),
            "mint must output ordinary GT gold");
        String accepted = "ItemList.Credit_Greg_Gold.isStackEqual(stack,false,false)";
        require(shop.indexOf(accepted) >= 0 && shop.indexOf(accepted) != shop.lastIndexOf(accepted),
            "shop must count and debit the same GT gold");
        require(shop.contains("ItemList.Credit_Greg_Gold.get(1),batch.refund"), "shop refunds in GT gold");
    }

    /** Place each independent main piece from its north-west corner at ground level 64. */
    private static BureauTarget place(String loader, String name, int id, String key, int west, int north)
        throws IOException {
        String registration = "new" + name + "(" + id + ",\"" + name + "\",translateToLocal(\"" + key + "\"))";
        require(loader.contains(registration), "missing registration " + name);
        require(loader.indexOf("(" + id + ",") == loader.lastIndexOf("(" + id + ","), "duplicate MTE " + id);
        for (String locale : Arrays.asList("zh_CN", "en_US")) {
            long count = Files.readAllLines(Paths.get("src/main/resources" + ASSETS + "lang/" + locale + ".lang"),
                StandardCharsets.UTF_8).stream()
                .filter(line -> line.startsWith(key + "=") && !line.substring(key.length() + 1).trim().isEmpty())
                .count();
            require(count == 1, locale + " missing or duplicate title " + key);
        }
        String[][] shape = ShapeLoader.loadCompressed(ASSETS + "structures/ote/" + name + "_shapeMain.shape.gz");
        require(west >= -16 && north >= -16 && west + shape[0][0].length() <= 32 && north + shape.length <= 32,
            name + " extends beyond the district");
        BureauTarget controller = null;
        for (int z = 0; z < shape.length; z++) {
            for (int row = 0; row < shape[z].length; row++) {
                String cells = shape[z][row];
                int column = cells.indexOf('~');
                if (column < 0) continue;
                require(controller == null && column == cells.lastIndexOf('~'), "multiple controllers " + name);
                controller = new BureauTarget(west + cells.length() - 1 - column, 64 + shape[z].length - 1 - row,
                    north + z, id);
            }
        }
        require(controller != null, "missing controller " + name);
        return controller;
    }

    private static int mint(long voltage, int runs) {
        MintBatch batch = new MintBatch(MintMath.GT_GOLD, false, 0);
        batch.add(MintBatch.PLATE, 64);
        batch.add(MintBatch.FOIL, 64);
        MintMath.Plan plan = MintMath.plan(MintMath.GT_GOLD, false, voltage, voltage, batch.limit(), 64);
        require(plan != null && plan.parallel == runs && plan.ticks == 200 && plan.eut == 24L * runs,
            "unexpected GT gold batch at " + voltage + " V");
        batch.reserve(plan.parallel);
        require(batch.take(MintBatch.PLATE, 64) == runs && batch.take(MintBatch.FOIL, 64) == runs
            && batch.settled(), "GT gold ingredients");
        return plan.parallel * batch.yieldPerRun();
    }

    private static IceShop open(long upgrades, int cups, int coins) {
        IceShop shop = new IceShop();
        shop.opened = shop.issued = true;
        shop.upgrades = upgrades;
        shop.order.day(shop, 0, new Random(1));
        IceOrder.Batch quote = shop.order.quote(shop, shop.order.candidate(cups, new Random(2)), cups);
        require(quote.price == shop.order.price(shop) && quote.reserve == coins, "GT gold quote");
        int[] wallet = { coins - 1 };
        IntPredicate debit = amount -> {
            if (amount < 1 || amount > wallet[0]) return false;
            wallet[0] -= amount;
            return true;
        };
        require(!shop.order.open(shop, quote, debit) && !shop.order.busy() && wallet[0] == coins - 1,
            "short payment accepted");
        wallet[0]++;
        require(shop.order.open(shop, quote, debit) && wallet[0] == 0, "wrong debit on a funded order");
        require(!shop.order.open(shop, quote, amount -> {
            throw new AssertionError("debited twice");
        }), "second ticket accepted");
        return shop;
    }

    private static IceShop reload(IceShop original) {
        NBTTagCompound tag = new NBTTagCompound();
        original.save(tag, false);
        IceShop copy = new IceShop();
        copy.load(tag);
        return copy;
    }

    private static void cancelOrder() {
        int coins = mint(32, 1);
        require(coins == 4, "LV mint yield");
        IceShop shop = open(3L << 24, 2, coins);
        shop.order.step(shop);
        require(shop.order.act(shop, IceOrder.CANCEL, 0), "paid cancellation");
        shop = reload(shop);
        require(shop.order.act(shop, IceOrder.REFUND, 0), "lost pending refund");
        shop = reload(shop);
        require(shop.order.ready() && shop.order.batch.refund == coins && shop.order.batch.flavors.length == 0,
            "refund should return all four coins and no cups");
        shop.order.delivered(shop, false);
        require(!shop.order.busy() && !shop.order.act(shop, IceOrder.REFUND, 0), "replayed refund");
    }

    private static void sale(BureauTarget stop, BureauTarget keep, int price) {
        int coins = mint(2048, 64);
        int cups = price == 2 ? 128 : 256;
        require(coins == price * cups, "EV gold yield");
        IceShop shop = open(price == 2 ? 255L << 24 : IceShop.ALL, cups, coins);
        BureauCycle bureau = new BureauCycle();
        bureau.issue(Arrays.asList(stop, keep), new Random(3));
        long id = BureauNoticeText.id(bureau.noticeData());
        for (int i = 1; i < IceOrder.DURATION; i++) {
            shop.order.step(shop);
            bureau.deadlineTick();
        }

        // No paid step during the interruption. A world reload must preserve both the ticket and the case.
        shop = reload(shop);
        NBTTagCompound tag = new NBTTagCompound();
        bureau.save(tag);
        bureau = new BureauCycle();
        bureau.load(tag);
        require(shop.order.progress == 499 && !shop.order.ready() && shop.order.batch.reserve == coins,
            "lost or prematurely settled paid order");
        require(bureau.remaining() == BureauCycle.DEADLINE - 499 && bureau.accepts(id), "lost case on reload");
        require(bureau.check(id, target -> 0) == 4, "blanket shutdown accepted");
        require(bureau.check(id, target -> same(target, stop) ? 0 : same(target, keep) ? 1 : 3) == 0,
            "shutdown/retention targets lost their positions or MTE IDs");

        BureauDistrict district = new BureauDistrict();
        int[][] pollution = new int[3][3];
        pollution[1 + (stop.x >> 4)][1 + (stop.z >> 4)] = 250_000;
        pollution[1 + (keep.x >> 4)][1 + (keep.z >> 4)] = 150_000;
        BureauDistrict.Reader read = (x, z) -> pollution[1 + x][1 + z];
        require(district.read(0, 0, read) == BureauDistrict.LIMIT, "district snapshot");
        long removed = district.clearFiled((x, z, delta) -> pollution[1 + x][1 + z] += delta);
        require(removed == 400_000 && district.read(0, 0, read) == 0, "district pollution was not cleared");
        require(bureau.commit(true, removed) && !bureau.commit(true, removed), "duplicate review payout");

        shop.order.step(shop);
        require(shop.order.ready() && shop.order.batch.flavors.length == cups && shop.order.batch.refund == 0,
            "paid order did not resume");
        shop.order.delivered(shop, false);
        int[] panel = new int[20];
        shop.order.panel(panel, 0);
        require(!shop.order.busy() && panel[10] == cups && panel[16] == cups && panel[17] == coins, "sales ledger");
    }

    private static boolean same(BureauTarget a, BureauTarget b) {
        return a.meta == b.meta && a.x == b.x && a.y == b.y && a.z == b.z;
    }

    private static void interruptedEnforcement(BureauTarget shop, BureauTarget bank) {
        BureauCycle bureau = new BureauCycle();
        bureau.issue(Arrays.asList(shop, bank), new Random(4));
        for (int i = 0; i < BureauCycle.DEADLINE; i++) bureau.deadlineTick();
        for (int i = 1; i < BureauCycle.COUNTDOWN; i++) require(!bureau.countdownTick(), "early enforcement");
        bureau.interrupt();
        require(bureau.overdue() && bureau.countdown() == 0, "power loss reset the case or kept partial power");
        for (int i = 1; i < BureauCycle.COUNTDOWN; i++) require(!bureau.countdownTick(), "partial timer reused");
        require(bureau.countdownTick() && bureau.commit(false, BureauDistrict.LIMIT), "powered retry failed");
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
