package com.newmaa.othtech.common.dimensions.sky;

import java.nio.FloatBuffer;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.world.World;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.common.dimensions.dogma.CentralDogmaTransit;
import com.newmaa.othtech.common.dimensions.dogma.WorldProviderCentralDogma;
import com.newmaa.othtech.common.dimensions.geofront.NorthPassage;
import com.newmaa.othtech.common.dimensions.geofront.NorthTransit;
import com.newmaa.othtech.common.dimensions.geofront.WorldProviderGeoFront;
import com.newmaa.othtech.common.dimensions.ross123b.ChunkProviderRoss123b;
import com.newmaa.othtech.common.dimensions.ross123b.WorldProviderRoss123b;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class RossFogHandler {

    private final FloatBuffer terrainColor = BufferUtils.createFloatBuffer(4);
    private float strength;

    private static boolean inNorthTunnel(EntityLivingBase view) {
        if (view == null || view.worldObj == null) return false;
        boolean lower = view.worldObj.provider instanceof WorldProviderGeoFront;
        return (lower || view.worldObj.provider instanceof WorldProviderRoss123b)
            && NorthPassage.insideTunnel(lower, view.posX, view.boundingBox.minY, view.posZ);
    }

    // Depth-tested, unlit blackout at the transfer seam, including when terrain fog is disabled.
    @SubscribeEvent
    public void onTunnelCurtain(RenderWorldLastEvent event) {
        EntityLivingBase view = Minecraft.getMinecraft().renderViewEntity;
        if (view == null || view.worldObj == null) return;
        boolean vault = view.worldObj.provider instanceof WorldProviderGeoFront;
        if (inNorthTunnel(view)) {
            int z = NorthPassage.curtainZ(vault);
            int x = vault ? 0 : NorthTransit.SURFACE_X;
            drawCurtain(x - 10, NorthPassage.road(vault, z) + 1, z, 21, 0, 12);
            return;
        }
        boolean deep = view.worldObj.provider instanceof WorldProviderCentralDogma;
        if ((vault || deep) && CentralDogmaTransit.insideTunnel(deep, view.posX, view.boundingBox.minY, view.posZ)) {
            drawCurtain(
                CentralDogmaTransit.curtainX(deep),
                CentralDogmaTransit.feet(deep),
                CentralDogmaTransit.MIN_Z,
                0,
                CentralDogmaTransit.MAX_Z_EXCLUSIVE - CentralDogmaTransit.MIN_Z,
                CentralDogmaTransit.CLEARANCE);
        }
    }

    private static void drawCurtain(int x, int y, int z, int dx, int dz, int height) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x - RenderManager.renderPosX, y - RenderManager.renderPosY, z - RenderManager.renderPosZ);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glColor4f(0, 0, 0, 1);
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glVertex3i(0, 0, 0);
            GL11.glVertex3i(dx, 0, dz);
            GL11.glVertex3i(dx, height, dz);
            GL11.glVertex3i(0, height, 0);
            GL11.glEnd();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    // Fade below the rim into GeoFront, and above the mountains into space.
    static float haze(EntityLivingBase camera, Block block, float partialTicks) {
        if (camera == null || block == null
            || block.getMaterial() != Material.air
            || camera.isPotionActive(Potion.blindness)) return 0;
        double y = camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * partialTicks;
        double altitude = y - ChunkProviderRoss123b.SEA_LEVEL;
        float low = smooth((altitude + 35) / 32);
        float high = 1 - smooth((altitude - 12) / 136);
        return low * high * (0.85F + 0.15F * camera.worldObj.getRainStrength(partialTicks));
    }

    private static float smooth(double value) {
        float t = (float) Math.max(0, Math.min(1, value));
        return t * t * (3 - 2 * t);
    }

    private static float mist(EntityLivingBase camera, Block block) {
        if (camera == null || block == null
            || block.getMaterial() != Material.air
            || camera.isPotionActive(Potion.blindness)) return 0;
        World w = camera.worldObj;
        if (w == null) return 0;
        boolean vault = w.provider instanceof WorldProviderGeoFront;
        boolean deep = w.provider instanceof WorldProviderCentralDogma;
        if (!deep && !vault && !(w.provider instanceof WorldProviderRoss123b)) return 0;
        double y = camera.boundingBox.minY;
        if (!deep && camera.posZ < -400) return NorthPassage.fog(vault, camera.posX, y, camera.posZ);
        if ((!vault && !deep) || !CentralDogmaTransit.insideTunnel(deep, camera.posX, y, camera.posZ)) return 0;
        double distance = Math
            .min(Math.abs(camera.posX - CentralDogmaTransit.DOWN), Math.abs(camera.posX - CentralDogmaTransit.UP));
        return smooth((8 - distance) / 5);
    }

    @SubscribeEvent
    public void onFogColors(EntityViewRenderEvent.FogColors event) {
        strength = 0;
        if (inNorthTunnel(event.entity)) {
            event.red = event.green = event.blue = 0;
            return;
        }
        World world = event.entity == null ? null : event.entity.worldObj;
        float mist = mist(event.entity, event.block);
        if (mist > 0) {
            event.red *= 1 - mist;
            event.green *= 1 - mist;
            event.blue *= 1 - mist;
            return;
        }
        if (world == null || !(world.provider instanceof WorldProviderRoss123b)) {
            return;
        }
        Block block = event.block;
        if (block != null && block.getMaterial() == Material.water) {
            event.red = 0.34F;
            event.green = 0.02F;
            event.blue = 0.02F;
            return;
        }
        // FogColors also drives the frame clear color. Keep it dark; tint only terrain passes below.
        strength = haze(event.entity, block, (float) event.renderPartialTicks);
        if (strength <= 0) return;
        terrainColor.clear();
        terrainColor.put(event.red + (0.36F - event.red) * strength);
        terrainColor.put(event.green + (0.058F - event.green) * strength);
        terrainColor.put(event.blue + (0.075F - event.blue) * strength);
        terrainColor.put(1.0F);
        terrainColor.flip();
    }

    @SubscribeEvent
    public void onRenderFog(EntityViewRenderEvent.RenderFogEvent event) {
        float mist = mist(event.entity, event.block);
        boolean tunnel = inNorthTunnel(event.entity);
        if ((tunnel || mist > 0) && event.fogMode >= 0) {
            float far = tunnel ? Math.min(32F, event.farPlaneDistance) : event.farPlaneDistance;
            float end = 0.65F + (far - 0.65F) * (1 - mist) * (1 - mist);
            GL11.glFogi(GL11.GL_FOG_MODE, GL11.GL_LINEAR);
            GL11.glFogf(GL11.GL_FOG_START, end * (1 - mist) * 0.6F);
            GL11.glFogf(GL11.GL_FOG_END, end);
            return;
        }
        if (event.fogMode < 0 || strength <= 0
            || event.entity == null
            || !(event.entity.worldObj.provider instanceof WorldProviderRoss123b)
            || event.block == null
            || event.block.getMaterial() != Material.air) return;
        GL11.glFog(GL11.GL_FOG_COLOR, terrainColor);
        // Preserve the vanilla far plane and clear foreground even at short render distances.
        GL11.glFogf(GL11.GL_FOG_START, event.farPlaneDistance * (0.75F - 0.34F * strength));
    }
}
