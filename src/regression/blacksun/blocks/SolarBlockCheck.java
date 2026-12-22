package com.newmaa.othtech.common.dimensions.corona;

import java.io.InputStreamReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.storage.MapStorage;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.gson.Gson;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.dimensions.corona.CoronaSavedData.Door;
import com.newmaa.othtech.common.dimensions.corona.CoronaSavedData.Site;
import com.newmaa.othtech.common.dimensions.solar.EntitySolarWisp;
import com.newmaa.othtech.common.dimensions.solar.SolarCoreBlockLoader;
import com.newmaa.othtech.common.dimensions.solar.SolarCoreLoader;
import com.newmaa.othtech.common.dimensions.solar.SolarIslandCheck;
import com.newmaa.othtech.common.materials.OTHMaterials;

import cpw.mods.fml.common.registry.FMLControlledNamespacedRegistry;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;

/**
 * Run in a separate JVM with main classes and their compile classpath, without launching the game.
 * Simulates a three-block column, isolated FML registries and test stacks for the GT material forms.
 */
public final class SolarBlockCheck {

    private static final String[] ROCK = { "rock", "hot_rock", "bricks", "mother_rock" };
    private static final String[] FLORA = { "corona_bloom", "luminous_moss", "marrow_vine", "magnetic_branch",
        "core_lotus" };
    private static final String[] GATES = { "gate", "active", "active", "return_gate", "relay" };

    private SolarBlockCheck() {}

    private static void check(Object expected, Object result) {
        if (!Objects.equals(expected, result)) throw new AssertionError(expected + " != " + result);
    }

    public static void main(String[] args) throws Exception {
        String solar = SolarCoreBlockLoader.class.getName() + "$BlockSolar";
        SolarCoreLoader.ROCK = register(solar + "Rock", "solarworld_rock", 3001, false);
        SolarCoreLoader.FLORA = register(solar + "Flora", "solarworld_flora", 3002, false);
        CoronaLoader.GATE = register("com.newmaa.othtech.common.dimensions.corona.BlockCorona", "corona_gate", 3003, true);
        Grid grid = new Grid();
        variants(grid, SolarCoreLoader.ROCK, ROCK);
        variants(grid, SolarCoreLoader.FLORA, FLORA);
        check(3, SolarCoreLoader.motherRock(0).getItemDamage());
        check(0, SolarCoreLoader.motherRock(0).stackSize);
        plants(grid);
        gates(grid);
        habitat(grid);
        recovery(grid);
        drops(grid);
        model();
        SolarIslandCheck.run();
        System.out.println("PASS rock, flora, gates, icons, NBT, placement, supports, drops, picks, core recovery,"
            + " crystal habitat, 216 model faces and 4096 natural cluster rolls");
    }

    private static Block register(String type, String name, int id, boolean gate) throws Exception {
        Constructor<?> ctor = Class.forName(type).getDeclaredConstructor();
        ctor.setAccessible(true);
        Block block = (Block) ctor.newInstance();
        ItemBlock item = gate ? new CoronaLoader.ItemBlockCorona(block)
            : new SolarCoreBlockLoader.ItemBlockSolarVariant(block);
        // FML's public registration entry point requires a running mod container.
        Method add = FMLControlledNamespacedRegistry.class
            .getDeclaredMethod("add", int.class, String.class, Object.class, BitSet.class);
        add.setAccessible(true);
        String key = "123technology:" + name;
        add.invoke(Block.blockRegistry, id, key, block, new BitSet());
        add.invoke(Item.itemRegistry, id, key, item, new BitSet());
        block.registerBlockIcons(icon -> new TextureAtlasSprite(icon) {});
        return block;
    }

    private static void place(Grid grid, ItemStack stack, int expectedMeta) {
        ItemBlock item = (ItemBlock) stack.getItem();
        ItemStack restored = ItemStack.loadItemStackFromNBT(stack.writeToNBT(new NBTTagCompound()));
        check(item, restored.getItem());
        check(stack.getItemDamage(), restored.getItemDamage());
        Block block = Block.getBlockFromItem(item);
        int meta = block.onBlockPlaced(grid, 0, 1, 0, 1, 0, 0, 0, item.getMetadata(restored.getItemDamage()));
        check(true, item.placeBlockAt(restored, null, grid, 0, 1, 0, 1, 0, 0, 0, meta));
        grid.reloadMetadata();
        check(block, grid.getBlock(0, 1, 0));
        check(expectedMeta, grid.getBlockMetadata(0, 1, 0));
    }

    private static void variants(Grid grid, Block block, String[] names) throws Exception {
        Item item = Item.getItemFromBlock(block);
        List<ItemStack> shown = new ArrayList<>();
        block.getSubBlocks(item, null, shown);
        check(names.length, shown.size());
        Method silk = Block.class.getDeclaredMethod("createStackedBlock", int.class);
        silk.setAccessible(true);
        check(false, block.getTickRandomly());
        for (int i = 0; i < names.length; i++) {
            ItemStack stack = shown.get(i);
            check(i, stack.getItemDamage());
            check("tile.oth.solarworld." + names[i], stack.getUnlocalizedName());
            place(grid, stack, i);
            check(i, block.getPickBlock(null, grid, 0, 1, 0, null).getItemDamage());
            check("123technology:solarworld/" + names[i], block.getIcon(grid, 0, 1, 0, 1).getIconName());
            check(block.getIcon(1, i), stack.getIconIndex());
            List<ItemStack> drops = block.getDrops(grid, 0, 1, 0, i, 3);
            check(1, drops.size());
            check(item, drops.get(0).getItem());
            place(grid, drops.get(0), names == ROCK && i == 3 ? 0 : i);
            if (names == ROCK) {
                check(true, block.canSilkHarvest(grid, null, 0, 1, 0, i));
                place(grid, (ItemStack) silk.invoke(block, i), i);
            }
        }
        check(0, item.getMetadata(15));
    }

    private static void plants(Grid grid) {
        Block flora = SolarCoreLoader.FLORA;
        for (int i = 0; i < FLORA.length; i++) {
            ItemStack stack = new ItemStack(flora, 1, i);
            grid.setBlock(0, 1, 0, flora, i, 0);
            flora.setBlockBoundsBasedOnState(grid, 0, 1, 0);
            check(i == 1 ? 0.3F : 1F, (float) flora.getBlockBoundsMaxY());
            grid.setBlock(0, 0, 0, SolarCoreLoader.ROCK, 0, 0);
            grid.setBlock(0, 2, 0, null, 0, 0);
            check(i != 2, flora.canReplace(grid, 0, 1, 0, 1, stack));
            grid.setBlock(0, 0, 0, null, 0, 0);
            grid.setBlock(0, 2, 0, SolarCoreLoader.ROCK, 0, 0);
            check(i == 2, flora.canReplace(grid, 0, 1, 0, 0, stack));
            grid.setBlock(0, 2, 0, flora, 2, 0);
            check(i == 2, flora.canReplace(grid, 0, 1, 0, 0, stack));
            grid.setBlock(0, 2, 0, flora, 0, 0);
            check(false, flora.canReplace(grid, 0, 1, 0, 0, stack));
        }
    }

    private static void gates(Grid grid) {
        Block gate = CoronaLoader.GATE;
        Item item = Item.getItemFromBlock(gate);
        List<ItemStack> shown = new ArrayList<>();
        gate.getSubBlocks(item, null, shown);
        check(2, shown.size());
        check(0, shown.get(0).getItemDamage());
        check(2, shown.get(1).getItemDamage());
        for (int i = 0; i < GATES.length; i++) {
            int placed = i == 2 ? 2 : 0;
            ItemStack stack = new ItemStack(gate, 1, i);
            place(grid, stack, placed);
            check(gate.getIcon(1, placed), stack.getIconIndex());
            if (i == 2) check("tile.oth.corona.creative_gate", stack.getUnlocalizedName());
            grid.setBlock(0, 1, 0, gate, i, 0);
            grid.reloadMetadata();
            check("123technology:corona/" + GATES[i], gate.getIcon(grid, 0, 1, 0, 1).getIconName());
            check(i == 3 ? -1F : 4F, gate.getBlockHardness(grid, 0, 1, 0));
            check(false, gate.canSilkHarvest(grid, null, 0, 1, 0, i));
            ItemStack pick = gate.getPickBlock(null, grid, 0, 1, 0, null);
            if (i >= 3) check(null, pick);
            else check(placed, pick.getItemDamage());
            if (i == 3) check(false, gate.removedByPlayer(grid, null, 0, 1, 0, true));
            List<ItemStack> drops = gate.getDrops(grid, 0, 1, 0, i, 3);
            check(i < 2 ? 1 : 0, drops.size());
            if (i < 2) place(grid, drops.get(0), 0);
        }
    }

    private static void habitat(Grid grid) throws Exception {
        Constructor<?> ctor = Class.forName(SolarCoreBlockLoader.class.getName() + "$BlockSolarCrystal")
            .getDeclaredConstructor();
        ctor.setAccessible(true);
        SolarCoreLoader.LARGE_CLUSTER = (Block) ctor.newInstance();
        Method near = EntitySolarWisp.class.getDeclaredMethod("nearCrystal", World.class, int.class, int.class, int.class);
        near.setAccessible(true);
        grid.setBlock(0, 0, 0, null, 0, 0);
        grid.setBlock(0, 2, 0, null, 0, 0);
        for (int meta = 0; meta < 4; meta++) {
            grid.setBlock(0, 1, 0, SolarCoreLoader.ROCK, meta, 0);
            check(meta == 3, near.invoke(null, grid, 0, 1, 0));
        }
        grid.isRemote = false;
        for (int i = 0; i < 1000; i++) SolarCoreLoader.ROCK.updateTick(grid, 0, 1, 0, grid.rand);
        check(null, grid.getBlock(0, 0, 0));
        check(null, grid.getBlock(0, 2, 0));
        check(3, grid.getBlockMetadata(0, 1, 0));
        grid.setBlock(0, 1, 0, SolarCoreLoader.LARGE_CLUSTER, 0, 0);
        check(true, near.invoke(null, grid, 0, 1, 0));
        check(false, SolarCoreLoader.LARGE_CLUSTER.canSilkHarvest(grid, null, 0, 1, 0, 0));
    }

    @SuppressWarnings("unchecked")
    private static void drops(Grid grid) throws Exception {
        // Give the three grades and dust distinct test stacks in this isolated registry.
        OTHItemList.SolarCrystal.set(new ItemStack(SolarCoreLoader.ROCK, 1, 0));
        OTHItemList.SolarCrystalFlawless.set(new ItemStack(SolarCoreLoader.ROCK, 1, 1));
        OTHItemList.SolarCrystalExquisite.set(new ItemStack(SolarCoreLoader.ROCK, 1, 2));
        OTHMaterials.SolarCoreCrystal = Materials.Iron;
        // Only the dust lookup is needed. Full ore registration would bootstrap the Forge mod loader.
        Field map = GTOreDictUnificator.class.getDeclaredField("sName2StackMap");
        map.setAccessible(true);
        ((Map<String, ItemStack>) map.get(null)).put(OrePrefixes.dust.get(Materials.Iron).toString(),
            new ItemStack(SolarCoreLoader.ROCK, 1, 3));
        grid.rand.setSeed(97);
        Random rng = new Random(97);
        for (int test = 0; test < 4096; test++) {
            List<ItemStack> actual = SolarCoreLoader.LARGE_CLUSTER.getDrops(grid, 0, 1, 0, 0, test % 5);
            int[] expected = { 8 + rng.nextInt(9), rng.nextBoolean() ? 1 + rng.nextInt(2) : 0,
                rng.nextInt(20) == 0 ? 1 : 0, 4 + rng.nextInt(5) };
            for (ItemStack stack : actual) {
                int grade = stack.getItemDamage();
                check(expected[grade], stack.stackSize);
                expected[grade] = 0;
            }
            for (int remaining : expected) check(0, remaining);
        }
    }

    private static void model() throws Exception {
        String path = "/assets/123technology/models/solar_crystals.json";
        try (InputStreamReader reader = new InputStreamReader(
            Objects.requireNonNull(SolarBlockCheck.class.getResourceAsStream(path), path), StandardCharsets.UTF_8)) {
            float[][] faces = new Gson().fromJson(reader, float[][].class);
            check(216, faces.length);
            for (float[] face : faces) {
                check(23, face.length);
                for (int i = 3; i < 23; i += 5) {
                    check(true, Math.abs(face[i]) <= .411 && Math.abs(face[i + 2]) <= .411);
                    check(true, face[i + 1] >= -.5 && face[i + 1] <= .461);
                    check(true, face[i + 3] >= 0 && face[i + 3] <= 16 && face[i + 4] >= 0 && face[i + 4] <= 16);
                }
            }
        }
    }

    private static void recovery(Grid grid) {
        grid.isRemote = false;
        CoronaLoader.CORE = new Item();
        Block gate = CoronaLoader.GATE;
        Site site = new Site(new CoronaSites.Plan(8192, 8192));
        CoronaSavedData ledger = CoronaSavedData.get(grid);
        Door door = Door.at(grid, 0, 1, 0);
        site.door = door;
        site.linked = true;
        site.start = 42;
        ledger.sites.put(site.plan.id(), site);
        ledger.doors.put(door, site);
        // A vetoed drop is recoverable exactly once, including across a save/reload.
        gate.breakBlock(grid, 0, 1, 0, gate, 1);
        check(false, site.linked);
        check(true, site.recoverableDoor);
        check(null, grid.core);
        NBTTagCompound save = new NBTTagCompound();
        ledger.writeToNBT(save);
        ledger.readFromNBT(save);
        site = ledger.doors.get(door);
        grid.setBlock(0, 1, 0, gate, 2, 0);
        gate.onBlockAdded(grid, 0, 1, 0);
        check(false, site.linked);
        grid.setBlock(0, 1, 0, gate, 0, 0);
        gate.onBlockAdded(grid, 0, 1, 0);
        check(true, site.linked);
        check(false, site.recoverableDoor);
        check(1, grid.getBlockMetadata(0, 1, 0));
        grid.allowDrop = true;
        gate.breakBlock(grid, 0, 1, 0, gate, 1);
        check(false, site.linked);
        check(false, site.recoverableDoor);
        check(null, ledger.doors.get(door));
        check(CoronaLoader.CORE, grid.core.getItem());
        check(site.plan.id(), grid.core.getTagCompound().getLong("Institute"));
        check(site.start, grid.core.getTagCompound().getLong("Started"));
        grid.core = null;
        gate.breakBlock(grid, 0, 1, 0, gate, 1);
        check(null, grid.core);
    }

    private static final class Grid extends World {
        private final Block[] blocks = new Block[3];
        private NibbleArray metadata = new NibbleArray(4096, 4);

        private ItemStack core;
        private boolean allowDrop;

        Grid() {
            super(null, "solar block check", new WorldProviderSurface(),
                new WorldSettings(0L, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new net.minecraft.profiler.Profiler());
            mapStorage = new MapStorage(null);
            isRemote = true;
        }

        void reloadMetadata() {
            metadata = new NibbleArray(metadata.data.clone(), 4);
        }

        @Override
        public boolean blockExists(int x, int y, int z) {
            return x == 0 && z == 0;
        }

        @Override
        public boolean spawnEntityInWorld(Entity entity) {
            if (!allowDrop) return false;
            check(null, core);
            core = ((EntityItem) entity).getEntityItem();
            return true;
        }

        @Override
        public boolean setBlockMetadataWithNotify(int x, int y, int z, int meta, int flags) {
            metadata.set(x, y, z, meta);
            return true;
        }

        @Override
        public int getBlockMetadata(int x, int y, int z) {
            return y >= 0 && y < blocks.length ? metadata.get(x, y, z) : 0;
        }

        @Override
        public Block getBlock(int x, int y, int z) {
            return y >= 0 && y < blocks.length ? blocks[y] : null;
        }

        @Override
        public boolean isSideSolid(int x, int y, int z, ForgeDirection side) {
            return blocks[y] == SolarCoreLoader.ROCK;
        }

        @Override
        public boolean setBlock(int x, int y, int z, Block block, int meta, int flags) {
            blocks[y] = block;
            metadata.set(x, y, z, meta);
            return true;
        }

        @Override
        protected net.minecraft.world.chunk.IChunkProvider createChunkProvider() {
            return null;
        }

        @Override
        protected int func_152379_p() {
            return 0;
        }

        @Override
        public net.minecraft.entity.Entity getEntityByID(int id) {
            return null;
        }
    }
}
