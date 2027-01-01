package com.newmaa.othtech.client.effects;

import static com.newmaa.othtech.client.effects.MicrocosmGeometry.TAU;
import static com.newmaa.othtech.client.effects.MicrocosmGeometry.color;
import static com.newmaa.othtech.client.effects.MicrocosmGeometry.sprite;
import static java.lang.Math.cos;
import static java.lang.Math.sin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.client.effects.MachineEffectSettings.Quality;
import com.newmaa.othtech.client.effects.MicrocosmGeometry.Layer;
import com.newmaa.othtech.client.effects.MicrocosmGeometry.Plane;
import com.newmaa.othtech.client.effects.MicrocosmGeometry.Sphere;
import com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmAnimation;
import com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmAnimation.Stage;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import tectech.thing.block.TileEntityEyeOfHarmony;

/** One instantaneous sample. No particle history, tile references or client-local clock survive the draw. */
@SideOnly(Side.CLIENT)
final class MicrocosmGalaxy {

    private static final ResourceLocation SKY = new ResourceLocation(
        "123technology",
        "textures/model/microcosm/vault.png");
    private static final ResourceLocation DISK = new ResourceLocation(
        "123technology",
        "textures/model/microcosm/spiral.png");
    private static final Tessellator T = Tessellator.instance;
    private static final Sphere[] VAULT = { new Sphere(16), new Sphere(24), new Sphere(30) };
    private static final Sphere[] SUN = { new Sphere(10), new Sphere(12), new Sphere(16) };
    private static final double[] STARS = new double[512];

    static {
        java.util.Random random = new java.util.Random(29769);
        for (int i = 0; i < STARS.length; i++) STARS[i] = random.nextDouble();
    }

    private final Plane disk, gauge;
    private final double phase, turn, variation, opening, closing, seal, spread, light, flash;
    private final int detail, offset;

    static void draw(TileEntityEyeOfHarmony eye, double x, double y, double z, long batch, MicrocosmAnimation frame) {
        // The bus has already interpolated elapsed ticks. Only the block-to-center translation belongs here.
        x += .5;
        y += .5;
        z += .5;
        double distance = Math.sqrt(x * x + y * y + z * z);
        Quality quality = MachineEffectSettings.quality();
        double range = quality == Quality.ULTRA ? 1.8 : quality == Quality.HIGH ? 1.35 : 1;
        int detail = quality == Quality.LOW || distance > 104 * range ? 0 : distance > 54 * range ? 1 : 2;
        int seed = eye.xCoord * 73856093 ^ eye.yCoord * 19349663 ^ eye.zCoord * 83492791;
        seed ^= seed >>> 16;
        new MicrocosmGalaxy(frame, seed, batch, detail).render(x, y, z, Math.max(.001, distance));
    }

    private MicrocosmGalaxy(MicrocosmAnimation frame, int seed, long batch, int detail) {
        this.detail = detail;
        offset = seed & 511;
        // Interleave the 15/45 and 30/60 degree presets. Consecutive batches cannot repeat a roll,
        // and a late join, mode toggle or loop boundary always reconstructs the same orientation.
        int pick = seed ^ Long.hashCode(batch) * 0x9E3779B9;
        pick ^= pick >>> 16;
        int slot = 1 + ((seed ^ (int) batch) & 1) + ((pick >>> 8) & 2);
        double roll = Math.toRadians(15 * slot) * (seed < 0 ? -1 : 1);
        phase = TAU * STARS[offset] + Math.toRadians(15 * ((pick >>> 12) % 24));
        disk = new Plane(roll, .46 + .25 * STARS[pick & 511]);
        gauge = new Plane(-roll, .92);
        double f = frame.fraction;
        opening = frame.stage == Stage.START ? f : 1;
        seal = frame.stage == Stage.SETTLEMENT ? f : 0;
        closing = frame.stage == Stage.CONVERGENCE ? f : frame.stage == Stage.SETTLEMENT ? 1 : 0;
        // A whole turn is the identity for every travelling wave and every orbit group. Both the
        // value and slope of the local variation vanish at the seam, including the last loop.
        double loop = frame.stage == Stage.EVOLUTION ? f : 0;
        turn = TAU * (loop + .25 * (opening - 1 + closing));
        variation = frame.variation * .5 * (1 - cos(TAU * loop));
        flash = ramp(.235, .30, opening) * (1 - ramp(.30, .59, opening));
        spread = (.56 * ramp(.27, .51, opening) + .44 * ramp(.43, 1, opening)) * (1 - ramp(.18, .95, closing));
        light = ramp(0, .13, opening) * (1 - ramp(.38, 1, seal));
    }

    private void render(double x, double y, double z, double distance) {
        if (light <= 0) return;
        float oldX = OpenGlHelper.lastBrightnessX, oldY = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            GL11.glDisable(GL11.GL_LIGHTING);
            // Fixed-function fog would tint black additive texels and reveal the sprite rectangles.
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glDepthMask(false);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            double radius = 11.6 * (.32 + .68 * ramp(.21, .63, opening)) * (1 - .83 * ramp(.12, .92, closing));
            spheres(-x / distance, -y / distance, -z / distance, distance, radius);

            // Additive layers can cross one another in any order. Keep the world's depth and the sun.
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDepthMask(false);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            instruments();
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(DISK);
            T.startDrawingQuads();
            if (spread > .001) {
                arm(0);
                arm(1);
                stars();
                if (distance < radius + 1) interior(radius, distance);
            }
            if (opening < .32) infall();
            if (opening > .24 && opening < .78) ejecta();
            double heat = ramp(.32, .88, closing);
            double glare = light * ramp(.8, 4, distance);
            color(0xFF9939, glare * (.74 + .26 * heat + .26 * flash));
            sprite(0, 0, 0, (1.7 + 4.1 * ramp(.26, .51, opening) - 2.4 * heat + 4.3 * flash) * (1 - .6 * seal), false);
            if (detail > 0) {
                color(0xFFE9A7, glare * (.58 + .36 * heat + .42 * flash));
                sprite(0, 0, 0, (3.8 + 5.2 * flash) * (1 - .5 * seal), true);
            }
            T.draw();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, oldX, oldY);
        }
    }

    private void spheres(double vx, double vy, double vz, double distance, double radius) {
        // The inward faces are also the sky when looking out from the center.
        double sky = ramp(.03, .29, opening) * (1 - ramp(.55, .91, closing));
        if (sky > 0) {
            GL11.glCullFace(GL11.GL_BACK);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(SKY);
            // Only the fully formed far hemisphere occludes more distant cabinets. Never write a
            // transparent shell in front of the disk, or leave a depth silhouette while fading.
            GL11.glDepthMask(sky >= 1);
            // Close to the shell even a narrow outward view between the streams has a moving sky.
            double drift = .009 * sin(turn + phase) * (1 - ramp(radius, radius + 3, distance));
            VAULT[detail].draw(radius, phase / TAU + drift, sky, vx, vy, vz, Layer.SKY);
            GL11.glDepthMask(false);
        }
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        if (sky > 0 && distance > radius) {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            double strength = (.55 + .4 * flash) * sky * ramp(radius, radius + 2, distance);
            VAULT[detail].draw(radius, radius / distance, strength, vx, vy, vz, Layer.LIMB);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        }
        GL11.glCullFace(GL11.GL_FRONT);
        // The photosphere shrinks with its light. Keep it in front of its own flare throughout the fade.
        GL11.glDepthMask(true);
        double sun = .26 - .14 * ramp(.1, .235, opening)
            + .86 * ramp(.24, .38, opening)
            + .70 * flash
            - .72 * ramp(.4, 1, closing);
        sun *= ramp(.65, 2.5, distance);
        SUN[detail].draw(sun * light, 0, light, vx, vy, vz, Layer.SUN);
    }

    // ===================== Spiral and differential rotation =====================

    private double angle(int arm, double u) {
        return phase + arm * Math.PI
            + .064 * sin(turn + phase - TAU * u + arm * 1.8)
            - 5.6 * u
            - 1.65 * (1 - ramp(.3, 1, opening))
            + (4.4 - 2.8 * u) * ramp(.12, 1, closing);
    }

    private void arm(int arm) {
        int steps = 24 + 14 * detail;
        for (int i = 0; i < steps; i++) {
            edge(arm, i / (double) steps, 1);
            edge(arm, (i + 1.0) / steps, -1);
        }
    }

    private void edge(int arm, double u, double side) {
        double a = angle(arm, u);
        double wave = .5 + .5 * cos(turn + phase - TAU * u + arm * 1.8);
        double cluster = arm == 0 ? Math.max(0, 1 - 9 * Math.abs(u - .63)) : 0;
        double alpha = (.57 + .40 * wave + .19 * variation * cluster) * (arm == 0 ? 1 : .82);
        color(arm == 0 ? 0xC8FFFF : 0xE0C5FF, alpha * ramp(.02, .44, spread));
        double r = .68 + 9.46 * u;
        double w = side * (.5 + 1.42 * sin(Math.PI * u) + .42 * u);
        double h = spread * (.24 * sin(2 * a) + .24 * arm - .12);
        disk.ribbon(a, (r - w) * spread, h, .003 + .994 * u, .25 - side * .247);
        disk.ribbon(a, (r + w) * spread, h, .003 + .994 * u, .25 + side * .247);
    }

    private void stars() {
        if (detail == 0) return;
        double fade = ramp(.06, .65, spread);
        for (int i = 0; i < detail * 36; i++) {
            int k = offset + 5 * i;
            double u = .09 + .87 * STARS[k & 511];
            double a = angle(i & 1, u) + .14 * (STARS[(k + 1) & 511] - .5);
            double r = .68 + 9.46 * u + (STARS[(k + 2) & 511] - .5) * 1.48;
            double h = (STARS[(k + 3) & 511] - .5) * (i % 5 == 0 ? 4 : 1.3);
            double size = .15 + .35 * STARS[(k + 4) & 511];
            color(i % 9 == 0 ? 0xFFDE9F : 0xC1EFFF, fade * (.74 + .22 * cos(turn - 8 * u + phase)));
            disk.star(a, r * spread, h * spread, size);
        }
        // Each quartet maps onto itself after a quarter turn. The inner quartet travels twice as far.
        for (int ring = 0; ring < detail + 2; ring++) {
            double u = .18 + .235 * ring;
            double collapse = ramp(.24 * (1 - u), .85 - .24 * u, closing);
            double r = (1.2 + 9.1 * u) * ramp(.24, .93, opening) * (1 - collapse);
            double a = phase + 1.16 * ring + turn * (ring == 0 ? .50 : .25) + 2.8 * collapse;
            color(ring == 0 ? 0xFFE2A3 : 0xBDEEFF, .96 * fade * (1 - collapse));
            for (int j = 0; j < 4; j++) {
                double theta = a + j * TAU / 4;
                disk.star(theta, r, .14 * r * sin(2 * theta + ring), ring == 0 ? .56 : .69);
            }
        }
    }

    // ===================== Interior sky =====================

    private void interior(double radius, double distance) {
        double strength = (1 - ramp(radius - 1, radius + 1, distance)) * ramp(.18, .8, spread);
        // Two high-latitude streams cross the sky even when looking away from the equatorial disk.
        int steps = detail == 0 ? 20 : 40;
        for (int pole = -1; pole <= 1; pole += 2) {
            for (int i = 0; i < steps; i++) {
                skyEdge(i / (double) steps, pole, 1, radius, strength);
                skyEdge((i + 1.0) / steps, pole, -1, radius, strength);
            }
        }
        for (int i = 0; i < 16 + 12 * detail; i++) {
            int k = (offset + 7 * i) & 511;
            double a = phase + 2.4 * i + .08 * sin(turn + i);
            double latitude = 2 * STARS[k] - 1;
            double r = radius * (.74 + .19 * STARS[(k + 1) & 511]);
            color(i % 7 == 0 ? 0xFFE6A5 : 0xAADFFF, strength * (.69 + .25 * cos(turn + i)));
            disk.star(a, r * Math.sqrt(1 - latitude * latitude), latitude * r, .09 + .12 * STARS[(k + 2) & 511]);
        }
    }

    private void skyEdge(double u, int pole, int side, double radius, double strength) {
        double a = phase + TAU * u;
        double latitude = pole * (.72 + .37 * sin(a + pole) + .1 * sin(3 * a - turn));
        color(pole == 1 ? 0xA6ECFF : 0xBDAAFF, strength * (.47 + .14 * cos(turn - a)) * ramp(0, .13, u));
        double low = latitude - side * .32, high = latitude + side * .32;
        disk.ribbon(a, .96 * radius * cos(low), .96 * radius * sin(low), .003 + .994 * u, .25 - side * .247);
        disk.ribbon(a, .96 * radius * cos(high), .96 * radius * sin(high), .003 + .994 * u, .25 + side * .247);
    }

    // ===================== Ignition =====================

    private void infall() {
        for (int lane = 0; lane < 3; lane++) {
            for (int i = 0; i < 6 + 4 * detail; i++) {
                double f = ramp(.005 + i * .006, .21 + i * .006, opening);
                color(lane == 1 ? 0xFFDB96 : 0x94EDFF, sin(Math.PI * f) * (1 - .056 * i));
                disk.star(phase + lane * TAU / 3 + 2.8 * f, 8.8 * (1 - f), (lane - 1) * 3 * (1 - f), .82 - .026 * i);
            }
        }
    }

    private void ejecta() {
        // The heads move fastest just after ignition. Staggered travel and height give the burst depth.
        for (int i = 0; i < 12 + 12 * detail; i++) {
            int k = (offset + 3 * i) & 511;
            double p = Math.max(0, (opening - .24 - .07 * STARS[k]) / .47);
            if (p <= 0 || p >= 1) continue;
            double travel = 1 - (1 - p) * (1 - p);
            double a = phase + i * 2.4 + .67 * travel * travel;
            double r = (.52 + .46 * STARS[(k + 1) & 511]) * 10.7 * travel;
            double h = (STARS[(k + 2) & 511] - .5) * 1.35;
            double size = (.38 + .47 * STARS[k]) * (1 - .5 * travel);
            double alpha = ramp(0, .1, p) * (1 - ramp(.28, 1, p));
            // Sample the white center of the star atlas for tapered, fading trails in the same draw.
            int tint = i % 3 == 0 ? 0x86DBFF : 0xFFD692;
            double tail = r * (.22 + .76 * travel);
            double drift = .27 * travel * (1 - travel);
            color(tint, 0);
            disk.ribbon(a - drift - .005, tail * cos(h), tail * sin(h), .75, .75);
            disk.ribbon(a - drift + .005, tail * cos(h), tail * sin(h), .75, .75);
            color(tint, alpha * .84);
            disk.ribbon(a + .019, r * cos(h), r * sin(h), .75, .75);
            disk.ribbon(a - .019, r * cos(h), r * sin(h), .75, .75);
            color(tint, alpha);
            disk.star(a, r * cos(h), r * sin(h), size);
        }
    }

    private void shockwave() {
        double p = (opening - .24) / .48;
        double wave = ramp(0, .10, p) * (1 - ramp(.21, 1, p));
        double travel = 1 - (1 - p) * (1 - p);
        double r = .45 + 11.6 * travel;
        int steps = 20 + 10 * detail;
        for (int i = 0; i < steps; i++) {
            double a = phase + TAU * i / steps;
            double b = a + TAU / steps;
            color(0xFFDB8F, wave);
            disk.band(a, b, r - .20, r);
            disk.wave(a, b, r * .63, r - .18, wave * .64);
            color(0x82DAFF, wave * .81);
            gauge.band(a, b, .82 * r, .82 * r + .09);
        }
    }

    // ===================== Calibration and sealing =====================

    private void instruments() {
        double align = ramp(.05, .64, opening);
        double close = ramp(.27, .98, closing);
        int steps = 16 + 8 * detail;
        if (seal > .12) {
            double f = (seal - .12) / .88;
            double r = .32 + 11.6 * (1 - (1 - f) * (1 - f));
            T.startDrawingQuads();
            color(0xFFD787, ramp(0, .14, f) * (1 - ramp(.18, 1, f)));
            for (int i = 0; i < 2 * steps; i++) {
                gauge.band(i * Math.PI / steps, (i + 1) * Math.PI / steps, r, r + .15 - .09 * f);
            }
            T.draw();
        } else if (align > 0 && close < 1) {
            T.startDrawingQuads();
            if (opening > .24 && opening < .72) shockwave();
            double radius = (12.52 - .47 * align) * (1 - .95 * close);
            double fade = ramp(0, .42, align) * (1 - ramp(.62, 1, close));
            double length = .32 + 2.06 * align + .75 * close;
            for (int half = 0; half < 2; half++) {
                double start = phase * .32 + half * Math.PI + 1.42 * (align - 1) + 1.95 * close;
                for (int i = 0; i < steps; i++) {
                    double a = start + length * i / steps;
                    double sweep = .5 + .5 * cos(turn - TAU * i / steps + phase);
                    color(0x8AE8FF, fade * (.54 + (.26 + .12 * variation) * sweep * sweep));
                    gauge.band(a, a + length / steps, radius, radius + (detail == 0 ? .19 : .105));
                    if (detail > 0 && i % 2 == 0) {
                        color(0xCBF7FF, .72 * fade);
                        gauge.band(a, a + .009, radius - (i % 8 == 0 ? .37 : .17), radius - .04);
                    }
                }
                color(0xFFE5AD, fade);
                gauge.band(start + length - .04, start + length, radius - .13, radius + .24);
            }
            T.draw();
        }
    }

    private static double ramp(double start, double end, double f) {
        double t = Math.max(0, Math.min(1, (f - start) / (end - start)));
        return t * t * (3 - 2 * t);
    }
}
