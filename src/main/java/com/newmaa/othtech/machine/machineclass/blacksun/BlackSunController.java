package com.newmaa.othtech.machine.machineclass.blacksun;

import static net.minecraft.util.StatCollector.canTranslate;
import static net.minecraft.util.StatCollector.translateToLocal;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.newmaa.othtech.machine.OTEBlackSun;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.client.iconContainers.blocks.GTCustomAlphaBlockIconContainer;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

/** Runtime controller logic kept with its package-private Black Sun components. */
public abstract class BlackSunController extends BlackSunFrame {

    private static final String KEY = "oth.blackSun.process";
    private static final int[][] SIZE = { { 53, 41, 21 }, { 67, 92, 75 }, { 115, 59, 97 }, { 65, 41, 23 } };
    public boolean effects = true;
    final BlackSunProcess process;
    private final BlackSunMath.CycleClock clock = new BlackSunMath.CycleClock();
    private BigInteger batchPower = BigInteger.ZERO;
    private int batchParallel;
    // Unknown until the initial custom-data packet arrives. An unsynced tile is not an unlit reactor.
    private double visualMass = -1;

    protected BlackSunController(int id, String name, String regional, int kind) {
        super(id, name, regional, kind);
        process = new BlackSunProcess(this);
    }

    protected BlackSunController(String name, int kind) {
        super(name, kind);
        process = new BlackSunProcess(this);
    }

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
        return process == null ? 1 : Math.max(1, process.lastParallel);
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

    @Override
    public CheckRecipeResult checkProcessing() {
        return CheckRecipeResultRegistry.NO_RECIPE;
    }

    // GT's ordinary recipe loop can retry several times per tick. These four state machines instead
    // settle one prepaid interval at a time, with independent maintenance even when the frame breaks.
    @Override
    protected void runMachine(IGregTechTileEntity base, long tick) {}

    @Override
    public void onFirstTick(IGregTechTileEntity base) {
        super.onFirstTick(base);
        // GT can retire the controller from the client tick list immediately after this callback.
        if (base.isClientSide()) registerClientEffects(base);
        // Only these controllers emit light. The machine block itself is shared by all GT machines.
        base.setLightValue((byte) 15);
    }

    @SideOnly(Side.CLIENT)
    private void registerClientEffects(IGregTechTileEntity base) {
        com.newmaa.othtech.client.effects.BlackSunClientEffects.track((OTEBlackSun) this, base);
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        super.onPostTick(base, tick);
        if (!base.isServerSide() || mStartUpCheck >= 0) return;
        int interval = kind == 2 ? 100 : 20;
        boolean enabled = mMachine && base.isAllowedToWork();
        if (enabled && process.io.hasPending()) process.io.flush();
        if (enabled && kind == 1 && process.reflux > 0 && clock.remaining > 0) process.flushReflux();
        if (clock.ready(enabled)) {
            boolean started = process.cycle(true);
            clock.start(started, interval);
            if (started) {
                batchPower = process.io.power;
                batchParallel = process.lastParallel;
                if (process.io.hasPending()) process.io.flush();
            }
            base.markDirty();
        }
        boolean running = enabled && clock.remaining > 0;
        if (running) {
            process.io.status = "running";
            process.io.power = batchPower;
            process.lastParallel = batchParallel;
        } else if (!enabled) {
            process.io.power = BigInteger.ZERO;
            process.io.status = clock.remaining > 0 ? "paused" : "idle";
        }
        checkRecipeResult = running ? CheckRecipeResultRegistry.SUCCESSFUL : CheckRecipeResultRegistry.NONE;
        mEfficiency = 10000;
        mProgresstime = running ? interval - clock.remaining : 0;
        mMaxProgresstime = running ? interval : 0;
        base.setActive(running);
        if (clock.advance(enabled, interval)) {
            // Stopping holds the paid cycle, but the restraint and black hole still age.
            process.cycle(false);
            base.markDirty();
        }
    }

    NBTTagCompound readout() {
        NBTTagCompound data = BlackSunReadout.snapshot(this, clock.remaining > 0);
        if (clock.remaining > 0) data.setInteger("parallel", batchParallel);
        return data;
    }

    @Override
    public String[] getInfoData() {
        List<String> lines = new ArrayList<>();
        lines.add(super.getInfoData()[0]);
        BlackSunReadout.append(lines, readout(), true);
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
        tag.setTag(BlackSunReadout.KEY, readout());
    }

    @Override
    public void getWailaBody(ItemStack stack, List<String> tip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaBody(stack, tip, accessor, config);
        BlackSunReadout.append(
            tip,
            accessor.getNBTData()
                .getCompoundTag(BlackSunReadout.KEY),
            accessor.getPlayer() != null && accessor.getPlayer()
                .isSneaking());
    }

    @Override
    public void saveNBTData(NBTTagCompound t) {
        super.saveNBTData(t);
        saveProcess(t);
    }

    @Override
    public void setItemNBT(NBTTagCompound t) {
        super.setItemNBT(t);
        // BlockRenderer collects block drops as NEI ingredients. Its controller must match the
        // unplaced item, without the preview's settings, clock and empty fluid buffers.
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base != null && base.getWorld() != null && GregTechAPI.isDummyWorld(base.getWorld())) return;
        saveProcess(t);
    }

    private void saveProcess(NBTTagCompound t) {
        NBTTagCompound data = new NBTTagCompound();
        process.save(data);
        data.setInteger("tier", tier);
        data.setInteger("remaining", clock.remaining);
        data.setInteger("retry", clock.retry);
        data.setInteger("paused", clock.paused);
        data.setString("batchPower", batchPower.toString());
        data.setInteger("batchParallel", batchParallel);
        data.setBoolean("effects", effects);
        t.setTag(KEY, data);
    }

    @Override
    public void loadNBTData(NBTTagCompound t) {
        super.loadNBTData(t);
        if (!t.hasKey(KEY)) return;
        NBTTagCompound data = t.getCompoundTag(KEY);
        tier = Math.max(0, Math.min(kind == 2 ? 2 : 1, data.getInteger("tier")));
        int interval = kind == 2 ? 100 : 20;
        int left = Math.max(0, Math.min(interval, data.getInteger("remaining")));
        // Older snapshots used one countdown for both failed and successful attempts.
        clock.remaining = data.hasKey("batchPower") ? left : 0;
        clock.retry = clock.remaining > 0 ? 0
            : Math.max(0, Math.min(interval, data.hasKey("retry") ? data.getInteger("retry") : left));
        clock.paused = Math.max(0, Math.min(interval - 1, data.getInteger("paused")));
        batchParallel = Math.max(0, data.getInteger("batchParallel"));
        String rate = data.getString("batchPower");
        batchPower = rate.matches("-?[0-9]{1,64}") ? new BigInteger(rate) : BigInteger.ZERO;
        effects = !data.hasKey("effects") || data.getBoolean("effects");
        process.load(data);
    }

    public double displayedMass() {
        return visualMass;
    }

    @Override
    public byte getUpdateData() {
        // CHANGE_CUSTOM_DATA reserves the high bit. Only the visual radius is quantized.
        int scale = process.mass <= 0 ? 0 : Math.max(1, (int) Math.round(15 * Math.cbrt(process.mass / 1600)));
        return (byte) ((scale << 3) | (effects ? 4 : 0) | tier);
    }

    @Override
    public void onValueUpdate(byte value) {
        effects = (value & 4) != 0;
        tier = value & 3;
        visualMass = 1600 * Math.pow(((value & 127) >>> 3) / 15D, 3);
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base != null && base.isClientSide()) registerClientEffects(base);
    }

    @Override
    protected MTEMultiBlockBaseGui<?> getGui() {
        return new BlackSunGui((OTEBlackSun) this);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        int[] size = SIZE[kind];
        String key = "oth.blacksun.tip." + kind + ".";
        var t = new MultiblockTooltipBuilder().addMachineType(translateToLocal(key + "type"))
            .addInfo(translateToLocal(key + "quote"));
        // Each page has its own contiguous, one-based list of translated lines.
        for (int i = 1; canTranslate(key + i); i++) {
            String line = translateToLocal(key + i);
            if ("---".equals(line)) t.addSeparator();
            else t.addInfo(line);
        }
        t.addSeparator()
            .addInfo(translateToLocal("oth.blacksun.wireless"))
            .addInfo("§a123Technology - Project Black Sun");
        if (kind == 0) t.beginVariableStructureBlock(21, size[0], size[1], size[1], size[2], size[2], false);
        else t.beginStructureBlock(size[0], size[1], size[2], false);
        t.addController(translateToLocal("oth.blacksun.panel." + kind));
        String structureKey = key + "structure.";
        for (int i = 1; canTranslate(structureKey + i); i++) t.addStructureInfo(translateToLocal(structureKey + i));
        t.addStructureInfo(translateToLocal("oth.blacksun.tierLock"))
            .addStructureInfo(translateToLocal("oth.blacksun.ports"))
            .addInputHatch(translateToLocal(kind == 0 ? "oth.blacksun.optional" : "oth.blacksun.input"), 1)
            .addOutputHatch(translateToLocal("oth.blacksun.output"), 1);
        if (kind == 2) t.addInputBus(translateToLocal("oth.blacksun.seedBus"), 1);
        t.addStructureInfo(translateToLocal("oth.blacksun.debug"));
        t.toolTipFinisher();
        return t;
    }

    public static void registerFronts() {
        Fronts.init();
    }

    private static final class Fronts {

        static final ITexture[][] FACES = new ITexture[4][2];

        static void init() {
            for (int i = 0; i < 4; i++) for (int j = 0; j < 2; j++) {
                var tex = TextureFactory.builder()
                    .addIcon(GTCustomAlphaBlockIconContainer.create("123technology", "blacksun/front" + i + "_" + j))
                    .extFacing();
                FACES[i][j] = (j == 1 ? tex.glow() : tex).build();
            }
        }
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity base, ForgeDirection side, ForgeDirection facing, int color,
        boolean active, boolean redstone) {
        ITexture shell = Textures.BlockIcons.getCasingTextureForId(BlackSunStructure.controllerTexture());
        if (side != facing) return new ITexture[] { shell };
        return new ITexture[] { shell, Fronts.FACES[kind][active ? 1 : 0] };
    }
}
