package com.newmaa.othtech.common.dimensions.sky;

import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.world.WorldProvider;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.common.dimensions.RegisterDimensions;
import com.newmaa.othtech.common.dimensions.antimonia.WorldProviderAntimonia;
import com.newmaa.othtech.common.dimensions.ross123b.WorldProviderRoss123b;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import micdoodle8.mods.galacticraft.api.event.client.CelestialBodyRenderEvent;
import micdoodle8.mods.galacticraft.core.client.gui.screen.GuiCelestialSelection;

public class SkyProviderHandler {

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public void onSystemIcon(CelestialBodyRenderEvent.Pre event) {
        if (!(FMLClientHandler.instance()
            .getClient().currentScreen instanceof GuiCelestialSelection)) return;
        if (event.celestialBody != RegisterDimensions.starAntimonia
            && event.celestialBody != RegisterDimensions.planetAntimonia
            && event.celestialBody != RegisterDimensions.planetRoss123b
            && event.celestialBody != RegisterDimensions.moonRoss123bBlackMoon) return;

        // Keep the registered 16x16 map sprite even when focused. Only scale the star's quad.
        event.textureSize = 16;
        if (event.celestialBody == RegisterDimensions.starAntimonia) GL11.glScalef(2.25F, 2.25F, 1);
    }

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public void onSkyRendererTick(TickEvent.ClientTickEvent event) {
        WorldClient world = FMLClientHandler.instance()
            .getWorldClient();
        if (world != null) {
            WorldProvider provider = world.provider;
            if (provider instanceof WorldProviderAntimonia) {
                if (provider.getSkyRenderer() == null) {
                    provider.setSkyRenderer(new SkyProviderAntimonia());
                }
            }
            if (provider instanceof WorldProviderRoss123b) {
                if (provider.getSkyRenderer() == null) {
                    provider.setSkyRenderer(new SkyProviderRoss123b());
                }
                if (provider.getWeatherRenderer() != RossRainRenderer.INSTANCE) {
                    provider.setWeatherRenderer(RossRainRenderer.INSTANCE);
                }
            }
        }
    }
}
