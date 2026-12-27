package com.newmaa.othtech.common.crops;

import java.awt.Color;

import net.minecraftforge.common.BiomeDictionary;

import com.newmaa.othtech.common.OTHItemList;

public class CropChives extends CropPattern {

    public CropChives() {
        super("chives", new Color(0x285A32), new Color(0x96C94B));

        this.addDrop(OTHItemList.Chives.get(1), 10000);
        this.addAlternateSeed(OTHItemList.Chives.get(1));
        this.addLikedBiomes(BiomeDictionary.Type.PLAINS, BiomeDictionary.Type.FOREST);
    }

    @Override
    public int getTier() {
        return 2;
    }

    @Override
    public int getGrowthDuration() {
        return 800;
    }
}
