package com.newmaa.othtech.common.dimensions.corona;

import java.util.concurrent.atomic.AtomicReference;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.common.dimensions.ross123b.WorldProviderRoss123b;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Packet handling never touches the client world. A sample expires when leaving the campus. */
@SideOnly(Side.CLIENT)
public final class CoronaClientEffects {

    private static final AtomicReference<CoronaSignalPacket> INBOX = new AtomicReference<>();
    private static final int Y = CoronaSites.GROUND + 4;
    private static final int END = InstituteEventHandler.END;
    private static final double TAU = Math.PI * 2;
    private CoronaSignalPacket current;
    private World world;
    private int ticks;
    private int elapsed;

    static void accept(CoronaSignalPacket message) {
        INBOX.set(message);
    }

    private int age() {
        if (current.age < 0) return -1;
        return Math.min(END, current.age + elapsed);
    }

    private static int phase(int age) {
        if (age < 0) return 0;
        if (age < 300) return 1;
        if (age < 900) return 2;
        if (age < 1800) return 3;
        if (age < 3000) return 4;
        if (age < END) return 5;
        return 6;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft client = Minecraft.getMinecraft();
        if (client.isGamePaused()) return;
        CoronaSignalPacket update = INBOX.getAndSet(null);
        if (world != client.theWorld || elapsed >= 60) {
            current = null;
            world = client.theWorld;
        }
        EntityPlayer player = client.thePlayer;
        if (player == null || world == null || !(world.provider instanceof WorldProviderRoss123b)) return;
        ticks++;
        if (update != null) {
            current = update;
            elapsed = 0;
        } else elapsed++;
        if (current == null) return;
        double distance = player.getDistanceSq(current.x + .5, Y + .5, current.z + .5);
        if (distance > 260 * 260) {
            current = null;
            return;
        }
        int stage = phase(age());
        if (distance > 96 * 96 || stage < 2 || client.gameSettings.particleSetting == 2) return;
        int count = stage == 6 ? 1 : stage;
        for (int i = 0; i < count; i++) {
            double a = (ticks * 17L + current.x + current.z + 29 * i) * .745;
            double h = .85 * Math.cos(ticks * .19 + 13 * i);
            double r = Math.sqrt(1 - h * h);
            double x = Math.sin(a) * r;
            double z = Math.cos(a) * r;
            double speed = stage == 5 ? .65 : .23;
            world.spawnParticle(
                i % 3 == 2 ? "largesmoke" : "flame",
                current.x + .5 + x * 13,
                Y + .5 + h * 13,
                current.z + .5 + z * 13,
                x * speed,
                h * speed,
                z * speed);
        }
    }

    @SubscribeEvent
    public void hud(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft client = Minecraft.getMinecraft();
        if (client.gameSettings.hideGUI || client.theWorld != world
            || world == null
            || !(world.provider instanceof WorldProviderRoss123b)
            || client.thePlayer == null) return;
        EntityPlayer player = client.thePlayer;
        ItemStack stack = player.getHeldItem();
        if (stack == null || stack.getItem() != CoronaLoader.LOCATOR || !stack.hasTagCompound()) return;
        NBTTagCompound tag = stack.getTagCompound();
        if (!tag.hasKey("LastTower")) return;
        int mid = event.resolution.getScaledWidth() / 2;
        int top = 9;
        double dx = tag.getInteger("SignalX") + .5 - player.posX;
        double dz = tag.getInteger("SignalZ") + .5 - player.posZ;
        int distance = (int) Math.sqrt(dx * dx + dz * dz);
        double angle = MathHelper.wrapAngleTo180_double(Math.toDegrees(Math.atan2(-dx, dz)) - player.rotationYaw);
        String direction = Math.abs(angle) < 5 || distance < 3 ? "|" : angle < 0 ? "<<" : ">>";
        String label = StatCollector.translateToLocalFormatted("oth.corona.bearing", direction, distance);
        panel(client.fontRenderer, mid, top, label, 0x8FEAE5);
        Gui.drawRect(mid - 60, top + 12, mid + 61, top + 13, 0x9A8DB8C1);
        Gui.drawRect(mid, top + 10, mid + 1, top + 15, 0xFFDFE7EF);
        int bearing = mid + (int) (angle / 3);
        Gui.drawRect(bearing - 1, top + 11, bearing + 2, top + 14, 0xFFFFC858);
    }

    private static void panel(FontRenderer font, int mid, int y, String text, int color) {
        int left = mid - font.getStringWidth(text) / 2;
        Gui.drawRect(left - 5, y - 3, mid * 2 - left + 5, y + 10, 0xB5091320);
        font.drawStringWithShadow(text, left, y, color);
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        Entity view = client.renderViewEntity;
        if (current == null || client.theWorld != world || view == null) return;
        float p = event.partialTicks;
        double x = current.x + .5 - (view.lastTickPosX + (view.posX - view.lastTickPosX) * p);
        double y = Y + .5 - (view.lastTickPosY + (view.posY - view.lastTickPosY) * p);
        double z = current.z + .5 - (view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * p);
        if (x * x + y * y + z * z > 220 * 220) return;
        int age = age();
        double t = ticks + p + (current.x ^ current.z) % 100;
        double leak = Math.max(0, Math.min(1, (age - 300) / 2000D));
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_LINE_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glLineWidth(1.5F);
            if (age < 3000) {
                float blink = age < 0 ? .55F : (float) (.5 + .35 * Math.cos(t * .23));
                GL11.glColor4f(age < 0 ? .15F : 1F, age < 0 ? .84F : .28F, age < 0 ? 1F : .11F, blink);
                for (int i = 0; i < 3; i++) {
                    GL11.glPushMatrix();
                    GL11.glRotated(i * 60 + t * .35, 0, 1, 0);
                    GL11.glRotated(34 + 17 * i, 1, 0, 0);
                    ring(13 + leak * 3, t * .03 + i, TAU * (1 - leak * .75));
                    GL11.glPopMatrix();
                }
            }
            if (leak > 0) {
                GL11.glRotated(t * .42, 0, 1, 0);
                for (int i = 0; i < 9; i++) {
                    GL11.glRotated(67, 1, .5, 0);
                    flare(i * 17 + t * .025, leak);
                }
                if (age >= 1800 && age < END) {
                    double pulse = ((age + p) % 120) / 120;
                    GL11.glColor4d(1, .63, .22, .85 * (1 - pulse));
                    ring(13 + pulse * 59, 0, TAU);
                }
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static void ring(double radius, double start, double length) {
        GL11.glBegin(GL11.GL_LINE_STRIP);
        for (int i = 0; i <= 96; i++) {
            double a = start + length * i / 96;
            GL11.glVertex3d(Math.cos(a) * radius, 0, Math.sin(a) * radius);
        }
        GL11.glEnd();
    }

    private static void flare(double t, double strength) {
        GL11.glBegin(GL11.GL_QUAD_STRIP);
        for (int i = 0; i <= 72; i++) {
            double a = TAU * i / 72;
            double wave = Math.pow(.5 + .5 * Math.sin(5 * a + t), 4);
            double r = 12 + strength * (1.4 + 4 * wave + .5 * Math.cos(19 * a - 3 * t));
            double x = Math.cos(a);
            double z = Math.sin(a);
            GL11.glColor4d(1, .64, .22, strength * .72);
            GL11.glVertex3d(11.4 * x, 0, 11.4 * z);
            GL11.glColor4d(1, .18, .02, 0);
            GL11.glVertex3d(r * x, wave, r * z);
        }
        GL11.glEnd();
    }
}
