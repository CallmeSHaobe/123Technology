package com.newmaa.othtech.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import com.newmaa.othtech.OTHTechnology;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Work around GL_INVALID_OPERATION with Angelica's pre-world shader pipeline. */
@SideOnly(Side.CLIENT)
public final class AngelicaStartupReload {

    private StartupShaderReload request;

    @SubscribeEvent
    public void onWorldRendered(RenderWorldLastEvent event) {
        // Record a real world render, not a menu frame or a player still on the loading screen.
        if (request != null) request.rendered(Minecraft.getMinecraft().theWorld);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        try {
            if (request == null) {
                // Mod init is too early: Iris prepares its initial Overworld pipeline at the end of startGame.
                ClassLoader loader = getClass().getClassLoader();
                request = new StartupShaderReload(
                    Class.forName("net.coderbot.iris.Iris", false, loader),
                    Class.forName("net.coderbot.iris.pipeline.DeferredWorldRenderingPipeline", false, loader));
            }
            boolean ready = mc.theWorld != null && mc.thePlayer != null
                && mc.thePlayer.worldObj == mc.theWorld
                && mc.currentScreen == null
                && !mc.skipRenderWorld;
            if (request.onTick(ready ? mc.theWorld : null)) {
                OTHTechnology.LOG.info("[Angelica startup] Reloaded shaders once after first world render");
            }
            if (request.pending()) return;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            OTHTechnology.LOG.warn("[Angelica startup] Shader workaround unavailable or failed; not retrying", e);
        }
        request = null;
        MinecraftForge.EVENT_BUS.unregister(this);
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
    }
}
