package net.minecraft.init;

import net.minecraft.item.Item;

public final class Items {

    public static final Item feather = new Item();

    static {
        // Register one real Item for GT ItemId/NBT round trips without bootstrapping FML's LaunchClassLoader.
        try {
            java.lang.reflect.Method add = Item.itemRegistry.getClass()
                .getDeclaredMethod("addObjectRaw", int.class, String.class, Object.class);
            add.setAccessible(true);
            add.invoke(Item.itemRegistry, 288, "minecraft:feather", feather);
        } catch (ReflectiveOperationException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }
}
