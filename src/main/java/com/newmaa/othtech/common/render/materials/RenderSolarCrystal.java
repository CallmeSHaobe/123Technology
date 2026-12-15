package com.newmaa.othtech.common.render.materials;

import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.OTHTechnology;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.items.MetaGeneratedItemX32;
import gregtech.common.render.items.GeneratedMaterialRenderer;

/** The four GT-generated forms use finished, full-colour sprites from the item atlas. */
@SideOnly(Side.CLIENT)
public final class RenderSolarCrystal extends GeneratedMaterialRenderer {

    private static final String PATH = OTHTechnology.MODID + ":blacksun/";
    private final Map<OrePrefixes, IIcon> icons = new IdentityHashMap<>();

    public void registerIcons(IIconRegister register) {
        icons.put(OrePrefixes.dust, register.registerIcon(PATH + "crystalDust"));
        icons.put(OrePrefixes.rawOre, register.registerIcon(PATH + "crystalRaw"));
        icons.put(OrePrefixes.crushed, register.registerIcon(PATH + "crushed"));
        icons.put(OrePrefixes.crushedPurified, register.registerIcon(PATH + "purified"));
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        int meta = stack.getItemDamage();
        if (stack.getItem() instanceof MetaGeneratedItemX32 item && item.getMaterialRenderer(meta) == this) {
            IIcon icon = icons.get(item.getOrePrefix(meta));
            if (icon != null) {
                // GT has already applied the transform for this render type. Skip its tint and second overlay.
                GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT);
                try {
                    GL11.glEnable(GL11.GL_BLEND);
                    GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                    GL11.glEnable(GL11.GL_ALPHA_TEST);
                    GL11.glColor4f(1, 1, 1, 1);
                    super.renderRegularItem(type, stack, icon, false);
                } finally {
                    GL11.glPopAttrib();
                }
                return;
            }
        }
        super.renderItem(type, stack, data);
    }
}
