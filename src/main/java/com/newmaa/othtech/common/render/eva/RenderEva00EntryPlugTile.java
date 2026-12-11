package com.newmaa.othtech.common.render.eva;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

import com.newmaa.othtech.common.blocks.te.OTEEva00EntryPlug;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Draws the landed wreck without its removable hatch once the tile's server-owned open flag syncs. */
@SideOnly(Side.CLIENT)
public final class RenderEva00EntryPlugTile extends TileEntitySpecialRenderer {

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        if (!(tile instanceof OTEEva00EntryPlug plug)) return;
        bindTexture(RenderEva00EntryPlugModel.TEXTURE);
        float pitch = plug.getPitch();
        RenderEva00EntryPlugModel.render(
            x + 0.5D,
            y + RenderEva00EntryPlugModel.groundLift(pitch),
            z + 0.5D,
            plug.getYaw(),
            pitch,
            plug.isOpened());
    }
}
