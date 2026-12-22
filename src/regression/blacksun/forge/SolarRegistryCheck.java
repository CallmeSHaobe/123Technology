package com.newmaa.othtech.regression;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.gtnewhorizon.gtnhlib.util.data.ImmutableBlockMeta;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;
import com.newmaa.othtech.common.dimensions.solar.SolarEyeRecipe;
import com.newmaa.othtech.common.machine.machineclass.FishtorioLootTable;
import com.newmaa.othtech.common.materials.OTHMaterials;
import com.sinthoras.visualprospecting.database.veintypes.VeinType;
import com.sinthoras.visualprospecting.database.veintypes.VeinTypeCaching;

import bartworks.API.recipe.BartWorksRecipeMaps;
import bwcrossmod.galacticgreg.VoidMinerUtility;
import bwcrossmod.galacticgreg.VoidMinerUtility.DropMap;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import galacticgreg.api.ModDimensionDef;
import galacticgreg.api.enums.DimensionDef;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.StoneType;
import gregtech.api.enums.TierEU;
import gregtech.api.interfaces.IOreMaterial;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.common.WorldgenGTOreLayer;
import gregtech.common.ores.GTOreAdapter;
import gregtech.common.ores.GTPPOreAdapter;
import gregtech.common.ores.IOreAdapter;
import gregtech.common.ores.OreInfo;
import gregtech.common.ores.OreManager;
import gtPlusPlus.core.material.Material;
import gtPlusPlus.core.material.MaterialsElements;
import gtneioreplugin.plugin.block.ModBlocks;
import gtneioreplugin.util.DimensionHelper;
import gtneioreplugin.util.GT5OreLayerHelper;
import gtneioreplugin.util.GT5OreLayerHelper.NormalOreDimensionWrapper;
import gtneioreplugin.util.GT5OreLayerHelper.OreLayerWrapper;
import tectech.TecTech;
import tectech.recipe.EyeOfHarmonyRecipe;
import tectech.util.ItemStackLong;

/** Optional development mod. Check the final registries after GT, TecTech and optional add-ons have run. */
@Mod(
    modid = "othsolarcheck",
    name = "Solar Core Registry Checks",
    version = "1",
    dependencies = "after:*",
    acceptableRemoteVersions = "*")
public final class SolarRegistryCheck {

    private static final String CORE = "solarcore";
    private static final String VEIN_PREFIX = "otht.vein.solar.";

    @Mod.EventHandler
    public void check(FMLServerStartedEvent event) {
        Material fm = MaterialsElements.getInstance().FERMIUM;
        Materials crystal = OTHMaterials.SolarCoreCrystal;
        ItemStack[] ore = { SolarCoreLoader.solaronOre(1), fm.getOre(1), SolarCoreLoader.crystalOre(1) };
        ItemStack[] raw = { part(OrePrefixes.rawOre, OTHMaterials.Solaron), fm.getRawOre(1),
            part(OrePrefixes.rawOre, crystal) };
        ItemStack[] dust = { OTHMaterials.Solaron.getDust(1), fm.getDust(1), crystal.getDust(1) };
        checkVeins(OTHMaterials.Solaron, fm, crystal);
        checkOre(ore[0], OTHMaterials.Solaron, GTOreAdapter.INSTANCE);
        checkOre(ore[1], fm, GTPPOreAdapter.INSTANCE);
        checkOre(ore[2], crystal, GTOreAdapter.INSTANCE);
        checkPools(ore, raw, dust);
        checkRecipes(ore, raw[2]);
        OTHTechnology.LOG.info(
            "Solar registry checks passed (GT veins, NEI, VP {}, ore metadata, mining, Eye of Harmony, fishing and recipes)",
            Loader.isModLoaded("visualprospecting") ? "checked" : "absent");
    }

    private static ItemStack part(OrePrefixes prefix, Materials material) {
        ItemStack stack = GTOreDictUnificator.get(prefix, material, 1);
        require(stack != null, "Missing " + prefix.get(material));
        return stack;
    }

    // Inspect the published registries, never the production builders or the biome selector.
    private static void checkVeins(Materials sun, Material fm, Materials crystal) {
        require(CORE.equals(DimensionHelper.getFullName("Sc")), "Sc must resolve to solarcore");
        Map<String, WorldgenGTOreLayer> veins = new HashMap<>();
        for (WorldgenGTOreLayer vein : WorldgenGTOreLayer.sList) {
            String name = vein.getName();
            if (!name.startsWith(VEIN_PREFIX) && !vein.canGenerateIn(CORE)) continue;
            require(veins.put(name, vein) == null, "Duplicate GT vein " + name);
        }
        require(veins.size() == 3, "Unexpected GT solar veins " + veins.keySet());
        NormalOreDimensionWrapper sc = GT5OreLayerHelper.getVeinByDim("Sc");
        require(sc != null && sc.oreVeins.size() == 3 && sc.oreVeinToProbabilityInDimension.size() == 3,
            "Expected three NEI Sc veins and probabilities");
        for (Map.Entry<String, NormalOreDimensionWrapper> dim : GT5OreLayerHelper.getOreVeinsByDim().entrySet()) {
            if ("Sc".equals(dim.getKey())) continue;
            for (OreLayerWrapper entry : dim.getValue().oreVeins) {
                require(!entry.veinName.startsWith(VEIN_PREFIX),
                    "NEI " + entry.veinName + " leaked into " + dim.getKey());
            }
        }
        checkVein(veins, sc, "solaron", 55, sun, sun, sun, crystal);
        checkVein(veins, sc, "fermium", 28, sun, sun, fm, crystal);
        checkVein(veins, sc, "crystal", 17, crystal, crystal, sun, crystal);
    }

    private static void checkVein(Map<String, WorldgenGTOreLayer> veins, NormalOreDimensionWrapper sc, String suffix,
        int weight, IOreMaterial... layers) {
        String name = VEIN_PREFIX + suffix;
        WorldgenGTOreLayer vein = veins.get(name);
        require(vein != null && vein.mEnabled && Collections.singleton(CORE).equals(vein.getAllowedDimensions()),
            "Missing, disabled or non-exclusive GT vein " + name);
        require(vein.getWeight() == weight && vein.getMinY(CORE) == 19 && vein.getMaxY(CORE) == 232
            && vein.mDensity == 7 && vein.mSize == 32, "GT vein settings for " + name);
        require(vein.mPrimary == layers[0] && vein.mSecondary == layers[1] && vein.mBetween == layers[2]
            && vein.mSporadic == layers[3], "GT layer order for " + name);

        OreLayerWrapper page = GT5OreLayerHelper.getVeinByName(name);
        require(page != null && name.equals(page.veinName) && sc.oreVeins.contains(page)
            && Collections.singleton(CORE).equals(page.allowedDimWithOrigNames)
            && Collections.singleton("Sc").equals(page.abbrDimNames), "NEI vein indexes for " + name);
        require(page.randomWeight == weight && page.size == 32 && page.density == 7
            && "19-232".equals(page.worldGenHeightRange) && Arrays.equals(page.ores, layers)
            && Double.valueOf(weight / 100.0).equals(sc.oreVeinToProbabilityInDimension.get(page)),
            "NEI vein settings or layer order for " + name);
        if (Loader.isModLoaded("visualprospecting")) Prospecting.check(name, layers);
    }

    // Keep optional VP types out of the event handler's linkage when the mod is absent.
    private static final class Prospecting {

        private static void check(String name, IOreMaterial[] layers) {
            VeinType type = VeinTypeCaching.getVeinType(name);
            require(type != VeinType.NO_VEIN && name.equals(type.name)
                && VeinTypeCaching.hasVeinsInDimension(CORE)
                && Collections.singletonList(CORE).equals(type.getAllowedDimensions())
                && VeinTypeCaching.getVeinTypesForOre(layers[0]).contains(type), "VP vein indexes for " + name);
            require(type.primaryOre == layers[0] && type.secondaryOre == layers[1] && type.inBetweenOre == layers[2]
                && type.sporadicOre == layers[3], "VP layer order for " + name);
        }
    }

    private static void checkOre(ItemStack stack, IOreMaterial material, IOreAdapter<?> adapter) {
        boolean gt = material instanceof Materials;
        int placed = gt ? ((Materials) material).mMetaItemSubID : 0;
        int natural = gt ? placed + GTOreAdapter.NATURAL_ORE_META_OFFSET : 1;
        require(stack != null && stack.getItemDamage() == placed, "Placed ore metadata for " + material);
        if (gt) {
            require(stack.isItemEqual(part(OrePrefixes.ore, (Materials) material)), "GT ore binding for " + material);
        }
        Block block = Block.getBlockFromItem(stack.getItem());
        try (OreInfo<IOreMaterial> info = OreInfo.getNewInfo()) {
            info.material = material;
            for (int meta : new int[] { placed, natural }) {
                info.isNatural = meta == natural;
                info.stoneType = StoneType.Stone;
                ImmutableBlockMeta encoded = adapter.getBlock(info);
                require(adapter.supports(info) && encoded != null && encoded.getBlock() == block
                    && encoded.getBlockMeta() == meta, "Ore encoding for " + material + " meta " + meta);
                try (OreInfo<?> decoded = OreManager.getOreInfo(block, meta)) {
                    require(decoded != null && decoded.material == material && decoded.isNatural == (meta == natural)
                        && !decoded.isSmall && decoded.stoneType == StoneType.Stone,
                        "Ore decoding for " + material + " meta " + meta);
                }
                info.isSmall = true;
                require(!adapter.supports(info) && adapter.getBlock(info) == null, "Small ore enabled for " + material);
                info.isSmall = false;
                if (gt) {
                    // The second slot in GT's Stone series is Netherrack. Test decoding independently of encoding.
                    rejectOreMeta(adapter, block, meta + 1000);
                    rejectOreMeta(adapter, block, meta + GTOreAdapter.SMALL_ORE_META_OFFSET);
                }
                // IOreAdapter.getStack retries invalid hosts as Stone. Check both the adapter and leaked aliases.
                for (StoneType host : StoneType.values()) {
                    if (host == StoneType.Stone) continue;
                    info.stoneType = host;
                    require(!adapter.supports(info) && adapter.getBlock(info) == null,
                        "Unexpected " + host + " ore for " + material + " meta " + meta);
                    OrePrefixes prefix = host.getPrefix();
                    if (gt && meta == placed && prefix != null && prefix != OrePrefixes.ore) {
                        String key = prefix.get(material).toString();
                        require(OreDictionary.getOres(key, false).isEmpty(), "Unexpected ore dictionary alias " + key);
                    }
                }
            }
        }
    }

    private static void rejectOreMeta(IOreAdapter<?> adapter, Block block, int meta) {
        try (OreInfo<?> decoded = adapter.getOreInfo(block, meta)) {
            require(decoded == null, "Unexpected GT ore metadata " + block + "@" + meta);
        }
    }

    private static void checkPools(ItemStack[] ore, ItemStack[] raw, ItemStack[] dust) {
        // Independent expectations: a bug in the production blacklist must not hide itself from this check.
        Set<GTUtility.ItemId> forbidden = new HashSet<>();
        for (ItemStack[] forms : Arrays.asList(ore, raw, dust)) {
            for (ItemStack stack : forms) forbidden.add(GTUtility.ItemId.createWithoutNBT(stack));
        }
        require(forbidden.size() == 9, "Missing or aliased ore forms");
        Material fm = MaterialsElements.getInstance().FERMIUM;
        forbidden.add(GTUtility.ItemId.createWithoutNBT(fm.getSmallDust(1)));
        forbidden.add(GTUtility.ItemId.createWithoutNBT(fm.getTinyDust(1)));
        require(forbidden.size() == 11, "GT++ fermium dust fractions");
        String core = DimensionHelper.getFullName("Sc");
        ModDimensionDef definition = DimensionDef.getDefByName(core);
        require(!definition.generatesOre() && definition.canBeVoidMined(), "Sc generation or miner flags");
        Map<String, DropMap> pools = VoidMinerUtility.dropMapsByDimName;
        DropMap sc = pools.get(core);
        require(sc.getTotalWeight() == 10000, "Sc pool has duplicate or missing weights");
        require(pools.get(DimensionHelper.getFullName("DD")).getTotalWeight() > 0, "Empty DD pool");
        for (Map<String, DropMap> source : Arrays.asList(pools, VoidMinerUtility.extraDropsByDimName)) {
            source.forEach((name, pool) -> {
                if (source == pools && core.equals(name)) return;
                for (GTUtility.ItemId id : pool.getInternalMap().keySet()) {
                    if (forbidden.contains(id)) throw new AssertionError("Void miner leak in " + name + ": " + id);
                }
            });
        }
        Set<Integer> tiers = new HashSet<>();
        for (String name : DimensionHelper.getAllDisplayedNames()) {
            tiers.add(FishtorioLootTable.dimensionTier(name));
            if ("Sc".equals(name) || ModBlocks.getBlock(name) == null) continue;
            EyeOfHarmonyRecipe other = eye(name);
            if (other == null) continue;
            for (ItemStackLong out : other.getOutputItems()) {
                if (forbidden.contains(GTUtility.ItemId.createWithoutNBT(out.itemStack))) {
                    throw new AssertionError("Eye of Harmony leak in " + name + ": " + out.itemStack);
                }
            }
        }
        for (int tier : tiers) checkFishing(forbidden, FishtorioLootTable.orePool(tier));
        checkFishing(forbidden, FishtorioLootTable.allItems());

        EyeOfHarmonyRecipe eye = eye("Sc");
        EyeOfHarmonyRecipe dd = eye("DD");
        long total = dd.getSumOfItems();
        require(eye instanceof SolarEyeRecipe && total > 0 && eye.getSumOfItems() == total, "Sc/DD batch size");
        int[] weights = { 667, 267, 1 };
        for (int i = 0; i < weights.length; i++) {
            Float weight = sc.getInternalMap().get(GTUtility.ItemId.createWithoutNBT(ore[i]));
            require(weight != null && weight == weights[i], "Wrong Sc weight for " + ore[i]);
            long amount = yieldOf(eye, dust[i]);
            require(amount > 0 && Math.abs(amount - total * weights[i] / 10000) <= 1, "Sc yield for " + dust[i]);
            require(Long.valueOf(amount).equals(eye.getItemStackToTrueStackSizeMap().get(dust[i])),
                "NEI yield for " + dust[i]);
        }
        int fusionRoutes = 0;
        for (GTRecipe recipe : RecipeMaps.fusionRecipes.getAllRecipes()) {
            if (!recipe.mEnabled || recipe.mFluidOutputs == null) continue;
            for (FluidStack output : recipe.mFluidOutputs) {
                if (output != null && output.getFluid() == fm.getPlasma()) fusionRoutes++;
            }
        }
        require(fusionRoutes >= 2, "Missing GT++ fermium plasma fusion");
    }

    private static void checkFishing(Set<GTUtility.ItemId> forbidden, Iterable<ItemStack> pool) {
        for (ItemStack stack : pool) {
            if (forbidden.contains(GTUtility.ItemId.createWithoutNBT(stack))) {
                throw new AssertionError("Fishtorio leak: " + stack);
            }
        }
    }

    private static EyeOfHarmonyRecipe eye(String dimension) {
        return TecTech.eyeOfHarmonyRecipeStorage.recipeLookUp(new ItemStack(ModBlocks.getBlock(dimension)));
    }

    private static long yieldOf(EyeOfHarmonyRecipe recipe, ItemStack target) {
        long sum = 0;
        for (ItemStackLong out : recipe.getOutputItems()) {
            if (target.isItemEqual(out.itemStack)) sum += out.stackSize;
        }
        return sum;
    }

    private static void checkRecipes(ItemStack[] ore, ItemStack rawCrystal) {
        ItemStack[] gems = { OTHItemList.SolarCrystalChipped.get(1), OTHItemList.SolarCrystalFlawed.get(1),
            OTHItemList.SolarCrystal.get(1), OTHItemList.SolarCrystalFlawless.get(1),
            OTHItemList.SolarCrystalExquisite.get(1) };
        OrePrefixes[] prefixes = { OrePrefixes.gemChipped, OrePrefixes.gemFlawed, OrePrefixes.gem,
            OrePrefixes.gemFlawless, OrePrefixes.gemExquisite };
        for (int i = 0; i < gems.length; i++) {
            require(gems[i].isItemEqual(part(prefixes[i], OTHMaterials.SolarCoreCrystal)), "GT grade " + i);
        }
        Set<GTRecipe> expected = new HashSet<>();
        FluidStack[] costs = { Materials.DTR.getFluid(1024), Materials.Protomatter.getFluid(1024),
            Materials.SpaceTime.getMolten(4096), Materials.PrimordialMatter.getFluid(4096) };
        int[] counts = { 16, 16, 8, 4 };
        int[] ticks = { 200, 400, 600, 1200 };
        long[] eu = { TierEU.RECIPE_UIV, TierEU.RECIPE_UMV, TierEU.RECIPE_UMV, TierEU.RECIPE_UXV };
        for (int i = 0; i < costs.length; i++) {
            GTRecipe r = only(BartWorksRecipeMaps.electricImplosionCompressorRecipes, gems[i]);
            require(r.mInputs.length == 1 && r.mInputs[0].stackSize == 64
                && r.mOutputs.length == 1 && gems[i + 1].isItemEqual(r.mOutputs[0])
                && r.mOutputs[0].stackSize == counts[i] && r.getOutputChance(0) == 10000
                && r.mFluidInputs.length == 1 && r.mFluidInputs[0].isFluidEqual(costs[i])
                && r.mFluidInputs[0].amount == costs[i].amount && r.mDuration == ticks[i] && r.mEUt == eu[i],
                "Changed upgrade cost or output: " + prefixes[i]);
            expected.add(r);
        }
        ItemStack mote = OTHItemList.SolarCrystalMote.get(1);
        GTRecipe press = only(RecipeMaps.neutroniumCompressorRecipes, mote);
        require(press.mInputs.length == 2 && amount(press.mInputs, mote) == 16777216
            && amount(press.mInputs, SolarCoreLoader.motherRock(1)) == 0 && amount(press.mOutputs, gems[0]) == 1,
            "Mote cost or non-consumed mother rock");
        expected.add(press);
        GTRecipe sifter = only(
            RecipeMaps.sifterRecipes,
            part(OrePrefixes.crushedPurified, OTHMaterials.SolarCoreCrystal));
        int[] chances = { 100, 400, 1500, 2000, 4000, 5000 };
        require(sifter.mOutputs.length == chances.length, "Sifter output count");
        for (int i = 0; i < chances.length; i++) {
            ItemStack output = i == 5 ? OTHMaterials.SolarCoreCrystal.getDust(1) : gems[4 - i];
            require(output.isItemEqual(sifter.mOutputs[i]) && sifter.mOutputs[i].stackSize == 1
                && sifter.getOutputChance(i) == chances[i], "Sifter slot " + i);
        }
        expected.add(sifter);
        checkProducers(expected, gems, ore[2], rawCrystal);

        int matches = 0;
        ItemStack trigger = new ItemStack(ModBlocks.getBlock("Sc"));
        for (GTRecipe recipe : RecipeMaps.assemblerRecipes.getAllRecipes()) {
            if (!recipe.mEnabled || amount(recipe.mOutputs, trigger) != 1) continue;
            require(amount(recipe.mInputs, ore[0]) == 64 && amount(recipe.mInputs, ore[2]) == 64, "Sc assembler");
            matches++;
        }
        require(matches == 1, "Expected one Sc assembler recipe");
    }

    private static void checkProducers(Set<GTRecipe> expected, ItemStack[] gems, ItemStack ore, ItemStack raw) {
        int displays = 0;
        for (RecipeMap<?> map : new HashSet<RecipeMap<?>>(RecipeMap.ALL_RECIPE_MAPS.values())) {
            for (GTRecipe r : map.getAllRecipes()) {
                if (!r.mEnabled || r.mOutputs == null) continue;
                for (ItemStack out : r.mOutputs) {
                    if (!isGem(gems, out)) continue;
                    if (expected.remove(r)) break;
                    // TST stores both inputs in one alternative slot on its NEI-only page.
                    require("tst.common.recipe.OreProcessingVisualRecipeMap.name".equals(map.unlocalizedName)
                        && r instanceof GTRecipe.GTRecipe_WithAlt, "Unexpected grade producer: " + map.unlocalizedName);
                    ItemStack[][] alt = ((GTRecipe.GTRecipe_WithAlt) r).mOreDictAlt;
                    require(alt != null && alt.length == 1 && alt[0].length == 2 && amount(alt[0], ore) == 1
                        && amount(alt[0], raw) == 1 && r.mOutputs.length == 2 && amount(r.mOutputs, gems[0]) == 4
                        && amount(r.mOutputs, gems[1]) == 2, "TST ore processing alternatives");
                    displays++;
                    break;
                }
            }
        }
        require(expected.isEmpty(), "Missing expected grade producers");
        require(displays == (Loader.isModLoaded("TwistSpaceTechnology") ? 1 : 0), "TST display count");
        for (Object recipe : CraftingManager.getInstance().getRecipeList()) {
            if (recipe instanceof IRecipe && isGem(gems, ((IRecipe) recipe).getRecipeOutput())) {
                throw new AssertionError("Crafting shortcut: " + recipe);
            }
        }
    }

    private static boolean isGem(ItemStack[] gems, ItemStack stack) {
        if (stack == null || stack.getItem() == null) return false;
        for (ItemStack gem : gems) if (gem.isItemEqual(stack)) return true;
        return false;
    }

    private static GTRecipe only(RecipeMap<?> map, ItemStack input) {
        GTRecipe result = null;
        for (GTRecipe r : map.getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe || amount(r.mInputs, input) < 1) continue;
            require(result == null, "Duplicate recipe for " + input);
            result = r;
        }
        require(result != null, "Missing recipe for " + input);
        return result;
    }

    // A present zero-sized catalyst must be distinguishable from a missing slot.
    private static int amount(ItemStack[] stacks, ItemStack key) {
        if (stacks != null) {
            for (ItemStack stack : stacks) if (stack != null && key.isItemEqual(stack)) return stack.stackSize;
        }
        return -1;
    }

    private static void require(boolean pass, String message) {
        if (!pass) throw new AssertionError(message);
    }
}
