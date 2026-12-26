package com.newmaa.othtech.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.compat.thaumcraft.VoidNexusUpgrade;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchItem;

@Mixin(value = ResearchCategories.class, remap = false)
public abstract class VoidNexusResearchNotesMixin {

    // TC and Research Tweaks dereference the research and its aspects when reading or copying old notes.
    // Keep these lookups out of the category map so they cannot show up in search or count towards completion.
    @Inject(method = "getResearch", at = @At("RETURN"), cancellable = true, require = 1)
    private static void oth$resolveLegacyVoidNexusNote(String key, CallbackInfoReturnable<ResearchItem> cir) {
        if (cir.getReturnValue() != null || key == null || !key.startsWith(VoidNexusUpgrade.RESEARCH_PREFIX)) return;
        for (int id = 1; id <= VoidNexusUpgrade.FIND_ONES_OWN_PATH.id; ++id) {
            if (!VoidNexusUpgrade.byId(id)
                .getResearchKey()
                .equals(key)) continue;
            AspectList aspects = new AspectList().add(Aspect.ELDRITCH, 2 + id)
                .add(Aspect.MAGIC, 2 + id / 2)
                .add(Aspect.MIND, 1 + id / 3);
            cir.setReturnValue(
                new ResearchItem(key, OTHTechnology.MODID, aspects, 0, 0, 1, Aspect.ELDRITCH.getImage()).setVirtual());
            return;
        }
    }
}
