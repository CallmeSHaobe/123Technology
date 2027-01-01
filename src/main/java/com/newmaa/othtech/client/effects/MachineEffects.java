package com.newmaa.othtech.client.effects;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustrum;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.client.effects.MachineEffectSettings.Quality;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

/** Only controllers which explicitly register participate. A stopped machine keeps its slot until unload. */
@SideOnly(Side.CLIENT)
public final class MachineEffects {

    private static final MachineEffects INSTANCE = new MachineEffects();
    private final Map<IGregTechTileEntity, Source> tracked = new IdentityHashMap<>();
    private final List<Source> visible = new ArrayList<>();
    private World world;
    private long ticks;

    private MachineEffects() {}

    /** Shared animation clock for GT controllers whose client tile ticks may be suspended. */
    public static long clientTicks() {
        return INSTANCE.ticks;
    }

    public static void init() {
        MachineEffectSettings.init();
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        MinecraftForge.EVENT_BUS.register(new MicrocosmDisplays());
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    abstract static class Source {

        final IGregTechTileEntity base;
        final IMetaTileEntity controller;
        double distance;
        boolean ready;

        Source(IGregTechTileEntity base, IMetaTileEntity controller) {
            this.base = base;
            this.controller = controller;
        }

        abstract void tick();

        boolean volumeShader() {
            return false;
        }

        /** Select visible parts and return distance to the nearest, or positive infinity. */
        abstract double select(Frustrum frustum, double x, double y, double z);

        /** Return true only when the optional advanced pass actually ran. */
        abstract boolean draw(double x, double y, double z, double time, float partial, boolean detail,
            boolean advanced);

        private boolean live(World current) {
            return base.getWorld() == current && !base.isDead()
                && base.getMetaTileEntity() == controller
                && current.blockExists(base.getXCoord(), base.getYCoord(), base.getZCoord())
                && current.getTileEntity(base.getXCoord(), base.getYCoord(), base.getZCoord()) == base;
        }
    }

    static void register(IGregTechTileEntity base, IMetaTileEntity controller, Supplier<Source> create) {
        World current = Minecraft.getMinecraft().theWorld;
        if (current == null || current != base.getWorld() || base.getMetaTileEntity() != controller) return;
        INSTANCE.changeWorld(current);
        Source old = INSTANCE.tracked.get(base);
        if (old == null || old.controller != controller) INSTANCE.tracked.put(base, create.get());
    }

    private void changeWorld(World current) {
        if (world == current) return;
        tracked.clear();
        visible.clear();
        world = current;
        ticks = 0;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        changeWorld(mc.theWorld);
        if (world == null || mc.thePlayer == null || mc.isGamePaused()) return;
        ticks++;
        tracked.values()
            .removeIf(source -> {
                if (!source.live(world)) return true;
                source.tick();
                source.ready = true;
                return false;
            });
    }

    @SubscribeEvent
    public void draw(RenderWorldLastEvent event) {
        long start = MachineEffectSettings.beginFrame();
        int drawn = 0, detailed = 0, lenses = 0, volumes = 0;
        visible.clear();
        try {
            Minecraft mc = Minecraft.getMinecraft();
            Quality quality = MachineEffectSettings.quality();
            Entity camera = mc.renderViewEntity;
            if (quality == Quality.OFF || tracked.isEmpty() || world != mc.theWorld || camera == null) return;
            float partial = event.partialTicks;
            double x = camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * partial;
            double y = camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * partial;
            double z = camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * partial;
            Frustrum frustum = new Frustrum();
            frustum.setPosition(x, y, z);
            for (Source source : tracked.values()) {
                if (!source.ready) continue;
                source.distance = source.select(frustum, x, y, z);
                if (source.distance < 160) visible.add(source);
            }
            if (visible.isEmpty()) return;
            visible.sort(Comparator.comparingDouble(source -> source.distance));
            int limit = Math.min(visible.size(), quality == Quality.LOW ? 6 : 12);
            int detailLimit = quality == Quality.ULTRA ? 12 : quality == Quality.HIGH ? 6 : 4;
            int shaderLimit = quality == Quality.ULTRA ? 4 : quality == Quality.HIGH ? 2 : 1;
            boolean detailEnabled = quality != Quality.LOW
                && (quality != Quality.AUTO || mc.gameSettings.particleSetting < 2);
            boolean advanced = detailEnabled && ShaderPackStatus.current() == ShaderPackStatus.OFF;
            double time = (ticks + (double) partial) * .05;
            GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
            try {
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                GL11.glDisable(GL11.GL_LIGHTING);
                GL11.glDisable(GL11.GL_CULL_FACE);
                GL11.glDisable(GL11.GL_ALPHA_TEST);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
                GL11.glEnable(GL11.GL_DEPTH_TEST);
                GL11.glDepthFunc(GL11.GL_LEQUAL);
                GL11.glDepthMask(false);
                GL11.glShadeModel(GL11.GL_SMOOTH);
                // Near opaque horizons must occlude the luminous surfaces behind them.
                for (int i = 0; i < limit; i++) {
                    Source source = visible.get(i);
                    boolean detail = detailEnabled && i < detailLimit
                        && source.distance < (quality == Quality.ULTRA ? 128 : 70);
                    GL11.glPushMatrix();
                    try {
                        // A nearby breeder must not displace the annihilator's only lens pass.
                        boolean volume = source.volumeShader();
                        boolean useShader = detail && advanced && (volume ? volumes : lenses) < shaderLimit;
                        if (source.draw(x, y, z, time, partial, detail, useShader)) {
                            if (volume) volumes++;
                            else lenses++;
                        }
                        if (detail) detailed++;
                        drawn++;
                    } finally {
                        GL11.glPopMatrix();
                    }
                }
            } finally {
                GL11.glPopAttrib();
            }
        } finally {
            MachineEffectSettings.endFrame(start, tracked.size(), visible.size(), drawn, detailed, lenses, volumes);
        }
    }
}
