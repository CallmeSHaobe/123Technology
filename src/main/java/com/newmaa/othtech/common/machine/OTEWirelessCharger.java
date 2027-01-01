package com.newmaa.othtech.common.machine;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;
import static gregtech.api.GregTechAPI.sBlockCasings1;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static tectech.thing.casing.BlockGTCasingsTT.texturePage;
import static tectech.thing.casing.TTCasingsContainer.sBlockCasingsBA0;
import static tectech.thing.casing.TTCasingsContainer.sBlockCasingsTT;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnewhorizons.modularui.api.math.Alignment;
import com.gtnewhorizons.modularui.api.math.Color;
import com.gtnewhorizons.modularui.common.widget.DynamicPositionedColumn;
import com.gtnewhorizons.modularui.common.widget.FakeSyncWidget;
import com.gtnewhorizons.modularui.common.widget.SlotWidget;
import com.gtnewhorizons.modularui.common.widget.TextWidget;
import com.newmaa.othtech.common.machine.gui.OTHGuiBranding;
import com.newmaa.othtech.common.machine.machineclass.OTHTTMultiMachineBaseEM;
import com.newmaa.othtech.common.machine.machineclass.WirelessCharging;
import com.newmaa.othtech.utils.ShapeLoader;

import baubles.api.BaublesApi;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Mods;
import gregtech.api.enums.Textures;
import gregtech.api.enums.TierEU;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import tectech.thing.CustomItemList;
import tectech.thing.block.BlockQuantumGlass;
import tectech.thing.casing.BlockGTCasingsTT;
import tectech.thing.metaTileEntity.multi.base.LedStatus;
import tectech.thing.metaTileEntity.multi.base.Parameters.Group.ParameterIn;
import tectech.thing.metaTileEntity.multi.base.render.TTRenderedExtendedFacingTexture;

@IMetaTileEntity.SkipGenerateDescription
public class OTEWirelessCharger extends OTHTTMultiMachineBaseEM implements ISurvivalConstructable {

    // ===================== Tuning Constants =====================

    private static final int MAX_INTERVAL_TICKS = 1200;

    private enum ChargerTier {

        T1("t1", 6, 9, TierEU.EV, TierEU.ZPM, 5, 131_072),
        T2("t2", 12, 18, TierEU.UV, TierEU.MAX, Integer.MAX_VALUE, Integer.MAX_VALUE);

        final String piece;
        final int horizontalOffset, verticalOffset;
        final int minVoltage, maxVoltage, maxAmperes, maxRadius;

        ChargerTier(String piece, int horizontalOffset, int verticalOffset, long minVoltage, long maxVoltage,
            int maxAmperes, int maxRadius) {
            this.piece = piece;
            this.horizontalOffset = horizontalOffset;
            this.verticalOffset = verticalOffset;
            this.minVoltage = Math.toIntExact(minVoltage);
            this.maxVoltage = Math.toIntExact(maxVoltage);
            this.maxAmperes = maxAmperes;
            this.maxRadius = maxRadius;
        }
    }

    private Setting intervalTicks, amperes, voltage, radiusBlocks;
    private ChargerTier structureTier;
    private int cycleAmperes, cycleVoltage, cycleRadius;
    private long displayedEUt;
    private boolean publicCharging;
    private final Set<UUID> notifiedPlayers = new HashSet<>();

    // ===================== Constructors =====================

    public OTEWirelessCharger(int id, String name, String regionalName) {
        super(id, name, regionalName);
        useLongPower = true;
        eDismantleBoom = false;
    }

    public OTEWirelessCharger(String name) {
        super(name);
        useLongPower = true;
        eDismantleBoom = false;
    }

    // ===================== NBT =====================

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        tag.setBoolean("wlcPublicCharging", publicCharging);
        if (mMaxProgresstime > 0) {
            tag.setInteger("wlcCycleAmps", cycleAmperes);
            tag.setInteger("wlcCycleVoltage", cycleVoltage);
            tag.setInteger("wlcCycleRadius", cycleRadius);
        }
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        publicCharging = tag.getBoolean("wlcPublicCharging");
        structureTier = null;
        notifiedPlayers.clear();
        // The first version stored MUI2 settings separately and paid only at the end of a pulse.
        if (tag.hasKey("parameters")) {
            NBTTagCompound old = tag.getCompoundTag("parameters");
            intervalTicks.set(old.getInteger("intervalTicks"));
            amperes.set(old.getInteger("amperes"));
            voltage.set(old.getInteger("voltage"));
            radiusBlocks.set(old.getInteger("radiusBlocks"));
        } else if (!tag.hasKey("eParamsInD")) {
            parametrization.setToDefaults(true, false);
        }
        cycleAmperes = tag.getInteger("wlcCycleAmps");
        cycleVoltage = tag.getInteger("wlcCycleVoltage");
        cycleRadius = tag.getInteger("wlcCycleRadius");
        // Resume only after the actual structure has validated the saved pulse.
        lEUt = 0;
    }

    // ===================== Machine Parameters =====================

    @Override
    protected void parametersInstantiation_EM() {
        intervalTicks = new Setting(0, 20);
        amperes = new Setting(1, 1);
        voltage = new Setting(2, ChargerTier.T1.minVoltage);
        radiusBlocks = new Setting(3, 512);
        intervalTicks.setLimits(1, MAX_INTERVAL_TICKS);
    }

    private final class Setting {

        private final ParameterIn input;
        private int min = 1, max = Integer.MAX_VALUE;

        Setting(int index, int initial) {
            input = parametrization.getGroup(index / 2, true)
                .makeInParameter(
                    index % 2,
                    initial,
                    (machine, p) -> text("ote.tm.wlc.setting." + index),
                    (machine, p) -> p.get() == Math.rint(p.get())
                        ? LedStatus.fromLimitsInclusiveOuterBoundary(p.get(), min, min, max, max)
                        : LedStatus.STATUS_WRONG);
        }

        void setLimits(int min, int max) {
            this.min = min;
            this.max = max;
            set(input.get());
        }

        int get() {
            double value = input.get();
            int bounded = bounded(value);
            if (bounded != value) set(bounded);
            return bounded;
        }

        private int bounded(double value) {
            if (!Double.isFinite(value)) value = input.getDefault();
            return Math.max(min, Math.min(max, (int) value));
        }

        void set(double value) {
            parametrization.trySetParameters(input.hatchId(), input.parameterId(), (double) bounded(value));
            input.updateStatus();
        }
    }

    // ===================== GUI =====================

    @Override
    protected boolean useMui2() {
        return false;
    }

    @Override
    protected void drawTexts(DynamicPositionedColumn screen, SlotWidget inventorySlot) {
        // TT builds the editable parameter LEDs separately from this read-only screen.
        screen.setSynced(false)
            .setSpace(0);
        screen.widget(new FakeSyncWidget.LongSyncer(this::getActualEnergyUsage, value -> displayedEUt = value));
        screen.widget(
            TextWidget.dynamicString(() -> powerText(displayedEUt))
                .setSynced(false)
                .setDefaultColor(Color.WHITE.normal)
                .setTextAlignment(Alignment.TopLeft)
                .setSize(170, 22));
        OTHGuiBranding.insetLegacyTecTechText(screen);
    }

    @Override
    public void getWailaBody(ItemStack stack, List<String> tips, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        NBTTagCompound data = accessor.getNBTData();
        tips.add(powerText(data.getBoolean("isActive") ? data.getLong("energyUsage") : 0L));
    }

    private static String powerText(long euPerTick) {
        return format("ote.tm.wlc.power", formatNumber(euPerTick));
    }

    @Override
    public boolean isSafeVoidButtonEnabled() {
        return false;
    }

    @Override
    public boolean isPowerPassButtonEnabled() {
        return false;
    }

    // ===================== Processing Logic =====================

    @Override
    protected long getActualEnergyUsage() {
        return mMaxProgresstime > 0 && getBaseMetaTileEntity().isAllowedToWork() ? Math.max(0L, -lEUt) : 0;
    }

    @Override
    protected boolean shouldCheckRecipeThisTick(long tick) {
        // Retry while the TT buffer fills or the operator lowers an excessive power setting.
        return super.shouldCheckRecipeThisTick(tick) || tick % Math.min(20, intervalTicks.get()) == 0;
    }

    @Override
    protected void chargeController_EM(IGregTechTileEntity tile) {
        if (tile.isAllowedToWork()) super.chargeController_EM(tile);
    }

    @Override
    protected @NotNull CheckRecipeResult checkProcessing_EM() {
        lEUt = 0;
        if (structureTier == null) return CheckRecipeResultRegistry.NO_RECIPE;
        // Lock duration, power and range together until TT starts the next cycle.
        cycleAmperes = amperes.get();
        cycleVoltage = voltage.get();
        cycleRadius = radiusBlocks.get();
        int duration = intervalTicks.get();
        long requiredEUt = WirelessCharging.inputEUt(cycleAmperes, cycleVoltage, cycleRadius);
        if (requiredEUt == Long.MAX_VALUE || (long) cycleVoltage * cycleAmperes > Long.MAX_VALUE / duration) {
            return CheckRecipeResultRegistry.POWER_OVERFLOW;
        }
        if (requiredEUt > getMaxInputEu() || requiredEUt > getEUVar()) {
            return CheckRecipeResultRegistry.insufficientPower(requiredEUt);
        }
        mMaxProgresstime = duration;
        mEfficiencyIncrease = 10000;
        mEUt = 0;
        eAmpereFlow = 1;
        lEUt = -requiredEUt;
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Override
    public boolean onRunningTick(ItemStack stack) {
        if (!getBaseMetaTileEntity().isAllowedToWork()) {
            notAllowedToWork_stopMachine_EM();
            return false;
        }
        // Already includes all amperes and transmission loss. Do not apply TT efficiency a second time.
        if (!drainEnergyInput(getActualEnergyUsage(), 1)) {
            stopMachine(ShutDownReasonRegistry.POWER_LOSS);
            return false;
        }
        return true;
    }

    @Override
    public void outputAfterRecipe_EM() {
        // The transmitter runs continuously. An unused pulse expires instead of carrying over.
        if (getActualEnergyUsage() <= 0) return;
        List<EntityPlayer> players = playersInRange();
        if (players.isEmpty()) return;
        long budget = (long) cycleVoltage * cycleAmperes * mMaxProgresstime;
        int tier = GTUtility.getTier(cycleVoltage);
        long share = budget / players.size();
        long remainder = budget % players.size();
        for (int i = 0; i < players.size(); i++) {
            budget -= chargePlayer(players.get(i), tier, share + (i < remainder ? 1 : 0));
        }
        // Redistribute unused shares without multiplying the paid pulse by the number of players.
        if (players.size() > 1) {
            for (EntityPlayer player : players) {
                if (budget == 0) break;
                budget -= chargePlayer(player, tier, budget);
            }
        }
    }

    private long chargePlayer(EntityPlayer player, int tier, long budget) {
        ItemStack swinging = player.isSwingInProgress ? player.getCurrentEquippedItem() : null;
        long left = chargeInventory(player.inventory, swinging, tier, budget);
        if (left > 0 && Mods.Baubles.isModLoaded()) {
            IInventory baubles = BaublesApi.getBaubles(player);
            if (baubles != null) left = chargeInventory(baubles, swinging, tier, left);
        }
        return budget - left;
    }

    // ===================== Access and Charging Range =====================

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer player, float x, float y, float z,
        ItemStack tool) {
        IGregTechTileEntity tile = getBaseMetaTileEntity();
        if (!tile.isServerSide()) return;
        if (!player.getUniqueID()
            .equals(tile.getOwnerUuid())) {
            player.addChatMessage(new ChatComponentTranslation("ote.tm.wlc.owner_required"));
            return;
        }
        publicCharging = !publicCharging;
        tile.markDirty();
        player.addChatMessage(new ChatComponentTranslation(publicCharging ? "ote.tm.wlc.mode.1" : "ote.tm.wlc.mode.0"));
    }

    @Override
    public void onPostTick(IGregTechTileEntity tile, long tick) {
        boolean wasActive = tile.isActive();
        super.onPostTick(tile, tick);
        if (!tile.isServerSide()) return;
        if (!tile.isActive() || getActualEnergyUsage() <= 0) {
            notifiedPlayers.clear();
            return;
        }
        // Match GT++'s one-second range check independently of the configured pulse interval.
        if (wasActive && tick % 20 != 0) return;
        Set<UUID> current = new HashSet<>();
        for (EntityPlayer player : playersInRange()) {
            UUID id = player.getUniqueID();
            current.add(id);
            if (!notifiedPlayers.contains(id)) {
                player.addChatMessage(new ChatComponentTranslation("ote.tm.wlc.enter", cycleRadius));
            }
        }
        for (UUID id : notifiedPlayers) {
            if (current.contains(id)) continue;
            EntityPlayer player = tile.getWorld()
                .func_152378_a(id);
            if (player != null && player.isEntityAlive()) {
                player.addChatMessage(new ChatComponentTranslation("ote.tm.wlc.leave", cycleRadius));
            }
        }
        notifiedPlayers.clear();
        notifiedPlayers.addAll(current);
    }

    private List<EntityPlayer> playersInRange() {
        IGregTechTileEntity tile = getBaseMetaTileEntity();
        List<EntityPlayer> players = new ArrayList<>();
        if (!tile.isServerSide() || !mMachine || !tile.isAllowedToWork()) return players;
        double radiusSq = (double) cycleRadius * cycleRadius;
        for (EntityPlayer player : tile.getWorld().playerEntities) {
            if (!player.isEntityAlive() || player instanceof FakePlayer || player.worldObj != tile.getWorld()) continue;
            if (!publicCharging && !player.getUniqueID()
                .equals(tile.getOwnerUuid())) continue;
            if (player.getDistanceSq(tile.getXCoord() + 0.5, tile.getYCoord() + 0.5, tile.getZCoord() + 0.5)
                <= radiusSq) players.add(player);
        }
        return players;
    }

    // ===================== Inventory Charging =====================

    private long chargeInventory(IInventory inventory, ItemStack swinging, int tier, long remaining) {
        boolean changed = false;
        // InventoryPlayer exposes armor after the main slots. Match GT++'s armor-first order.
        int start = inventory instanceof InventoryPlayer player ? player.mainInventory.length : 0;
        int size = inventory.getSizeInventory();
        for (int slot = 0; slot < size && remaining > 0; slot++) {
            ItemStack stack = inventory.getStackInSlot((start + slot) % size);
            if (stack == null || stack == swinging) continue;
            long charged = WirelessCharging.charge(stack, tier, remaining);
            if (charged <= 0) continue;
            remaining -= charged;
            changed = true;
        }
        if (changed) inventory.markDirty();
        return remaining;
    }

    // ===================== Structure =====================

    private static final int DEPTH_OFFSET = 0;
    private static IStructureDefinition<OTEWirelessCharger> STRUCTURE_DEFINITION;

    private static ChargerTier requestedTier(ItemStack stack) {
        return stack != null && stack.stackSize >= 2 ? ChargerTier.T2 : ChargerTier.T1;
    }

    @Override
    public IStructureDefinition<OTEWirelessCharger> getStructure_EM() {
        if (STRUCTURE_DEFINITION == null) {
            String[][] shapeT1 = ShapeLoader
                .loadCompressed("/assets/123technology/structures/ote/OTEWirelessCharger_shapeT1.shape.gz");
            String[][] shapeT2 = ShapeLoader
                .loadCompressed("/assets/123technology/structures/ote/OTEWirelessCharger_shapeT2.shape.gz");
            STRUCTURE_DEFINITION = StructureDefinition.<OTEWirelessCharger>builder()
                .addShape(ChargerTier.T1.piece, transpose(shapeT1))
                .addShape(ChargerTier.T2.piece, transpose(shapeT2))
                .addElement('A', ofBlock(sBlockCasings1, 4))
                .addElement('B', ofBlock(sBlockCasingsBA0, 3))
                .addElement(
                    'C',
                    buildHatchAdder(OTEWirelessCharger.class).atLeast(Energy.or(HatchElement.EnergyMulti))
                        .adder(OTEWirelessCharger::addEnergyInputToMachineList)
                        .casingIndex(Casings.TeslaBaseCasing.getTextureId())
                        .hint(1)
                        .buildAndChain(sBlockCasingsBA0, 6))
                .addElement('D', ofBlock(sBlockCasingsBA0, 7))
                .addElement('E', ofBlock(sBlockCasingsBA0, 8))
                .addElement('P', ofBlock(sBlockCasingsTT, 0))
                .addElement('M', ofBlock(sBlockCasingsTT, 4))
                .addElement('W', ofBlock(sBlockCasingsTT, 7))
                .addElement('G', ofBlock(BlockQuantumGlass.INSTANCE, 0))
                .addElement(
                    'H',
                    buildHatchAdder(OTEWirelessCharger.class).atLeast(Energy.or(HatchElement.EnergyMulti))
                        .adder(OTEWirelessCharger::addEnergyInputToMachineList)
                        .casingIndex(BlockGTCasingsTT.textureOffset)
                        .hint(2)
                        .buildAndChain(sBlockCasingsTT, 0))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void checkMachine(IGregTechTileEntity tile, ItemStack stack, List<StructureError> errors) {
        structureTier = null;
        // The fixed block behind the controller is A on T1 and M on T2. Probe only one set of hatch adders.
        ForgeDirection back = tile.getFrontFacing()
            .getOpposite();
        ChargerTier tier = tile.getBlockAtSide(back) == sBlockCasingsTT ? ChargerTier.T2 : ChargerTier.T1;
        if (!checkPiece(tier.piece, tier.horizontalOffset, tier.verticalOffset, DEPTH_OFFSET, errors)) return;
        checkHasAnyEnergy(errors);
        if (!errors.isEmpty()) return;
        applyTier(tier);
        repairMachine();
    }

    private void applyTier(ChargerTier tier) {
        structureTier = tier;
        amperes.setLimits(1, tier.maxAmperes);
        voltage.setLimits(tier.minVoltage, tier.maxVoltage);
        radiusBlocks.setLimits(1, tier.maxRadius);
        if (mMaxProgresstime <= 0) return;
        long requiredEUt = WirelessCharging.inputEUt(cycleAmperes, cycleVoltage, cycleRadius);
        if (mMaxProgresstime > MAX_INTERVAL_TICKS || mProgresstime < 0
            || mProgresstime >= mMaxProgresstime
            || cycleAmperes < 1
            || cycleAmperes > tier.maxAmperes
            || cycleVoltage < tier.minVoltage
            || cycleVoltage > tier.maxVoltage
            || cycleRadius < 1
            || cycleRadius > tier.maxRadius
            || requiredEUt == Long.MAX_VALUE
            || (long) cycleVoltage * cycleAmperes > Long.MAX_VALUE / mMaxProgresstime) {
            mProgresstime = mMaxProgresstime = 0;
            lEUt = 0;
        } else {
            lEUt = -requiredEUt;
        }
    }

    @Override
    public void construct(ItemStack stack, boolean hintsOnly) {
        repairMachine();
        ChargerTier tier = requestedTier(stack);
        buildPiece(tier.piece, stack, hintsOnly, tier.horizontalOffset, tier.verticalOffset, DEPTH_OFFSET);
    }

    @Override
    public int survivalConstruct(ItemStack stack, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        ChargerTier tier = requestedTier(stack);
        int realBudget = elementBudget >= 200 ? elementBudget : Math.min(200, elementBudget * 5);
        return survivalBuildPiece(
            tier.piece,
            stack,
            tier.horizontalOffset,
            tier.verticalOffset,
            DEPTH_OFFSET,
            realBudget,
            env,
            false,
            true);
    }

    // ===================== Tooltip =====================

    @Override
    public String[] getStructureDescription(ItemStack stack) {
        boolean t2 = requestedTier(stack) == ChargerTier.T2;
        return new String[] { AQUA + text("otht.con") + ":", AQUA + format(t2 ? "ote.cm.wlc.3" : "ote.cm.wlc.2", GRAY),
            text(t2 ? "ote.cm.wlc.4" : "ote.cm.wlc.0") };
    }

    @Override
    public MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(YELLOW + text("ote.tm.wlc.0"))
            .addInfo(ITALIC + text("ote.tm.wlc.1"))
            .addInfo(ITALIC + AQUA + format("ote.tm.wlc.2", DARK_RED, AQUA))
            .addInfo(GRAY + format("ote.tm.wlc.3", GREEN, GRAY))
            .addInfo(text("ote.tm.wlc.4"))
            .addInfo(text("ote.tm.wlc.5"))
            .addInfo(text("ote.tm.wlc.6"))
            .addInfo(text("ote.tm.wlc.7"))
            .addInfo(text("ote.tm.wlc.8"))
            .addTecTechHatchInfo()
            .addSeparator()
            .addInfo(GREEN + "123Technology - " + DARK_RED + "Wireless Charger")
            .addStructureInfo(AQUA + format("ote.cm.wlc.2", GRAY))
            .beginStructureBlock(13, 10, 9, false)
            .addController(RED + text("ote.tn.wlc") + ": " + text("ote.cm.wlc.1"))
            .addCasing("37", Casings.EVMachineCasing.getLocalizedName(), false)
            .addCasing(
                "8",
                CustomItemList.tM_TeslaPrimary_3.get(1)
                    .getDisplayName(),
                false)
            .addCasing(
                "0-46",
                CustomItemList.tM_TeslaBase.get(1)
                    .getDisplayName(),
                false)
            .addCasing(
                "78",
                CustomItemList.tM_TeslaToroid.get(1)
                    .getDisplayName(),
                false)
            .addCasing(
                "7",
                CustomItemList.tM_TeslaSecondary.get(1)
                    .getDisplayName(),
                false)
            .addEnergyHatch("1-47", text("ote.cm.wlc.0"), 1)
            .addStructureInfoSeparator()
            .addStructureInfo(AQUA + format("ote.cm.wlc.3", GRAY))
            .beginStructureBlock(25, 19, 21, false)
            .addController(RED + text("ote.tn.wlc") + ": " + text("ote.cm.wlc.1"))
            .addCasing(
                "374-385",
                CustomItemList.eM_Power.get(1)
                    .getDisplayName(),
                false)
            .addCasing(
                "321",
                CustomItemList.eM_Containment.get(1)
                    .getDisplayName(),
                false)
            .addCasing(
                "86",
                CustomItemList.eM_Coil.get(1)
                    .getDisplayName(),
                false)
            .addCasing("108", new ItemStack(BlockQuantumGlass.INSTANCE).getDisplayName(), false)
            .addEnergyHatch("1-12", text("ote.cm.wlc.4"), 2)
            .toolTipFinisher();
        return tt;
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTEWirelessCharger(mName);
    }

    // ===================== Textures =====================

    @Override
    public ITexture[] getTexture(IGregTechTileEntity tile, ForgeDirection side, ForgeDirection facing, int colorIndex,
        boolean active, boolean redstone) {
        ITexture casing = Textures.BlockIcons.casingTexturePages[texturePage][16 + 6];
        if (side != facing) return new ITexture[] { casing };
        return new ITexture[] { casing, new TTRenderedExtendedFacingTexture(active ? ScreenON : ScreenOFF) };
    }
}
