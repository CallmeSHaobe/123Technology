package com.newmaa.othtech.mixin;

import static blockrenderer6343.integration.nei.GuiMultiblockHandler.MB_PLACE_POS;

import java.util.List;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.gtnewhorizon.gtnhlib.util.CoordinatePacker;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunBlueprintHost;

import blockrenderer6343.client.renderer.WorldSceneRenderer;
import blockrenderer6343.client.utils.BRUtil;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

@Mixin(value = BRUtil.class, remap = false)
public abstract class BlackSunPreviewMaterialsMixin {

    // Both the material sidebar and pattern export count the visible blocks. Include the slot upgrade
    // exactly once, and only when the controller itself is in the selected layer.
    @Inject(method = "getIngredients", at = @At("RETURN"), require = 1)
    private static void oth$includeBlackSunSlot(WorldSceneRenderer renderer,
        CallbackInfoReturnable<List<ItemStack>> result) {
        if (renderer.world
            .getTileEntity(MB_PLACE_POS.x, MB_PLACE_POS.y, MB_PLACE_POS.z) instanceof IGregTechTileEntity tile
            && tile.getMetaTileEntity() instanceof BlackSunBlueprintHost frame
            && renderer.renderedBlocks
                .contains(CoordinatePacker.pack(MB_PLACE_POS.x, MB_PLACE_POS.y, MB_PLACE_POS.z))) {
            ItemStack upgrade = frame.getPreviewSlotItem();
            if (upgrade != null) result.getReturnValue()
                .add(0, upgrade);
        }
    }
}
