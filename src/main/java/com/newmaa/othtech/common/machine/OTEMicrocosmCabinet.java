package com.newmaa.othtech.common.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;
import static gregtech.api.GregTechAPI.sBlockCasings8;
import static gregtech.api.GregTechAPI.sBlockMetal9;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static tectech.thing.casing.TTCasingsContainer.sBlockCasingsBA0;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.common.io.ByteArrayDataInput;
import com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.IStructureElementNoPlacement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureUtility;
import com.newmaa.othtech.common.blocks.misc.BlockMiscCasings;
import com.newmaa.othtech.common.blocks.solar.SolarCasing;
import com.newmaa.othtech.common.blocks.solar.SolarMachineBlockLoader;
import com.newmaa.othtech.common.machine.gui.MicrocosmGui;
import com.newmaa.othtech.common.machine.hatch.OTEMicrocosmCellBus;
import com.newmaa.othtech.common.machine.hatch.OTEMicrocosmInputHatch;
import com.newmaa.othtech.common.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmCycle;
import com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmManifest;
import com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmRenderMode;
import com.newmaa.othtech.utils.ShapeLoader;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.metatileentity.implementations.MTEHatchOutputBus;
import gregtech.api.metatileentity.implementations.MTEHatchVoid;
import gregtech.api.metatileentity.implementations.MTEHatchVoidBus;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.client.iconContainers.blocks.GTCustomAlphaBlockIconContainer;
import gregtech.client.iconContainers.blocks.GTCustomBlockIconContainer;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.misc.spaceprojects.SpaceProjectManager;
import gregtech.common.render.IMTERenderer;
import io.netty.buffer.ByteBuf;

@IMetaTileEntity.SkipGenerateDescription
public class OTEMicrocosmCabinet extends OTHMultiMachineBase<OTEMicrocosmCabinet> implements IMTERenderer {

    // ===================== Tuning Constants =====================

    private static final int COLUMNS = 8;
    private static final int[] CENTER_B = { -25, -20, -19, -31 };
    private static final String MAIN = "main";
    private static final int LEFT = 148, TOP = 63, FRONT = 0;
    private static final int WIDTH = 297, HEIGHT = 69, DEPTH = 69;
    private static IStructureDefinition<OTEMicrocosmCabinet> definition;

    // ===================== Constructors =====================

    public OTEMicrocosmCabinet(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public OTEMicrocosmCabinet(String aName) {
        super(aName);
    }

    // ===================== Machine Parameters =====================

    @Override
    protected boolean isEnablePerfectOverclock() {
        return false;
    }

    @Override
    public int getMaxParallelRecipes() {
        return 1;
    }

    @Override
    protected float getSpeedBonus() {
        return 1F;
    }

    @Override
    public boolean supportsBatchMode() {
        return false;
    }

    @Override
    public boolean supportsInputSeparation() {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public boolean supportsVoidProtection() {
        return false;
    }

    // ===================== Processing Logic =====================

    // The global GT recipe runner must never consume the contents of a display column.
    @Override
    public CheckRecipeResult checkProcessing() {
        return CheckRecipeResultRegistry.NO_RECIPE;
    }

    private final MicrocosmCycle[] cycles = new MicrocosmCycle[COLUMNS];
    private MicrocosmRenderMode renderMode = MicrocosmRenderMode.NATIVE;
    private int next;
    {
        Arrays.setAll(cycles, i -> new MicrocosmCycle());
    }

    public boolean hasLocks() {
        for (var cycle : cycles) if (cycle.locked()) return true;
        return false;
    }

    public boolean connected(int index, OTEMicrocosmCellBus bus) {
        return mMachine && columns != null
            && columns[index].bus == bus
            && bus.isValid()
            && loaded(getBaseMetaTileEntity());
    }

    public void control(int index, EntityPlayer player, MicrocosmManifest manifest, boolean change) {
        IGregTechTileEntity tile = getBaseMetaTileEntity();
        if (!tile.isServerSide() || columns == null) return;
        var bus = columns[index].bus;
        if (!connected(index, bus) || !bus.getBaseMetaTileEntity()
            .isUseableByPlayer(player)) return;
        applyControl(index, player, manifest, change ? bus.locked() ? "release" : "lock" : "status");
    }

    @Override
    protected MicrocosmGui getGui() {
        return new MicrocosmGui(this);
    }

    public boolean waitingForChunks() {
        return waitingForChunks;
    }

    public OTEMicrocosmCellBus displayBus(int index) {
        if (columns == null || !mMachine || waitingForChunks || index < 0 || index >= COLUMNS) return null;
        var bus = columns[index].bus;
        return bus.isValid() ? bus : null;
    }

    public List<String> remaining(int index) {
        return cycles[index].remaining();
    }

    private MicrocosmCycle boundReviewCycle(int index) {
        var bus = displayBus(index);
        return bus != null && connected(index, bus) && cycles[index].bound(bus) ? cycles[index] : null;
    }

    public String reviewEvidence(int index) {
        var cycle = boundReviewCycle(index);
        return cycle == null ? "" : cycle.evidence();
    }

    public String reviewColumn(int index, UUID actor, long batch, String operation, long amount, boolean confirm) {
        var cycle = boundReviewCycle(index);
        return cycle == null ? "denied"
            : cycle.review(getBaseMetaTileEntity(), actor, batch, operation, amount, confirm);
    }

    public String controlKey(int index) {
        return cycles[index].controlKey();
    }

    public void describe(int index, MicrocosmCycle.View view, MicrocosmManifest manifest) {
        var c = columns[index];
        var cycle = cycles[index];
        view.present = manifest != null;
        view.icon = c.bus.cellIcon();
        if (manifest != null) {
            try {
                view.preview(manifest, cycle);
            } catch (RuntimeException invalid) {
                view.state = "unreadable";
            }
        }
        view.complete = c.complete();
        view.firstInstalled = c.first != null && c.first.isValid();
        view.secondInstalled = c.second != null && c.second.isValid();
        view.itemOutput = c.items != null && c.items.isValid();
        view.fluidOutput = c.fluid != null && c.fluid.isValid();
        view.networkMask = (c.first != null && c.first.online() ? 1 : 0)
            | (c.second != null && c.second.online() ? 2 : 0);
        cycle.describe(view);
        view.state = columnState(index, view.state, view.present);
    }

    private String columnState(int index, String state, boolean present) {
        var c = columns[index];
        var cycle = cycles[index];
        if ((cycle.locked() || c.bus.locked()) && !cycle.bound(c.bus)) return "changed";
        if ("frozen".equals(state)) return state;
        if (!c.complete() && present) return "incomplete";
        if (!isAllowedToWork() && cycle.locked() && !cycle.configurable()) return "paused";
        return state;
    }

    public void consoleAction(int index, EntityPlayer player, OTEMicrocosmCellBus expected, String key,
        String signature, String action) {
        var tile = getBaseMetaTileEntity();
        if (!tile.isServerSide() || !tile.isUseableByPlayer(player)
            || expected == null
            || displayBus(index) != expected
            || !connected(index, expected)
            || !(expected.viewKey() + controlKey(index)).equals(key)) return;
        if (!action.matches("cell|release|lock|start|oc(?:[0-9]|1[0-9]|2[0-4])")) return;
        MicrocosmManifest fresh = null;
        if (action.equals("lock") || action.equals("start") || action.startsWith("oc")) {
            fresh = expected.inspect();
            if (!fresh.valid() || !fresh.signature()
                .equals(signature)) {
                fresh.errors()
                    .forEach(player::addChatMessage);
                return;
            }
        }
        applyControl(index, player, fresh, action);
    }

    public int renderMode() {
        return renderMode.id;
    }

    public void toggleRendering(EntityPlayer player, boolean style, boolean expected) {
        var tile = getBaseMetaTileEntity();
        if (!tile.isServerSide() || !tile.isUseableByPlayer(player)
            || (style ? renderMode.custom : renderMode.enabled) != expected
            || !mayConfigure(player, false)) return;
        renderMode = style ? renderMode.toggleStyle() : renderMode.togglePower();
        tile.markDirty();
    }

    private boolean mayConfigure(EntityPlayer player, boolean debug) {
        if (player.capabilities.isCreativeMode) return true;
        var owner = getBaseMetaTileEntity().getOwnerUuid();
        if (!debug && owner != null
            && SpaceProjectManager.getLeader(owner)
                .equals(SpaceProjectManager.getLeader(player.getUniqueID())))
            return true;
        player.addChatMessage(new ChatComponentTranslation("ote.mcc.denied"));
        return false;
    }

    private void applyControl(int index, EntityPlayer player, MicrocosmManifest manifest, String action) {
        var tile = getBaseMetaTileEntity();
        var bus = columns[index].bus;
        var cycle = cycles[index];
        boolean change = !action.equals("status");
        if (change && !mayConfigure(player, manifest != null && manifest.debug())) return;
        if (cycle.locked() || bus.locked()) {
            if (!cycle.bound(bus)) {
                player.addChatMessage(new ChatComponentTranslation("ote.mcc.changed"));
                return;
            }
            if (action.equals("release")) cycle.requestRelease(bus);
            else if (action.equals("start")) cycle.confirmStart();
            else if (action.startsWith("oc")) {
                cycle.setLevel(Integer.parseInt(action.substring(2)));
                tile.markDirty();
                return;
            }
        } else if (action.equals("cell")) {
            bus.transfer(player);
            return;
        } else if (action.equals("lock") && manifest != null && manifest.valid()) {
            cycle.lock(bus, manifest);
            if (cycle.bound(bus)) bus.rememberController(this);
        }
        if (change) tile.markDirty();
        player.addChatMessage(
            new ChatComponentTranslation(
                "ote.mcc.state",
                index + 1,
                !cycle.locked() ? text("ote.mcc.unlocked") : columnStatus(index)));
    }

    private String columnStatus(int index) {
        var cycle = cycles[index];
        var column = columns[index];
        if (!cycle.bound(column.bus)) return text("ote.mcc.changed");
        if (!column.complete()) return text("ote.mcc.incomplete");
        if (!isAllowedToWork() && !cycle.configurable()) return text("ote.mcc.paused");
        return cycle.status();
    }

    // A partial unload cannot invalidate bindings. Force one fresh scan when the box becomes available.
    private boolean waitingForChunks;

    @Override
    public void onPostTick(IGregTechTileEntity tile, long tick) {
        if (tile.isServerSide() && (waitingForChunks || hasLocks() || mStartUpCheck == 1 || mUpdate == 1)) {
            if (!loaded(tile)) {
                waitingForChunks = true;
                mMaxProgresstime = 0;
                tile.setActive(false);
                clearPanel();
                return;
            }
            if (waitingForChunks) {
                waitingForChunks = false;
                mUpdate = 1;
            }
        }
        super.onPostTick(tile, tick);
        if (!tile.isServerSide()) return;
        if (!mMachine || columns == null || waitingForChunks) clearPanel();
        else if (panelFacing < 0 || tick % 5 == 0) updatePanel(tick);
    }

    // Only the active flag is shared. GT must never advance a global recipe or collect these ports.
    @Override
    protected void runMachine(IGregTechTileEntity tile, long tick) {
        mMaxProgresstime = 0;
        if (columns == null || !tile.isAllowedToWork() || !hasLocks()) return;
        for (int i = 0; i < COLUMNS; i++) {
            var c = columns[i];
            if (cycles[i].locked() && c.complete()) cycles[i].advance(tile, c.bus, c.items, c.fluid, tick);
        }
        if (tick % 20 == 0) {
            for (int i : MicrocosmCycle.startOrder(cycles, next)) {
                var c = columns[i];
                if (cycles[i].locked() && c.complete()) cycles[i].start(tile, c.bus, c.first, c.second);
            }
            next = (next + 1) % COLUMNS;
            tile.markDirty();
        }
        for (int i = 0; i < COLUMNS; i++) {
            var cycle = cycles[i];
            var c = columns[i];
            if (cycle.running() && c.complete() && cycle.bound(c.bus)) {
                mMaxProgresstime = 1;
                c.bus.display(cycle, tick, renderMode);
            }
        }
    }

    // ===================== Front Panel =====================

    // Only the facing, animation switch and two bytes per column cross the network.
    private static final List<String> PANEL_STATES = Arrays.asList(
        "empty",
        "unlocked",
        "standby",
        "idle",
        "supply",
        "power",
        "running",
        "output",
        "return",
        "paused",
        "incomplete",
        "changed",
        "frozen",
        "offline");
    private final String[] panelStates = new String[COLUMNS];
    private final int[] panelProgress = new int[COLUMNS];
    private int panelFacing = -1;
    private boolean panelAnimation;
    private long panelReceived;

    private void clearPanel() {
        if (panelFacing < 0) return;
        panelFacing = -1;
        sendRenderDataToClient(this);
    }

    private void updatePanel(long tick) {
        int facing = getExtendedFacing().getIndex();
        boolean changed = panelFacing != facing || panelAnimation != renderMode.enabled;
        panelFacing = facing;
        panelAnimation = renderMode.enabled;
        for (int i = 0; i < COLUMNS; i++) {
            var bus = displayBus(i);
            var cycle = cycles[i];
            String state = "offline";
            if (bus != null) {
                boolean present = bus.hasCell();
                String key = cycle.locked() ? cycle.stateKey() : present ? "unlocked" : "empty";
                state = columnState(i, key, present);
            }
            int progress = cycle.running() && cycle.duration() > 0 ? (int) (255L * cycle.progress() / cycle.duration())
                : 0;
            changed |= !state.equals(panelStates[i]) || progress != panelProgress[i];
            panelStates[i] = state;
            panelProgress[i] = progress;
        }
        // Heartbeat for newly arrived clients, including an idle but formed cabinet.
        if (changed || tick % 40 == 0) sendRenderDataToClient(this);
    }

    @Override
    public void encodeRenderData(ByteBuf data) {
        data.writeByte(panelFacing);
        if (panelFacing < 0) return;
        data.writeBoolean(panelAnimation);
        for (int i = 0; i < COLUMNS; i++) {
            data.writeByte(PANEL_STATES.indexOf(panelStates[i]));
            data.writeByte(panelProgress[i]);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void decodeRenderData(ByteArrayDataInput data) {
        panelFacing = data.readByte();
        if (panelFacing < 0) return;
        panelAnimation = data.readBoolean();
        for (int i = 0; i < COLUMNS; i++) {
            int state = data.readUnsignedByte();
            panelStates[i] = state < PANEL_STATES.size() ? PANEL_STATES.get(state) : "offline";
            panelProgress[i] = data.readUnsignedByte();
        }
        panelReceived = com.newmaa.othtech.client.effects.MachineEffects.clientTicks();
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox(int x, int y, int z) {
        return AxisAlignedBB.getBoundingBox(x - 5, y - 5, z - 5, x + 6, y + 6, z + 6);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderTESR(double x, double y, double z, float partial) {
        long now = com.newmaa.othtech.client.effects.MachineEffects.clientTicks();
        if (panelFacing < 0 || now - panelReceived > 100) return;
        com.newmaa.othtech.client.effects.MicrocosmPanelRenderer
            .draw(x, y, z, panelFacing, panelStates, panelProgress, panelAnimation ? now + (double) partial : 0);
    }

    // ===================== NBT =====================

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        tag.setInteger("mccVersion", 6);
        renderMode.save(tag);
        tag.setInteger("mccNext", next);
        for (int i = 0; i < COLUMNS; i++) tag.setTag("mccColumn" + i, cycles[i].save());
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        mMaxProgresstime = 0;
        mRunningOnLoad = false;
        renderMode = MicrocosmRenderMode.load(tag);
        next = Math.floorMod(tag.getInteger("mccNext"), COLUMNS);
        for (int i = 0; i < COLUMNS; i++)
            if (tag.hasKey("mccColumn" + i)) cycles[i].load(tag.getCompoundTag("mccColumn" + i));
    }

    // ===================== Column Ports =====================

    private enum Port {

        CELL('a', OTEMicrocosmCellBus.class, 1),
        FIRST('i', OTEMicrocosmInputHatch.class, 2),
        SECOND('q', OTEMicrocosmInputHatch.class, 2),
        ITEMS('A', MTEHatchOutputBus.class, 3),
        FLUID('I', MTEHatchOutput.class, 4);

        final char first;
        final Class<? extends MTEHatch> type;
        final int hint;

        Port(char first, Class<? extends MTEHatch> type, int hint) {
            this.first = first;
            this.type = type;
            this.hint = hint;
        }

        boolean accepts(IMetaTileEntity hatch) {
            return type.isInstance(hatch) && !(hatch instanceof MTEHatchVoid) && !(hatch instanceof MTEHatchVoidBus);
        }

        IStructureElement<OTEMicrocosmCabinet> element(int column) {
            var builder = buildHatchAdder(OTEMicrocosmCabinet.class).hatchClass(type)
                .hatchItemFilterAnd(machine -> item -> accepts(ItemMachines.getMetaTileEntity(item)))
                .shouldSkip((machine, tile) -> tile != null && accepts(tile.getMetaTileEntity()))
                .adder((machine, tile, texture) -> machine.bind(column, this, tile, texture))
                .casingIndex(Casings.ReinforcedSpatialStructureCasing.getTextureId())
                .hint(hint);
            if (this == CELL) return builder.exclusive()
                .build();
            return builder.buildAndChain(ofBlock(sBlockCasingsBA0, 11));
        }
    }

    private static final class Column {

        OTEMicrocosmCellBus bus;
        OTEMicrocosmInputHatch first, second;
        MTEHatchOutputBus items;
        MTEHatchOutput fluid;

        boolean complete() {
            return bus.isValid() && first != null
                && first.isValid()
                && second != null
                && second.isValid()
                && first != second
                && items != null
                && items.isValid()
                && fluid != null
                && fluid.isValid();
        }
    }

    private Column[] columns;
    private Column[] scanning;

    private boolean bind(int index, Port port, IGregTechTileEntity tile, int texture) {
        IMetaTileEntity hatch = tile.getMetaTileEntity();
        if (!port.accepts(hatch)) return false;
        // StructureLib also calls element checks during construction. Publish only a complete scan.
        if (scanning == null) return true;
        Column column = scanning[index];
        switch (port) {
            case CELL -> column.bus = (OTEMicrocosmCellBus) hatch;
            case FIRST -> column.first = (OTEMicrocosmInputHatch) hatch;
            case SECOND -> column.second = (OTEMicrocosmInputHatch) hatch;
            case ITEMS -> column.items = (MTEHatchOutputBus) hatch;
            case FLUID -> column.fluid = (MTEHatchOutput) hatch;
        }
        ((MTEHatch) hatch).updateTexture(texture);
        return true;
    }

    @Override
    public String[] getInfoData() {
        if (columns == null) return super.getInfoData();
        String[] result = new String[COLUMNS];
        for (int i = 0; i < columns.length; i++) {
            Column c = columns[i];
            result[i] = format(
                "ote.mcc.column",
                i + 1,
                text(c.bus.hasCell() ? "ote.mcc.present" : "ote.mcc.empty"),
                cycles[i].locked() || c.bus.locked() ? columnStatus(i)
                    : text(c.complete() ? "ote.mcc.complete" : "ote.mcc.incomplete"));
        }
        return result;
    }

    // ===================== Structure =====================

    // ExtendedFacing is a signed axis permutation, so opposite corners bound the transformed box.
    private boolean loaded(IGregTechTileEntity tile) {
        int[] start = new int[3], end = new int[3];
        getExtendedFacing().getWorldOffset(new int[] { -LEFT, -TOP, -FRONT }, start);
        getExtendedFacing().getWorldOffset(new int[] { WIDTH - 1 - LEFT, HEIGHT - 1 - TOP, DEPTH - 1 - FRONT }, end);
        int x = tile.getXCoord(), z = tile.getZCoord();
        return tile.getWorld()
            .checkChunksExist(
                x + Math.min(start[0], end[0]),
                0,
                z + Math.min(start[2], end[2]),
                x + Math.max(start[0], end[0]),
                0,
                z + Math.max(start[2], end[2]));
    }

    @Override
    public void checkMachine(IGregTechTileEntity tile, ItemStack stack, List<StructureError> errors) {
        columns = null;
        if (!loaded(tile)) {
            waitingForChunks = true;
            errors.add(StructureErrorRegistry.BLOCK_NOT_LOADED);
            return;
        }
        scanning = new Column[COLUMNS];
        try {
            for (int i = 0; i < COLUMNS; i++) scanning[i] = new Column();
            if (!checkPiece(MAIN, LEFT, TOP, FRONT, errors)) return;
            columns = scanning;
            for (int i = 0; i < COLUMNS; i++) {
                int[] offset = new int[3];
                // From the cell bus to the sphere center in StructureLib A/B/C coordinates.
                int wing = Math.min(i, COLUMNS - 1 - i);
                getExtendedFacing().getWorldOffset(new int[] { 0, CENTER_B[wing], 44 - 5 * wing }, offset);
                columns[i].bus.connect(this, i, offset);
                if (cycles[i].bound(columns[i].bus)) columns[i].bus.rememberController(this);
            }
            repairMachine();
        } finally {
            scanning = null;
        }
    }

    @Override
    public void construct(ItemStack stack, boolean hintsOnly) {
        if (!loaded(getBaseMetaTileEntity())) return;
        buildPiece(MAIN, stack, hintsOnly, LEFT, TOP, FRONT);
    }

    @Override
    public int survivalConstruct(ItemStack stack, int budget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        if (!loaded(getBaseMetaTileEntity())) return 0;
        int realBudget = budget >= 200 ? budget : Math.min(200, budget * 5);
        return survivalBuildPiece(MAIN, stack, LEFT, TOP, FRONT, realBudget, env, false, true);
    }

    // StructureUtility.isAir() clears blocks during creative construction. Never clear a display center.
    private static final IStructureElementNoPlacement<OTEMicrocosmCabinet> CENTER = new IStructureElementNoPlacement<>() {

        @Override
        public boolean check(OTEMicrocosmCabinet machine, World world, int x, int y, int z) {
            return world.isAirBlock(x, y, z);
        }

        @Override
        public boolean spawnHint(OTEMicrocosmCabinet machine, World world, int x, int y, int z, ItemStack trigger) {
            return StructureUtility.isAir()
                .spawnHint(machine, world, x, y, z, trigger);
        }

        @Override
        public PlaceResult survivalPlaceBlock(OTEMicrocosmCabinet machine, World world, int x, int y, int z,
            ItemStack trigger, AutoPlaceEnvironment env) {
            return check(machine, world, x, y, z) ? PlaceResult.SKIP : PlaceResult.REJECT;
        }
    };

    @Override
    public IStructureDefinition<OTEMicrocosmCabinet> getStructureDefinition() {
        if (definition == null) {
            var builder = StructureDefinition.<OTEMicrocosmCabinet>builder()
                .addShape(
                    MAIN,
                    ShapeLoader
                        .loadCompressed("/assets/123technology/structures/ote/OTEMicrocosmCabinet_shapeMain.shape.gz"))
                .addElement('@', ofBlock(BlockMiscCasings.INSTANCE, BlockMiscCasings.MICROCOSM_CONTROL))
                .addElement('Y', ofBlock(sBlockCasingsBA0, 11))
                .addElement('Z', ofBlock(sBlockCasingsBA0, 10))
                .addElement('y', ofBlock(sBlockMetal9, 6))
                .addElement('z', ofBlock(sBlockCasings8, 14))
                .addElement('*', ofBlock(SolarMachineBlockLoader.casing, SolarCasing.CRYSTAL_LIGHTGUIDE.meta));
            for (int i = 0; i < COLUMNS; i++) {
                for (Port port : Port.values()) builder.addElement((char) (port.first + i), port.element(i));
                builder.addElement((char) ('Q' + i), CENTER);
            }
            definition = builder.build();
        }
        return definition;
    }

    // ===================== Tooltip =====================

    @Override
    public String[] getStructureDescription(ItemStack stack) {
        return new String[] { text("ote.cm.mcc.0"), text("ote.cm.mcc.1"), text("ote.cm.mcc.2"), text("ote.cm.mcc.3") };
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        return new MultiblockTooltipBuilder().addMachineType(text("ote.tm.mcc.0"))
            .addInfo(rgb(0x66CCFF) + text("ote.tm.mcc.1") + RESET)
            .addInfo(rgb(0x66CCFF) + text("ote.tm.mcc.2") + RESET)
            .addInfo(text("ote.tm.mcc.3"))
            .addInfo(text("ote.tm.mcc.4"))
            .addInfo(text("ote.tm.mcc.5"))
            .addInfo(text("ote.tm.mcc.6"))
            .addInfo(text("ote.tm.mcc.7"))
            .addInfo(BOLD + text("ote.tm.mcc.8") + RESET)
            .addInfo(BOLD + text("ote.tm.mcc.9") + RESET)
            .addInfo(text("ote.tm.mcc.10"))
            .addController(text("ote.tn.mcc"))
            .beginStructureBlock(WIDTH, HEIGHT, DEPTH, false)
            .addStructureInfo(text("ote.cm.mcc.0"))
            .addStructureInfo(text("ote.cm.mcc.1"))
            .addStructureInfo(text("ote.cm.mcc.2"))
            .addStructureInfo(text("ote.cm.mcc.3"))
            .addInputBus(text("ote.tn.mcc.bus"), 1)
            .addInputHatch(text("ote.cm.mcc.in"), 2)
            .addOutputBus(text("ote.cm.mcc.items"), 3)
            .addOutputHatch(text("ote.cm.mcc.fluid"), 4)
            .toolTipFinisher();
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new OTEMicrocosmCabinet(this.mName);
    }

    // ===================== Textures =====================

    private static ITexture shell, idleFront, activeFront, activeGlow;

    @SideOnly(Side.CLIENT)
    public static void registerCabinetTextures() {
        shell = TextureFactory.of(GTCustomBlockIconContainer.create("123technology", "microcosm/shell"));
        idleFront = front("idle", false);
        activeFront = front("active", false);
        activeGlow = front("active_glow", true);
    }

    @SideOnly(Side.CLIENT)
    private static ITexture front(String icon, boolean glow) {
        var texture = TextureFactory.builder()
            .addIcon(GTCustomAlphaBlockIconContainer.create("123technology", "microcosm/" + icon))
            .extFacing();
        return (glow ? texture.glow() : texture).build();
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity tile, ForgeDirection side, ForgeDirection facing, int color,
        boolean active, boolean redstone) {
        if (side != facing) return new ITexture[] { shell };
        ITexture casing = Textures.BlockIcons
            .getCasingTextureForId(Casings.ReinforcedSpatialStructureCasing.getTextureId());
        return active ? new ITexture[] { casing, activeFront, activeGlow } : new ITexture[] { casing, idleFront };
    }
}
