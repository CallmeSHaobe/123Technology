package com.newmaa.othtech.recipe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraftforge.oredict.OreDictionary;

import com.dreammaster.block.BlockList;
import com.dreammaster.item.NHItemList;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.OTHItemList;
import com.newmaa.othtech.common.compat.thaumcraft.VoidNexusUpgrade;
import com.newmaa.othtech.common.materials.OTHMaterials;
import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.utils.RecipeStacks;

import fox.spiteful.avaritia.items.LudicrousItems;
import goodgenerator.items.GGMaterial;
import goodgenerator.util.ItemRefer;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;
import gtPlusPlus.core.item.base.BaseItemComponent.ComponentTypes;
import gtPlusPlus.core.material.MaterialsElements.STANDALONE;
import gtPlusPlus.core.material.Particle;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.common.items.MetaGeneratedItemIDs;
import micdoodle8.mods.galacticraft.core.blocks.GCBlocks;
import tectech.thing.CustomItemList;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.config.ConfigItems;
import thaumicenergistics.api.ThEApi;

/** Shared material costs for matrix upgrades and their NEI previews. */
public final class RecipesVoidNexusUpgradePreview {

    private static final Map<Integer, List<UpgradeMaterial>> COSTS = new HashMap<>();

    private RecipesVoidNexusUpgradePreview() {}

    public static List<UpgradeMaterial> getCost(int upgradeId) {
        return COSTS.get(upgradeId);
    }

    public static void register() {
        add(1, "无（免费升级）");
        add(
            2,
            "盖亚水晶×4；盖亚之魂×256；无尽催化剂×8；UHV湿件主机×16；超致密宇宙中子态素板×4",
            block(vazkii.botania.common.block.ModBlocks.pylon, 2, 4),
            item(vazkii.botania.common.item.ModItems.manaResource, 5, 256),
            avaritiaResource(5, 8),
            ItemList.Circuit_Wetwaremainframe.get(16),
            plateSuperdense(Materials.CosmicNeutronium, 4));
        add(
            3,
            "水晶缠绕宇宙中子态素法杖×1；中子板×64；UHV电动活塞×8；源质供应器×4；传导增幅器×4；法杖充能基座×1",
            infinityWand(),
            plate(Materials.Neutronium, 64),
            ItemList.Electric_Piston_UHV.get(8),
            exactAmount(
                4,
                ThEApi.instance()
                    .blocks().EssentiaProvider.getStack()),
            modItem("ThaumicHorizons", "transductionAmplifier", 4, 0),
            block(ConfigBlocks.blockStoneDevice, 5, 1));
        add(
            4,
            "增容符文×4；超容符文×4；转位符文×4；促进符文×4；快反符文×4；血腥灵宝块×4；无尽锭×2；宗师魔法能源吸收器×1",
            block(WayofTime.alchemicalWizardry.ModBlocks.bloodRune, 1, 4),
            block(WayofTime.alchemicalWizardry.ModBlocks.bloodRune, 4, 4),
            block(WayofTime.alchemicalWizardry.ModBlocks.bloodRune, 2, 4),
            block(WayofTime.alchemicalWizardry.ModBlocks.bloodRune, 5, 4),
            block(WayofTime.alchemicalWizardry.ModBlocks.bloodRune, 6, 4),
            block(BlockList.BloodyIchorium.block, 0, 4),
            avaritiaResource(6, 2),
            ItemList.MagicEnergyAbsorber_EV.get(1));
        add(
            5,
            "无尽锭×16；永恒奇点×1；飞米功率IC×16；UHV力场发生器×16",
            avaritiaResource(6, 16),
            eternalSingularity(1),
            ItemList.Circuit_Chip_FPIC.get(16),
            ItemList.Field_Generator_UHV.get(16));
        add(
            6,
            "粗制超立方体×4；超时空金属粉×64；UEV动力仓×8；生物处理器主机×16",
            ItemList.Tesseract.get(4),
            Materials.TranscendentMetal.getDust(64),
            ItemList.Hatch_Dynamo_UEV.get(8),
            ItemList.Circuit_Biomainframe.get(16));
        add(
            7,
            "月球泥土×64；盖亚之魂块×16；灵魂之铁×16；魂金奇点×1；灵魂信标×1；法杖核心：时间×1",
            block(GCBlocks.blockMoon, 3, 64),
            block(BlockList.Gaia.block, 0, 16),
            modItem("RandomThings", "ingredient", 16, 4),
            modItem("universalsingularities", "universal.enderIO.singularity", 1, 6),
            modItem("ThaumicHorizons", "soulBeacon", 1, 0),
            modItem("TaintedMagic", "ItemFocusTime", 1, 0));
        add(
            8,
            "史诗存在创造者Ⅱ×1；UEV机械臂×2；研究站×4；奥术钻探机×1；活化工具台×1；法杖核心：合成×1",
            ItemList.MassFabricatorUEV.get(1),
            ItemList.Robot_Arm_UEV.get(2),
            CustomItemList.Machine_Multi_Research.get(4),
            block(ConfigBlocks.blockWoodenDevice, 5, 1),
            modItem("ThaumicTinkerer", "animationTablet", 1, 0),
            modItem("Automagy", "focusCrafting", 1, 0));
        add(
            9,
            "生物活性晶圆×32；海珀珍锭×32；生物细胞×128；血液转化器×1；改版符文矩阵×1",
            ItemList.Circuit_Wafer_Bioware.get(32),
            RecipeStacks.gtppComponent(32, STANDALONE.HYPOGEN, ComponentTypes.INGOT),
            exactAmount(128, ItemList.Circuit_Chip_Biocell.get(1)),
            modItem("ThaumicHorizons", "bloodInfuser", 1, 0),
            modItem("ThaumicHorizons", "modMatrix", 1, 0));
        add(
            10,
            "超级煲×1；寰宇肉丸×64；治愈之斧×1；终望珍珠×1；法杖核心：腐化风暴×1",
            RecipeStacks.exact(1, LudicrousItems.ultimate_stew, 0),
            RecipeStacks.exact(64, LudicrousItems.cosmic_meatballs, 0),
            GTModHandler.getModItem("ExtraUtilities", "defoliageAxe", 1),
            RecipeStacks.exact(1, LudicrousItems.endest_pearl, 0),
            modItem("TaintedMagic", "ItemFocusTaint", 1, 0));
        add(
            11,
            "原初恒坚钢板×8；UIV光学主机×4；时空锭×16；量子反常×2；未知粒子×128；静寂合金锭×64",
            plate(Materials.ProtoHalkonite, 8),
            ItemList.Circuit_OpticalMainframe.get(4),
            ingot(Materials.SpaceTime, 16),
            quantumAnomaly(2),
            exactAmount(
                128,
                (GregTechAPI.sPreloadStarted && Mods.GTPlusPlus.isModLoaded()
                    ? RecipeStacks.exact(1, Particle.getBaseParticle(Particle.UNKNOWN))
                    : null)),
            ingot(Materials.Shijima, 64));
        add(
            12,
            "恒星燃料×32；无尽线圈×8；UV世界加速器×1",
            avaritiaResource(8, 32),
            RecipeStacks.casing(8, Casings.InfinityCoilBlock),
            ItemList.AcceleratorUV.get(1));
        add(
            13,
            "充能超立方体×8；UIV力场发生器×1；BEC输入输出节点控制仓×1；UIV机械臂×4",
            ItemList.EnergisedTesseract.get(8),
            ItemList.Field_Generator_UIV.get(1),
            CustomItemList.Hatch_BEC_IOController.get(1),
            ItemList.Robot_Arm_UIV.get(4));
        add(
            14,
            "超时空金属纳米蜂群×1；六相铜纳米蜂群×1；UIV超导导线×32；金纳米蜂群×8；银纳米蜂群×8",
            Materials.TranscendentMetal.getNanite(1),
            Materials.SixPhasedCopper.getNanite(1),
            ore(OrePrefixes.wireGt01, Materials.SuperconductorUIV, 32),
            Materials.Gold.getNanite(8),
            Materials.Silver.getNanite(8));
        add(
            15,
            "时空锭×32；凝聚态探测器×3；创造源质元件×3；充能超立方体×3",
            ingot(Materials.SpaceTime, 32),
            CustomItemList.Hatch_BEC_CondensateDetector.get(3),
            exactAmount(
                3,
                ThEApi.instance()
                    .items().EssentiaCell_Creative.getStack()),
            ItemList.EnergisedTesseract.get(3));
        add(
            16,
            "咒源玄晶锭×8；调律源金锭×8；UMV动力仓×4；UMV力场发生器×1；邪术之眼×4",
            ingot(Materials.Hexanite, 8),
            shirabon(8),
            ItemList.Hatch_Dynamo_UMV.get(4),
            ItemList.Field_Generator_UMV.get(1),
            modItem("Thaumcraft", "ItemEldritchObject", 4, 0));
        addUMVPath(
            17,
            "超维校准矩阵×1；炼金炸药×4；奥法离心机×4；高级炼金构材×8",
            ItemList.Transdimensional_Alignment_Matrix.get(1),
            modItem("ThaumicHorizons", "alchemite", 4, 0),
            modItem("Thaumcraft", "blockTube", 4, 2),
            block(ConfigBlocks.blockMetalDevice, 3, 8));
        addUMVPathRequirements(
            18,
            "无尽时空能量边界方块×1；漩涡弱化设备×1；空白异界要石×1；仙域珍珠×2",
            UpgradeMaterial.exact(CustomItemList.EOH_Infinite_Energy_Casing.get(1)),
            UpgradeMaterial.exact(modItem("ThaumicHorizons", "vortexStabilizer", 1, 0)),
            UpgradeMaterial.blankKeystone(modItem("ThaumicHorizons", "keystoneTH", 1, 0)),
            UpgradeMaterial.exact(modItem("ThaumicTinkerer", "skyPearl", 2, 0)));
        addUMVPath(
            19,
            "圣灵奇点×16；命运骰子×1；金纳米蜂群×1；泰拉钢块×4",
            compoundSingularity(1, 16),
            item(vazkii.botania.common.item.ModItems.dice, 0, 1),
            Materials.Gold.getNanite(1),
            block(vazkii.botania.common.block.ModBlocks.storage, 1, 4));
        addUMVPath(
            20,
            "时空锭×64；无尽锭×64；悬浮沙漏×1；永恒线圈×1",
            ingot(Materials.SpaceTime, 64),
            avaritiaResource(6, 64),
            block(vazkii.botania.common.block.ModBlocks.hourglass, 0, 1),
            RecipeStacks.casing(1, Casings.EternalCoilBlock));
        addUMVPath(
            21,
            "时空连续体撕裂方块×1；纯净泪水×1；灵能稳定器×4；世界盐×64",
            GregtechItemList.SpaceTimeContinuumRipper.get(1),
            modItem("WarpTheory", "item.warptheory.cleanser", 1, 0),
            OTHItemList.PsionicStabilizer.get(4),
            item(ConfigItems.itemResource, 14, 64));
        addUMVPath(
            22,
            "亚稳态黑洞遏制场×1；元始珍珠×1；量子反常×8；永恒奇点×1",
            ItemList.Machine_Multi_BlackHoleCompressor.get(1),
            modItem("Thaumcraft", "ItemEldritchObject", 1, 3),
            quantumAnomaly(8),
            eternalSingularity(1));
        addUMVPath(
            23,
            "强化空间结构方块×1；虚空油灰×4；虚空金属块×16；UMV发射器×1",
            CustomItemList.EOH_Reinforced_Spatial_Casing.get(1),
            modItem("ThaumicHorizons", "voidPutty", 4, 0),
            ore(OrePrefixes.block, Materials.Void, 16),
            ItemList.Emitter_UMV.get(1));
        addUMVPath(
            24,
            "感知超频机械方块×1；暗黑莲花×1；超时空金属纳米蜂群×1；六相铜纳米蜂群×1",
            RecipeStacks.casing(1, Casings.SentientOverclockerCasing),
            item(vazkii.botania.common.item.ModItems.blackLotus, 1, 1),
            Materials.TranscendentMetal.getNanite(1),
            Materials.SixPhasedCopper.getNanite(1));
        add(
            25,
            "永恒锭×16；磁流体约束恒星物质锭×16；宇宙素锭×16；具象化灵能锭×32；UXV力场发生器×1",
            ingot(Materials.Eternity, 16),
            ingot(Materials.MHDCSM, 16),
            ingot(Materials.Universium, 16),
            manifested(OrePrefixes.ingot, 32),
            ItemList.Field_Generator_UXV.get(1));
        add(
            26,
            "星门控制水晶×1；磁物质纳米蜂群×1；引力子碎片×1",
            modItem("SGCraft", "sgControllerCrystal", 1, 0),
            Materials.MagMatter.getNanite(1),
            Materials.GravitonShard.getGems(1));
        add(
            27,
            "星阵×1；磁物质纳米蜂群×1；引力子碎片×1；超致密磁流体约束恒星物质板×1",
            CustomItemList.astralArrayFabricator.get(1),
            Materials.MagMatter.getNanite(1),
            Materials.GravitonShard.getGems(1),
            plateSuperdense(Materials.MHDCSM, 1));
        addRequirements(
            28,
            "宇宙坍缩者机械方块×1；UXV部件装配线外壳×1；超致密具象化灵能板×1；星门辐射防护板×1；任意UXV电路×4",
            UpgradeMaterial.exact(RecipeStacks.casing(1, Casings.UniversalCollapserCasing)),
            UpgradeMaterial.exact(ItemRefer.Compassline_Casing_UXV.get(1)),
            UpgradeMaterial.exact(manifested(OrePrefixes.plateSuperdense, 1)),
            UpgradeMaterial.exact(RecipeStacks.exact(1, NHItemList.StargateShieldingFoil.item, 0)),
            UpgradeMaterial.oreDictionary(
                OrePrefixes.circuit.get(Materials.UXV)
                    .toString(),
                ItemList.Circuit_CosmicMainframe.get(4)));
        OTHTechnology.LOG.info("[VoidNexus] Resolved {} upgrade material lists.", COSTS.size());
    }

    private static void addUMVPath(int id, String materialText, ItemStack... special) {
        addUMVPathRequirements(id, materialText, exactRequirements(special));
    }

    private static void addUMVPathRequirements(int id, String materialText, UpgradeMaterial... special) {
        List<UpgradeMaterial> inputs = new ArrayList<>(Arrays.asList(special));
        inputs.add(UpgradeMaterial.exact(ingot(Materials.Hexanite, 1)));
        inputs.add(UpgradeMaterial.exact(shirabon(2)));
        inputs.add(UpgradeMaterial.exact(manifested(OrePrefixes.ingot, 3)));
        addRequirements(id, materialText + "；咒源玄晶锭×1；调律源金锭×2；具象化灵能锭×3", inputs.toArray(new UpgradeMaterial[0]));
    }

    private static UpgradeMaterial[] exactRequirements(ItemStack... stacks) {
        return Arrays.stream(stacks)
            .map(UpgradeMaterial::exact)
            .toArray(UpgradeMaterial[]::new);
    }

    private static void add(int id, String materialText, ItemStack... requestedInputs) {
        addRequirements(id, materialText, exactRequirements(requestedInputs));
    }

    private static void addRequirements(int id, String materialText, UpgradeMaterial... requestedInputs) {
        String[] labels = materialText.startsWith("无（") ? new String[0] : materialText.split("；");
        if (requestedInputs.length != labels.length) {
            OTHTechnology.LOG.warn("[VoidNexus] U{} material count differs from description: {}", id, materialText);
            return;
        }
        boolean valid = true;
        for (int i = 0; i < requestedInputs.length; i++) {
            if (requestedInputs[i].isValid()) continue;
            OTHTechnology.LOG.warn("[VoidNexus] U{} unresolved material #{}: {}", id, i + 1, labels[i]);
            valid = false;
        }
        if (!valid) return;
        COSTS.put(id, Collections.unmodifiableList(Arrays.asList(requestedInputs)));

        ItemStack controller = OTHItemList.VoidNexusMatrix.get(1);
        if (GTUtility.isStackInvalid(controller)) return;
        List<ItemStack> inputs = new ArrayList<>();
        inputs.add(controller);
        for (UpgradeMaterial material : requestedInputs) inputs.add(material.previewStack());

        List<String> description = new ArrayList<>();
        description.add(
            StatCollector.translateToLocal(
                "tc.research_name." + VoidNexusUpgrade.byId(id)
                    .getResearchKey()));
        for (UpgradeMaterial material : requestedInputs) {
            if (material.oreName != null) {
                description.add(StatCollector.translateToLocal("oth.recipe.void_nexus_upgrades.any_uxv"));
            }
            if (material.blankKeystone) {
                description.add(StatCollector.translateToLocal("oth.recipe.void_nexus_upgrades.unbound_keystone"));
            }
        }

        GTValues.RA.stdBuilder()
            .itemInputsUnsafe(inputs.toArray(new ItemStack[0]))
            .duration(1)
            .eut(1)
            .specialValue(id)
            .fake()
            .ignoreCollision()
            .setNEIDesc(description.toArray(new String[0]))
            .addTo(Recipemaps.VOID_NEXUS_UPGRADES);
    }

    public static final class UpgradeMaterial {

        private final ItemStack template;
        private final String oreName;
        private final boolean blankKeystone;

        private UpgradeMaterial(ItemStack template, String oreName, boolean blankKeystone) {
            this.template = GTUtility.isStackInvalid(template) ? null : template.copy();
            this.oreName = oreName;
            this.blankKeystone = blankKeystone;
        }

        private static UpgradeMaterial exact(ItemStack template) {
            return new UpgradeMaterial(template, null, false);
        }

        private static UpgradeMaterial oreDictionary(String oreName, ItemStack representative) {
            return new UpgradeMaterial(representative, oreName, false);
        }

        private static UpgradeMaterial blankKeystone(ItemStack template) {
            return new UpgradeMaterial(template, null, true);
        }

        private boolean isValid() {
            return matches(template);
        }

        private ItemStack previewStack() {
            return template.copy();
        }

        public int amount() {
            return template.stackSize;
        }

        public boolean matches(ItemStack stored) {
            if (GTUtility.isStackInvalid(stored) || stored.stackSize <= 0) return false;
            if (oreName != null) {
                for (int oreId : OreDictionary.getOreIDs(stored)) {
                    if (oreName.equals(OreDictionary.getOreName(oreId))) return true;
                }
                return false;
            }
            if (!template.isItemEqual(stored)) return false;
            NBTTagCompound storedTag = stored.getTagCompound();
            if (blankKeystone && storedTag != null && storedTag.hasKey("dimension")) return false;
            NBTTagCompound requiredTag = template.getTagCompound();
            if (requiredTag == null) return true;
            if (storedTag == null) return false;
            for (Object key : requiredTag.func_150296_c()) {
                String name = (String) key;
                if (!requiredTag.getTag(name)
                    .equals(storedTag.getTag(name))) return false;
            }
            return true;
        }
    }

    private static ItemStack quantumAnomaly(int amount) {
        return exactAmount(
            amount,
            GregTechAPI.sPreloadStarted && Mods.GTPlusPlus.isModLoaded()
                && GregtechItemList.Laser_Lens_Special.hasBeenSet()
                    ? RecipeStacks.exact(
                        1,
                        GregtechItemList.Laser_Lens_Special.getItem(),
                        32000 + MetaGeneratedItemIDs.Laser_Lens_Special.ID)
                    : null);
    }

    private static ItemStack shirabon(int amount) {
        return exactAmount(amount, GGMaterial.shirabon.get(OrePrefixes.ingot, 1));
    }

    private static ItemStack block(Block block, int meta, int amount) {
        return block == null ? null : exactAmount(amount, new ItemStack(block, 1, meta));
    }

    private static ItemStack item(Item item, int meta, int amount) {
        return item == null ? null : exactAmount(amount, new ItemStack(item, 1, meta));
    }

    private static ItemStack modItem(String modId, String registryName, int amount, int meta) {
        return exactAmount(amount, GTModHandler.getModItem(modId, registryName, 1, meta));
    }

    private static ItemStack avaritiaResource(int meta, int amount) {
        return item(LudicrousItems.resource, meta, amount);
    }

    private static ItemStack eternalSingularity(int amount) {
        return modItem("eternalsingularity", "eternal_singularity", amount, 0);
    }

    private static ItemStack compoundSingularity(int meta, int amount) {
        return modItem("eternalsingularity", "combined_singularity", amount, meta);
    }

    private static ItemStack infinityWand() {
        ItemStack wand = GTModHandler.getModItem("Thaumcraft", "WandCasting", 1, 9000);
        if (GTUtility.isStackInvalid(wand)) return null;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("cap", "matrix");
        tag.setString("rod", "infinity");
        wand.setTagCompound(tag);
        return wand;
    }

    private static ItemStack ingot(Materials material, int amount) {
        return ore(OrePrefixes.ingot, material, amount);
    }

    private static ItemStack plate(Materials material, int amount) {
        return ore(OrePrefixes.plate, material, amount);
    }

    private static ItemStack plateSuperdense(Materials material, int amount) {
        return ore(OrePrefixes.plateSuperdense, material, amount);
    }

    private static ItemStack ore(OrePrefixes prefix, Materials material, int amount) {
        return exactAmount(amount, GTOreDictUnificator.get(prefix, material, 1));
    }

    private static ItemStack manifested(OrePrefixes prefix, int amount) {
        return OTHMaterials.ManifestedPsionics == null ? null
            : exactAmount(amount, GTOreDictUnificator.get(prefix, OTHMaterials.ManifestedPsionics, 1));
    }

    private static ItemStack exactAmount(int amount, ItemStack stack) {
        return GTUtility.isStackInvalid(stack) ? null : GTUtility.copyAmountUnsafe(amount, stack);
    }
}
