package com.newmaa.othtech.client;

import net.minecraft.client.renderer.texture.IIconRegister;

import com.newmaa.othtech.common.materials.OTHMaterials;
import com.newmaa.othtech.common.render.materials.RenderGunmuObservable;
import com.newmaa.othtech.common.render.materials.RenderGunmuUnobservable;
import com.newmaa.othtech.common.render.materials.RenderPsionicMaterial;
import com.newmaa.othtech.common.render.materials.RenderSolarCrystal;
import com.newmaa.othtech.common.render.materials.RenderSolaron;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class OTEMaterialRenderEffects {

    public static final boolean ENABLED = true;

    private static final RenderGunmuObservable OBSERVABLE = new RenderGunmuObservable();
    private static final RenderGunmuUnobservable UNOBSERVABLE = new RenderGunmuUnobservable();
    private static final RenderPsionicMaterial PSIONIC = new RenderPsionicMaterial();
    private static final RenderSolaron SOLARON = new RenderSolaron();
    private static final RenderSolarCrystal SOLAR_CRYSTAL = new RenderSolarCrystal();

    private OTEMaterialRenderEffects() {}

    public static void install() {
        if (!ENABLED) return;
        if (OTHMaterials.Gunmu != null) OTHMaterials.Gunmu.renderer = OBSERVABLE;
        if (OTHMaterials.DeGunmu != null) OTHMaterials.DeGunmu.renderer = UNOBSERVABLE;
        if (OTHMaterials.ManifestedPsionics != null) OTHMaterials.ManifestedPsionics.renderer = PSIONIC;
        if (OTHMaterials.Solaron != null) OTHMaterials.Solaron.renderer = SOLARON;
        if (OTHMaterials.SolarCoreCrystal != null) OTHMaterials.SolarCoreCrystal.renderer = SOLAR_CRYSTAL;
    }

    public static void registerIcons(IIconRegister register) {
        if (ENABLED) SOLAR_CRYSTAL.registerIcons(register);
    }

    public static void reloadIcons() {
        SOLARON.clear();
    }
}
