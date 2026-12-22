package com.newmaa.othtech.common.dimensions.gtoregen;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.newmaa.othtech.OTHTechnology;
import com.sinthoras.visualprospecting.database.veintypes.VeinType;
import com.sinthoras.visualprospecting.database.veintypes.VeinTypeCaching;

import gregtech.api.enums.Mods;
import gregtech.api.interfaces.IOreMaterial;
import gregtech.common.OreMixBuilder;

public final class VisualProspectingOreVeinBridge {

    /** VP 的三张内部表（{@code VeinTypeCaching#init} 里建的那些）。 */
    private static final String VEIN_TYPES = "veinTypes";
    private static final String DIMENSIONS_WITH_VEINS = "dimensionsWithVeins";
    private static final String VEIN_TYPES_BY_ORE = "veinTypesByPrimaryOrSecondary";

    private static final Set<String> FAILED_VEINS = new HashSet<>();
    private static boolean warned;

    private VisualProspectingOreVeinBridge() {}

    /** VP may rebuild all three indexes after loadComplete. Check its live cache on world load. */
    public static synchronized void ensureRegistered() {
        if (!Mods.VisualProspecting.isModLoaded()) return;

        try {
            List<OreMixBuilder> builders = AntimoniaGTOreVeinReg.getBuilders();
            if (builders.isEmpty() || verifyRegistered(builders)) return;
            if (inject(builders)) {
                OTHTechnology.LOG.info("[OTHT] Registered {} custom ore veins into VisualProspecting", builders.size());
            }
        } catch (Throwable t) {
            warnOnce(t);
        }
    }

    static boolean inject(List<OreMixBuilder> builders) {
        final Map<String, VeinType> veinTypes = asMap(staticValue(VeinTypeCaching.class, VEIN_TYPES));
        final Set<String> dimensionsWithVeins = asSet(staticValue(VeinTypeCaching.class, DIMENSIONS_WITH_VEINS));
        final Map<IOreMaterial, List<VeinType>> veinTypesByOre = asMap(
            staticValue(VeinTypeCaching.class, VEIN_TYPES_BY_ORE));
        if (veinTypes == null || dimensionsWithVeins == null || veinTypesByOre == null) {
            warnOnce(null);
            return false;
        }

        boolean complete = true;
        for (OreMixBuilder builder : builders) {
            try {
                VeinType veinType = veinTypes.get(builder.oreMixName);
                if (veinType == null) {
                    veinType = new VeinType(builder);
                    veinTypes.put(veinType.name, veinType);
                } else if (!matches(veinType, builder)) {
                    throw new IllegalStateException("Conflicting VisualProspecting vein: " + builder.oreMixName);
                }

                // A previous attempt may have published the name but failed before either index was complete.
                dimensionsWithVeins.addAll(veinType.getAllowedDimensions());
                indexByPrimaryOrSecondary(veinTypesByOre, veinType.primaryOre, veinType);
                if (veinType.secondaryOre != veinType.primaryOre) {
                    indexByPrimaryOrSecondary(veinTypesByOre, veinType.secondaryOre, veinType);
                }
                FAILED_VEINS.remove(builder.oreMixName);
            } catch (Throwable t) {
                complete = false;
                // 单条矿脉构造失败不能拖累其它矿脉（梗矿脉的「矿石」是流体材料，VP 那边的工具方法未必扛得住）
                if (FAILED_VEINS.add(builder.oreMixName)) {
                    OTHTechnology.LOG.warn("[OTHT] Could not register VP vein {}", builder.oreMixName, t);
                }
            }
        }

        return complete && verifyRegistered(builders);
    }

    private static boolean matches(VeinType vein, OreMixBuilder builder) {
        return vein != VeinType.NO_VEIN && builder.oreMixName.equals(vein.name)
            && vein.primaryOre == builder.primary
            && vein.secondaryOre == builder.secondary
            && vein.inBetweenOre == builder.between
            && vein.sporadicOre == builder.sporadic
            && vein.getAllowedDimensions()
                .size() == builder.dimsEnabled.size()
            && builder.dimsEnabled.containsAll(vein.getAllowedDimensions());
    }

    static boolean verifyRegistered(List<OreMixBuilder> builders) {
        for (OreMixBuilder builder : builders) {
            VeinType vein = VeinTypeCaching.getVeinType(builder.oreMixName);
            if (!matches(vein, builder)) return false;
            for (String dim : builder.dimsEnabled) {
                if (!VeinTypeCaching.hasVeinsInDimension(dim)) return false;
            }
            if (!indexed(vein.primaryOre, vein) || !indexed(vein.secondaryOre, vein)) return false;
        }
        return !builders.isEmpty();
    }

    private static boolean indexed(IOreMaterial ore, VeinType vein) {
        return ore == null || VeinTypeCaching.getVeinTypesForOre(ore)
            .contains(vein);
    }

    /** 与 {@code VeinTypeCaching#init} 里建索引的方式保持一致。 */
    private static void indexByPrimaryOrSecondary(Map<IOreMaterial, List<VeinType>> byOre, IOreMaterial ore,
        VeinType veinType) {
        if (ore == null) {
            return;
        }
        List<VeinType> matching = byOre.get(ore);
        if (matching == null) {
            matching = new ArrayList<>();
            byOre.put(ore, matching);
        }
        if (!matching.contains(veinType)) {
            // A name-only cache reset can leave a stale instance under the same ore.
            matching.removeIf(previous -> veinType.name.equals(previous.name));
            matching.add(veinType);
        }
    }

    private static Object staticValue(Class<?> owner, String name) {
        try {
            final Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(null);
        } catch (Throwable ignored) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static <K, V> Map<K, V> asMap(Object value) {
        return value instanceof Map ? (Map<K, V>) value : null;
    }

    @SuppressWarnings("unchecked")
    private static Set<String> asSet(Object value) {
        return value instanceof Set ? (Set<String>) value : null;
    }

    private static void warnOnce(Throwable t) {
        if (warned) {
            return;
        }
        warned = true;
        if (t == null) {
            OTHTechnology.LOG.warn(
                "[OTHT] VisualProspecting's VeinTypeCaching layout changed, custom ore veins won't show on the map");
        } else {
            OTHTechnology.LOG.warn("[OTHT] Failed to register custom ore veins into VisualProspecting", t);
        }
    }
}
