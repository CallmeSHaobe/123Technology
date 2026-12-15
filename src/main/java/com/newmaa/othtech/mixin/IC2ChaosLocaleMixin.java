package com.newmaa.othtech.mixin;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.newmaa.othtech.OTHTechnology;

import ic2.core.init.Localization;

@Mixin(value = Localization.class, remap = false)
public abstract class IC2ChaosLocaleMixin {

    @Inject(method = "getLangMap(Ljava/lang/String;)Ljava/util/Map;", at = @At("HEAD"), cancellable = true)
    private static void oth$readPackLocale(String locale, CallbackInfoReturnable<Map<String, String>> ci) {
        if (!"zh_XS".equals(locale)) return;

        // IC2 overlays its native locale after the ordinary .lang reload. Return a fresh map so
        // disabling or changing packs cannot leave translated entries in IC2's permanent table.
        try (InputStream input = Minecraft.getMinecraft()
            .getResourceManager()
            .getResource(new ResourceLocation("ic2", "lang/zh_XS.properties"))
            .getInputStream()) {
            Properties properties = new Properties();
            properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));
            Map<String, String> translations = new HashMap<>();
            for (String key : properties.stringPropertyNames()) {
                boolean global = key.startsWith("achievement.") || key.startsWith("itemGroup.")
                    || key.startsWith("death.");
                translations.put(global ? key : "ic2." + key, properties.getProperty(key));
            }
            ci.setReturnValue(translations);
        } catch (FileNotFoundException ignored) {
            // The downloadable resource pack is optional: keep IC2's normal fallback.
        } catch (IOException | IllegalArgumentException e) {
            OTHTechnology.LOG.warn("Could not load IC2 zh_XS from the active resource pack", e);
        }
    }
}
