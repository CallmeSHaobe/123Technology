import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import com.newmaa.othtech.Config;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.blocks.nailong.NailongCasingMeta;
import com.newmaa.othtech.common.item.itemMisc.ItemTrueEndOfReincarnation.Contract;
import com.newmaa.othtech.common.item.itemMisc.ItemTrueEndOfReincarnation.ReincarnationSavedData;
import com.newmaa.othtech.common.materials.OTHMaterials;
import com.newmaa.othtech.recipe.RecipesVoidNexus;

import fox.spiteful.avaritia.crafting.ExtremeCraftingManager;
import fox.spiteful.avaritia.crafting.ExtremeShapedRecipe;
import fox.spiteful.avaritia.items.LudicrousItems;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;
import tectech.thing.CustomItemList;

/** Exercise the real contract. Verify the wiring in the compiled controllers without loading a Forge world. */
public final class EndOfReincarnationCheck {

    private static final String MATRIX = "common/machine/OTEVoidNexusMatrix";
    private static final String MODULE = "common/machine/OTEPsionicManifestationModule";

    private EndOfReincarnationCheck() {}

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void contract() {
        Contract round = new Contract();
        List<String> mixed = Arrays.asList("ordinary", "held", "fresh");
        Predicate<String> special = s -> !s.equals("ordinary");
        List<String> events = new ArrayList<>();
        Runnable consume = () -> events.add("consume");
        require(!Config.enableTrueEndOfReincarnation, "default state");
        require(round.firstFuel(mixed, special) == null, "disabled fuel");
        require(!round.start(() -> events.add("reserve"), () -> 1, consume), "disabled round");
        require(events.isEmpty(), "disabled withdrawal");

        Config.enableTrueEndOfReincarnation = true;
        require("held".equals(round.firstFuel(mixed, special)), "held fuel precedes bus offers");
        require(round.firstFuel(Collections.singletonList("ordinary"), special) == null, "ordinary fuel");
        require(!round.start(() -> false, () -> {
            throw new AssertionError("join without a reservation");
        }, consume), "empty bus");
        require(!round.start(() -> true, () -> 0, consume), "failed join");
        require(!round.active() && events.isEmpty(), "failed start consumed fuel");

        int duration = ReincarnationSavedData.DURATION;
        require(duration == 438_000_000, "50 game years");
        require(round.start(() -> events.add("reserve"), () -> {
            events.add("join");
            return duration;
        }, consume), "start");
        require(round.firstFuel(mixed, special) == null, "active round still accepts fuel");
        require(!round.start(() -> events.add("reserve"), () -> 100, consume), "second start");
        require(events.equals(Arrays.asList("reserve", "join", "consume")), "payment order or duplicate withdrawal");
        require(round.duration() == duration && round.active(), "initial duration");

        for (int i = 0; i < 39; i++) require(!round.tick(), "early refill");
        Contract loaded = new Contract();
        loaded.restore(round.duration(), round.refillTicks());
        Config.enableTrueEndOfReincarnation = false;
        require(loaded.paused() && !loaded.tick() && loaded.refillTicks() == 39, "paused after reload");
        Config.enableTrueEndOfReincarnation = true;
        require(!loaded.paused() && Contract.REFILL_AMOUNT == 200, "resume");
        require(loaded.tick() && !loaded.tick() && loaded.elapsed(duration - 81) == 81, "refill interval");
        Contract late = new Contract();
        require(late.start(() -> true, () -> 100, consume), "late join");
        require(late.duration() == 100 && late.elapsed(0) == 100, "late join extended the deadline");
    }

    private static ClassNode compiled(String type) throws IOException {
        ClassNode owner = new ClassNode();
        try (InputStream in = EndOfReincarnationCheck.class.getResourceAsStream("/" + type + ".class")) {
            new ClassReader(in).accept(owner, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return owner;
    }

    // Follow javac's callback handles and private accessors without assuming their synthetic numbers.
    private static void trace(ClassNode owner, String name, List<Object> events) throws IOException {
        for (MethodNode method : owner.methods) {
            if (!method.name.equals(name)) continue;
            for (AbstractInsnNode node : method.instructions.toArray()) {
                int opcode = node.getOpcode();
                if (node instanceof FieldInsnNode) events.add(((FieldInsnNode) node).name);
                else if (node instanceof MethodInsnNode) {
                    MethodInsnNode call = (MethodInsnNode) node;
                    if (call.name.startsWith("access$") && call.owner.startsWith(owner.name + "$")) {
                        trace(compiled(call.owner), call.name, events);
                    } else events.add(call.name);
                } else if (node instanceof LdcInsnNode) events.add(((LdcInsnNode) node).cst);
                else if (opcode == Opcodes.ACONST_NULL) events.add("null");
                else if (opcode >= Opcodes.ICONST_0 && opcode <= Opcodes.ICONST_5) events.add(opcode - Opcodes.ICONST_0);
                else if (opcode == Opcodes.LCONST_0 || opcode == Opcodes.LCONST_1) {
                    events.add((long) (opcode - Opcodes.LCONST_0));
                } else if (node instanceof InvokeDynamicInsnNode) {
                    for (Object arg : ((InvokeDynamicInsnNode) node).bsmArgs) {
                        if (!(arg instanceof Handle)) continue;
                        Handle handle = (Handle) arg;
                        if (owner.name.equals(handle.getOwner()) && handle.getName().startsWith("lambda$")) {
                            trace(owner, handle.getName(), events);
                        } else events.add(handle.getName());
                    }
                }
            }
            return;
        }
        throw new AssertionError("Missing method " + owner.name + "." + name);
    }

    private static void ordered(String type, String method, Object... stages) throws IOException {
        List<Object> events = new ArrayList<>();
        trace(compiled("com/newmaa/othtech/" + type), method, events);
        int cursor = 0;
        for (Object stage : stages) {
            while (cursor < events.size() && !stage.equals(events.get(cursor))) cursor++;
            require(cursor < events.size(), type + "." + method + " missing or out of order: " + stage);
            cursor++;
        }
    }

    private static void wiring() throws IOException {
        require(Contract.moduleOutput() == null, "missing material must not produce a free batch");
        ordered("recipe/RecipesVoidNexus", "loadRecipes", "registerTrueEndOfReincarnationRecipe");
        ordered("Config", "synchronizeConfiguration", "enableTrueEndOfReincarnation", "voidnexus", 0, "getBoolean",
            "enableTrueEndOfReincarnation");
        ordered(MATRIX, "checkProcessing_EM", "PSIONIC_THEORY", "active", "resumeFinalRound", "collectRoundItems",
            "firstFuel", "canUseHostWand", "startFinalRound", "GENERATING", "refreshStargateCoreState");
        ordered(MATRIX, "startFinalRound", "canStart", "canUseHostWand", 1, "<init>", "reserveItems", "start",
            "consume", "start", "resumeFinalRound");
        ordered(MODULE, "checkProcessing_EM", "isEmpty", "ITEM_OUTPUT_FULL", "MODULE_NOT_CONNECTED",
            "isFinalRoundActive", "beginFinalRoundBatch", "runRecipeCheck");
        ordered(MODULE, "isFinalRoundActive", "isConnected", "isFinalRoundRunning", "PSIONIC_HARMONY",
            "isUpgradeActive");
        ordered("common/item/itemMisc/ItemTrueEndOfReincarnation$Contract", "moduleOutput", "ManifestedPsionics",
            "null", "ingot", "ManifestedPsionics", 1L, "get", 2_100_000_000, "stackSize");
        ordered(MODULE, "beginFinalRoundBatch", "moduleOutput", "NO_RECIPE", 1, "finalRoundBatch", 2_100_000_000,
            "lastParallel", 1, "mMaxProgresstime", 1, "mOutputItems", "null", "mOutputFluids", 0L, "lEUt", 0, "mEUt",
            "SUCCESSFUL");
    }

    // Only stand in for the item registrations. Use Avaritia's actual parser, matcher and result.
    @SuppressWarnings("unchecked")
    private static void hourglass() throws Exception {
        ItemStack potential = new ItemStack(new Item());
        ItemStack glass = new ItemStack(new Item(), 1, NailongCasingMeta.SPACETIME_POTENTIAL_GLASS);
        ItemStack plate = new ItemStack(new Item(), 1, 42);
        ItemStack record = new ItemStack(new Item());
        ItemStack star = new ItemStack(new Item());
        ItemStack output = new ItemStack(new Item());
        GregTechAPI.sPreloadStarted = true;
        OTHItemList.TrueEndOfReincarnation.set(output);
        OTHItemList.VoidPotential.set(potential);
        OTHItemList.SpacetimePotentialGlass.set(glass);
        LudicrousItems.akashic_record = record.getItem();
        CustomItemList.astralArrayFabricator.set(star);
        OTHMaterials.ManifestedPsionics = Materials.Iron;
        Field ores = GTOreDictUnificator.class.getDeclaredField("sName2StackMap");
        ores.setAccessible(true);
        ((Map<String, ItemStack>) ores.get(null)).put(OrePrefixes.plateSuperdense.get(Materials.Iron).toString(), plate);

        Method register = RecipesVoidNexus.class.getDeclaredMethod("registerTrueEndOfReincarnationRecipe");
        register.setAccessible(true);
        List<IRecipe> recipes = ExtremeCraftingManager.getInstance().getRecipeList();
        int before = recipes.size();
        Config.enableTrueEndOfReincarnation = false;
        register.invoke(null);
        require(recipes.size() == before, "disabled contract still craftable");
        Config.enableTrueEndOfReincarnation = true;
        register.invoke(null);
        require(recipes.size() == before + 1, "expected one enabled recipe");
        ExtremeShapedRecipe recipe = (ExtremeShapedRecipe) recipes.get(before);
        require(recipe.recipeWidth == 9 && recipe.recipeHeight == 9, "hourglass size");

        InventoryCrafting grid = new InventoryCrafting(new Container() {
            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 9, 9);
        ItemStack[] items = { null, potential, glass, plate, record, star };
        String[] rows = { "PPPPPPPPP", "GPPPPPPPG", "BGPPPPPGB", "B GPPPG B", "A  PSP  A" };
        for (int i = 0; i < 81; i++) {
            String row = rows[Math.min(i / 9, 8 - i / 9)];
            grid.setInventorySlotContents(i, items[" PGBAS".indexOf(row.charAt(i % 9))]);
        }
        require(recipe.matches(grid, null), "hourglass did not match");
        require(ItemStack.areItemStacksEqual(output, recipe.getCraftingResult(grid)), "wrong contract output");
        for (int i = 0; i < 81; i++) {
            ItemStack original = grid.getStackInSlot(i);
            grid.setInventorySlotContents(i, original == null ? potential : null);
            require(!recipe.matches(grid, null), "ignored missing or extra ingredient at " + i);
            grid.setInventorySlotContents(i, original);
        }
        grid.setInventorySlotContents(9, new ItemStack(glass.getItem(), 1, NailongCasingMeta.ENDLESS_PSIONIC_GLASS));
        require(!recipe.matches(grid, null), "wrong glass variant accepted");
        LudicrousItems.akashic_record = null;
        register.invoke(null);
        require(recipes.size() == before + 1, "registered incomplete recipe");
    }

    public static void main(String[] args) throws Exception {
        contract();
        wiring();
        hourglass();
        System.out.println("PASS End of Reincarnation contract, free batch and gated 9x9 hourglass recipe");
    }
}
