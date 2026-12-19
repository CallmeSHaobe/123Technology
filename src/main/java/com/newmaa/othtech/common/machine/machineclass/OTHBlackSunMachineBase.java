package com.newmaa.othtech.common.machine.machineclass;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.ObjIntConsumer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.newmaa.othtech.common.machine.gui.blacksun.BlackSunGui;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunBlueprintHost;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunConsole;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunConsole.State;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunFrame;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunFrame.UpgradeProbe;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunIO;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunMath;
import com.newmaa.othtech.common.machine.machineclass.blacksun.BlackSunStructure;
import com.newmaa.othtech.utils.OTHLocalization;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.client.iconContainers.blocks.GTCustomAlphaBlockIconContainer;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

/** Black Sun settles on start. Undelivered products stay in the IO queue, not the progress bar. */
public abstract class OTHBlackSunMachineBase<T extends OTHBlackSunMachineBase<T>> extends OTHMultiMachineBase<T>
    implements BlackSunBlueprintHost {

    private static final String KEY = "oth.blackSun.process";
    private final BlackSunFrame<T> frame;
    private final int interval;
    private boolean effects = true;
    protected final BlackSunIO io = new BlackSunIO(this);
    protected int lastParallel;
    protected int powerLimit;
    private NBTTagCompound lastBatch = new NBTTagCompound();
    private NBTTagCompound lastFlows = new NBTTagCompound();
    private final BlackSunMath.CycleClock clock = new BlackSunMath.CycleClock();
    private BigInteger batchPower = BigInteger.ZERO;
    private int batchParallel;
    // Unknown until the initial custom-data packet arrives. An unsynced tile is not an unlit reactor.
    private double visualMass = -1;

    // ===================== Constructors =====================

    protected OTHBlackSunMachineBase(int id, String name, String regional, BlackSunStructure<T> structure,
        int interval) {
        super(id, name, regional);
        frame = structure.createFrame(this);
        this.interval = interval;
    }

    protected OTHBlackSunMachineBase(String name, BlackSunStructure<T> structure, int interval) {
        super(name);
        frame = structure.createFrame(this);
        this.interval = interval;
    }

    // ===================== NBT =====================

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        frame.save(tag);
        saveProcess(tag);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        frame.load(tag);
        loadProcess(tag);
    }

    @Override
    public void setItemNBT(NBTTagCompound tag) {
        super.setItemNBT(tag);
        // BlockRenderer collects block drops as NEI ingredients. Its controller must match the
        // unplaced item, without the preview's settings, clock and empty fluid buffers.
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base != null && base.getWorld() != null && GregTechAPI.isDummyWorld(base.getWorld())) return;
        saveProcess(tag);
    }

    private void saveProcess(NBTTagCompound t) {
        NBTTagCompound data = new NBTTagCompound();
        data.setTag("lastBatch", lastBatch);
        data.setTag("lastFlows", lastFlows);
        data.setIntArray("controls", controlSnapshot());
        io.save(data);
        saveMachine(data);
        data.setInteger("tier", frame.tier());
        data.setInteger("remaining", clock.remaining());
        data.setInteger("retry", clock.retry());
        data.setInteger("paused", clock.paused());
        data.setString("batchPower", batchPower.toString());
        data.setInteger("batchParallel", batchParallel);
        data.setBoolean("effects", effects);
        t.setTag(KEY, data);
    }

    private void loadProcess(NBTTagCompound t) {
        if (!t.hasKey(KEY)) return;
        NBTTagCompound data = t.getCompoundTag(KEY);
        frame.restoreTier(data.getInteger("tier"));
        clock.restore(
            interval,
            data.hasKey("batchPower"),
            data.getInteger("remaining"),
            data.hasKey("retry") ? data.getInteger("retry") : null,
            data.getInteger("paused"));
        batchParallel = Math.max(0, data.getInteger("batchParallel"));
        String rate = data.getString("batchPower");
        batchPower = rate.matches("-?[0-9]{1,64}") ? new BigInteger(rate) : BigInteger.ZERO;
        effects = !data.hasKey("effects") || data.getBoolean("effects");
        lastBatch = data.getCompoundTag("lastBatch");
        lastFlows = data.getCompoundTag("lastFlows");
        int[] stored = data.getIntArray("controls");
        // Short legacy arrays retain this machine's defaults for missing controls.
        int[] values = controlSnapshot();
        for (int i = 0; i < Math.min(stored.length, values.length); i++) {
            values[i] = (int) bounded(stored[i], BlackSunConsole.max(kind(), i));
        }
        powerLimit = values[0];
        loadMachine(data, values);
        io.load(data);
    }

    protected abstract void saveMachine(NBTTagCompound data);

    protected abstract void loadMachine(NBTTagCompound data, int[] controls);

    protected static long bounded(long value, long max) {
        return Math.max(0, Math.min(max, value));
    }

    // ===================== Machine Parameters =====================

    @Override
    protected boolean isEnablePerfectOverclock() {
        return false;
    }

    @Override
    protected float getSpeedBonus() {
        return 1;
    }

    @Override
    protected float getEuModifier() {
        return 1;
    }

    @Override
    public int getMaxParallelRecipes() {
        return Math.max(1, lastParallel);
    }

    @Override
    public boolean supportsPowerPanel() {
        return false;
    }

    @Override
    public boolean supportsVoidProtection() {
        return false;
    }

    @Override
    public boolean supportsInputSeparation() {
        return false;
    }

    @Override
    public boolean supportsBatchMode() {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    public int kind() {
        return frame.layout()
            .index();
    }

    public int tier() {
        return frame.tier();
    }

    public boolean effectsEnabled() {
        return effects;
    }

    public boolean hasDebugPower() {
        return frame.hasDebugPower();
    }

    // ===================== Processing Logic =====================

    @Override
    public CheckRecipeResult checkProcessing() {
        return CheckRecipeResultRegistry.NO_RECIPE;
    }

    // Black Sun pays for a whole interval in onPostTick instead of running GT's per-tick recipe loop.
    @Override
    protected void runMachine(IGregTechTileEntity base, long tick) {}

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        super.onPostTick(base, tick);
        if (!base.isServerSide() || mStartUpCheck >= 0) return;
        boolean enabled = mMachine && base.isAllowedToWork();
        if (enabled && io.hasPending()) io.flush();
        if (enabled && clock.remaining() > 0) duringPaidCycle();
        if (clock.ready(enabled)) {
            boolean started = cycle(true);
            clock.start(started, interval);
            if (started) {
                batchPower = io.power();
                batchParallel = lastParallel;
                if (io.hasPending()) io.flush();
            }
            base.markDirty();
        }
        boolean running = enabled && clock.remaining() > 0;
        if (running) {
            io.restoreReadout("running", batchPower);
            lastParallel = batchParallel;
        } else if (!enabled) {
            io.restoreReadout(clock.remaining() > 0 ? "paused" : "idle", BigInteger.ZERO);
        }
        setCheckRecipeResult(running ? CheckRecipeResultRegistry.SUCCESSFUL : CheckRecipeResultRegistry.NONE);
        mEfficiency = 10000;
        mProgresstime = running ? interval - clock.remaining() : 0;
        mMaxProgresstime = running ? interval : 0;
        base.setActive(running);
        if (clock.advance(enabled, interval)) {
            // Stopping holds the paid cycle, but the restraint and black hole still age.
            cycle(false);
            base.markDirty();
        }
    }

    protected final int dimension() {
        return getBaseMetaTileEntity().getWorld().provider.dimensionId;
    }

    protected final boolean allowed(BigInteger eu, int ticks) {
        return io.canPay(eu) && (powerLimit == 0 || eu.compareTo(
            BigInteger.TEN.pow(11 + powerLimit)
                .multiply(BigInteger.valueOf(ticks)))
            <= 0);
    }

    protected final NBTTagCompound lastBatch() {
        return lastBatch;
    }

    protected final long delivered(String name) {
        return lastFlows.getLong(name);
    }

    protected final void describeBatch(long primary, long secondary, long retained, Fluid fluid, boolean boost) {
        lastBatch = new NBTTagCompound();
        lastFlows = new NBTTagCompound();
        lastBatch.setLong("a", primary);
        lastBatch.setLong("b", secondary);
        lastBatch.setLong("retain", retained);
        if (fluid != null) lastBatch.setString("fluid", fluid.getName());
        lastBatch.setBoolean("boost", boost);
        if (io.debugPowered()) lastBatch.setBoolean("debugPower", true);
    }

    protected final void recordFlow(Fluid fluid, long litres) {
        lastFlows.setLong(fluid.getName(), litres);
    }

    private boolean cycle(boolean enabled) {
        io.begin();
        lastParallel = 0;
        return runCycle(enabled && io.owner() != null);
    }

    protected abstract boolean runCycle(boolean enabled);

    /** Optional work while a prepaid batch is in progress, after the pending output flush. */
    protected void duringPaidCycle() {}

    // ===================== Structure =====================

    public abstract int checkUpgrade(UpgradeProbe scan, List<StructureError> errors);

    public boolean acceptsHatch(IMetaTileEntity hatch) {
        return BlackSunStructure.accepts(hatch);
    }

    public boolean requiresInputHatch() {
        return true;
    }

    public boolean keepsServiceInputs() {
        return false;
    }

    public ItemStack upgradeItem() {
        return null;
    }

    public final boolean isUpgradeItem(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) return false;
        ItemStack expected = upgradeItem();
        return expected != null && stack.isItemEqual(expected);
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        return BlackSunFrame.alignmentLimits();
    }

    @Override
    public void onPreTick(IGregTechTileEntity base, long tick) {
        super.onPreTick(base, tick);
        frame.onPreTick(base, tick);
    }

    @Override
    public void checkMachine(IGregTechTileEntity base, ItemStack stack, List<StructureError> errors) {
        frame.checkMachine(base, errors);
    }

    @Override
    public void construct(ItemStack trigger, boolean hintsOnly) {
        frame.construct(trigger, hintsOnly, this::buildPiece);
    }

    @Override
    public int survivalConstruct(ItemStack trigger, int elementBudget, ISurvivalBuildEnvironment env) {
        return frame.survivalConstruct(trigger, elementBudget, env, this::buildPiece, this::survivalBuildPiece);
    }

    @Override
    public int describeBlueprints(ObjIntConsumer<ItemStack> upgrade) {
        return frame.describeBlueprints(upgrade);
    }

    @Override
    public ItemStack getPreviewSlotItem() {
        return frame.getPreviewSlotItem();
    }

    // ===================== GUI and Readout =====================

    private static final String READOUT_KEY = "oth.blackSun.readout";
    private static final String[] TIERS = { "§dUMV", "§bUXV", "§cMAX" };

    @Override
    protected MTEMultiBlockBaseGui<?> getGui() {
        return new BlackSunGui(this);
    }

    @Override
    public String[] getInfoData() {
        List<String> lines = new ArrayList<>();
        lines.add(super.getInfoData()[0]);
        appendInfo(lines, readout(), true);
        return lines.toArray(new String[0]);
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        // GT's generic energyUsage is a long with an inverted sign. Use our exact signed value instead.
        tag.removeTag("energyUsage");
        tag.removeTag("maxParallelRecipes");
        tag.removeTag("powerPanelMaxParallel");
        tag.setTag(READOUT_KEY, readout());
    }

    @Override
    public void getWailaBody(ItemStack stack, List<String> tip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaBody(stack, tip, accessor, config);
        appendInfo(
            tip,
            accessor.getNBTData()
                .getCompoundTag(READOUT_KEY),
            accessor.getPlayer() != null && accessor.getPlayer()
                .isSneaking());
    }

    public final NBTTagCompound readout() {
        boolean paid = clock.remaining() > 0;
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger("kind", kind());
        data.setInteger("tier", tier());
        // Maintenance can reset the transient IO status while a stopped machine holds a paid batch.
        boolean running = "running".equals(io.status());
        data.setString("status", paid && !running ? "paused" : io.status());
        data.setString(
            "power",
            io.power()
                .toString());
        data.setLong("backlog", io.backlog());
        // The clock reaches zero at the end of the final running tick. Polling at a fixed
        // interval must still see that tick's batch, even if it lands here every cycle.
        if ((paid || running) && lastBatch.hasKey("a")) {
            data.setTag("batch", lastBatch);
            data.setInteger("parallel", lastParallel);
        }
        if (paid) data.setInteger("parallel", batchParallel);
        appendReadout(data, running);
        return data;
    }

    protected void appendReadout(NBTTagCompound data, boolean running) {}

    protected static String tr(String key) {
        return OTHLocalization.text("oth.blacksun." + key);
    }

    protected static String number(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    private static String voltage(String signed, boolean debugPower) {
        if (!signed.matches("-?[0-9]{1,64}")) return "";
        BigInteger power = new BigInteger(signed);
        if (power.signum() == 0) return "";
        String draw = debugPower ? "hud.debugDraw" : "hud.draw";
        return (power.signum() > 0 ? "§a" + tr("hud.produce") : "§e" + tr(draw)) + " §f"
            + String.format(Locale.ROOT, "%,d", power.abs())
            + " §7EU/t";
    }

    protected static String batchFluid(NBTTagCompound batch) {
        String key = batch.getString("fluid");
        if (key.isEmpty()) return tr("hud.total");
        Fluid f = FluidRegistry.getFluid(key);
        return f == null ? tr("hud.total") : f.getLocalizedName(new FluidStack(f, 1));
    }

    protected final void appendInfo(List<String> tip, NBTTagCompound data, boolean detail) {
        if (!data.hasKey("tier")) return;
        int tier = Math.min(2, Math.max(0, data.getInteger("tier")));
        String status = data.getString("status");
        String state = TIERS[tier] + " §7· " + ("running".equals(status) ? "§a" : "§e") + tr("status." + status);
        NBTTagCompound batch = data.getCompoundTag("batch");

        boolean show = batch.hasKey("a");
        int n = data.getInteger("parallel");
        if (show && n > 0) state += parallelInfo(n);
        if (show && batch.getBoolean("boost")) state += " §6" + tr("hud.boost");
        tip.add(state);
        String power = voltage(data.getString("power"), batch.getBoolean("debugPower"));
        if (!power.isEmpty()) tip.add(power);
        appendMachineInfo(tip, data, batch, detail);
        long backlog = data.getLong("backlog");
        if (backlog > 0) tip.add("§e" + tr("buffer") + " §f" + number(backlog) + " L");
    }

    protected String parallelInfo(int parallel) {
        return "  §b" + tr("parallel") + " " + parallel + "×";
    }

    protected abstract void appendMachineInfo(List<String> tip, NBTTagCompound data, NBTTagCompound batch,
        boolean detail);

    public abstract void sampleInputs(long[] inventory);

    public abstract void fillConsole(State state, NBTTagCompound data);

    /** A detached copy in the original nine-slot NBT and console format. */
    public abstract int[] controlSnapshot();

    public boolean applyConsoleControl(int key, String value) {
        return applyControl(key, parseNumber(value));
    }

    protected static long parseNumber(String text) {
        if (text.isEmpty() || text.length() > 13) return -1;
        long value = 0;
        for (int i = 0; i < text.length(); i++) {
            int digit = text.charAt(i) - '0';
            if (digit < 0 || digit > 9) return -1;
            value = 10 * value + digit;
        }
        return value;
    }

    public final boolean applyControl(int key, long value) {
        if (key < 0 || key > 9 || value < 0) return false;
        if (key == 9) {
            if (value > 1) return false;
            effects = value == 1;
            return true;
        }
        if (key == 0) {
            if (!acceptsPowerLimit() || value > BlackSunConsole.max(kind(), key)) return false;
            powerLimit = (int) value;
            return true;
        }
        return applyMachineControl(key, value);
    }

    protected boolean acceptsPowerLimit() {
        return true;
    }

    protected abstract boolean applyMachineControl(int key, long value);

    protected final boolean validSetting(int key, long value) {
        int max = BlackSunConsole.max(kind(), key);
        return max > 0 && value <= max;
    }

    protected double reactorMass() {
        return 0;
    }

    // ===================== Textures and Effects =====================

    private static final ITexture[] IDLE_FRONTS = new ITexture[BlackSunStructure.Layout.values().length];
    private static final ITexture[] ACTIVE_FRONTS = new ITexture[IDLE_FRONTS.length];
    private static final ITexture[] ACTIVE_GLOWS = new ITexture[IDLE_FRONTS.length];

    @SideOnly(Side.CLIENT)
    public static void registerFronts() {
        for (BlackSunStructure.Layout layout : BlackSunStructure.Layout.values()) {
            int index = layout.index();
            String prefix = "blacksun/front" + index;
            IDLE_FRONTS[index] = front(prefix + "_0", false);
            ACTIVE_FRONTS[index] = front(prefix + "_1", false);
            ACTIVE_GLOWS[index] = front(prefix + "_1_glow", true);
        }
    }

    @SideOnly(Side.CLIENT)
    private static ITexture front(String icon, boolean glow) {
        var texture = TextureFactory.builder()
            .addIcon(GTCustomAlphaBlockIconContainer.create("123technology", icon))
            .extFacing();
        return (glow ? texture.glow() : texture).build();
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity base, ForgeDirection side, ForgeDirection facing, int color,
        boolean active, boolean redstone) {
        ITexture casing = Textures.BlockIcons.getCasingTextureForId(BlackSunStructure.controllerTexture());
        if (side != facing) return new ITexture[] { casing };
        int index = kind();
        return active ? new ITexture[] { casing, ACTIVE_FRONTS[index], ACTIVE_GLOWS[index] }
            : new ITexture[] { casing, IDLE_FRONTS[index] };
    }

    @Override
    public void onFirstTick(IGregTechTileEntity base) {
        super.onFirstTick(base);
        // GT may retire the controller from the client tick list immediately after this callback.
        if (base.isClientSide()) registerClientEffects(base);
        base.setLightValue((byte) 15);
    }

    @SideOnly(Side.CLIENT)
    private void registerClientEffects(IGregTechTileEntity base) {
        com.newmaa.othtech.client.effects.BlackSunClientEffects.track(this, base);
    }

    public double displayedMass() {
        return visualMass;
    }

    @Override
    public byte getUpdateData() {
        // CHANGE_CUSTOM_DATA reserves the high bit. Only the visual radius is quantized.
        double mass = reactorMass();
        int scale = mass <= 0 ? 0 : Math.max(1, (int) Math.round(15 * Math.cbrt(mass / 1600)));
        return (byte) ((scale << 3) | (effects ? 4 : 0) | frame.tier());
    }

    @Override
    public void onValueUpdate(byte value) {
        effects = (value & 4) != 0;
        frame.restoreTier(value & 3);
        visualMass = 1600 * Math.pow(((value & 127) >>> 3) / 15D, 3);
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base != null && base.isClientSide()) registerClientEffects(base);
    }

}
