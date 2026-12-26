package com.newmaa.othtech.client;

import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.common.OTHItemList;

import codechicken.lib.render.TextureUtils;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.GTMod;

@SideOnly(Side.CLIENT)
public final class CosmicSoCRenderer implements IItemRenderer {

    private static final float TURN_TICKS = 240F;
    private static final float THICKNESS = 1F / 16F;

    @Override
    public boolean handleRenderType(ItemStack stack, ItemRenderType type) {
        int meta = stack.getItemDamage();
        return type != ItemRenderType.FIRST_PERSON_MAP
            && (meta == OTHItemList.socCosmicM.getMeta() || meta == OTHItemList.socInfM.getMeta());
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack stack, ItemRendererHelper helper) {
        return helper == ItemRendererHelper.ENTITY_BOBBING;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        IIcon icon = stack.getIconIndex();
        if (icon == null) return;
        boolean inventory = type == ItemRenderType.INVENTORY;
        float ticks = GTMod.clientProxy()
            .getAnimationRenderTicks();
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
        try {
            if (inventory) {
                GL11.glDisable(GL11.GL_LIGHTING);
                GL11.glTranslatef(8F, 8F, 0F);
                GL11.glScalef(16F, 16F, 16F);
            } else if (type == ItemRenderType.ENTITY) {
                GL11.glScalef(0.5F, 0.5F, 0.5F);
            } else {
                GL11.glTranslatef(0.5F, 0.5F, 0F);
            }
            // Gunmu's oblique axis, centered on the extruded sprite. The atlas animates the traces independently.
            float angle = ticks % TURN_TICKS * (360F / TURN_TICKS);
            if (stack.getItemDamage() == OTHItemList.socInfM.getMeta()) angle = -angle;
            GL11.glRotatef(angle, 0.3F, 0.5F, 0.2F);
            GL11.glTranslatef(-0.5F, -0.5F, THICKNESS / 2F);
            GL11.glColor4f(1F, 1F, 1F, 1F);
            TextureUtils.bindAtlas(
                stack.getItem()
                    .getSpriteNumber());
            ItemRenderer.renderItemIn2D(
                Tessellator.instance,
                icon.getMaxU(),
                inventory ? icon.getMaxV() : icon.getMinV(),
                icon.getMinU(),
                inventory ? icon.getMinV() : icon.getMaxV(),
                icon.getIconWidth(),
                icon.getIconHeight(),
                THICKNESS);
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }
}
