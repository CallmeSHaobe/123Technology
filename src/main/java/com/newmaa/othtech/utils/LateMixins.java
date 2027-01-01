package com.newmaa.othtech.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.relauncher.Side;

/**
 * 晚注册的 mixins。
 *
 * <p>
 * CropsNH 是普通 mod（jar 里没有 {@code TweakClass}/{@code FMLCorePlugin}），FML 要等到
 * {@code LoaderState.CONSTRUCTING} 阶段才会把它的 jar 加进 {@code LaunchClassLoader}。
 * 而清单 {@code MixinConfigs} 里的配置在启动期（tweaker 阶段）就会 prepare，此时读不到
 * {@code com.gtnewhorizon.cropsnh.loaders.CropLoader} 的字节，Mixin 会把这次失败以 null
 * 写进 {@code ClassInfo} 的 metadata cache，并丢弃该目标——{@code MixinCropLoader} 在本次
 * 启动中就永久失效了。
 *
 * <p>
 * 因此该配置不再写进 {@code MixinConfigs}，改由这里在 CONSTRUCTING（所有 mod 的 jar 已就位）
 * 之后再排队：目标类可正常解析，注入点仍落在 {@code CropLoader.postInit} 末尾，CropsNH
 * 随后生成的 NEI 假配方（种子生成器/杂交机/合成机/基因提取器）就能看到本 mod 的作物。
 */
@LateMixin
public class LateMixins implements ILateMixinLoader {

    private static final String MIXIN_CONFIG = "mixins.123technology.late.json";
    private static final String CROPSNH_MODID = "cropsnh";
    private static final String BLOCK_RENDERER_MODID = "blockrenderer6343";
    /** 相对 config 的 {@code package}（com.newmaa.othtech.mixin）的短类名。 */
    private static final String CROP_LOADER_MIXIN = "MixinCropLoader";

    @Override
    public String getMixinConfig() {
        return MIXIN_CONFIG;
    }

    @Override
    public List<String> getMixins(Set<String> loadedMods) {
        List<String> mixins = new ArrayList<>(8);
        mixins.add("SolarCoverMixin");
        mixins.add("SolarCoverStorageMixin");
        mixins.add("SolarGeneratorMixin");
        mixins.add("BlackSunEyeMixin");
        mixins.add("RPStructureMixin");
        mixins.add("RPEyeMixin");
        mixins.add("RPQFTMixin");
        mixins.add("RPQFTLogicMixin");
        mixins.add("RPWaterMixin");
        mixins.add("RPWaterFailureMixin");
        mixins.add("SolarEyeStorageMixin");
        mixins.add("SolarVoidMinerMixin");
        mixins.add("SolarFermiumMixin");
        mixins.add("SolarOreAdapterMixin");
        mixins.add("SolarOreBlockMixin");
        mixins.add("SolarEyeStoneMixin");
        mixins.add("BlackSunProductionMixin");
        mixins.add("SolarIntegratedOreMixin");
        mixins.add("SolarMoteLockMixin");
        if (FMLCommonHandler.instance()
            .getSide() == Side.CLIENT) {
            mixins.add("SolarMoteNeiMixin");
        }
        if (loadedMods.contains("GalacticraftCore")) {
            mixins.add("SolarGravityMixin");
            if (FMLCommonHandler.instance()
                .getSide() == Side.CLIENT) mixins.add("AntimoniaMapMixin");
        }
        if (loadedMods.contains("TwistSpaceTechnology")) {
            mixins.add("SolarDysonMixin");
            mixins.add("SolarOreProcessingMixin");
        }
        if (loadedMods.contains(ModsEnum.modsID.GTNL)) mixins.add("GtnlCircuitAssemblyLineMixin");
        if (loadedMods.contains("etfuturum")) {
            mixins.add("EtFuturumUndergroundMixin");
            if (FMLCommonHandler.instance()
                .getSide() == Side.CLIENT) mixins.add("PoweredElytraTextureMixin");
        }
        if (loadedMods.contains("nutrition") && loadedMods.contains("Baubles|Expanded")
            && loadedMods.contains("AppleCore")) {
            mixins.add("HealingAmuletNutritionMixin");
        }
        if (loadedMods.contains(CROPSNH_MODID)) mixins.add(CROP_LOADER_MIXIN);
        if (loadedMods.contains("IC2") && FMLCommonHandler.instance()
            .getSide() == Side.CLIENT) {
            mixins.add("IC2ChaosLocaleMixin");
        }
        if (loadedMods.contains("Thaumcraft")) mixins.add("VoidNexusResearchNotesMixin");
        if (loadedMods.contains(BLOCK_RENDERER_MODID) && FMLCommonHandler.instance()
            .getSide() == Side.CLIENT) {
            mixins.add("VoidNexusStructureScanMixin");
            mixins.add("VoidNexusPreviewMaterialsMixin");
            mixins.add("BlackSunStructureScanMixin");
            mixins.add("BlackSunPreviewMaterialsMixin");
        }
        return mixins;
    }
}
