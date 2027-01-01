package com.newmaa.othtech.common;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.newmaa.othtech.utils.Utils;

import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.util.GTLog;

@SuppressWarnings("SpellCheckingInspection")
public enum OTHItemList {

    // items
    AntimoniaPlanetDust,
    HyperologyMV,
    HyperologyHV,
    HyperologyEV,
    HyperologyIV,
    HyperologyLuV,
    HyperologyZPM,
    LargeHyperologyReactor,
    ExtraLargeAntimonyFieldGenerator,
    AntimonyFieldTransmitterHatch,
    AntimonyFieldReceiverHatch,
    ProbabilityInterferenceHatch,
    RodinCoilIV,
    RodinCoilLuV,
    RodinCoilZPM,
    PlutoniumAntimonyCasing,
    PlutoniumAntimonyPipeCasing,
    HyperologyExcitationCasing,
    IndustrialFieldConcentrator,
    HyperologyElectronGenerator,
    AntimonyFieldCollimator,
    GadoliniumBerylliumCasing,
    RodinCoilUHV,
    RodinCoilUIV,
    RodinCoilUXV,
    HyperologyParticlePipe,
    CriticalRestraint,
    ObservationCasing,
    DivineAntimonyCrownCasing,
    HyperologyGodMachine,
    AtomicSplitter,
    AtomicConstructor,
    FinalHyperologyReactor,
    SupercriticalFieldEmitter,
    LogObservation,
    BeamlineBackflow,
    ParticleCollider,
    LogPolymerization,
    LogPrecursor,
    Tallhat,
    TallHatBlock,
    Brains,
    slicedBrains,
    encapsulatedBranins,
    boardCasimirM,
    boardTransM,
    capTransM,
    dioTransM,
    dustIrOsSmM,
    dustSnAsM,
    energyHatchSpacetimeM,
    finCasimirM,
    induTransM,
    ingotDogM,
    ingotSnAsM,
    beeISAM,
    itemEnqingM,
    leCasimirM,
    dustLookNEIM,
    beeMagM,
    resTransM,
    glassSingularityM,
    machineSingularityM,
    socCosmicM,
    socInfM,
    socNorM,
    transTransM,
    ExoticEntanglementComputationArray,
    ExoticEntanglementResolverArray,
    AlephExoticComputationMatrix,
    AlephExoticResolverCore,
    UniversalArmorPlate,
    IsaNEI,
    ISAIOS,
    ISAHYP,
    ISASPE,
    // Lasers
    LVA,
    LVB,
    MVA,
    MVB,
    HVA,
    HVB,
    EVA,
    EVB,
    IVA,
    IVB,
    LUVA,
    LUVB,
    ZPMA,
    ZPMB,
    UVA,
    UVB,
    UHVA,
    UHVB,
    UEVA,
    UEVB,
    UIVA,
    UIVB,
    UMVA,
    UMVB,
    UXVA,
    UXVB,
    Zhangww,
    ingotHotDog,
    Dasima,
    ShikanokoNoko,
    SunLighter,
    Chives,
    LeekBox,
    itemTST,
    NukeThrowable,
    PositronCannon,
    Longinus,
    PoweredElytra,
    RecordPRKA,
    // 三色狗刷怪蛋：同一个物品的三个 metadata
    DogYellowSpawnEgg,
    DogRedSpawnEgg,
    DogBlueSpawnEgg,

    // DeepSeiko 迪普西科
    WhiteRice,
    SpoiledRice,
    /** 黄桃：黄桃草的产物（ItemFood，回 12 饥饿 + 30 秒速度 V） */
    YellowPeach,
    /** 迪普西科调试币（金色 Token） */
    DeepSeikoToken,
    /** 迪普西科调试币（银色，装配线配方图页签） */
    DeepSeikoTokenSilver,
    /** 算力中心 D99/D199/D999（meta 0/1/2） */
    ComputeCenter,
    /** 米饭奇点（1234 个白米饭在亚稳态黑洞里压出来的） */
    RiceSingularity,
    /** 时空冷却核心（装配线产物） */
    SpacetimeCoolingCore,
    /** 灵能具象化模块使用的具象化灵能 */
    ManifestedPsionics,
    /** 可放入主机输入总线的灵能稳定器 */
    PsionicStabilizer,
    TrueEndOfReincarnation,
    NuclearBlastBatteryEV,
    NuclearBlastBatteryIV,
    NuclearBlastBatteryLuV,
    NuclearBlastBatteryZPM,
    NuclearBlastBatteryUV,
    NuclearBlastBatteryUHV,
    /** 可从矩阵取出或存入的虚境势能 */
    VoidPotential,
    PsychicWrappedCasing,
    PsionicRealityCasing,
    SubspaceShieldCasing,
    VoidStabilizationCasing,
    EndlessPsionicGlass,
    SpacetimePotentialGlass,

    SuicideDronePig,
    SuicideDroneAngelica,
    SuicideDroneNuclear,
    SuicideDroneNvidia,

    // Machines
    DroneLaunchPlatform,
    NASA,
    FISH,
    EXH,
    EIO,
    TP,
    AF,
    MCA,
    NQFF,
    MISA,
    NQF,
    FooD,
    inf_WirelessHatch,
    inf_infWirelessHatch,
    Mega_QFT,
    NineInOne,
    SteamNeinInOne,
    Beeyonds,
    MEBFpp,
    MFREpp,
    Sun,
    LCA,
    CoccOven,
    SpaceElevatorModulePumpT4,
    OrbitalEntanglementLaunchModule,
    ExoticEntanglementResolverModule,

    EVACannon,
    HatchME,
    BusME,
    SINOPECd,
    SF,
    Chem,
    MegaEEC,
    WoodFusion,
    GTTEDynamoULV,
    GTTEEnergyULV,
    ImbaBlastFurnace,

    legendary_WirelessHatch,

    WirelessMAX,
    CHEMEEE,

    MegaIsaForge,

    OTEGraveDragon,
    OTEBBPlasmaForge,
    OTEComputer,
    OTEHatchRack,
    LargeSteamHatch,
    MegaThermalCentrifuge, // 乌拉尔山脉热分离厂 - 巨热力离心
    AbstractSanctum,
    GiantInputHatch,
    ManaHatch,
    PlaceholderNeuron,
    PlaceholderBoard,
    PlaceholderSail,
    PlaceholderFrame,
    PlaceholderProof,
    LargeQuHub, //
    VoidNexusMatrix,
    NuclearBlastGenerator,
    WarpGenerator,
    EnvironmentalBureau,
    IceCreamMachine,
    IceCreamCertificate,
    IceDessert,
    CounterfeitMint,
    PsionicManifestationModule,
    VoidNexusEssentiaBus,
    LargeEssentiaGenerator,

    DeepSeiko,
    PrimitiveRareEarthCatalyst,
    SpeakingStone,
    RedstoneMusicPlayer,
    PortableMusicPlayer,
    RocketSchematicHatch,
    BBPlasmaForgeModule,
    WirelessCharger,
    SuperconductorWire,
    MicrocosmCabinet,
    MicrocosmControl,
    MicrocosmCellBus,
    MicrocosmInputHatch,
    MicrocosmDebugCell,
    MicrocosmDebugCeres,
    MicrocosmDebugProteus,

    // Solar Core structural blocks
    SolaronFluxYoke,
    SolaronFlowConduit,
    SolarPhaseSeparator,
    AntimatterBreedingChamber,
    PhaseConjugateCasing,
    SolarCrystalLightGuide,
    SingularityContainmentCasing,
    GravitationalLensMatrix,
    LagrangeStabilizer,
    PolarizationGrille,
    PolarizationCoreUMV,
    PolarizationCoreUXV,
    SolarCrystalWindow,
    StellarSiphon,
    AntimatterBreeder,
    LagrangeAnnihilator,
    VacuumPolarizer,
    LagrangePhaseLocker,
    EventHorizonConfluenceValve,

    // Black Sun components
    SolarCrystalMote,
    SolarCrystalChipped,
    SolarCrystalFlawed,
    SolarCrystal,
    SolarCrystalFlawless,
    SolarCrystalExquisite,
    PhaseConjugateCore;

    private boolean mHasNotBeenSet;
    private boolean mDeprecated;
    private boolean mWarned;
    private ItemStack mStack;

    OTHItemList() {
        mHasNotBeenSet = true;
    }

    OTHItemList(boolean aDeprecated) {
        if (aDeprecated) {
            mDeprecated = true;
            mHasNotBeenSet = true;
        }
    }

    public int getMeta() {
        return mStack.getItemDamage();
    }

    public OTHItemList set(Item aItem) {
        mHasNotBeenSet = false;
        if (aItem == null) return this;
        ItemStack aStack = new ItemStack(aItem, 1, 0);
        mStack = Utils.copyAmount(1, aStack);
        return this;
    }

    public OTHItemList set(ItemStack aStack) {
        if (aStack != null) {
            mHasNotBeenSet = false;
            mStack = Utils.copyAmount(1, aStack);
        }
        return this;
    }

    public OTHItemList set(IMetaTileEntity metaTileEntity) {
        if (metaTileEntity == null) throw new IllegalArgumentException("Invalid Meta Tile Entity");
        set(metaTileEntity.getStackForm(1L));
        return this;
    }

    public boolean hasBeenSet() {
        return !mHasNotBeenSet;
    }

    public ItemStack getInternalStack_unsafe() {
        return mStack;
    }

    public Item getItem() {
        sanityCheck();
        if (Utils.isStackInvalid(mStack)) return null;
        return mStack.getItem();
    }

    public Block getBlock() {
        sanityCheck();
        return Block.getBlockFromItem(getItem());
    }

    public ItemStack get(int aAmount, Object... aReplacements) {
        sanityCheck();
        // if invalid, return a replacements
        if (Utils.isStackInvalid(mStack)) {
            GTLog.conditionalLogger("Object in the ItemList is null at:");
        }
        return Utils.copyAmount(aAmount, mStack);
    }

    private void sanityCheck() {
        if (mHasNotBeenSet)
            throw new IllegalAccessError("The Enum '" + name() + "' has not been set to an Item at this time!");
        if (mDeprecated && !mWarned) {
            // warn only once
            mWarned = true;
        }
    }
}
