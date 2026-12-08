package com.newmaa.othtech.mixin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.newmaa.othtech.OTHTechnology;

import ic2.core.init.Localization;

@Mixin(value = Localization.class, remap = false)
public abstract class IC2ChaosLocaleMixin {

    @Shadow
    private static void loadLocalization(InputStream input, String locale) throws IOException {
        throw new AssertionError();
    }

    @Inject(method = "loadLocalizations(Ljava/io/File;)V", at = @At("RETURN"))
    private static void oth$loadChaosLocale(File modSource, CallbackInfo ci) {
        // IC2 merges its English fallback after the standard language pack reload. Use its own locale table.
        try (InputStream input = Localization.class.getResourceAsStream("/assets/ic2/lang/zh_XS.properties")) {
            if (input == null) {
                OTHTechnology.LOG.warn("IC2 zh_XS localization resource was not found");
                return;
            }
            loadLocalization(input, "zh_XS");
            OTHTechnology.LOG.info("Loaded the IC2 zh_XS localization");
        } catch (IOException e) {
            OTHTechnology.LOG.warn("Could not load the IC2 zh_XS localization", e);
        }
    }
}
