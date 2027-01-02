package com.newmaa.othtech.common.machine.mint;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** Exercise the item class, die-slot filters and old-stack migration without starting Forge. */
final class MintDieCheck {

    private MintDieCheck() {}

    static void run() {
        Item item = MintItems.die(1).getItem();
        check(item.getHasSubtypes() && !item.isDamageable(), "die metadata must not be durability");
        List<ItemStack> creative = new ArrayList<>();
        item.getSubItems(item, null, creative);
        check(creative.size() == 14, "creative/NEI variants");
        for (int id = 1; id <= 14; id++) {
            ItemStack stack = MintItems.die(id);
            check(stack.getItem() == item && stack.getItemDamage() == id - 1, "single die item " + id);
            check(stack.getUnlocalizedName().equals("item.othMintDie" + id), "old translation " + id);
            check(MintItems.dieId(creative.get(id - 1)) == id, "slot " + id);
            check(MintItems.installedDie(stack, id), "single installed die " + id);
            check(!MintItems.installedDie(stack, id % 14 + 1), "wrong die slot " + id);
            stack.stackSize = 2;
            check(!MintItems.installedDie(stack, id), "overfilled die slot " + id);
            check(MintDieIds.legacySlot("123technology:othMintDie" + id) == id, "old name " + id);
            check(MintDieIds.legacySlot("123Technology:othMintDie" + id) == id, "old namespace " + id);
            stack.stackSize = 0;
            check(MintItems.dieId(stack) == id, "NEI special slot " + id);
            check(!MintItems.installedDie(stack, id), "ghost die cannot resume an order " + id);
            check(MintItems.die(id).stackSize == 1, "preview mutated a reusable stack");
        }
        for (int meta : new int[] { -1, 14, 15, 32767, Integer.MAX_VALUE }) {
            check(MintDieIds.slot(meta) == 0, "invalid subtype " + meta);
            if (meta >= 0) check(MintItems.dieId(new ItemStack(item, 1, meta)) == 0, "invalid slot " + meta);
        }
        check(MintDieIds.damage(15) == -1, "native GT mold is not metadata");
        for (String wrong : new String[] { "123technology:othMintDie", "123technology:othMintDie0",
            "123technology:othMintDie01", "123technology:othMintDie15", "other:othMintDie1" }) {
            check(MintDieIds.legacySlot(wrong) == 0, "claimed unrelated name " + wrong);
        }
        testSaveData();
        System.out.println("Mint dies passed: one item, 14 exact subtypes, delayed reads, aliases and per-world IDs.");
    }

    private static void testSaveData() {
        int[] pairs = new int[28], blocked = new int[14];
        for (int i = 0; i < 14; i++) {
            blocked[i] = i == 13 ? 40123 : 22000 + 7 * i;
            pairs[2 * i] = blocked[i];
            pairs[2 * i + 1] = i + 1;
        }
        MintDieMigration original = world(pairs);
        NBTTagCompound saved = new NBTTagCompound();
        original.writeToNBT(saved);
        MintDieMigration reopened = new MintDieMigration("reopened");
        reopened.readFromNBT(saved);
        reopened.retainBlocked(blocked);
        for (int i = 0; i < blocked.length; i++) {
            NBTTagCompound tag = legacy(blocked[i]);
            NBTTagCompound copy = (NBTTagCompound) tag.copy();
            ItemStack converted = load(reopened, tag);
            check(MintItems.dieId(converted) == i + 1, "delayed conversion " + i);
            check(converted.stackSize == 3 && converted.getDisplayName().equals("personal die"), "name and count");
            check(converted.getTagCompound().getLong("owner") == 0xCAFEBABEL && copy.equals(tag), "NBT changed");
        }
        NBTTagCompound same = legacy(blocked[0]);
        NBTTagCompound extended = legacy(blocked[0]);
        extended.setInteger("idExt", blocked[13]);
        check(MintItems.dieId(load(reopened, extended)) == 14, "idExt must override the short id");
        extended.removeTag("idExt");
        extended.setInteger("id", blocked[13]);
        check(MintItems.dieId(load(reopened, extended)) == 14, "integer id");
        MintDieMigration other = world(blocked[0], 8);
        check(MintItems.dieId(load(other, same)) == 8 && MintItems.dieId(load(reopened, same)) == 1, "world isolation");
        check(load(world(), same).getItem() == null, "new world must not inherit old numeric IDs");
        other.retainBlocked(new int[] { 22001 });
        check(load(other, same).getItem() == null, "numeric id is not reserved");
        ItemStack live = MintItems.die(12);
        reopened.convert(live, same);
        check(MintItems.dieId(live) == 12, "live item replaced");
        same.setShort("Damage", (short) 1);
        check(load(reopened, same).getItem() == null, "old dies had no alternate damage");
        check(load(world(22445, 15, 22446), legacy(22445)).getItem() == null, "corrupt or native mold data");
    }

    private static MintDieMigration world(int... pairs) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setIntArray("IdSlotPairs", pairs);
        MintDieMigration result = new MintDieMigration("test");
        result.readFromNBT(tag);
        return result;
    }

    private static NBTTagCompound legacy(int id) {
        NBTTagCompound stack = new NBTTagCompound();
        stack.setShort("id", (short) (id > 31999 ? 0 : id));
        if (id > 31999) stack.setInteger("idExt", id);
        stack.setShort("Damage", (short) 0);
        stack.setByte("Count", (byte) 3);
        NBTTagCompound display = new NBTTagCompound();
        display.setString("Name", "personal die");
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("display", display);
        tag.setLong("owner", 0xCAFEBABEL);
        stack.setTag("tag", tag);
        return stack;
    }

    private static ItemStack load(MintDieMigration world, NBTTagCompound tag) {
        ItemStack stack = MintItems.die(1);
        stack.readFromNBT(tag);
        world.convert(stack, tag);
        return stack;
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
