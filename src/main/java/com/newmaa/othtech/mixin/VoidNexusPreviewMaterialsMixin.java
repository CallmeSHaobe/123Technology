package com.newmaa.othtech.mixin;

import static blockrenderer6343.integration.nei.GuiMultiblockHandler.MB_PLACE_POS;

import java.util.List;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.newmaa.othtech.common.machine.OTEVoidNexusMatrix;

import blockrenderer6343.client.renderer.WorldSceneRenderer;
import blockrenderer6343.client.utils.BRUtil;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

@Mixin(value = BRUtil.class, remap = false)
public abstract class VoidNexusPreviewMaterialsMixin {

    // Both the NEI sidebar and pattern export use this list. Keep the controller counted by BlockRenderer.
    @Inject(method = "getIngredients", at = @At("RETURN"), require = 1)
    private static void oth$includeHiddenMaterials(WorldSceneRenderer renderer,
        CallbackInfoReturnable<List<ItemStack>> result) {
        if (renderer.world
            .getTileEntity(MB_PLACE_POS.x, MB_PLACE_POS.y, MB_PLACE_POS.z) instanceof IGregTechTileEntity tile
            && tile.getMetaTileEntity() instanceof OTEVoidNexusMatrix nexus) {
            result.getReturnValue()
                .addAll(0, nexus.getHiddenPreviewMaterials());
        }
    }
}
