package com.newmaa.othtech.common.machine.hatch;

import static com.newmaa.othtech.utils.OTHLocalization.text;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_DATA_ACCESS;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.common.util.ForgeDirection;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.utils.item.IItemHandlerModifiable;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widget.ParentWidget;
import com.cleanroommc.modularui.widgets.slot.ModularSlot;
import com.google.common.io.ByteArrayDataInput;
import com.newmaa.othtech.client.effects.MicrocosmDisplays;
import com.newmaa.othtech.client.effects.MicrocosmRenderer;
import com.newmaa.othtech.common.item.itemMisc.ItemMicrocosmDebugCell;
import com.newmaa.othtech.common.machine.OTEMicrocosmCabinet;
import com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmCycle;
import com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmManifest;
import com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmRenderMode;

import appeng.api.AEApi;
import appeng.api.definitions.IItems;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.render.TextureFactory;
import gregtech.common.gui.modularui.hatch.base.MTEHatchBaseGui;
import gregtech.common.gui.modularui.util.MTEItemStackHandler;
import gregtech.common.modularui2.widget.builder.ItemSlotGridBuilder;
import gregtech.common.render.IMTERenderer;
import io.netty.buffer.ByteBuf;
import tectech.thing.block.TileEntityEyeOfHarmony;

@IMetaTileEntity.SkipGenerateDescription
public class OTEMicrocosmCellBus extends MTEHatch implements IMTERenderer {

    public OTEMicrocosmCellBus(int id, String name, String regionalName) {
        super(id, name, regionalName, 1, 1, new String[0]);
    }

    private OTEMicrocosmCellBus(String name, int tier, String[] description, ITexture[][][] textures) {
        super(name, tier, 1, description, textures);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new OTEMicrocosmCellBus(mName, mTier, mDescriptionArray, mTextures);
    }

    @Override
    public String[] getDescription() {
        return new String[] { text("ote.tt.mcc.bus.0"), text("ote.tt.mcc.bus.1") };
    }

    public static boolean isCell(ItemStack stack) {
        if (stack == null || stack.stackSize != 1 || stack.getItem() == null || stack.getItemDamage() != 0)
            return false;
        if (stack.getItem() instanceof ItemMicrocosmDebugCell) return true;
        IItems items = AEApi.instance()
            .definitions()
            .items();
        return items.cell1k()
            .maybeItem()
            .orNull() == stack.getItem()
            || items.cell4k()
                .maybeItem()
                .orNull() == stack.getItem()
            || items.cell16k()
                .maybeItem()
                .orNull() == stack.getItem()
            || items.cell64k()
                .maybeItem()
                .orNull() == stack.getItem()
            || items.cell256k()
                .maybeItem()
                .orNull() == stack.getItem()
            || items.cell1024k()
                .maybeItem()
                .orNull() == stack.getItem()
            || items.cell4096k()
                .maybeItem()
                .orNull() == stack.getItem()
            || items.cell16384k()
                .maybeItem()
                .orNull() == stack.getItem();
    }

    // ===================== Server binding =====================

    private OTEMicrocosmCabinet cabinet;
    private int column;
    private String binding = "";
    private String lockedStack = "";
    private String preview = "";
    private UUID viewer;
    private ItemStack previewStack;
    private ItemStack boundStack;
    private long revision;
    private int[] origin = new int[0];
    private int lockedColumn = -1;
    private String owner = "";
    private UUID recoveryPlayer;
    private long recoveryUntil;

    public void rememberController(OTEMicrocosmCabinet machine) {
        if (!locked()) return;
        if (origin.length != 0) {
            if (lockedColumn < 0 && atOrigin(machine)) {
                lockedColumn = column;
                getBaseMetaTileEntity().markDirty();
            }
            return;
        }
        lockedColumn = column;
        var tile = machine.getBaseMetaTileEntity();
        origin = new int[] { tile.getWorld().provider.dimensionId, tile.getXCoord(), tile.getYCoord(),
            tile.getZCoord() };
        owner = String.valueOf(tile.getOwnerUuid());
        getBaseMetaTileEntity().markDirty();
    }

    private boolean atOrigin(OTEMicrocosmCabinet machine) {
        var tile = machine.getBaseMetaTileEntity();
        return origin.length == 4 && origin[0] == tile.getWorld().provider.dimensionId
            && origin[1] == tile.getXCoord()
            && origin[2] == tile.getYCoord()
            && origin[3] == tile.getZCoord();
    }

    // Only the original owner or a creative operator may release a surviving cell.
    // Never force-load a chunk, reconstruct a batch, or infer loss from an unloaded tile.
    private boolean recover(EntityPlayer player) {
        if (!player.isSneaking() || origin.length != 4 || !matchesStack(binding)) return false;
        var tile = getBaseMetaTileEntity();
        var world = tile.getWorld();
        int x = origin[1], y = origin[2], z = origin[3];
        if (origin[0] != world.provider.dimensionId || !world.blockExists(x, y, z)
            || world.getBlock(x, y, z) != net.minecraft.init.Blocks.air
            || world.getTileEntity(x, y, z) != null) return false;
        UUID id = player.getUniqueID();
        if (!owner.equals(id.toString())
            && !(player.capabilities.isCreativeMode && player.canCommandSenderUseCommand(2, "op"))) {
            player.addChatMessage(new ChatComponentTranslation("ote.mcc.recoverDenied"));
            return true;
        }
        long tick = tile.getTimer();
        if (!id.equals(recoveryPlayer) || tick > recoveryUntil) {
            recoveryPlayer = id;
            recoveryUntil = tick + 200;
            player.addChatMessage(new ChatComponentTranslation("ote.mcc.recover", x, y, z));
        } else {
            release(binding);
            player.addChatMessage(new ChatComponentTranslation("ote.mcc.unlocked"));
        }
        return true;
    }

    public void connect(OTEMicrocosmCabinet controller, int index, int[] offset) {
        center = offset;
        cabinet = controller;
        column = index;
    }

    public boolean locked() {
        return !binding.isEmpty();
    }

    /** Local to a server window. Never send the binding or the cell NBT to the client. */
    public String viewKey() {
        return binding + "/" + fingerprint();
    }

    private String fingerprint() {
        if (!hasCell()) return "";
        ItemStack stack = mInventory[0];
        return net.minecraft.item.Item.itemRegistry.getNameForObject(stack.getItem()) + "@"
            + revision
            + ":"
            + (stack.hasTagCompound() ? stack.getTagCompound()
                .hashCode() : 0);
    }

    public boolean matches(String token) {
        return cabinet != null && (origin.length == 0 || atOrigin(cabinet))
            && (lockedColumn == -1 || lockedColumn == column)
            && matchesStack(token);
    }

    private boolean matchesStack(String token) {
        if (!locked() || !token.equals(binding) || !hasCell()) return false;
        if (boundStack == null) boundStack = mInventory[0];
        return boundStack == mInventory[0] && lockedStack.equals(fingerprint());
    }

    public MicrocosmManifest inspect() {
        return MicrocosmManifest.read(hasCell() ? mInventory[0] : null);
    }

    public void lock(String token) {
        binding = token;
        lockedStack = fingerprint();
        boundStack = mInventory[0];
        previewStack = null;
        getBaseMetaTileEntity().markDirty();
    }

    public void release(String token) {
        if (!matchesStack(token)) return;
        binding = "";
        origin = new int[0];
        lockedColumn = -1;
        owner = "";
        recoveryPlayer = null;
        revision++;
        lockedStack = "";
        boundStack = null;
        getBaseMetaTileEntity().markDirty();
    }

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        tag.setString("mccBinding", binding);
        tag.setString("mccStack", lockedStack);
        tag.setLong("mccRevision", revision);
        tag.setIntArray("mccOrigin", origin);
        tag.setInteger("mccColumn", lockedColumn);
        tag.setString("mccOwner", owner);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        binding = tag.getString("mccBinding");
        lockedStack = tag.getString("mccStack");
        revision = tag.getLong("mccRevision");
        origin = tag.getIntArray("mccOrigin");
        lockedColumn = tag.hasKey("mccColumn") ? tag.getInteger("mccColumn") : -1;
        owner = tag.getString("mccOwner");
        recoveryPlayer = null;
        boundStack = previewStack = null;
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer player, float x, float y, float z,
        ItemStack tool) {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (!base.isServerSide() || !base.isUseableByPlayer(player)) return;
        if (cabinet == null || !cabinet.isValid() || !cabinet.connected(column, this)) {
            if (!recover(player)) player.addChatMessage(new ChatComponentTranslation("ote.mcc.offline"));
            return;
        }
        if (locked()) {
            cabinet.control(column, player, null, player.isSneaking());
            return;
        }
        var manifest = inspect();
        if (!manifest.valid()) {
            previewStack = null;
            manifest.errors()
                .forEach(player::addChatMessage);
            return;
        }
        String key = fingerprint() + manifest.signature();
        if (player.isSneaking() && player.getUniqueID()
            .equals(viewer) && previewStack == mInventory[0] && key.equals(preview)) {
            cabinet.control(column, player, manifest, true);
            return;
        }
        viewer = player.getUniqueID();
        preview = key;
        previewStack = mInventory[0];
        try {
            manifest.plan()
                .preview(player);
        } catch (RuntimeException invalidRecipe) {
            previewStack = null;
            player.addChatMessage(new ChatComponentTranslation("ote.mcc.unreadable"));
            return;
        }
        player.addChatMessage(new ChatComponentTranslation("ote.mcc.confirm"));
    }

    // A caller can retain a handler from before lock. Check the current binding on each operation.
    // GT persistence accesses getRealInventory() directly and still saves the single physical cell.
    private final IItemHandlerModifiable guarded = new MTEItemStackHandler(mInventory, this) {

        @Override
        public ItemStack getStackInSlot(int slot) {
            return locked() ? null : super.getStackInSlot(slot);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return locked() ? null : super.extractItem(slot, amount, simulate);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return locked() || !isCell(stack) ? stack : super.insertItem(slot, stack, simulate);
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            if (!locked()) super.setStackInSlot(slot, stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            revision++;
            previewStack = null;
            super.onContentsChanged(slot);
        }
    };

    @Override
    public IItemHandlerModifiable getInventoryHandler() {
        return guarded;
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        return locked() ? null : super.getStackInSlot(index);
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        if (locked()) return;
        super.setInventorySlotContents(index, stack);
        revision++;
        previewStack = null;
    }

    @Override
    public ItemStack decrStackSize(int index, int amount) {
        if (locked()) return null;
        ItemStack removed = super.decrStackSize(index, amount);
        if (removed != null) {
            revision++;
            previewStack = null;
        }
        return removed;
    }

    // The controller only mirrors an icon. The server moves the original stack between cursor and bus.
    public void transfer(EntityPlayer player) {
        if (locked() || !(player instanceof net.minecraft.entity.player.EntityPlayerMP serverPlayer)) return;
        var inventory = player.inventory;
        ItemStack cursor = inventory.getItemStack();
        if (cursor == null ? !hasCell() : !isCell(cursor) || mInventory[0] != null) return;
        inventory.setItemStack(mInventory[0]);
        mInventory[0] = cursor;
        revision++;
        previewStack = null;
        inventory.markDirty();
        getBaseMetaTileEntity().markDirty();
        serverPlayer.updateHeldItem();
    }

    public String cellIcon() {
        return hasCell() ? net.minecraft.item.Item.itemRegistry.getNameForObject(mInventory[0].getItem()) : "";
    }

    public boolean hasCell() {
        return isCell(mInventory[0]);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[0];
    }

    @Override
    public boolean isFacingValid(ForgeDirection facing) {
        return facing != null && facing != ForgeDirection.UNKNOWN;
    }

    @Override
    public boolean isValidSlot(int slot) {
        return slot == 0;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return !locked() && isValidSlot(slot) && isCell(stack);
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity base, int slot, ForgeDirection side, ItemStack stack) {
        return false;
    }

    @Override
    public boolean allowPullStack(IGregTechTileEntity base, int slot, ForgeDirection side, ItemStack stack) {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    @Override
    public ITexture[] getTexturesActive(ITexture baseTexture) {
        return getTexturesInactive(baseTexture);
    }

    @Override
    public ITexture[] getTexturesInactive(ITexture baseTexture) {
        return new ITexture[] { baseTexture, TextureFactory.of(OVERLAY_DATA_ACCESS) };
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        super.onPostTick(base, tick);
        if (base.isServerSide()) {
            detectInventoryChange();
            if (cabinet != null && !cabinet.isValid()) cabinet = null;
            if (tick - lastDisplay > 2) clearDisplay();
        }
    }

    @Override
    public double getMaxRenderDistanceSquared() {
        return 192.0 * 192.0;
    }

    private int[] center = new int[3];
    private int renderKey;
    private long lastDisplay;
    @SideOnly(Side.CLIENT)
    private TileEntityEyeOfHarmony eye;

    private int renderMode, progress, duration;
    private long batch;

    private void clearDisplay() {
        if (renderKey == 0) return;
        renderKey = 0;
        sendRenderDataToClient(this);
    }

    public void display(MicrocosmCycle cycle, long tick, MicrocosmRenderMode mode) {
        if (!mode.enabled) {
            clearDisplay();
            return;
        }
        int key = cycle.renderKey();
        lastDisplay = getBaseMetaTileEntity().getTimer();
        boolean changed = key != renderKey || batch != cycle.batch() || renderMode != mode.id;
        batch = cycle.batch();
        renderMode = mode.id;
        duration = cycle.duration();
        progress = cycle.progress();
        renderKey = key;
        if (changed || tick % 40 == 0) sendRenderDataToClient(this);
    }

    @Override
    public void encodeRenderData(ByteBuf data) {
        data.writeInt(renderKey);
        data.writeInt(renderMode);
        data.writeLong(batch);
        data.writeInt(duration);
        data.writeInt(progress);
        for (int offset : center) data.writeInt(offset);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void decodeRenderData(ByteArrayDataInput data) {
        int key = data.readInt();
        renderMode = data.readInt();
        batch = data.readLong();
        duration = data.readInt();
        progress = data.readInt();
        for (int i = 0; i < 3; i++) center[i] = data.readInt();
        lastDisplay = com.newmaa.othtech.client.effects.MachineEffects.clientTicks();
        var tile = getBaseMetaTileEntity();
        int cx = tile.getXCoord() + center[0], cy = tile.getYCoord() + center[1], cz = tile.getZCoord() + center[2];
        if (key <= 0 || key > 153) eye = null;
        else if (key != renderKey || eye == null || eye.xCoord != cx || eye.yCoord != cy || eye.zCoord != cz) {
            eye = new TileEntityEyeOfHarmony();
            eye.setWorldObj(tile.getWorld());
            eye.xCoord = cx;
            eye.yCoord = cy;
            eye.zCoord = cz;
            eye.setTier((key - 1) / 16);
            eye.setStarSize(0.4 + ((key - 1) % 16) / 8.0);
            eye.generateImportantInfo();
        }
        renderKey = key;
        // The bus can be several sections outside the view even when the camera is inside the exhibit.
        MicrocosmDisplays.update(
            this,
            renderMode == MicrocosmRenderMode.CABINET.id ? eye : null,
            batch,
            progress,
            duration,
            lastDisplay);
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox(int x, int y, int z) {
        int cx = x + center[0], cy = y + center[1], cz = z + center[2];
        return AxisAlignedBB.getBoundingBox(cx - 14, cy - 14, cz - 14, cx + 15, cy + 15, cz + 15);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderTESR(double x, double y, double z, float partial) {
        if (renderMode == MicrocosmRenderMode.CABINET.id) return;
        if (eye == null || com.newmaa.othtech.client.effects.MachineEffects.clientTicks() - lastDisplay > 100) return;
        if (!MicrocosmRenderMode.fromId(renderMode).enabled || duration <= 0) return;
        double elapsed = progress + (com.newmaa.othtech.client.effects.MachineEffects.clientTicks() - lastDisplay)
            + partial;
        if (elapsed >= duration) return;
        MicrocosmRenderer
            .draw(eye, x + center[0], y + center[1], z + center[2], partial, renderMode, batch, elapsed, duration);
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity base, EntityPlayer player) {
        if (base.isServerSide() && base.isUseableByPlayer(player)) {
            if (!locked()) openGui(player);
            else if (cabinet != null && cabinet.isValid() && cabinet.connected(column, this))
                cabinet.control(column, player, null, false);
            else player.addChatMessage(new ChatComponentTranslation("ote.mcc.offline"));
        }
        return true;
    }

    @Override
    protected boolean forceUseMui2() {
        return true;
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager sync, UISettings settings) {
        return new MTEHatchBaseGui<OTEMicrocosmCellBus>(this) {

            @Override
            protected ParentWidget<?> createContentSection(ModularPanel panel, PanelSyncManager syncManager) {
                return super.createContentSection(panel, syncManager).child(
                    new ItemSlotGridBuilder(guarded, syncManager).size(1, 1)
                        .modularSlotSupplier((handler, index) -> new ModularSlot(handler, index) {

                            @Override
                            public boolean canTakeStack(EntityPlayer player) {
                                return !locked() && super.canTakeStack(player);
                            }

                            @Override
                            public boolean isItemValid(ItemStack stack) {
                                return !locked() && super.isItemValid(stack);
                            }

                            @Override
                            public ItemStack getStack() {
                                return locked() ? null : super.getStack();
                            }

                            @Override
                            public void putStack(ItemStack stack) {
                                if (locked()) return;
                                super.putStack(stack);
                                revision++;
                                if (getBaseMetaTileEntity().isServerSide()) getBaseMetaTileEntity().markDirty();
                                previewStack = null;
                            }
                        })
                        .filter(OTEMicrocosmCellBus::isCell)
                        .build()
                        .center());
            }
        }.build(data, sync, settings);
    }
}
