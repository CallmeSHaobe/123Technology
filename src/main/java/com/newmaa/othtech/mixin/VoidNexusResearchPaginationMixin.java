package com.newmaa.othtech.mixin;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.newmaa.othtech.common.compat.thaumcraft.VoidNexusUpgrade;

import thaumcraft.api.research.ResearchItem;
import thaumcraft.api.research.ResearchPage;
import thaumcraft.client.gui.GuiResearchRecipe;
import thaumcraft.client.lib.TCFontRenderer;

@Mixin(value = GuiResearchRecipe.class, remap = false)
public abstract class VoidNexusResearchPaginationMixin {

    @Shadow
    private ResearchPage[] pages;
    @Shadow
    private int maxPages;
    @Shadow
    private TCFontRenderer fr;

    @Inject(method = "<init>(Lthaumcraft/api/research/ResearchItem;IDD)V", at = @At("RETURN"))
    private void oth$paginateVoidNexusDescription(ResearchItem item, int page, double x, double y, CallbackInfo ci) {
        if (!item.key.startsWith(VoidNexusUpgrade.RESEARCH_PREFIX) || pages.length == 0
            || pages[0] == null
            || pages[0].type != ResearchPage.PageType.TEXT) return;

        // Match Thaumcraft's 139px text column and leave room for the page controls below it.
        final int linesPerPage = 16;
        List<?> lines = fr.listFormattedStringToWidth(pages[0].getTranslatedText(), 139);
        if (lines.size() <= linesPerPage) return;

        List<ResearchPage> visible = new ArrayList<>();
        for (int start = 0; start < lines.size(); start += linesPerPage) {
            List<String> chunk = new ArrayList<>(linesPerPage);
            for (int i = start; i < Math.min(start + linesPerPage, lines.size()); i++) {
                chunk.add((String) lines.get(i));
            }
            visible.add(new ResearchPage(String.join("<BR>", chunk)));
        }
        for (int i = 1; i < pages.length; i++) visible.add(pages[i]);
        pages = visible.toArray(new ResearchPage[0]);
        maxPages = pages.length;
    }
}
