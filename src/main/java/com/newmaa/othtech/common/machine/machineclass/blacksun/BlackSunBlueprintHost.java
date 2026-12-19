package com.newmaa.othtech.common.machine.machineclass.blacksun;

import java.util.function.ObjIntConsumer;

import net.minecraft.item.ItemStack;

/** Extra blueprint information consumed by BlockRenderer; not a machine superclass. */
public interface BlackSunBlueprintHost {

    int describeBlueprints(ObjIntConsumer<ItemStack> upgrade);

    ItemStack getPreviewSlotItem();
}
