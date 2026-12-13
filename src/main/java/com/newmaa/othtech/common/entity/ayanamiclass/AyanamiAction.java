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
    EXAMINE_ITEM("examine_item"),
    DOWNED("downed"),
    RISE("rise"),
    HUG_KNEES("hug_knees"),
    HANDS_BEHIND_BACK("hands_behind_back"),
    LOOK_AT_PALM("look_at_palm"),
    TURN_TO_SOUND("turn_to_sound");

    public static final int QUIET_TICKS = 100;

    public boolean isQuiet() {
        return this == HUG_KNEES || this == HANDS_BEHIND_BACK || this == LOOK_AT_PALM || this == TURN_TO_SOUND;
    }

    /** Explicit model allowlist. Saved presets and one-shot story events are not commands. */
    public int dialogueTicks() {
        switch (this) {
            case NOD:
                return 37;
            case LOOK_AROUND:
                return 100;
            case WAVE:
                return 62;
            case HUG_KNEES:
            case HANDS_BEHIND_BACK:
            case LOOK_AT_PALM:
            case TURN_TO_SOUND:
                return QUIET_TICKS;
            default:
                return 0;
        }
    }

    public boolean isRecovery() {
        return this == DOWNED || this == RISE;
    }

    private static final AyanamiAction[] PRESETS = { STANDING, NOD, LOOK_AROUND, WAVE, HUG_KNEES, HANDS_BEHIND_BACK,
        LOOK_AT_PALM, TURN_TO_SOUND };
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
            case DOWNED:
            case RISE:
                return true;
            default:
                return false;
        }
    }

    public AyanamiAction next() {
        for (int i = 0; i < PRESETS.length; i++) {
            if (PRESETS[i] == this) return PRESETS[(i + 1) % PRESETS.length];
        }
        return STANDING;
    }

    public static AyanamiAction fromId(String id) {
        for (AyanamiAction action : PRESETS) {
            if (action.id.equals(id)) return action;
        }
        return STANDING;
    }
}
