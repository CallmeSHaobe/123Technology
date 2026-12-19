package com.newmaa.othtech.common.machine;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;
import static gregtech.api.casing.Casings.SolidSteelMachineCasing;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static tectech.thing.casing.BlockGTCasingsTT.texturePage;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizons.modularui.api.math.Alignment;
import com.gtnewhorizons.modularui.api.math.Color;
import com.gtnewhorizons.modularui.common.widget.DynamicPositionedColumn;
import com.gtnewhorizons.modularui.common.widget.FakeSyncWidget;
import com.gtnewhorizons.modularui.common.widget.SlotWidget;
import com.gtnewhorizons.modularui.common.widget.TextWidget;
import com.newmaa.othtech.common.machine.gui.OTHGuiBranding;
import com.newmaa.othtech.common.machine.machineclass.OTHTTMultiMachineBaseEM;
import com.newmaa.othtech.common.machine.machineclass.WirelessCharging;

import baubles.api.BaublesApi;
import gregtech.api.enums.Mods;
import gregtech.api.enums.Textures;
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
import tectech.thing.metaTileEntity.multi.base.LedStatus;
import tectech.thing.metaTileEntity.multi.base.Parameters.Group.ParameterIn;
import tectech.thing.metaTileEntity.multi.base.render.TTRenderedExtendedFacingTexture;

@IMetaTileEntity.SkipGenerateDescription
public class OTEWirelessCharger extends OTHTTMultiMachineBaseEM implements ISurvivalConstructable {

    // ===================== Tuning Constants =====================

    // Even the largest pulse fits in the exact integer range of IC2's double EU API.
    private static final int MAX_INTERVAL_TICKS = 1200;
    private static final int MAX_AMPERES = 2048;
    private static final int MAX_RADIUS_BLOCKS = 60_000_000;

    private Setting intervalTicks, amperes, voltage, radiusBlocks;
    private int cycleAmperes, cycleVoltage, cycleRadius;
    private long displayedEUt;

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
        if (mMaxProgresstime > 0) {
            tag.setInteger("wlcCycleAmps", cycleAmperes);
            tag.setInteger("wlcCycleVoltage", cycleVoltage);
            tag.setInteger("wlcCycleRadius", cycleRadius);
        }
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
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
        if (mMaxProgresstime < 1 || mMaxProgresstime > MAX_INTERVAL_TICKS
            || cycleAmperes < 1
            || cycleAmperes > MAX_AMPERES
            || cycleVoltage < 1
            || cycleRadius < 1
            || cycleRadius > MAX_RADIUS_BLOCKS) {
            mProgresstime = mMaxProgresstime = 0;
            lEUt = 0;
        } else {
            lEUt = -WirelessCharging.inputEUt(cycleAmperes, cycleVoltage, cycleRadius);
        }
    }

    // ===================== Machine Parameters =====================

    @Override
    protected void parametersInstantiation_EM() {
        intervalTicks = new Setting(0, 20, MAX_INTERVAL_TICKS);
        amperes = new Setting(1, 16, MAX_AMPERES);
        voltage = new Setting(2, 2_097_152, Integer.MAX_VALUE);
        radiusBlocks = new Setting(3, 512, MAX_RADIUS_BLOCKS);
    }

    private final class Setting {

        private final ParameterIn input;
        private final int max;

        Setting(int index, int initial, int max) {
            this.max = max;
            input = parametrization.getGroup(index / 2, true)
                .makeInParameter(
                    index % 2,
                    initial,
                    (machine, p) -> text("ote.tm.wlc.setting." + index),
                    (machine, p) -> p.get() == Math.rint(p.get())
                        ? LedStatus.fromLimitsInclusiveOuterBoundary(p.get(), 1, 1, max, max)
                        : LedStatus.STATUS_WRONG);
        }

        int get() {
            return bounded(input.get());
        }

        private int bounded(double value) {
            if (!Double.isFinite(value) || value <= 0) return (int) input.getDefault();
            return Math.max(1, Math.min(max, (int) value));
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
        // Lock duration, power and range together until TT starts the next cycle.
        cycleAmperes = amperes.get();
        cycleVoltage = voltage.get();
        cycleRadius = radiusBlocks.get();
        long requiredEUt = WirelessCharging.inputEUt(cycleAmperes, cycleVoltage, cycleRadius);
        if (requiredEUt > getMaxInputEu() || requiredEUt > getEUVar()) {
            return CheckRecipeResultRegistry.insufficientPower(requiredEUt);
        }
        mMaxProgresstime = intervalTicks.get();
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
        EntityPlayer player = ownerInRange();
        if (player == null || getActualEnergyUsage() <= 0) return;
        long budget = (long) cycleVoltage * cycleAmperes * mMaxProgresstime;
        int tier = GTUtility.getTier(cycleVoltage);
        ItemStack swinging = player.isSwingInProgress ? player.getCurrentEquippedItem() : null;
        long left = chargeInventory(player.inventory, swinging, tier, budget);
        if (left > 0 && Mods.Baubles.isModLoaded()) {
            IInventory baubles = BaublesApi.getBaubles(player);
            if (baubles != null) chargeInventory(baubles, swinging, tier, left);
        }
    }

    private EntityPlayer ownerInRange() {
        IGregTechTileEntity tile = getBaseMetaTileEntity();
        if (!tile.isServerSide() || !mMachine || !tile.isAllowedToWork()) return null;
        UUID owner = tile.getOwnerUuid();
        if (owner == null) return null;
        EntityPlayer player = tile.getWorld()
            .func_152378_a(owner);
        if (player == null || !player.isEntityAlive() || player.worldObj != tile.getWorld()) return null;
        double distanceSq = player
            .getDistanceSq(tile.getXCoord() + 0.5, tile.getYCoord() + 0.5, tile.getZCoord() + 0.5);
        return distanceSq <= (double) cycleRadius * cycleRadius ? player : null;
    }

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

    private static final String MAIN = "main";
    private static final int X = 1, Y = 1, Z = 0;
    private static final IStructureDefinition<OTEWirelessCharger> STRUCTURE = IStructureDefinition
        .<OTEWirelessCharger>builder()
        .addShape(MAIN, new String[][] { { "AAA", "A~A", "AAA" }, { "AAA", "A-A", "AAA" }, { "AAA", "AAA", "AAA" } })
        .addElement(
            'A',
            buildHatchAdder(OTEWirelessCharger.class).atLeast(Energy.or(HatchElement.EnergyMulti))
                .casingIndex(SolidSteelMachineCasing.getTextureId())
                .hint(1)
                .buildAndChain(SolidSteelMachineCasing.asElement()))
        .build();

    @Override
    public IStructureDefinition<OTEWirelessCharger> getStructure_EM() {
        return STRUCTURE;
    }

    @Override
    public void checkMachine(IGregTechTileEntity tile, ItemStack stack, List<StructureError> errors) {
        if (!checkPiece(MAIN, X, Y, Z, errors)) return;
        checkHasAnyEnergy(errors);
        repairMachine();
    }

    @Override
    public void construct(ItemStack stack, boolean hintsOnly) {
        buildPiece(MAIN, stack, hintsOnly, X, Y, Z);
    }

    @Override
    public int survivalConstruct(ItemStack stack, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(MAIN, stack, X, Y, Z, elementBudget, env, false, true);
    }

    // ===================== Tooltip =====================

    @Override
    public String[] getStructureDescription(ItemStack stack) {
        return new String[] { EnumChatFormatting.AQUA + text("otht.con") + ":", text("ote.cm.wlc.0") };
    }

    @Override
    public MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(text("ote.tm.wlc.0"))
            .addInfo(text("ote.tm.wlc.1"))
            .addInfo(text("ote.tm.wlc.2"))
            .addInfo(text("ote.tm.wlc.3"))
            .addInfo(text("ote.tm.wlc.4"))
            .addInfo(text("ote.tm.wlc.5"))
            .addTecTechHatchInfo()
            .addSeparator()
            .addInfo("§a123Technology - §4Wireless Charger")
            .beginStructureBlock(3, 3, 3, true)
            .addController(text("ote.tn.wlc"))
            .addCasingInfoRange(SolidSteelMachineCasing.getLocalizedName(), 0, 24, false)
            .addEnergyHatch(text("oth.hint.any_energy_hatch"), 1)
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
