package com.newmaa.othtech.client.effects;

import static com.newmaa.othtech.client.effects.WireChamberModel.ramp;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.client.effects.WireChamberFluid.Style;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.Materials;

@SideOnly(Side.CLIENT)
public final class WireChamberRenderer {

    public static final WireChamberRenderer INSTANCE = new WireChamberRenderer();

    private WireChamberRenderer() {}

    private final WireChamberModel model = new WireChamberModel();
    private final WireChamberFluid fluid = new WireChamberFluid(model);
    private final RenderItem icons = new RenderItem();

    /** Client-only stacks for the current recipe. */
    public static final class Workpiece {

        private final ItemStack wire, pipe, pump, product;
        private final FluidStack bath;
        private final Style style;

        public Workpiece(NBTTagCompound tag) {
            wire = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("input0"));
            pipe = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("input1"));
            pump = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("input2"));
            product = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("output"));
            bath = FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("bath"));
            if (bath == null || bath.isFluidEqual(Materials.Helium.getGas(1))) style = Style.HELIUM;
            else if (bath.isFluidEqual(Materials.SpaceTime.getMolten(1))) style = Style.SPACE_TIME;
            else style = Style.LIQUID_HELIUM;
        }
    }

    public void render(double x, double y, double z, double p, boolean brief, Workpiece recipe) {
        FluidStack bath = recipe == null ? null : recipe.bath;
        double merge = ramp(p, .41, .79);
        // Short shots start with streams already converging. Keep the arms and drill parked.
        double appear = brief ? ramp(p, .55, .625) : 1;
        double laser = brief ? 0 : ramp(p, .26, .31) * (1 - ramp(p, .765, .861));
        float lightX = OpenGlHelper.lastBrightnessX, lightY = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(true);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_BLEND);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            model.machinery(brief ? 0 : p, merge, laser);
            if (laser > 0) model.beams(laser, false);
            t.draw();

            if (recipe != null && p >= .90) {
                double rise = ramp(p, .90, .983);
                double size = ramp(p, .90, .932) * (1 - ramp(p, .964, 1));
                item(recipe.product, 0, .51 * rise, size * (brief ? 1.48 : 1.65 + .36 * rise));
            } else if (recipe != null) {
                double size = appear * ramp(p, 0, .106) * (1 - ramp(p, .669, .82));
                double offset = 1.16 * (1 - merge);
                item(recipe.wire, -offset, .24 * offset, size);
                item(recipe.pipe, offset, .24 * offset, size);
                item(recipe.pump, 0, -.035, size * .82);
            }

            // Depth test against the solid model and the real item icons. Only the near faces tint the workpiece.
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            if (laser > 0) {
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
                t.startDrawingQuads();
                model.beams(laser, true);
                t.draw();
            }
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            // Helium uses the smooth translucent volume alone. Only liquids get a textured surface.
            IIcon icon = bath == null || recipe.style == Style.HELIUM || bath.getFluid() == null ? null
                : bath.getFluid()
                    .getIcon(bath);
            if (p > .20 && p < .87 && icon != null) {
                GL11.glEnable(GL11.GL_TEXTURE_2D);
                Minecraft.getMinecraft()
                    .getTextureManager()
                    .bindTexture(TextureMap.locationBlocksTexture);
                t.startDrawingQuads();
                fluid.draw(
                    p,
                    appear,
                    recipe.style,
                    icon,
                    bath.getFluid()
                        .getColor(bath),
                    -x,
                    -z);
                t.draw();
                GL11.glDisable(GL11.GL_TEXTURE_2D);
            }
            t.startDrawingQuads();
            model.outline();
            if (bath != null) fluid.draw(p, appear, recipe.style, null, 0, -x, -z);
            t.draw();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
        }
    }

    private void item(ItemStack stack, double x, double y, double size) {
        if (size < .01 || stack == null || stack.getItem() == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        RenderManager camera = RenderManager.instance;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, 0);
            GL11.glRotatef(-camera.playerViewY, 0, 1, 0);
            GL11.glRotatef(camera.playerViewX, 1, 0, 0);
            // Keep GT's custom inventory renderers, but compress GUI depth into a thin world-space icon.
            GL11.glScaled(size / 16, -size / 16, .002);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
            GL11.glColor4f(1, 1, 1, 1);
            icons.zLevel = -50;
            icons.renderItemAndEffectIntoGUI(mc.fontRenderer, mc.getTextureManager(), stack, -8, -8);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
