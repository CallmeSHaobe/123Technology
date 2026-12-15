package com.newmaa.othtech.common.render.materials;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.IdentityHashMap;
import java.util.Map;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.GTMod;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IGT_ItemWithMaterialRenderer;
import gregtech.api.util.client.ResourceUtils;
import gregtech.common.render.items.GeneratedMaterialRenderer;

/** Reuse GT's selected item layers, including NONE fallbacks. Never modify the shared SHINY atlas. */
@SideOnly(Side.CLIENT)
public final class RenderSolaron extends GeneratedMaterialRenderer {

    private static final double[][] SPARKS = { { 2.2, 8, 7.1, .01 }, { 10.7, 4.1, 5.5, .36 }, { 14.4, 8.7, 7.9, .64 },
        { 6, 5.5, 6.1, .82 } };

    private final Map<IIcon, SolaronSurface> surfaces = new IdentityHashMap<>();

    public void clear() {
        surfaces.clear();
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        if (type == ItemRenderType.INVENTORY && stack.getItem() instanceof IGT_ItemWithMaterialRenderer item) {
            int meta = stack.getItemDamage();
            IIcon icon = item.getIcon(meta, 0);
            if (icon != null && (!item.requiresMultipleRenderPasses() || item.getRenderPasses(meta) == 1)) {
                // Cache failed lookups too. Animated and higher-resolution packs retain GT's normal renderer.
                if (!surfaces.containsKey(icon)) {
                    surfaces.put(icon, load(icon, item.getOverlayIcon(meta, 0), item.getRGBa(stack)));
                }
                SolaronSurface surface = surfaces.get(icon);
                if (surface != null) {
                    int tick = (int) GTMod.clientProxy()
                        .getAnimationRenderTicks();
                    surface.update(tick);
                    draw(surface, tick);
                    return;
                }
            }
        }
        super.renderItem(type, stack, data);
    }

    private static SolaronSurface load(IIcon icon, IIcon overlay, short[] tint) {
        try {
            String path = icon.getIconName();
            String form = path.substring(path.lastIndexOf('/') + 1);
            if (!switch (form) {
                case "ingot", "plate", "dust", "crushed", "crushedPurified", "oreRaw" -> true;
                default -> false;
            }) return null;
            int[] body = pixels(icon);
            if (body == null) return null;
            int[] top = null;
            if (overlay != null && overlay != Textures.InvisibleIcon.INVISIBLE_ICON) {
                top = pixels(overlay);
                if (top == null) return null;
            }
            return new SolaronSurface(form, body, top, tint);
        } catch (IOException | IllegalArgumentException e) {
            // A procedural resource-pack sprite need not have a matching PNG on disk.
            return null;
        }
    }

    private static int[] pixels(IIcon icon) throws IOException {
        // Vanilla discards static frame data before TextureStitchEvent.Post.
        if (icon.getIconWidth() != 16 || icon.getIconHeight() != 16) return null;
        ResourceLocation name = new ResourceLocation(icon.getIconName());
        ResourceLocation location = ResourceUtils
            .getCompleteItemTextureResourceLocation(name.getResourceDomain(), name.getResourcePath());
        try (InputStream in = Minecraft.getMinecraft()
            .getResourceManager()
            .getResource(location)
            .getInputStream()) {
            BufferedImage image = ImageIO.read(in);
            if (image == null || image.getWidth() != 16 || image.getHeight() != 16) return null;
            return image.getRGB(0, 0, 16, 16, null, 0, 16);
        }
    }

    private static void draw(SolaronSurface surface, int tick) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT);
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            for (int i = 0; i < surface.halo.length; i++) {
                int glow = surface.halo[i];
                if (glow == 0) continue;
                t.setColorRGBA(255, 190 + glow * 33 / 255, 28, (int) (glow * surface.opacity));
                quad(t, (i % SolaronSurface.HALO_SIZE) * .5 - 2, (i / SolaronSurface.HALO_SIZE) * .5 - 2, .5, .5);
            }
            if (surface.swell > .25) {
                t.setColorRGBA(255, 213, 38, (int) (surface.swell * 243));
                quad(t, surface.lipX + .12, surface.lipY + 1, .76, .93 * surface.swell);
            }
            for (double[] spark : SPARKS) {
                double progress = (tick % 60 / 60.0 + spark[3]) % 1;
                double strength = Math.pow(Math.sin(progress * Math.PI), 1.7);
                double x = spark[0] + .58 * Math.sin(surface.phase * 2 + spark[3] * 2 * Math.PI);
                double y = spark[1] - spark[2] * progress;
                double size = .23 + .38 * strength;
                t.setColorRGBA(255, 228, 92, (int) (238 * strength));
                quad(t, x, y, size, size);
            }
            // The cached body already includes the original, unmodulated overlay. Draw it exactly once.
            for (int i = 0; i < surface.pixels.length; i++) {
                int argb = surface.pixels[i];
                if ((argb >>> 24) == 0) continue;
                t.setColorRGBA_I(argb & 0xffffff, argb >>> 24);
                quad(t, i % 16, i / 16, 1, 1);
            }
            t.draw();
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static void quad(Tessellator t, double x, double y, double w, double h) {
        t.addVertex(x, y + h, .001);
        t.addVertex(x + w, y + h, .001);
        t.addVertex(x + w, y, .001);
        t.addVertex(x, y, .001);
    }
}
