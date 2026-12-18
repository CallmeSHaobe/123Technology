package com.newmaa.othtech.common.dimensions.solar;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.materials.OTHMaterials;

import bwcrossmod.galacticgreg.VoidMinerUtility;
import gregtech.GTMod;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.IOreMaterial;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;
import gregtech.common.GTProxy.OreDropSystem;
import gtPlusPlus.core.item.base.ore.BaseItemRawOre;
import gtPlusPlus.core.material.Material;
import gtPlusPlus.core.material.MaterialsElements;

final class SolarOres {

    static Block fermium;

    private SolarOres() {}

    static void register() {
        // OreDictionary events also populate GT's UnificationOreAdapter. The existing world
        // blocks are the canonical items for silk touch, the drop map and void miner filters.
        GTOreDictUnificator.set(OrePrefixes.ore, OTHMaterials.Solaron, new ItemStack(SolarCoreLoader.SOLAR_ORE));
        GTOreDictUnificator
            .set(OrePrefixes.ore, OTHMaterials.SolarCoreCrystal, new ItemStack(SolarCoreLoader.CRYSTAL_ORE));

        fermium = SolarCoreLoader.register("fermium_ore", new BlockSolarOre());
        Material fm = MaterialsElements.getInstance().FERMIUM;
        // Do not call setHasOre(). GT++ would add this solar-only rock to the Deep Dark.
        GTOreDictUnificator.registerOre(OrePrefixes.ore, fm.getUnlocalizedName(), new ItemStack(fermium));
        fm.registerComponentForMaterial(OrePrefixes.ore, new ItemStack(fermium));
        ItemStack raw = GTOreDictUnificator.get(OrePrefixes.rawOre, fm.getUnlocalizedName(), 1);
        if (raw == null) new BaseItemRawOre(fm);
        else fm.registerComponentForMaterial(OrePrefixes.rawOre, raw);
    }

    /** Metadata zero is the original, naturally generated rock. Placing its item cannot reset fortune. */
    static final class BlockSolarOre extends SolarCoreBlockLoader.BlockSolarRock {

        @Override
        public int onBlockPlaced(World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ,
            int meta) {
            return 1;
        }

        @Override
        public boolean canSilkHarvest(World world, EntityPlayer player, int x, int y, int z, int meta) {
            return true;
        }

        @Override
        protected ItemStack createStackedBlock(int meta) {
            return new ItemStack(this);
        }

        private ItemStack rawOre() {
            if (this == fermium) return MaterialsElements.getInstance().FERMIUM.getRawOre(1);
            Materials material = this == SolarCoreLoader.SOLAR_ORE ? OTHMaterials.Solaron
                : OTHMaterials.SolarCoreCrystal;
            return GTOreDictUnificator.get(OrePrefixes.rawOre, material, 1);
        }

        @Override
        public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
            EntityPlayer player = harvesters.get();
            OreDropSystem mode = GTMod.proxy.oreDropSystem;
            boolean silk = player != null && EnchantmentHelper.getSilkTouchModifier(player);
            ArrayList<ItemStack> drops = new ArrayList<>();
            ItemStack raw = !silk && (mode == OreDropSystem.Item || mode == OreDropSystem.FortuneItem) ? rawOre()
                : null;
            if (raw == null) {
                drops.add(createStackedBlock(meta));
                return drops;
            }
            int amount = 1;
            if (mode == OreDropSystem.FortuneItem && meta == 0 && fortune > 0 && GTUtility.isRealPlayer(player)) {
                amount = fortuneAmount(world.rand, fortune, this == fermium);
            }
            for (int i = 0; i < amount; i++) drops.add(raw.copy());
            return drops;
        }
    }

    // Mirror GTOreAdapter and GTPPOreAdapter respectively, including their different Fortune I rolls.
    static int fortuneAmount(Random random, int fortune, boolean gtpp) {
        if (fortune <= 0) return 1;
        int level = Math.min(3, fortune);
        return gtpp ? 1 + random.nextInt(level) : Math.max(1, random.nextInt(level + 2));
    }

    static void load() {
        // Only a main map: TST iterates both raw maps, while GT lazily merges extras into its main one.
        VoidMinerUtility.DropMap pool = new VoidMinerUtility.DropMap();
        deposits().forEach((material, weight) -> {
            if (material == OTHMaterials.Solaron) pool.addDrop(SolarCoreLoader.SOLAR_ORE, 0, weight);
            else if (material == OTHMaterials.SolarCoreCrystal) pool.addDrop(SolarCoreLoader.CRYSTAL_ORE, 0, weight);
            else if (material == MaterialsElements.getInstance().FERMIUM) pool.addDrop(fermium, 0, weight);
            else pool.addDrop(material, weight);
        });
        if (pool.getTotalWeight() != 10000) {
            OTHTechnology.LOG.warn(
                "Solar Core mining pool weight is {} instead of 10000. Check ore adapters and "
                    + "BartWorks voidMinerBlacklist.",
                pool.getTotalWeight());
        }
        VoidMinerUtility.dropMapsByDimName.put(SolarCoreLoader.DIMENSION_NAME, pool);
    }

    static void loadFermium() {
        Material fm = MaterialsElements.getInstance().FERMIUM;
        for (ItemStack input : new ItemStack[] { new ItemStack(fermium), fm.getRawOre(1) }) {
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
