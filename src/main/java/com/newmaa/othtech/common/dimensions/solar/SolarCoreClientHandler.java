package com.newmaa.othtech.common.dimensions.solar;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.client.IRenderHandler;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.common.dimensions.corona.CoronaLoader;
import com.newmaa.othtech.common.item.itemsHelper.BlackSunTooltips;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class SolarCoreClientHandler {

    private static final CoronaSky CORONA = new CoronaSky();
    static final IRenderHandler SKY = CORONA;
    static final IRenderHandler NO_CLOUDS = new IRenderHandler() {

        @Override
        public void render(float partialTicks, WorldClient world, Minecraft mc) {}
    };

    private SolarCoreClientHandler() {}

    static void init() {
        MinecraftForge.EVENT_BUS.register(new SolarCoreClientHandler());
        SolarCrystalRenderer.register();
        SolarInventoryGlowRenderer.register();
        RenderingRegistry.registerEntityRenderingHandler(EntitySolarWisp.class, new SolarWispRenderer());
    }

    @SubscribeEvent
    public void onStitch(TextureStitchEvent.Pre event) {
        CORONA.plasma.invalidate();
        SolarInventoryGlowRenderer.stitch(event.map);
    }

    @SubscribeEvent
    public void onLoad(WorldEvent.Load event) {
        // WorldClient sets isRemote only after WorldProvider.registerWorld has returned.
        if (event.world instanceof WorldClient && event.world.provider instanceof WorldProviderSolarCore provider) {
            CORONA.to = -1;
            provider.illuminate();
        }
    }

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent event) {
        if (event.itemStack == null) return;
        if (!(event.itemStack.getItem() instanceof ItemBlock)) {
            BlackSunTooltips.appendExternalItem(event.toolTip, event.itemStack);
            return;
        }
        Block block = Block.getBlockFromItem(event.itemStack.getItem());
        if (block == null) return;
        String key = "oth.blacksun.component.";
        if (block == CoronaLoader.GATE) {
            event.toolTip.add(StatCollector.translateToLocal(key + "gate"));
            event.toolTip.add(StatCollector.translateToLocal(key + "return"));
        } else if (block == CoronaLoader.CREATIVE_GATE) {
            event.toolTip.add(StatCollector.translateToLocal("oth.corona.creative_only"));
        } else if (block == SolarCoreLoader.FIELD_GENERATOR) {
            event.toolTip.add(StatCollector.translateToLocal(key + "field"));
        } else if (block == SolarCoreLoader.MOTHER_ROCK) {
            event.toolTip.add(StatCollector.translateToLocal(key + "mother"));
            event.toolTip.add(StatCollector.translateToLocal(key + "growth"));
        } else if (block == com.newmaa.othtech.common.blocks.solar.SolarMachineBlockLoader.window) {
            BlackSunTooltips.append(event.toolTip, "window");
        } else if (block == SolarCoreLoader.SOLAR_ORE || block == SolarCoreLoader.CRYSTAL_ORE) {
            BlackSunTooltips.append(event.toolTip, block == SolarCoreLoader.SOLAR_ORE ? "solaronRaw" : "crystalRaw");
        } else if (block == SolarOres.fermium) {
            event.toolTip.add(StatCollector.translateToLocal(key + "ore"));
        } else if (block == SolarCoreLoader.ROCK || block == SolarCoreLoader.HOT_ROCK) {
            BlackSunTooltips.append(event.toolTip, "stellarRock");
        } else if (block == SolarCoreLoader.LARGE_CLUSTER) {
            BlackSunTooltips.append(event.toolTip, "cluster");
        } else {
            for (int i = 0; i < SolarCoreLoader.FLORA.length; i++) {
                if (block == SolarCoreLoader.FLORA[i]) {
                    BlackSunTooltips.append(event.toolTip, "flora." + i);
                    return;
                }
            }
        }
    }

    private static int region(WorldClient world, Entity viewer) {
        if (viewer == null) return 0;
        BiomeGenBase biome = world
            .getBiomeGenForCoords(MathHelper.floor_double(viewer.posX), MathHelper.floor_double(viewer.posZ));
        return biome instanceof WorldChunkManagerSolarCore.Region r ? r.index : 0;
    }

    private static final class CoronaSky extends IRenderHandler {

        private static final double TRANSITION_TICKS = 40D;
        private final SolarPlasmaRenderer plasma = new SolarPlasmaRenderer();
        private SolarFallbackSkyRenderer fallback;
        private int from;
        private int to = -1;
        private double started;
        private double origin;

        @Override
        public void render(float partialTicks, WorldClient world, Minecraft mc) {
            double time = world.getTotalWorldTime() + (double) partialTicks;
            int zone = region(world, mc.renderViewEntity);
            if (to < 0 || time < origin) {
                from = to = zone;
                origin = time;
                started = time - TRANSITION_TICKS;
            } else if (to != zone) {
                // Reverse the fade continuously when walking back across the same boundary.
                double progress = Math.max(0D, Math.min(1D, (time - started) / TRANSITION_TICKS));
                if (from == zone) {
                    from = to;
                    started = time - (1D - progress) * TRANSITION_TICKS;
                } else {
                    if (progress >= 0.5D) from = to;
                    started = time;
                }
                to = zone;
            }
            float blend = (float) Math.max(0D, Math.min(1D, (time - started) / TRANSITION_TICKS));
            blend = blend * blend * (3F - 2F * blend);
            float elapsed = (float) ((time - origin) / 20D);
            GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
            GL11.glPushMatrix();
            try {
                GL11.glDisable(GL11.GL_FOG);
                GL11.glDisable(GL11.GL_LIGHTING);
                GL11.glDisable(GL11.GL_CULL_FACE);
                GL11.glDisable(GL11.GL_DEPTH_TEST);
                GL11.glDisable(GL11.GL_ALPHA_TEST);
                GL11.glDepthMask(false);
                if (plasma.render(mc, from, to, blend, elapsed)) return;
                if (fallback == null) fallback = new SolarFallbackSkyRenderer();
                fallback.render(from, to, blend, elapsed);
            } finally {
                GL11.glPopMatrix();
                GL11.glPopAttrib();
            }
        }
    }
}
