package com.newmaa.othtech.common.machine.machineclass.microcosm;

import net.minecraft.nbt.NBTTagCompound;

/** The controller remembers the style even while all eight displays are disabled. */
public enum MicrocosmRenderMode {

    NATIVE(0, true, false),
    CABINET(1, true, true),
    OFF_NATIVE(2, false, false),
    OFF_CABINET(3, false, true);

    public final int id;
    public final boolean enabled, custom;

    MicrocosmRenderMode(int id, boolean enabled, boolean custom) {
        this.id = id;
        this.enabled = enabled;
        this.custom = custom;
    }

    public MicrocosmRenderMode togglePower() {
        if (enabled) return custom ? OFF_CABINET : OFF_NATIVE;
        return custom ? CABINET : NATIVE;
    }

    public MicrocosmRenderMode toggleStyle() {
        if (enabled) return custom ? NATIVE : CABINET;
        return custom ? OFF_NATIVE : OFF_CABINET;
    }

    public void save(NBTTagCompound tag) {
        tag.setInteger("mccRenderMode", id);
    }

    public static MicrocosmRenderMode fromId(int id) {
        return switch (id) {
            case 1 -> CABINET;
            case 2 -> OFF_NATIVE;
            case 3 -> OFF_CABINET;
            default -> NATIVE;
        };
    }

    public static MicrocosmRenderMode load(NBTTagCompound tag) {
        if (tag.hasKey("mccRenderMode")) return fromId(tag.getInteger("mccRenderMode"));
        // V5 stored one setting per column. Use cabinet 01 as the initial controller setting.
        int legacy = tag.getCompoundTag("mccColumn0")
            .getInteger("renderMode");
        return legacy < 3 ? fromId(legacy) : NATIVE;
    }
}
