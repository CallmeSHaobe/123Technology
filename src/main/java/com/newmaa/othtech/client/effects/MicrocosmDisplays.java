package com.newmaa.othtech.client.effects;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustrum;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;

import com.newmaa.othtech.common.machine.hatch.OTEMicrocosmCellBus;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import tectech.thing.block.TileEntityEyeOfHarmony;

/** Draw from the synchronized eye, independent of the bus section's visibility or cached TESR bounds. */
@SideOnly(Side.CLIENT)
public final class MicrocosmDisplays {

    private static final Map<OTEMicrocosmCellBus, Display> ACTIVE = new ConcurrentHashMap<>();

    private static final class Display {

        final TileEntityEyeOfHarmony eye;
        final long batch, received;
        final int progress, duration;

        Display(TileEntityEyeOfHarmony eye, long batch, int progress, int duration, long received) {
            this.eye = eye;
            this.batch = batch;
            this.progress = progress;
            this.duration = duration;
            this.received = received;
        }
    }

    /** Publish one complete packet at a time, including corrections that keep the same eye. */
    public static void update(OTEMicrocosmCellBus bus, TileEntityEyeOfHarmony eye, long batch, int progress,
        int duration, long received) {
        if (eye == null || duration <= 0) ACTIVE.remove(bus);
        else ACTIVE.put(bus, new Display(eye, batch, progress, duration, received));
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (event.world.isRemote) ACTIVE.values()
            .removeIf(display -> display.eye.getWorldObj() == event.world);
    }

    @SubscribeEvent
    public void draw(RenderWorldLastEvent event) {
        if (ACTIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        World world = mc.theWorld;
        Entity camera = mc.renderViewEntity;
        if (world == null || camera == null) return;
        float partial = event.partialTicks;
        double x = camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * partial;
        double y = camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * partial;
        double z = camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * partial;
        Frustrum frustum = new Frustrum();
        frustum.setPosition(x, y, z);
        long now = MachineEffects.clientTicks();
        for (Map.Entry<OTEMicrocosmCellBus, Display> entry : ACTIVE.entrySet()) {
            OTEMicrocosmCellBus bus = entry.getKey();
            Display display = entry.getValue();
            IGregTechTileEntity tile = bus.getBaseMetaTileEntity();
            TileEntityEyeOfHarmony eye = display.eye;
            long age = now - display.received;
            double elapsed = display.progress + age + partial;
            if (eye.getWorldObj() != world || age > 100
                || tile == null
                || tile.isDead()
                || tile.getMetaTileEntity() != bus
                || !world.blockExists(tile.getXCoord(), tile.getYCoord(), tile.getZCoord())
                || world.getTileEntity(tile.getXCoord(), tile.getYCoord(), tile.getZCoord()) != tile) {
                ACTIVE.remove(bus, display);
                continue;
            }
            if (elapsed >= display.duration || MachineEffectSettings.quality() == MachineEffectSettings.Quality.OFF)
                continue;
            int cx = eye.xCoord, cy = eye.yCoord, cz = eye.zCoord;
            if (!frustum.isBoxInFrustum(cx - 13, cy - 13, cz - 13, cx + 14, cy + 14, cz + 14)) continue;
            MicrocosmRenderer.draw(eye, cx - x, cy - y, cz - z, partial, 1, display.batch, elapsed, display.duration);
        }
    }
}
