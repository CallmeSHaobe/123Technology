package com.newmaa.othtech.common.blocks.antimonia;

import com.newmaa.othtech.common.blocks.LegacyMetaBlocks;

import cpw.mods.fml.common.registry.GameRegistry;

public final class AntimoniaBlocks {

    // Saved metadata. Old stone can be remapped directly because its damage was already zero.
    public static final byte STONE = 0;
    public static final byte GRASS = 1;
    public static final byte DIRT = 2;
    public static final byte SAND = 3;
    public static BlockAntimonias blockAntimonias;

    private AntimoniaBlocks() {}

    public static void initialize() {
        blockAntimonias = new BlockAntimonias();
        GameRegistry.registerBlock(blockAntimonias, BlockAntimonias.Item.class, "blockAntimonias");
        LegacyMetaBlocks.register("antimoniaGrassBlock", blockAntimonias, GRASS, "antimonia/blockAntistone");
        LegacyMetaBlocks.register("antimoniaDirtBlock", blockAntimonias, DIRT, "antimonia/blockAntistone");
        LegacyMetaBlocks.register("antimoniaSandBlock", blockAntimonias, SAND, "antimonia/blockAntistone");
    }
}
