package com.newmaa.othtech.common.render;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

import com.newmaa.othtech.common.blocks.TileEntityEva00EntryPlug;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Draws the landed wreck without its removable hatch once the tile's server-owned open flag syncs. */
@SideOnly(Side.CLIENT)
public final class RenderEva00EntryPlugTile extends TileEntitySpecialRenderer {

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        if (!(tile instanceof TileEntityEva00EntryPlug plug)) return;
        bindTexture(Eva00EntryPlugModel.TEXTURE);
        float pitch = plug.getPitch();
        Eva00EntryPlugModel.render(
            x + 0.5D,
            y + Eva00EntryPlugModel.groundLift(pitch),
            z + 0.5D,
            plug.getYaw(),
            pitch,
            plug.isOpened());
    }
}
