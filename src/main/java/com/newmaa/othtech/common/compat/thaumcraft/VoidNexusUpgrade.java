package com.newmaa.othtech.common.compat.thaumcraft;

import com.newmaa.othtech.common.machine.machineclass.voidnexus.VoidNexusCalculator;

/**
 * One entry in the ordered Void Nexus Matrix progression tree.
 */
public enum VoidNexusUpgrade {

    PSIONIC_THEORY(1, VoidNexusCalculator.Stage.UHV),
    GAIA_COMMUNICATOR(2, VoidNexusCalculator.Stage.UHV, 1, 1),
    ENDLESS_WAND_SYSTEM(3, VoidNexusCalculator.Stage.UHV, 1, 1),
    BLOOD_RUNE_SAVER(4, VoidNexusCalculator.Stage.UHV, 1, 1),
    BEYOND_DIMENSIONS(5, VoidNexusCalculator.Stage.UEV, 1, 1),
    VOID_LINK_THEORY(6, VoidNexusCalculator.Stage.UEV, 2, 5),
    SOUL_MOON_NEST(7, VoidNexusCalculator.Stage.UEV, 1, 6),
    HUNGRY_TOOL(8, VoidNexusCalculator.Stage.UEV, 1, 6),
    LIFE_WEAVE(9, VoidNexusCalculator.Stage.UEV, 1, 6),
    WORLD_DEVOURER(10, VoidNexusCalculator.Stage.UEV, 1, 6),
    PSIONIC_HARMONY(11, VoidNexusCalculator.Stage.UIV, 3, 6),
    MOON_CONTRACT(12, VoidNexusCalculator.Stage.UIV, 1, 7, 11),
    TOOL_CONTRACT(13, VoidNexusCalculator.Stage.UIV, 1, 8, 11),
    WEAVE_CONTRACT(14, VoidNexusCalculator.Stage.UIV, 1, 9, 11),
    DEVOURER_CONTRACT(15, VoidNexusCalculator.Stage.UIV, 1, 10, 11),
    ENTER_THE_VOID(16, VoidNexusCalculator.Stage.UMV, 4, 11),
    EARTH_SHAPER(17, VoidNexusCalculator.Stage.UMV, 1, 16),
    OUTER_PLANE_GUEST(18, VoidNexusCalculator.Stage.UMV, 1, 16),
    GOLDEN_DREAM(19, VoidNexusCalculator.Stage.UMV, 1, 16),
    ENDLESS_TIDE(20, VoidNexusCalculator.Stage.UMV, 1, 16),
    VAST_MOUNTAIN(21, VoidNexusCalculator.Stage.UMV, 1, 16),
    HOLLOW_POINT(22, VoidNexusCalculator.Stage.UMV, 1, 16),
    THRONE_OF_EMPTINESS(23, VoidNexusCalculator.Stage.UMV, 1, 16),
    DARK_RIVER(24, VoidNexusCalculator.Stage.UMV, 1, 16),
    REFORGE_THE_VOID(25, VoidNexusCalculator.Stage.UXV, 5, 16),
    WHISPER_OF_VOID(26, VoidNexusCalculator.Stage.UXV, 1, 25),
    END_OF_REINCARNATION(27, VoidNexusCalculator.Stage.UXV, 1, 25),
    FIND_ONES_OWN_PATH(28, VoidNexusCalculator.Stage.UXV, 1, 25);

    private static final VoidNexusUpgrade[] UPGRADES = values();

    public static final String RESEARCH_PREFIX = "OTH_VOID_NEXUS_";

    public final int id;
    public final VoidNexusCalculator.Stage minimumStage;
    public final int minimumStructureTier;
    private final int[] prerequisiteIds;

    VoidNexusUpgrade(int id, VoidNexusCalculator.Stage minimumStage) {
        this(id, minimumStage, 1);
    }

    VoidNexusUpgrade(int id, VoidNexusCalculator.Stage minimumStage, int minimumStructureTier, int... prerequisiteIds) {
        this.id = id;
        this.minimumStage = minimumStage;
        this.minimumStructureTier = minimumStructureTier;
        this.prerequisiteIds = prerequisiteIds.clone();
    }

    public String getResearchKey() {
        return RESEARCH_PREFIX + id;
    }

    public String getDescriptionKey() {
        return "tc.research_page." + getResearchKey() + ".description";
    }

    public String getEffectKey() {
        return "tc.research_page." + getResearchKey() + ".effect";
    }

    public int[] getPrerequisiteIds() {
        return prerequisiteIds.clone();
    }

    public boolean hasPrerequisites(long unlockedMask) {
        for (int prerequisiteId : prerequisiteIds) {
            if ((unlockedMask & (1L << (prerequisiteId - 1))) == 0L
                || !byId(prerequisiteId).hasPrerequisites(unlockedMask)) return false;
        }
        return true;
    }

    public static VoidNexusUpgrade byId(int id) {
        return id >= 1 && id <= UPGRADES.length ? UPGRADES[id - 1] : null;
    }
}
