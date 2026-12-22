package com.newmaa.othtech.common.dimensions.solar;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.util.data.ImmutableBlockMeta;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.materials.OTHMaterials;
import com.newmaa.othtech.common.materials.SolarMaterials;

import bwcrossmod.galacticgreg.VoidMinerUtility;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.StoneType;
import gregtech.api.interfaces.IOreMaterial;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.common.ores.GTOreAdapter;
import gregtech.common.ores.GTPPOreAdapter;
import gregtech.common.ores.OreInfo;
import gtPlusPlus.core.block.base.BasicBlock.BlockTypes;
import gtPlusPlus.core.block.base.BlockBaseOre;
import gtPlusPlus.core.item.base.ore.BaseItemRawOre;
import gtPlusPlus.core.material.Material;
import gtPlusPlus.core.material.MaterialsElements;

/** GT keeps the natural flag in the world metadata. Recipes and miner filters always use the inventory form. */
public final class SolarOres {

    public static final int NATURAL_FERMIUM = 1;
    private static Ore solaron, crystal, fermium;

    private SolarOres() {}

    static void register() {
        Material fm = MaterialsElements.getInstance().FERMIUM;
        // GT++ already provides the metal, plasma and dust. Only supply its missing ore components.
        if (!fm.hasOre()) {
            Block ore = new BlockBaseOre(fm, BlockTypes.ORE);
            fm.registerComponentForMaterial(OrePrefixes.ore, new ItemStack(ore));
            fm.setHasOre();
        }
        ItemStack raw = GTOreDictUnificator.get(OrePrefixes.rawOre, fm.getUnlocalizedName(), 1);
        if (raw == null) new BaseItemRawOre(fm);
        else fm.registerComponentForMaterial(OrePrefixes.rawOre, raw);

        solaron = new Ore(OTHMaterials.Solaron);
        crystal = new Ore(OTHMaterials.SolarCoreCrystal);
        fermium = new Ore(fm);
    }

    public static boolean isExclusive(IOreMaterial material) {
        return material != null && (material instanceof Material && material == MaterialsElements.getInstance().FERMIUM
            || SolarMaterials.isSolar(material.getGTMaterial()));
    }

    /** Filter by the actual registered form, including GT++ items whose registry domain depends on load order. */
    public static boolean isExclusiveDrop(Item item, int meta) {
        if (item == null || fermium == null) return false;
        Block block = Block.getBlockFromItem(item);
        if (isSolaron(block, meta) || isCrystal(block, meta) || isFermium(block, meta)) return true;
        for (ItemStack form : MiningForms.RAW_AND_DUST) {
            if (form != null && form.getItem() == item && form.getItemDamage() == meta) return true;
        }
        return false;
    }

    // Item forms are available after init. Never blacklist a whole GT meta-item.
    private static final class MiningForms {

        private static final Material FERMIUM = MaterialsElements.getInstance().FERMIUM;
        private static final ItemStack[] RAW_AND_DUST = {
            GTOreDictUnificator.get(OrePrefixes.rawOre, OTHMaterials.Solaron, 1),
            GTOreDictUnificator.get(OrePrefixes.rawOre, OTHMaterials.SolarCoreCrystal, 1), FERMIUM.getRawOre(1),
            OTHMaterials.Solaron.getDust(1), OTHMaterials.SolarCoreCrystal.getDust(1),
            // GT++ registers both dust fractions as standalone items in the fishing pool.
            FERMIUM.getDust(1), FERMIUM.getSmallDust(1), FERMIUM.getTinyDust(1) };
    }

    public static boolean isSolaron(Block block, int meta) {
        return solaron != null && solaron.matches(block, meta);
    }

    public static boolean isCrystal(Block block, int meta) {
        return crystal != null && crystal.matches(block, meta);
    }

    public static boolean isFermium(Block block, int meta) {
        return fermium != null && fermium.matches(block, meta);
    }

    public static ItemStack solaron(int count) {
        return solaron.stack(count);
    }

    public static ItemStack crystal(int count) {
        return crystal.stack(count);
    }

    public static ItemStack fermium(int count) {
        return fermium.stack(count);
    }

    static ImmutableBlockMeta natural(IOreMaterial material) {
        if (material == OTHMaterials.Solaron) return solaron.natural;
        if (material == OTHMaterials.SolarCoreCrystal) return crystal.natural;
        if (material == MaterialsElements.getInstance().FERMIUM) return fermium.natural;
        throw new IllegalArgumentException("Unknown solar ore: " + material);
    }

    public static boolean setNatural(World world, int x, int y, int z, ItemStack stack) {
        Block block = Block.getBlockFromItem(stack.getItem());
        int meta = stack.getItemDamage();
        Ore ore = isSolaron(block, meta) ? solaron
            : isCrystal(block, meta) ? crystal : isFermium(block, meta) ? fermium : null;
        if (ore == null) throw new IllegalArgumentException("Unknown solar ore on landing: " + stack);
        return world.setBlock(x, y, z, block, ore.natural.getBlockMeta(), 2);
    }

    private static final class Ore {

        final ImmutableBlockMeta natural;
        final ImmutableBlockMeta placed;

        Ore(IOreMaterial material) {
            try (OreInfo<IOreMaterial> info = OreInfo.getNewInfo()) {
                info.material = material;
                info.stoneType = StoneType.Stone;
                boolean gt = material instanceof Materials;
                placed = Objects.requireNonNull(
                    gt ? GTOreAdapter.INSTANCE.getBlock(info) : GTPPOreAdapter.INSTANCE.getBlock(info),
                    "Missing solar ore: " + material);
                info.isNatural = true;
                natural = Objects.requireNonNull(
                    gt ? GTOreAdapter.INSTANCE.getBlock(info) : GTPPOreAdapter.INSTANCE.getBlock(info),
                    "Missing natural solar ore: " + material);
                if (placed.getBlock() != natural.getBlock() || placed.getBlockMeta() == natural.getBlockMeta()) {
                    throw new IllegalStateException("Natural and placed solar ore must be distinct: " + material);
                }
            }
        }

        boolean matches(Block block, int meta) {
            return placed.getBlock() == block && (meta == placed.getBlockMeta() || meta == natural.getBlockMeta());
        }

        ItemStack stack(int count) {
            return new ItemStack(placed.getBlock(), count, placed.getBlockMeta());
        }
    }

    static void load() {
        // Replace the automatically derived vein weights once, before GT caches the merged sampling distribution.
        VoidMinerUtility.DropMap pool = new VoidMinerUtility.DropMap();
        // Identify this main map before its first addDrop. Extras and other dimensions stay filtered.
        VoidMinerUtility.dropMapsByDimName.put(SolarCoreLoader.DIMENSION_NAME, pool);
        deposits().forEach((material, weight) -> pool.addDrop(material, weight));
        if (pool.getTotalWeight() != 10000) {
            OTHTechnology.LOG.warn(
                "Solar Core mining pool weight is {} instead of 10000. Check ore adapters and "
                    + "BartWorks voidMinerBlacklist.",
                pool.getTotalWeight());
        }
    }

    static void loadFermium() {
        Material fm = MaterialsElements.getInstance().FERMIUM;
        for (ItemStack input : new ItemStack[] { fermium(1), fm.getRawOre(1) }) {
            ItemStack dust = fm.getDust(2);
            if (input == null || input.getItem() == null || dust == null || dust.getItem() == null) {
                OTHTechnology.LOG.warn("Missing solar fermium ore or dust for maceration: {}", input);
                continue;
            }
            GTValues.RA.stdBuilder()
                .itemInputs(input)
                .itemOutputs(dust)
                .duration(400)
                .eut(2)
                .addTo(RecipeMaps.maceratorRecipes);
        }
    }

    // TecTech builds its recipes before SolarCoreLoader.loadComplete populates the void miner.
    static Map<IOreMaterial, Integer> deposits() {
        Map<IOreMaterial, Integer> pool = new LinkedHashMap<>();
        add(pool, 867, Materials.TengamRaw, Materials.Neutronium);
        add(pool, 667, OTHMaterials.Solaron);
        add(pool, 600, Materials.CosmicNeutronium, Materials.BlackPlutonium);
        add(pool, 333, Materials.Europium, Materials.Americium);
        add(pool, 267, MaterialsElements.getInstance().FERMIUM);
        add(pool, 200, Materials.Tungsten, Materials.Iridium);
        add(pool, 33, Materials.InfinityCatalyst, Materials.DraconiumAwakened);
        add(pool, 1, OTHMaterials.SolarCoreCrystal);
        add(pool, 1001, Materials.Iron);
        add(pool, 800, Materials.Carbon);
        add(pool, 700, Materials.Silicon);
        add(pool, 500, Materials.Sulfur);
        add(pool, 400, Materials.Nickel);
        add(pool, 300, Materials.Aluminium);
        add(
            pool,
            150,
            Materials.Copper,
            Materials.Titanium,
            Materials.Chrome,
            Materials.Manganese,
            Materials.Tin,
            Materials.Lead);
        add(
            pool,
            60,
            Materials.Molybdenum,
            Materials.Vanadium,
            Materials.Antimony,
            Materials.Bismuth,
            Materials.Arsenic);
        add(pool, 20, Materials.Silver, Materials.Gold, Materials.Platinum);
        add(pool, 10, Materials.Beryllium, Materials.Niobium, Materials.Palladium);
        add(pool, 4, Materials.Yttrium, Materials.Osmium);
        return pool;
    }

    private static void add(Map<IOreMaterial, Integer> pool, int weight, IOreMaterial... ores) {
        for (IOreMaterial ore : ores) pool.put(ore, weight);
    }
}
