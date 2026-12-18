package com.newmaa.othtech.client.effects;

import java.lang.reflect.Method;

import com.newmaa.othtech.OTHTechnology;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Cache the optional API, never the selected shader pack. Unknown integrations keep their own GL program. */
@SideOnly(Side.CLIENT)
public enum ShaderPackStatus {

    OFF,
    ON,
    UNKNOWN;

    private static Method check;
    private static Object api;
    private static ShaderPackStatus unavailable = UNKNOWN;
    private static volatile boolean refresh = true;

    public static void invalidate() {
        refresh = true;
    }

    public static ShaderPackStatus current() {
        if (refresh) {
            refresh = false;
            detect();
        }
        if (check == null) return unavailable;
        try {
            return (boolean) check.invoke(api) ? ON : OFF;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            check = null;
            OTHTechnology.LOG.warn("Shader pack query failed, using geometry until resource reload", ex);
            return UNKNOWN;
        }
    }

    private static void detect() {
        check = null;
        api = null;
        unavailable = UNKNOWN;
        try {
            if (!Loader.isModLoaded("angelica")) {
                if (!FMLClientHandler.instance()
                    .hasOptifine() && !Loader.isModLoaded("shadersmod")) {
                    unavailable = OFF;
                }
                return;
            }
            try {
                check = Class.forName("com.gtnewhorizons.angelica.api.shaders.ShaderPacks")
                    .getMethod("isInUse");
            } catch (ClassNotFoundException | NoSuchMethodException older) {
                Class<?> iris = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                api = iris.getMethod("getInstance")
                    .invoke(null);
                check = iris.getMethod("isShaderPackInUse");
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            OTHTechnology.LOG.warn("No compatible shader pack query, using geometry", ex);
        }
    }
}
