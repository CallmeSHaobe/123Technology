package com.newmaa.othtech.common.blocks;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.ChunkDataEvent;

import codechicken.nei.api.API;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** FML remaps IDs, but cannot supply different metadata for multiple old IDs with damage zero. */
public final class LegacyMetaBlocks {

    // Older chunks may already carry the Antimonia-only marker.
    private static final String CONVERTED = "123technology:legacyMetaBlocks";
    private static final List<Block> LEGACY = new ArrayList<>();

    private LegacyMetaBlocks() {}

    public static void register(String name, Block target, int meta, String texture) {
        Block marker = new LegacyBlock(name, target, meta, texture);
        GameRegistry.registerBlock(marker, name);
        if (LEGACY.isEmpty()) MinecraftForge.EVENT_BUS.register(new LegacyMetaBlocks());
        LEGACY.add(marker);
    }

    public static void hideItems() {
        for (Block block : LEGACY) API.hideItem(new ItemStack(block));
    }

    private static final class LegacyBlock extends Block {

        final Block target;
        final int meta;

        LegacyBlock(String name, Block target, int meta, String texture) {
            super(target.getMaterial());
            this.target = target;
            this.meta = meta;
            setBlockName("legacy." + name);
            setBlockTextureName("123technology:" + texture);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void getSubBlocks(Item item, CreativeTabs tab, List list) {}
    }

    public static void convertStack(ItemStack stack) {
        if (!(stack.getItem() instanceof ItemBlock)) return;
        Block block = Block.getBlockFromItem(stack.getItem());
        if (block instanceof LegacyBlock old) {
            stack.func_150996_a(Item.getItemFromBlock(old.target));
            stack.setItemDamage(old.meta);
        }
    }

    @SubscribeEvent
    public void load(ChunkDataEvent.Load event) {
        if (event.getData()
            .getBoolean(CONVERTED)) return;
        // Use decoded storage so extended IDs work. No world updates or terrain regeneration.
        boolean changed = false;
        for (ExtendedBlockStorage section : event.getChunk()
            .getBlockStorageArray()) {
            if (section == null || section.isEmpty()) continue;
            for (int i = 0; i < 4096; i++) {
                int x = i & 15;
                int z = i >> 4 & 15;
                int y = i >> 8;
                if (section.getBlockByExtId(x, y, z) instanceof LegacyBlock old) {
                    section.func_150818_a(x, y, z, old.target);
                    section.setExtBlockMetadata(x, y, z, old.meta);
                    changed = true;
                }
            }
        }
        if (changed) event.getChunk()
            .setChunkModified();
    }

    @SubscribeEvent
    public void save(ChunkDataEvent.Save event) {
        event.getData()
            .setBoolean(CONVERTED, true);
    }
}
