package cpw.mods.fml.common.registry;

import net.minecraft.item.Item;

/** The isolated check runs without an active FML mod container. */
public final class GameRegistry {

    private GameRegistry() {}

    public static void registerItem(Item item, String name) {
        if (!"blackSunComponents".equals(name)) throw new AssertionError(name);
    }
}
