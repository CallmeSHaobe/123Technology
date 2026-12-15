package com.newmaa.othtech.client.effects;

import static com.newmaa.othtech.client.effects.BlackSunAnimation.ramp;
import static com.newmaa.othtech.client.effects.BlackSunJetRenderer.CORE_Y;

import net.minecraft.client.renderer.culling.Frustrum;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.machine.machineclass.blacksun.BlackSunRuntime;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

/** Local axes of the south-facing prototypes: +Z points towards the front, +Y is up. */
@SideOnly(Side.CLIENT)
public final class BlackSunClientEffects extends MachineEffects.Source {

    private static final int[] HEIGHT = { 17, 41, 28, 14 };
    private static final int[] DEPTH = { 10, 41, 48, 6 };
    private static final int[] ORIGIN_Y = { 20, 46, 33, 20 };
    private static final BlackSunShader.Lens LENS = new BlackSunShader.Lens();
    private static final BlackSunShader.Matter MATTER = new BlackSunShader.Matter();

    private final BlackSunRuntime runtime;
    private final BlackSunAnimation state = new BlackSunAnimation();
    private final double phase;
    private final AxisAlignedBB[] parts;
    private final double[] opacity;
    private ForgeDirection facing;
    private double x, y, z, angle;
    private int mask;

    public static void track(IMetaTileEntity machine, BlackSunRuntime runtime, IGregTechTileEntity base) {
        MachineEffects.register(base, machine, () -> new BlackSunClientEffects(machine, runtime, base));
    }

    public static void invalidate() {
        LENS.invalidate();
        MATTER.invalidate();
    }

    private BlackSunClientEffects(IMetaTileEntity machine, BlackSunRuntime runtime, IGregTechTileEntity base) {
        super(base, machine);
        this.runtime = runtime;
        phase = Math.floorMod(base.getXCoord() * 13 + base.getZCoord() * 17, 101) * .061;
        parts = new AxisAlignedBB[runtime.kind() == 2 ? 5 : runtime.kind() == 1 ? 2 : 1];
        opacity = new double[parts.length];
    }

    @Override
    void tick() {
        int kind = runtime.kind();
        double mass = kind == 2 ? runtime.displayedMass() : 0;
        state.tick(runtime.effectsEnabled(), base.isActive() && (kind != 2 || mass > 0), mass);
        if (!state.visible()) return;
        ForgeDirection front = base.getFrontFacing();
        double cx = base.getXCoord() + .5 - front.offsetX * DEPTH[kind];
        double cy = base.getYCoord() + .5 + HEIGHT[kind];
        double cz = base.getZCoord() + .5 - front.offsetZ * DEPTH[kind];
        if (front == facing && x == cx && y == cy && z == cz) return;
        facing = front;
        x = cx;
        y = cy;
        z = cz;
        angle = Math.toDegrees(Math.atan2(front.offsetX, front.offsetZ));
        // Bounds are relative to the render origin, not the base of the exported structure.
        if (kind == 0) parts[0] = box(27, -16, 16, -11, 11);
        if (kind == 1) {
            parts[0] = box(32, -25, 44, -33, 33);
            parts[1] = box(7, -42, -38, 40, 42);
        }
        if (kind == 3) parts[0] = box(35, -21, 11, -6, 13);
        if (kind == 2) {
            parts[0] = box(11, CORE_Y - 11, CORE_Y + 11, -11, 11);
            // The jet tip and the three arm shoulders can stay in view when the horizon is offscreen.
            // Include the flared plume above the upper gate and the eight segments on the base ring.
            parts[1] = box(18, CORE_Y, CORE_Y + 77, -25, 13);
            parts[2] = box(9, CORE_Y - 30, CORE_Y, -9, 9);
            parts[3] = box(43, -15, 30, -37, 37);
            parts[4] = box(3, -26, -24, 48, 49);
        }
    }

    private AxisAlignedBB box(double halfWidth, double bottom, double top, double back, double front) {
        double mid = (front + back) * .5;
        double depth = (front - back) * .5;
        double cx = x + facing.offsetX * mid;
        double cz = z + facing.offsetZ * mid;
        double dx = facing.offsetX == 0 ? halfWidth : depth;
        double dz = facing.offsetZ == 0 ? halfWidth : depth;
        return AxisAlignedBB.getBoundingBox(cx - dx, y + bottom, cz - dz, cx + dx, y + top, cz + dz);
    }

    @Override
    double select(Frustrum frustum, double cameraX, double cameraY, double cameraZ) {
        if (!runtime.effectsEnabled() || !state.visible() || (runtime.kind() != 2 && !state.reacting()))
            return Double.POSITIVE_INFINITY;
        double closest = Double.POSITIVE_INFINITY;
        mask = 0;
        int count = state.reacting() ? parts.length : 1;
        for (int i = 0; i < count; i++) {
            AxisAlignedBB box = parts[i];
            opacity[i] = 0;
            double dx = Math.max(0, Math.max(box.minX - cameraX, cameraX - box.maxX));
            double dy = Math.max(0, Math.max(box.minY - cameraY, cameraY - box.maxY));
            double dz = Math.max(0, Math.max(box.minZ - cameraZ, cameraZ - box.maxZ));
            double squared = dx * dx + dy * dy + dz * dz;
            if (squared >= 160 * 160 || !frustum.isBoundingBoxInFrustum(box)) continue;
            double dist = Math.sqrt(squared);
            closest = Math.min(closest, dist);
            opacity[i] = BlackSunAnimation.fade(dist);
            mask |= 1 << i;
        }
        return closest;
    }

    @Override
    boolean volumeShader() {
        return runtime.kind() == 1;
    }

    @Override
    boolean draw(double cameraX, double cameraY, double cameraZ, double time, float partial, boolean detail,
        boolean advanced) {
        time += phase;
        GL11.glTranslated(x - cameraX, y - cameraY, z - cameraZ);
        GL11.glRotated(angle, 0, 1, 0);
        double power = state.power(partial);
        if (runtime.kind() != 2) {
            GL11.glTranslated(0, -ORIGIN_Y[runtime.kind()], 0);
            double fade = runtime.kind() == 1 ? Math.max(opacity[0], opacity[1]) : opacity[0];
            return BlackSunProcessorRenderer
                .draw(runtime.kind(), runtime.tier(), time, power * fade, detail, advanced ? MATTER : null, mask);
        }
        double ignition = state.ignition(partial);
        double radius = state.radius(partial);
        int partsMask = mask >> 1;
        double jets = ramp(ignition, .70, 1);
        // The shadow hides the polar roots. Render the outer disk after depth is established so its
        // near arc can cross the silhouette while its far arc disappears behind the horizon.
        BlackSunJetRenderer.draw(
            time,
            radius,
            power,
            detail,
            partsMask & ~BlackSunJetRenderer.ARMS,
            opacity[1] * jets,
            opacity[2] * jets,
            0,
            opacity[4]);
        boolean usedLens = false;
        if ((mask & 1) != 0) {
            GL11.glTranslated(0, CORE_Y, 0);
            usedLens = drawCore(
                cameraX,
                cameraY - CORE_Y,
                cameraZ,
                time,
                radius,
                power * ramp(ignition, .62, 1),
                opacity[0] * state.presence(partial),
                ignition,
                detail,
                advanced);
            GL11.glTranslated(0, -CORE_Y, 0);
        }
        BlackSunJetRenderer.draw(
            time,
            radius,
            power,
            detail,
            partsMask & BlackSunJetRenderer.ARMS,
            0,
            0,
            opacity[3] * ramp(ignition, .16, .41),
            0);
        return usedLens;
    }

    private boolean drawCore(double cameraX, double cameraY, double cameraZ, double time, double radius,
        double reaction, double alpha, double ignition, boolean detail, boolean advanced) {
        if (ignition < .82) BlackSunGeometry.ignite(time, ignition, alpha, detail);
        alpha *= ramp(ignition, .60, .69);
        if (alpha <= 0) return false;
        if (advanced && LENS.draw(time, radius, reaction, alpha)) return true;
        double dx = cameraX - x, dz = cameraZ - z;
        BlackSunGeometry.hole(
            time,
            radius,
            reaction,
            alpha,
            detail,
            dx * facing.offsetZ - dz * facing.offsetX,
            cameraY - y,
            dx * facing.offsetX + dz * facing.offsetZ);
        return false;
    }
}
