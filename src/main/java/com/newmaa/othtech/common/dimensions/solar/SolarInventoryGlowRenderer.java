package com.newmaa.othtech.common.dimensions.solar;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.item.itemMisc.ItemBlackSunComponent;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.GTMod;

/** Atlas-local inventory effects. Leave equipment, world drops and other component metadata to Forge. */
@SideOnly(Side.CLIENT)
final class SolarInventoryGlowRenderer implements IItemRenderer {

    private static final String[] GRADES = { "chipped", "flawed", "crystal", "flawless", "exquisite" };
    private static final IIcon[] HALOS = new IIcon[GRADES.length];
    private static IIcon flower;
    private static IIcon star;
    private static final int FIRST_GEM = 3;
    private final double flowerY;

    private SolarInventoryGlowRenderer(double flowerY) {
        this.flowerY = flowerY;
    }

    static void register() {
        MinecraftForgeClient.registerItemRenderer(
            ItemBlackSunComponent.part(FIRST_GEM, 1)
                .getItem(),
            new SolarInventoryGlowRenderer(0));
        MinecraftForgeClient
            .registerItemRenderer(Item.getItemFromBlock(SolarCoreLoader.FLORA[0]), new SolarInventoryGlowRenderer(6.5));
        MinecraftForgeClient
            .registerItemRenderer(Item.getItemFromBlock(SolarCoreLoader.FLORA[4]), new SolarInventoryGlowRenderer(7.5));
    }

    // Forge binds the block atlas for the flowers and the item atlas for the gems before renderItem.
    static void stitch(TextureMap map) {
        String prefix = OTHTechnology.MODID + ":";
        if (map.getTextureType() == 0) {
            flower = map.registerIcon(prefix + "solarworld/flower_core");
        } else if (map.getTextureType() == 1) {
            for (int i = 0; i < GRADES.length; i++) {
                HALOS[i] = map.registerIcon(prefix + "blacksun/halo_" + GRADES[i]);
            }
            star = map.registerIcon(prefix + "blacksun/crystal_star");
        }
    }

    @Override
    public boolean handleRenderType(ItemStack stack, ItemRenderType type) {
        if (type != ItemRenderType.INVENTORY) return false;
        int meta = stack.getItemDamage();
        if (flowerY > 0) return meta == 0 && flower != null;
        int grade = meta - FIRST_GEM;
        return grade >= 0 && grade < GRADES.length && HALOS[grade] != null;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack stack, ItemRendererHelper helper) {
        return false;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        IIcon body = stack.getIconIndex();
        if (body == null) return;
        int tick = Math.floorMod(
            (int) GTMod.clientProxy()
                .getAnimationRenderTicks(),
            160);
        double pulse = Math.sin(tick * Math.PI / 40);
        int grade = stack.getItemDamage() - FIRST_GEM;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT);
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            if (flowerY == 0) {
                sprite(t, HALOS[grade], 8, 8, 20, .19 + grade * .07 + .04 * pulse);
            }
            sprite(t, body, 8, 8, 16, 1);
            if (flowerY > 0) {
                // Light only the central facets. Keep the petal tips and stems distinct.
                sprite(t, flower, 8, flowerY, 12, .31 + .06 * pulse);
            } else if (grade == GRADES.length - 1 && star != null) {
                double phase = (tick - 35) / 6.8;
                double flash = Math.exp(-phase * phase);
                if (flash > .018) sprite(t, star, 11.85, 3.05, 4 + 4 * flash, flash);
            }
            t.draw();
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static void sprite(Tessellator t, IIcon icon, double x, double y, double size, double opacity) {
        double r = size * .5;
        t.setColorRGBA(255, 255, 255, (int) (255 * opacity));
        t.addVertexWithUV(x - r, y + r, 0, icon.getMinU(), icon.getMaxV());
        t.addVertexWithUV(x + r, y + r, 0, icon.getMaxU(), icon.getMaxV());
        t.addVertexWithUV(x + r, y - r, 0, icon.getMaxU(), icon.getMinV());
        t.addVertexWithUV(x - r, y - r, 0, icon.getMinU(), icon.getMinV());
    }
}
