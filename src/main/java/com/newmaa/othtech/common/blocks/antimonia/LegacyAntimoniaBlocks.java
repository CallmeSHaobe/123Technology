package com.newmaa.othtech.common.blocks.antimonia;

import static com.newmaa.othtech.common.blocks.antimonia.AntimoniaBlocks.*;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.event.world.ChunkDataEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** FML remaps IDs, but cannot supply different metadata for multiple old IDs with damage zero. */
public final class LegacyAntimoniaBlocks {

    public static final String CONVERTED = "123technology:antimoniaMeta";

    LegacyAntimoniaBlocks() {
        GameRegistry.registerBlock(new LegacyBlock(GRASS), "antimoniaGrassBlock");
        GameRegistry.registerBlock(new LegacyBlock(DIRT), "antimoniaDirtBlock");
        GameRegistry.registerBlock(new LegacyBlock(SAND), "antimoniaSandBlock");
    }

    public static final class LegacyBlock extends Block {

        final byte meta;

        public LegacyBlock(byte meta) {
            super(Material.rock);
            this.meta = meta;
            setBlockName("legacyAntimonia" + meta);
            setBlockTextureName("123technology:antimonia/blockAntistone");
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void getSubBlocks(Item item, CreativeTabs tab, List list) {}
    }

    public static void convertStack(ItemStack stack) {
        if (!(stack.getItem() instanceof ItemBlock)) return;
        Block block = Block.getBlockFromItem(stack.getItem());
        if (block instanceof LegacyBlock) {
            stack.func_150996_a(Item.getItemFromBlock(blockAntimonias));
            stack.setItemDamage(((LegacyBlock) block).meta);
        }
    }

    @SubscribeEvent
    public void load(ChunkDataEvent.Load event) {
        if (event.getData()
            .getBoolean(CONVERTED)) return;
        // Use decoded storage so extended IDs work. No world updates or terrain regeneration.
        for (ExtendedBlockStorage section : event.getChunk()
            .getBlockStorageArray()) {
            if (section == null || section.isEmpty()) continue;
            for (int i = 0; i < 4096; i++) {
                int x = i & 15;
                int z = i >> 4 & 15;
                int y = i >> 8;
                Block old = section.getBlockByExtId(x, y, z);
                if (old instanceof LegacyBlock) {
                    section.func_150818_a(x, y, z, blockAntimonias);
                    section.setExtBlockMetadata(x, y, z, ((LegacyBlock) old).meta);
                }
            }
        }
    }

    @SubscribeEvent
    public void save(ChunkDataEvent.Save event) {
        event.getData()
            .setBoolean(CONVERTED, true);
    }
}
