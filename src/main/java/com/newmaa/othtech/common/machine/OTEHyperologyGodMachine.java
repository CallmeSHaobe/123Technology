package com.newmaa.othtech.common.machine;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.common.io.ByteArrayDataInput;
import com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyLedger;
import com.newmaa.othtech.common.machine.machineclass.hyperology.StarPart;
import com.newmaa.othtech.common.machine.machineclass.hyperology.TempleLighting;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.common.render.IMTERenderer;
import io.netty.buffer.ByteBuf;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEHyperologyGodMachine extends OTEHyperologyPart<OTEHyperologyGodMachine> implements IMTERenderer {

    final HyperologyLedger ledger = new HyperologyLedger();
    private final OTEStarSatellite<?>[] modules = new OTEStarSatellite<?>[StarPart.MODULES];
    private final int[] boundSocket = new int[StarPart.MODULES];
    private final ForgeDirection[] directions = new ForgeDirection[StarPart.SOCKETS];
    private final int[][] offsets = new int[StarPart.SOCKETS][3];
    private ForgeDirection lastFacing;
    private int links;
    private final long[] dockStatus = new long[StarPart.STATUS_WORDS];
    boolean needsRelight = true;
    private boolean ignitionEnabled, effectsEnabled;
    private int renderBs, renderBn;
    int bs, bn;
    private long draw, remaining;

    // ===================== Constructors =====================
    public OTEHyperologyGodMachine(int id, String name, String local) {
        super(id, name, local, StarPart.CORE, OTEHyperologyGodMachine.class);
    }

    private OTEHyperologyGodMachine(OTEHyperologyGodMachine prototype) {
        super(prototype);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTEHyperologyGodMachine(this);
    }

    // ===================== NBT =====================
    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        tag.setBoolean("starIgnition", ignitionEnabled);
        tag.setBoolean("starEffects", effectsEnabled);
        tag.setBoolean("starBeamUnits", true);
        tag.setLong("protons", ledger.protons);
        tag.setLong("neutrons", ledger.neutrons);
        tag.setLong("electrons", ledger.electrons);
        tag.setLong("starFree", ledger.free);
        tag.setInteger("starLogBuffer", ledger.logBuffer());
        for (int i = 0; i < HyperologyLedger.CHANNELS; i++) {
            tag.setLong("starPaid" + i, ledger.balance(i));
            tag.setLong("starGoal" + i, ledger.target(i));
        }
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        // Before the switches existed, saved machines automatically started their configured poles.
        ignitionEnabled = tag.hasKey("starIgnition") ? tag.getBoolean("starIgnition") : tag.hasKey("starFree");
        effectsEnabled = tag.getBoolean("starEffects");
        ledger.protons = particles(tag, "protons");
        ledger.neutrons = particles(tag, "neutrons");
        ledger.electrons = particles(tag, "electrons");
        ledger.free = Math.max(0, tag.getLong("starFree"));
        ledger.takeLog();
        if (tag.getInteger("starLogBuffer") == HyperologyLedger.LOG_BATCH) ledger.storeLog();
        for (int i = 0; i < HyperologyLedger.CHANNELS; i++)
            ledger.refundSaved(i, tag.getLong("starGoal" + i), tag.getLong("starPaid" + i));

    }

    private static long particles(NBTTagCompound tag, String key) {
        return HyperologyLedger.restoreParticles(tag.getLong(key), !tag.getBoolean("starBeamUnits"));
    }

    // ===================== Universal docks =====================
    private OTEStarSatellite<?> find(int socket) {
        int[] offset = offsets[socket];
        var tile = getBaseMetaTileEntity();
        return moduleAt(
            tile.getWorld(),
            tile.getXCoord() + offset[0],
            tile.getYCoord() + offset[1],
            tile.getZCoord() + offset[2]);
    }

    private boolean usable(OTEStarSatellite<?> module, int socket) {
        return module.online() && module.getBaseMetaTileEntity()
            .getFrontFacing() == directions[socket];
    }

    // Only poll live links between scans. Unloading or rotating a tower must stop it before the next EU debit.
    private int retainLinks() {
        int occupied = 0;
        for (int i = 0; i < modules.length; i++) {
            var old = modules[i];
            if (old == null) continue;
            int socket = boundSocket[i];
            var current = find(socket);
            if (current == old && old.hub == this && usable(old, socket)) {
                occupied |= 1 << (socket / StarPart.SIDES_PER_DOCK);
                continue;
            }
            old.disconnect(this);
            refund(old.part);
            modules[i] = null;
            links &= ~(1 << i);
            StarPart.setSocketStatus(dockStatus, socket, current == null ? null : current.part, false);
        }
        return occupied;
    }

    private void scanSockets(int occupied, boolean running) {
        for (int socket = 0; socket < StarPart.SOCKETS; socket++) {
            var module = find(socket);
            boolean linked = false;
            if (module != null) {
                int index = module.part.ordinal() - 1;
                int island = 1 << (socket / StarPart.SIDES_PER_DOCK);
                if (running && (occupied & island) == 0
                    && modules[index] == null
                    && usable(module, socket)
                    && module.connect(this)) {
                    modules[index] = module;
                    boundSocket[index] = socket;
                    occupied |= island;
                    links |= 1 << index;
                }
                linked = modules[index] == module;
            }
            StarPart.setSocketStatus(dockStatus, socket, module == null ? null : module.part, linked);
        }
    }

    private void updateSockets(ForgeDirection front, boolean running, long tick) {
        boolean rotated = lastFacing != front;
        if (rotated) {
            lastFacing = front;
            for (int i = 0; i < StarPart.SOCKETS; i++) {
                StarPart.socketOffset(i, getExtendedFacing(), offsets[i]);
                directions[i] = StarPart.socketFacing(i, front);
            }
        }
        if (!running) {
            if (mMaxProgresstime != 0 || links != 0) detach();
            if (rotated || tick % StarPart.CYCLE_TICKS == 0) scanSockets(0, false);
            return;
        }
        int occupied = retainLinks();
        if (rotated || mMaxProgresstime != StarPart.CYCLE_TICKS || ++mProgresstime >= StarPart.CYCLE_TICKS) {
            mProgresstime = 0;
            mMaxProgresstime = StarPart.CYCLE_TICKS;
            scanSockets(occupied, true);
        }
    }

    private void refund(StarPart part) {
        ledger.request(part.channel(), 0);
        if (part == StarPart.BEAM)
            for (int i = 1; i < HyperologyLedger.LANES; i++) ledger.request(HyperologyLedger.laneAccount(i), 0);
        if (part == StarPart.EMIT) ledger.request(HyperologyLedger.NEGATIVE, 0);
        markDirty();
    }

    private void detach() {
        for (int i = 0; i < modules.length; i++) {
            if (modules[i] == null) continue;
            StarPart.setSocketStatus(dockStatus, boundSocket[i], modules[i].part, false);
            modules[i].disconnect(this);
            modules[i] = null;
        }
        for (int i = 0; i < HyperologyLedger.CHANNELS; i++) ledger.request(i, 0);
        links = bs = bn = mProgresstime = mMaxProgresstime = 0;
        lEUt = 0;
        draw = 0;
    }

    @Override
    public void onRemoval() {
        detach();
        super.onRemoval();
    }

    @Override
    public void onUnload() {
        detach();
        super.onUnload();
    }

    @Override
    public void onDisableWorking() {
        detach();
        super.onDisableWorking();
    }

    @Override
    protected void onStructureCheckFinished(IGregTechTileEntity tile) {
        super.onStructureCheckFinished(tile);
        if (!mMachine) {
            lastFacing = null;
            java.util.Arrays.fill(dockStatus, 0);
            needsRelight = true;
            detach();
        } else if (needsRelight && tile.getWorld() instanceof WorldServer world) {
            needsRelight = !TempleLighting
                .repair(world, tile.getXCoord(), tile.getYCoord(), tile.getZCoord(), tile.getFrontFacing());
        }
    }

    // ===================== GUI and Field Rendering =====================
    @Override
    public boolean isFieldUnstable() {
        return HyperologyLedger.isUnstable(bs, bn);
    }

    public boolean isIgnitionEnabled() {
        return ignitionEnabled;
    }

    public void setIgnitionEnabled(boolean enabled) {
        if (ignitionEnabled == enabled) return;
        ignitionEnabled = enabled;
        if (!enabled) {
            if (modules[StarPart.EMIT.ordinal() - 1] instanceof OTESupercriticalFieldEmitter emitter
                && emitter.hub == this) emitter.extinguish();
            detach();
        }
        markDirty();
    }

    public boolean isEffectsEnabled() {
        return effectsEnabled;
    }

    public void setEffectsEnabled(boolean enabled) {
        effectsEnabled = enabled;
        markDirty();
    }

    @Override
    public void onPostTick(IGregTechTileEntity tile, long tick) {
        super.onPostTick(tile, tick);
        if (!tile.isServerSide()) return;
        boolean visible = effectsEnabled && ignitionEnabled && online() && mMaxProgresstime > 0;
        int nextBs = visible ? bs : 0, nextBn = visible ? bn : 0;
        if (nextBs != renderBs || nextBn != renderBn || (nextBs != 0 || nextBn != 0) && tick % 40 == 0) {
            renderBs = nextBs;
            renderBn = nextBn;
            sendRenderDataToClient(this);
        }
    }

    @Override
    public void encodeRenderData(ByteBuf data) {
        data.writeInt(renderBs)
            .writeInt(renderBn);
    }

    @Override
    public void decodeRenderData(ByteArrayDataInput data) {
        renderBs = data.readInt();
        renderBn = data.readInt();
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox(int x, int y, int z) {
        var front = getBaseMetaTileEntity().getFrontFacing();
        int cx = x - part.front * front.offsetX, cz = z - part.front * front.offsetZ;
        int bottom = y - part.controllerY;
        return AxisAlignedBB.getBoundingBox(cx - 82, bottom + 14, cz - 82, cx + 83, bottom + 74, cz + 83);
    }

    @Override
    public double getMaxRenderDistanceSquared() {
        return 256 * 256;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderTESR(double x, double y, double z, float partialTicks) {
        if (renderBs == 0 && renderBn == 0) return;
        var tile = getBaseMetaTileEntity();
        var front = tile.getFrontFacing();
        com.newmaa.othtech.client.AntimonyFieldRenderer.renderTemple(
            x + .5 - part.front * front.offsetX,
            y + .5 - part.controllerY,
            z + .5 - part.front * front.offsetZ,
            renderBs,
            renderBn,
            tile.getWorld()
                .getTotalWorldTime(),
            partialTicks);
    }

    // ===================== Processing Logic =====================
    @Override
    public CheckRecipeResult checkProcessing() {
        return CheckRecipeResultRegistry.NO_RECIPE;
    }

    private void collect(long need) {
        long budget = Math.min(remaining, need);
        if (budget <= 0) return;
        for (var hatch : getExoticAndNormalEnergyHatchList()) {
            if (!hatch.isValid()) continue;
            var tile = hatch.getBaseMetaTileEntity();
            long amount = Math.min(budget, tile.getStoredEU());
            if (amount > 0 && tile.decreaseStoredEnergyUnits(amount, false)) {
                ledger.free += amount;
                budget -= amount;
                remaining -= amount;
                draw += amount;
                if (budget == 0) break;
            }
        }
    }

    boolean maintain(long amount) {
        collect(amount - ledger.free);
        if (ledger.free < amount) return false;
        ledger.free -= amount;
        return true;
    }

    @Override
    protected void runMachine(IGregTechTileEntity tile, long tick) {
        boolean running = ignitionEnabled && tile.isAllowedToWork();
        updateSockets(tile.getFrontFacing(), running, tick);
        if (!running) return;
        long power = getMaxInputEu();
        long stored = ledger.free;
        remaining = power;
        draw = 0;
        bs = bn = 0;
        if (modules[StarPart.EMIT.ordinal() - 1] instanceof OTESupercriticalFieldEmitter emitter)
            emitter.supply(this, tick);
        if (bs == 0 && bn == 0) for (var receiver : receivers) {
            var field = receiver.reading();
            bs = Math.max(bs, field.antimonyBs);
            bn = Math.max(bn, field.niobiumBn);
        }
        for (var module : modules)
            if (module instanceof OTEStarProcessor<?>processor) processor.process(this, tick, power);
            else if (module instanceof OTEBeamlineBackflow source) source.emit();
            else if (module instanceof OTEParticleCollider collider) collider.collide();
        collect(ledger.missing());
        ledger.distribute();
        mEfficiency = 10000;
        lEUt = -draw;
        if (draw > 0 || ledger.free != stored) markDirty();
    }

    @Override
    public long metric(int index) {
        return switch (index) {
            case 0 -> links;
            case 1 -> ledger.protons;
            case 2 -> ledger.neutrons;
            case 3 -> ledger.electrons;
            case 4 -> bs;
            case 5 -> bn;
            case 6 -> draw;
            case 7 -> ledger.free;
            default -> {
                int channel = index - 8 - StarPart.STATUS_WORDS;
                if (channel < 0) yield dockStatus[index - 8];
                yield ledger.displayCharge(
                    channel % HyperologyLedger.MODULE_ACCOUNTS,
                    channel >= HyperologyLedger.MODULE_ACCOUNTS);
            }
        };
    }
}
