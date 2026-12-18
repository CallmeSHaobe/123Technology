package com.newmaa.othtech.mixin;

import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.newmaa.othtech.common.dimensions.RegisterDimensions;

import micdoodle8.mods.galacticraft.api.galaxies.CelestialBody;
import micdoodle8.mods.galacticraft.api.galaxies.Moon;
import micdoodle8.mods.galacticraft.core.client.gui.screen.GuiCelestialSelection;

@Mixin(value = GuiCelestialSelection.class, remap = false)
public abstract class AntimoniaMapMixin {

    @Shadow
    protected Map<CelestialBody, Integer> celestialBodyTicks;

    @Shadow
    protected abstract Vector3f getCelestialBodyPosition(CelestialBody body);

    @Unique
    private final FloatBuffer oth$mapMatrix = BufferUtils.createFloatBuffer(16);

    // GC normally starts each orbit at zero whenever the map opens or resizes.
    @Inject(method = "getCelestialBodyPosition", at = @At("HEAD"), require = 1)
    private void oth$syncOrbit(CelestialBody body, CallbackInfoReturnable<Vector3f> result) {
        if (body != RegisterDimensions.planetAntimonia && body != RegisterDimensions.planetRoss123b
            && body != RegisterDimensions.moonRoss123bBlackMoon) return;
        WorldClient world = Minecraft.getMinecraft().theWorld;
        if (world != null) {
            celestialBodyTicks.put(body, (int) (world.getTotalWorldTime() % RegisterDimensions.SYSTEM_PERIOD_TICKS));
        }
    }

    // GC omits moons in the overview. Use its own position and billboard, without adding a new click target.
    @Inject(method = "drawCelestialBodies", at = @At("RETURN"), require = 1)
    private void oth$showBlackMoon(Matrix4f worldMatrix,
        CallbackInfoReturnable<HashMap<CelestialBody, Matrix4f>> result) {
        Moon moon = RegisterDimensions.moonRoss123bBlackMoon;
        Map<CelestialBody, Matrix4f> drawn = result.getReturnValue();
        if (moon == null || !drawn.containsKey(moon.getParentPlanet()) || drawn.containsKey(moon)) return;

        Vector3f position = getCelestialBodyPosition(moon);
        oth$mapMatrix.clear();
        worldMatrix.store(oth$mapMatrix);
        oth$mapMatrix.flip();
        GL11.glPushAttrib(
            GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT
                | GL11.GL_ENABLE_BIT
                | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_LIGHTING_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glMultMatrix(oth$mapMatrix);
            GL11.glTranslatef(position.x, position.y, position.z);
            GL11.glRotatef(45, 0, 0, 1);
            GL11.glRotatef(-55, 1, 0, 0);
            GL11.glColor4f(1, 1, 1, 1);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(moon.getBodyIcon());
            ((GuiCelestialSelection) (Object) this)
                .drawTexturedModalRect(-0.5F, -0.5F, 1, 1, 0, 0, 16, 16, false, false, 16, 16);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
