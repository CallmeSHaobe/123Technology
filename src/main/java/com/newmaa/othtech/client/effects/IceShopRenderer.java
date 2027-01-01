package com.newmaa.othtech.client.effects;

import static com.newmaa.othtech.common.machine.icecream.IceShopFront.*;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.nio.FloatBuffer;
import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.world.WorldEvent;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;

import com.newmaa.othtech.common.machine.OTEIceCreamMachine;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.util.GTUtility;

/** Solid trim and readable signs are independent of the animated machine effects budget. */
@SideOnly(Side.CLIENT)
public final class IceShopRenderer {

    private static final Map<IGregTechTileEntity, Snapshot> SHOPS = new IdentityHashMap<>();
    private static final CounterDisplay DISPLAY = new CounterDisplay();
    private static final int MINT = 0x78FFCC, GOLD = 0xFFCE67, RED = 0xFF6955, CREAM = 0xFFE3AE;
    private static final float WINDOW = 1.78F, BADGE = .94F, SIGN_DEPTH = .68F;

    public static void invalidate() {
        DISPLAY.invalidate();
    }

    public static void receive(Snapshot state) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.func_152344_a(() -> {
            World world = mc.theWorld;
            if (world == null || world.provider.dimensionId != state.dimension
                || !world.blockExists(state.x, state.y, state.z)) return;
            if (!(world.getTileEntity(state.x, state.y, state.z) instanceof IGregTechTileEntity base)) return;
            if (state.status < 0 || !(base.getMetaTileEntity() instanceof OTEIceCreamMachine)) SHOPS.remove(base);
            else SHOPS.put(base, state);
        });
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (event.world.isRemote) SHOPS.keySet()
            .removeIf(base -> base.getWorld() == event.world);
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        if (SHOPS.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        World world = mc.theWorld;
        Entity camera = mc.renderViewEntity;
        if (world == null || camera == null) return;
        SHOPS.keySet()
            .removeIf(
                base -> base.getWorld() != world || base.isDead()
                    || !(base.getMetaTileEntity() instanceof OTEIceCreamMachine)
                    || !world.blockExists(base.getXCoord(), base.getYCoord(), base.getZCoord())
                    || world.getTileEntity(base.getXCoord(), base.getYCoord(), base.getZCoord()) != base);
        if (SHOPS.isEmpty()) return;
        MovingObjectPosition inspection = inspectionTarget(mc);
        float partial = event.partialTicks;
        double eyeX = camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * partial;
        double eyeY = camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * partial;
        double eyeZ = camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * partial;
        boolean fx = MachineEffectSettings.quality() != MachineEffectSettings.Quality.OFF
            && ShaderPackStatus.current() == ShaderPackStatus.OFF;
        float seconds = ((MachineEffects.clientTicks() % 24000) + partial) * .05F;
        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glCullFace(GL11.GL_BACK);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            for (Map.Entry<IGregTechTileEntity, Snapshot> entry : SHOPS.entrySet()) {
                Snapshot s = entry.getValue();
                ForgeDirection face = entry.getKey()
                    .getFrontFacing();
                if (face.offsetX == 0 && face.offsetZ == 0) continue;
                double x = s.x + .5 - eyeX;
                double y = s.y - eyeY;
                double z = s.z + .5 - eyeZ;
                if (x * x + y * y + z * z > 64 * 64) continue;
                GL11.glPushMatrix();
                try {
                    GL11.glTranslated(x, y, z);
                    GL11.glRotated(Math.toDegrees(Math.atan2(face.offsetX, face.offsetZ)), 0, 1, 0);
                    if (s.decorTier == 1 || s.decorTier == 2) {
                        GL11.glDepthMask(true);
                        GL11.glEnable(GL11.GL_CULL_FACE);
                        GL11.glEnable(GL11.GL_TEXTURE_2D);
                        GL11.glDisable(GL11.GL_BLEND);
                        int port = inspection == null || inspection.sideHit != face.ordinal() ? 0
                            : IceShopModel.port(
                                inspection.blockX - s.x,
                                inspection.blockY - s.y,
                                inspection.blockZ - s.z,
                                face.offsetX,
                                face.offsetZ);
                        IceShopMesh.draw(mc, s, face, port);
                    }
                    // Only the numbers are one-sided. Keep the walls and canopy visible from every direction.
                    if (x * face.offsetX + z * face.offsetZ >= -SIGN_DEPTH) continue;
                    GL11.glDepthMask(false);
                    GL11.glDisable(GL11.GL_CULL_FACE);
                    GL11.glEnable(GL11.GL_BLEND);
                    GL11.glTranslatef(0, 1.48F, SIGN_DEPTH);
                    draw(mc.fontRenderer, s, fx, seconds);
                } finally {
                    GL11.glPopMatrix();
                }
            }
        } finally {
            GL11.glPopAttrib();
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    // Inspection is local to one targeted hatch. It never consumes a click or activates the wrench.
    private static MovingObjectPosition inspectionTarget(Minecraft mc) {
        MovingObjectPosition hit = mc.objectMouseOver;
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
            || mc.thePlayer == null
            || mc.thePlayer.getHeldItem() == null) return null;
        return GTUtility.isStackInList(mc.thePlayer.getHeldItem(), GregTechAPI.sWrenchList) ? hit : null;
    }

    private static void draw(FontRenderer font, Snapshot s, boolean fx, float seconds) {
        boolean alert = s.status == FAULT || s.status == REVIEW;
        int ink = alert ? RED : s.status == PAUSED ? CREAM : s.status == MAKING ? GOLD : MINT;
        String key = switch (s.status) {
            case REVIEW -> "review";
            case FAULT -> "fault";
            case PAUSED -> "closed";
            default -> s.automatic ? "auto" : s.status == MAKING ? "making" : "open";
        };
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        boolean advanced = fx && DISPLAY.draw(s, ink, seconds, alert);
        if (!advanced) {
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            panel(t, -1.5F, WINDOW, s.left < 0 ? CREAM : ink);
            panel(t, 1.5F, WINDOW, s.right < 0 ? CREAM : ink);
            panel(t, 0, BADGE, ink);
            t.draw();
        }
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
        label(font, text("ote.icm.front." + key), 0, .77F, .18F, ink);
        number(font, -1.5F, s.left, ink, advanced);
        number(font, 1.5F, s.right, ink, advanced);
    }

    private static void number(FontRenderer font, float x, int value, int ink, boolean advanced) {
        if (value < 0) label(font, text("ote.icm.front.closed"), x, 1.15F, .23F, CREAM);
        else if (!advanced || value > 999) {
            String number = value == 0 ? "---" : (value < 10 ? "00" : value < 100 ? "0" : "") + value;
            label(font, number, x, 1.15F, .32F, ink);
        }
    }

    private static void label(FontRenderer font, String value, float x, float width, float height, int color) {
        int pixels = font.getStringWidth(value);
        if (pixels <= 0) return;
        float scale = Math.min(height / font.FONT_HEIGHT, width / pixels);
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(x, 0, .003F);
            GL11.glScalef(scale, -scale, scale);
            GL11.glTranslatef(-.5F * pixels, -.5F * (font.FONT_HEIGHT - 1), 0);
            font.drawString(value, 0, 0, color);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private static void panel(Tessellator t, float x, float width, int ink) {
        rect(t, x, 0, width, .56F, 0x4D2930);
        rect(t, x, .012F, width - .04F, .51F, 0xFDE6B9);
        rect(t, x, .012F, width - .11F, .44F, 0x1D222C);
        if (width == WINDOW) {
            rect(t, x - .71F, 0, .105F, .105F, ink);
            rect(t, x + .71F, 0, .105F, .105F, ink);
        } else rect(t, x, -.15F, .35F, .035F, ink);
    }

    private static void rect(Tessellator t, float x, float y, float width, float height, int color) {
        float w = width / 2, h = height / 2;
        t.setColorOpaque_I(color);
        t.addVertex(x - w, y - h, 0);
        t.addVertex(x + w, y - h, 0);
        t.addVertex(x + w, y + h, 0);
        t.addVertex(x - w, y + h, 0);
    }

    private static final class CounterDisplay extends ClientShaderPass {

        private int orders, signal;
        private int left, right, color;
        private float pulse;

        CounterDisplay() {
            super("icecream/counter", false);
        }

        boolean draw(Snapshot s, int ink, float seconds, boolean alert) {
            left = s.left;
            right = s.right;
            color = ink;
            pulse = alert ? .65F + .35F * (float) Math.cos(seconds * Math.PI * 2) : 1;
            return renderPass();
        }

        @Override
        protected void link() {
            orders = location("orders");
            signal = location("signal");
        }

        @Override
        protected void paint(FloatBuffer view) {
            GL20.glUniform2i(orders, left, right);
            GL20.glUniform4f(
                signal,
                (color >> 16 & 255) / 255F,
                (color >> 8 & 255) / 255F,
                (color & 255) / 255F,
                pulse);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 18);
        }
    }
}
