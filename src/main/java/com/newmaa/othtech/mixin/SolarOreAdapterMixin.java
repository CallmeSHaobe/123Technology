package com.newmaa.othtech.mixin;

import net.minecraft.block.Block;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.gtnewhorizon.gtnhlib.util.data.ImmutableBlockMeta;
import com.newmaa.othtech.common.materials.SolarMaterials;

import gregtech.api.enums.Materials;
import gregtech.api.enums.StoneType;
import gregtech.common.ores.GTOreAdapter;
import gregtech.common.ores.OreInfo;

/** GT exposes independent support, encoding and decoding paths. Null host means the default stone. */
@Mixin(value = GTOreAdapter.class, remap = false)
public abstract class SolarOreAdapterMixin {

    @Unique
    private static boolean oth$invalidSolarOre(OreInfo<?> info) {
        return info.material instanceof Materials material && SolarMaterials.isSolar(material)
            && (info.isSmall || info.stoneType != null && info.stoneType != StoneType.Stone);
    }

    @Inject(method = "supports(Lgregtech/common/ores/OreInfo;)Z", at = @At("HEAD"), cancellable = true, require = 1)
    private void oth$checkSolarOre(OreInfo<?> info, CallbackInfoReturnable<Boolean> cir) {
        if (oth$invalidSolarOre(info)) cir.setReturnValue(false);
    }

    @Inject(method = "getBlock", at = @At("HEAD"), cancellable = true, require = 1)
    private void oth$encodeSolarOre(OreInfo<?> info, CallbackInfoReturnable<ImmutableBlockMeta> cir) {
        if (oth$invalidSolarOre(info)) cir.setReturnValue(null);
    }

    @Inject(
        method = "getOreInfo(Lnet/minecraft/block/Block;I)Lgregtech/common/ores/OreInfo;",
        at = @At("RETURN"),
        cancellable = true,
        require = 1)
    private void oth$decodeSolarOre(Block block, int meta, CallbackInfoReturnable<OreInfo<Materials>> cir) {
        OreInfo<Materials> info = cir.getReturnValue();
        if (info != null && oth$invalidSolarOre(info)) {
            info.release();
            cir.setReturnValue(null);
        }
    }
}
