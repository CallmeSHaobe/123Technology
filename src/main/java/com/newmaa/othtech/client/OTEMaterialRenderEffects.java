package com.newmaa.othtech.client;

import com.newmaa.othtech.common.materials.OTHMaterials;
import com.newmaa.othtech.common.render.materials.RenderGunmuObservable;
import com.newmaa.othtech.common.render.materials.RenderGunmuUnobservable;
import com.newmaa.othtech.common.render.materials.RenderPsionicMaterial;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class OTEMaterialRenderEffects {

    public static final boolean ENABLED = true;

    private static final RenderGunmuObservable OBSERVABLE = new RenderGunmuObservable();
    private static final RenderGunmuUnobservable UNOBSERVABLE = new RenderGunmuUnobservable();
    private static final RenderPsionicMaterial PSIONIC = new RenderPsionicMaterial();

    private OTEMaterialRenderEffects() {}

    public static void install() {
        if (!ENABLED) return;
        if (OTHMaterials.Gunmu != null) OTHMaterials.Gunmu.renderer = OBSERVABLE;
        if (OTHMaterials.DeGunmu != null) OTHMaterials.DeGunmu.renderer = UNOBSERVABLE;
        if (OTHMaterials.ManifestedPsionics != null) OTHMaterials.ManifestedPsionics.renderer = PSIONIC;
    }
}
