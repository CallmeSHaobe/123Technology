package com.newmaa.othtech.common.entity.ayanamiclass;

/** Stable names shared by saved block state, localization and animation assets. */
public enum AyanamiAction {

    STANDING("standing"),
    NOD("nod"),
    LOOK_AROUND("look_around"),
    WAVE("wave"),
    AWAKENING("awakening"),
    STRIKE("strike"),
    THRUST("thrust"),
    INSPECT_MACHINE("inspect_machine"),
    EXAMINE_ITEM("examine_item");

    private static final AyanamiAction[] PRESETS = { STANDING, NOD, LOOK_AROUND, WAVE };
    private final String id;

    AyanamiAction(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public boolean isOneShot() {
        switch (this) {
            case AWAKENING:
            case STRIKE:
            case THRUST:
            case INSPECT_MACHINE:
            case EXAMINE_ITEM:
                return true;
            default:
                return false;
        }
    }

    public AyanamiAction next() {
        return PRESETS[(ordinal() + 1) % PRESETS.length];
    }

    public static AyanamiAction fromId(String id) {
        for (AyanamiAction action : PRESETS) {
            if (action.id.equals(id)) return action;
        }
        return STANDING;
    }
}
