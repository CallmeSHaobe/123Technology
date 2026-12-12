package com.newmaa.othtech.common;

import com.newmaa.othtech.common.blocks.BlockModelAsuka;
import com.newmaa.othtech.common.blocks.BlockModelAyanami;
import com.newmaa.othtech.common.blocks.misc.BlockModelTallHat;

public class ItemAndBlockHandler implements Runnable {

    public static final ItemAndBlockHandler INSTANCE = new ItemAndBlockHandler();
    public static BlockModelAyanami MODEL_AYANAMI = new BlockModelAyanami().register();
    public static BlockModelAsuka MODEL_ASUKA = new BlockModelAsuka().register();

    public static BlockModelTallHat TALL_HAT = new BlockModelTallHat().register();

    @Override
    public void run() {

    }
}
