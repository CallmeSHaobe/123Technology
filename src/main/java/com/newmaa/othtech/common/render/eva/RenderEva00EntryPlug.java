package com.newmaa.othtech.common.render.eva;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The traveling plug is rendered about the falling entity's center. */
@SideOnly(Side.CLIENT)
public final class RenderEva00EntryPlug extends Render {

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        float smoothYaw = interpolateAngle(entity.prevRotationYaw, entity.rotationYaw, partialTicks);
        float pitch = interpolateAngle(entity.prevRotationPitch, entity.rotationPitch, partialTicks);
        bindEntityTexture(entity);
        RenderEva00EntryPlugModel.render(x, y, z, smoothYaw, pitch, false);
    }

    private static float interpolateAngle(float previous, float current, float partialTicks) {
        return previous + MathHelper.wrapAngleTo180_float(current - previous) * partialTicks;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return RenderEva00EntryPlugModel.TEXTURE;
    }
}
