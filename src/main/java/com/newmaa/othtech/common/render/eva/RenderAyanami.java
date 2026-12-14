package com.newmaa.othtech.common.render.eva;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

import org.apache.logging.log4j.LogManager;
import org.lwjgl.opengl.GL11;

import com.newmaa.othtech.common.blocks.te.OTEModelAyanami;
import com.newmaa.othtech.common.entity.ayanamiclass.AyanamiAction;

public class RenderAyanami extends TileEntitySpecialRenderer {

    private static final ResourceLocation PROJECT = new ResourceLocation("123technology", AyanamiStatue.FILE);
    private static final ResourceLocation ATLAS = new ResourceLocation("123technology", "dynamic/ayanami_statue");
    private static AyanamiStatue model;
    private static boolean failed;

    static void release() {
        if (model != null) Minecraft.getMinecraft()
            .getTextureManager()
            .deleteTexture(ATLAS);
        model = null;
        failed = false;
    }

    public static void renderItem() {
        draw(AyanamiAction.STANDING, 0);
    }

    private static void draw(AyanamiAction action, float tick) {
        if (failed) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (model == null) {
            try (Reader reader = new InputStreamReader(
                mc.getResourceManager()
                    .getResource(PROJECT)
                    .getInputStream(),
                StandardCharsets.UTF_8)) {
                AyanamiStatue loaded = new AyanamiStatue(reader);
                mc.getTextureManager()
                    .loadTexture(ATLAS, new DynamicTexture(loaded.image));
                model = loaded;
            } catch (IOException | RuntimeException e) {
                failed = true;
                LogManager.getLogger("123technology")
                    .error("Cannot load seated Ayanami block", e);
                return;
            }
        }
        mc.getTextureManager()
            .bindTexture(ATLAS);
        model.draw(action, tick);
    }

    @Override
    public void renderTileEntityAt(TileEntity te, double posX, double posY, double posZ, float partialTickTime) {
        OTEModelAyanami statue = (OTEModelAyanami) te;
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(posX + .5, posY, posZ + .5);
            int orientation = te.getBlockMetadata();
            if (orientation == 4) GL11.glRotatef(90, 0, 1, 0);
            else if (orientation == 5) GL11.glRotatef(-90, 0, 1, 0);
            else if (orientation == 3) GL11.glRotatef(180, 0, 1, 0);
            if (statue.getWorldObj() == null) renderItem();
            else draw(
                statue.getAction(),
                Math.max(
                    0L,
                    statue.getWorldObj()
                        .getTotalWorldTime() - statue.getActionStartTick())
                    % 100 + partialTickTime);
        } finally {
            GL11.glPopMatrix();
        }
    }
}
