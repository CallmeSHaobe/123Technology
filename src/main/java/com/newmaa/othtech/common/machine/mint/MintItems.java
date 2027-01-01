package com.newmaa.othtech.common.machine.mint;

import static com.newmaa.othtech.utils.OTHChatFormatting.AQUA;
import static com.newmaa.othtech.utils.OTHChatFormatting.GOLD;
import static com.newmaa.othtech.utils.OTHChatFormatting.GRAY;
import static com.newmaa.othtech.utils.OTHChatFormatting.RED;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.creativetab.CreativeTabsLoader;
import com.newmaa.othtech.utils.RecipeStacks;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.ItemList;

/** Stable circuit numbers double as die slots. Quest coins retain their original DreamCraft item identities. */
public final class MintItems {

    public static final String FAKE_TAG = "123technology:counterfeit";
    private static final String[] FAMILIES = { "Technician", "Adventure", "Bees", "Survivor", "Witch", "DarkWizard",
        "Space", "Blood", "Cook", "Forestry", "Farmer", "Flower", "Smith", "Chemist" };
    private static final String[] SUFFIXES = { "", "I", "II", "III", "IV" };
    private static final int[] VALUES = MintMath.denominations();
    private static final ItemMintDie QUEST_DIE = new ItemMintDie();
    private static Item application, verified, license;

    private MintItems() {}

    public static void register() {
        QUEST_DIE.setCreativeTab(CreativeTabsLoader.tabothtech);
        GameRegistry.registerItem(QUEST_DIE, MintDieIds.NAME);
        MinecraftForge.EVENT_BUS.register(new MintDieMigration.Worlds());
        application = registerItem("Application", "application");
        verified = registerItem("Verified", "verified");
        license = registerItem("License", "license");
        if (FMLCommonHandler.instance()
            .getSide()
            .isClient()) MinecraftForge.EVENT_BUS.register(new MintItems());
    }

    private static Item registerItem(String suffix, String texture) {
        String name = "othMint" + suffix;
        Item item = new Item().setUnlocalizedName(name)
            .setTextureName(OTHTechnology.MODID + ":mint/" + texture)
            .setCreativeTab(CreativeTabsLoader.tabothtech);
        GameRegistry.registerItem(item, name);
        return item;
    }

    public static ItemStack application() {
        return new ItemStack(application);
    }

    public static ItemStack verified() {
        return new ItemStack(verified);
    }

    public static ItemStack license() {
        return new ItemStack(license);
    }

    public static ItemStack die(int id) {
        if (id == MintMath.GT_GOLD) return RecipeStacks.exact(1, ItemList.Shape_Mold_Credit);
        int damage = MintDieIds.damage(id);
        return damage < 0 ? null : new ItemStack(QUEST_DIE, 1, damage);
    }

    public static int dieId(ItemStack stack) {
        if (stack == null || stack.getItem() == null) return 0;
        if (stack.getItem() == QUEST_DIE) return MintDieIds.slot(stack.getItemDamage());
        // A previously used GT coin mold carries a credit_security_id. Installation must preserve it.
        return ItemList.Shape_Mold_Credit.isStackEqual(stack, false, true) ? MintMath.GT_GOLD : 0;
    }

    /** NEI uses zero-size die previews. Only a single physical die can secure a running order. */
    public static boolean installedDie(ItemStack stack, int id) {
        return id > 0 && stack != null && stack.stackSize == 1 && dieId(stack) == id;
    }

    /** Resolve after both mods have registered their items. Each denomination is a distinct item, all at meta 0. */
    private static final class Catalog {

        static final Item BLANK = GameRegistry.findItem("dreamcraft", "CoinBlank");
        static final Item[][] COINS = new Item[FAMILIES.length][VALUES.length];
        static final Map<Item, Coin> INDEX = new IdentityHashMap<>();

        static {
            for (int i = 0; i < FAMILIES.length; i++) {
                for (int j = 0; j < VALUES.length; j++) {
                    String name = "Coin" + FAMILIES[i] + SUFFIXES[j];
                    Item item = GameRegistry.findItem("dreamcraft", name);
                    if (item == null) {
                        OTHTechnology.LOG.error("Missing mint currency dreamcraft:{}", name);
                        continue;
                    }
                    COINS[i][j] = item;
                    INDEX.put(item, new Coin(i + 1, VALUES[j]));
                }
            }
        }
    }

    private static final class Coin {

        final int id;
        final int value;

        Coin(int id, int value) {
            this.id = id;
            this.value = value;
        }
    }

    public static ItemStack coin(int id, int value, boolean fake, int count) {
        if (id < 1 || id > FAMILIES.length || count < 0) return null;
        for (int i = 0; i < VALUES.length; i++) {
            if (value != VALUES[i]) continue;
            Item item = Catalog.COINS[id - 1][i];
            if (item == null) return null;
            ItemStack stack = new ItemStack(item, count, 0);
            if (fake) {
                NBTTagCompound tag = new NBTTagCompound();
                tag.setBoolean(FAKE_TAG, true);
                stack.setTagCompound(tag);
            }
            return stack;
        }
        return null;
    }

    private static Coin identify(ItemStack stack) {
        if (stack == null || stack.getItem() == null || stack.getItemDamage() != 0) return null;
        return Catalog.INDEX.get(stack.getItem());
    }

    public static int coinId(ItemStack stack) {
        Coin coin = identify(stack);
        return coin == null ? 0 : coin.id;
    }

    public static int value(ItemStack stack) {
        Coin coin = identify(stack);
        return coin == null ? 0 : coin.value;
    }

    public static boolean isFake(ItemStack stack) {
        return stack != null && stack.hasTagCompound()
            && stack.getTagCompound()
                .getBoolean(FAKE_TAG)
            && coinId(stack) != 0;
    }

    public static ItemStack gold(int count) {
        // GTUtility.copyAmount clamps at 64. The controller splits the batch into stacks after planning.
        if (count < 0) return null;
        ItemStack gold = RecipeStacks.exact(1, ItemList.Credit_Greg_Gold);
        if (gold != null) gold.stackSize = count;
        return gold;
    }

    public static ItemStack blank(int count) {
        return Catalog.BLANK == null || count < 0 ? null : new ItemStack(Catalog.BLANK, count, 0);
    }

    public static boolean isBlank(ItemStack stack) {
        return stack != null && Catalog.BLANK != null && stack.getItem() == Catalog.BLANK && stack.getItemDamage() == 0;
    }

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent event) {
        if (event.itemStack == null) return;
        Item item = event.itemStack.getItem();
        int die = item == QUEST_DIE ? MintDieIds.slot(event.itemStack.getItemDamage()) : 0;
        if (isFake(event.itemStack)) {
            event.toolTip.add(RED + text("ote.mint.counterfeit"));
            event.toolTip.add(GRAY + text("ote.mint.refused"));
        } else if (die > 0) {
            event.toolTip.add(GOLD + format("ote.mint.slot", die));
            event.toolTip.add(AQUA + text("ote.mint.permanent"));
        } else if (item == application || item == verified || item == license) {
            if (item != license) event.toolTip.add(AQUA + text("ote.mint.capital"));
            if (item == application) event.toolTip.add(GOLD + text("ote.mint.application"));
            else if (item == verified) event.toolTip.add(GOLD + text("ote.mint.verified"));
            else event.toolTip.add(GOLD + text("ote.mint.license"));
        }
    }
}
