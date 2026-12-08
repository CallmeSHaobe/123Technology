package com.newmaa.othtech.common.item.itemBlock;

import static com.newmaa.othtech.common.ItemAndBlockHandler.MODEL_ASUKA;

import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.model.AdvancedModelLoader;
import net.minecraftforge.client.model.IModelCustom;

import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.common.blocks.te.OTEModelAsuka;
import com.newmaa.othtech.common.render.eva.RenderAsuka;

import cpw.mods.fml.client.registry.ClientRegistry;

public class ItemModelAsukaRender implements IItemRenderer {

    public static final ResourceLocation Main = new ResourceLocation("123technology", "models/asukaTexture.png");

    public ItemModelAsukaRender() {
        ClientRegistry.bindTileEntitySpecialRenderer(OTEModelAsuka.class, new RenderAsuka());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(MODEL_ASUKA), this);

    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return true;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return true;
    }

    public static IModelCustom ModelAsuka = AdvancedModelLoader
        .loadModel(new ResourceLocation("123technology", "models/Asuka.obj"));

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        GL11.glPushMatrix();
        GL11.glScalef(0.8f, 0.8f, 0.8f);
        GL11.glTranslatef(-0.2f, 0f, -0.4f);
        if (type == ItemRenderType.INVENTORY) {
            GL11.glRotatef(180f, 0f, 1f, 0f);
        }
        Minecraft.getMinecraft().renderEngine.bindTexture(Main);
        ModelAsuka.renderAll();
        GL11.glPopMatrix();
    }

}
