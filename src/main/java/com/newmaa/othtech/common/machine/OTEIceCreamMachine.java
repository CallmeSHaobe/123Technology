package com.newmaa.othtech.common.machine;

import static com.newmaa.othtech.common.machine.icecream.IcePanel.*;
import static com.newmaa.othtech.common.machine.icecream.IceShopStructure.*;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularContainer;
import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.alignment.enumerable.Flip;
import com.gtnewhorizon.structurelib.alignment.enumerable.Rotation;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.newmaa.othtech.common.machine.gui.OTEIceCreamMachineGui;
import com.newmaa.othtech.common.machine.icecream.IceMaterials;
import com.newmaa.othtech.common.machine.icecream.IceOrder;
import com.newmaa.othtech.common.machine.icecream.IcePanel;
import com.newmaa.othtech.common.machine.icecream.IceServingRecipes;
import com.newmaa.othtech.common.machine.icecream.IceShop;
import com.newmaa.othtech.common.machine.icecream.IceShopFront;
import com.newmaa.othtech.common.machine.icecream.IceShopStructure;
import com.newmaa.othtech.common.machine.machineclass.OTHMultiMachineBase;
import com.newmaa.othtech.common.recipemap.Recipemaps;
import com.newmaa.othtech.utils.OTHMachineTooltip;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;

@IMetaTileEntity.SkipGenerateDescription
public class OTEIceCreamMachine extends OTHMultiMachineBase<OTEIceCreamMachine> {

    // ===================== Tuning Constants =====================

    public final IceShop shop = new IceShop();

    /** Shared across all trim positions during one structure scan. Zero means unknown. */
    public int decorTier;

    // ===================== Constructors =====================

    public OTEIceCreamMachine(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public OTEIceCreamMachine(String aName) {
        super(aName);
    }

    // ===================== Machine Parameters =====================

    @Override
    protected boolean isEnablePerfectOverclock() {
        return false;
    }

    @Override
    public int getMaxParallelRecipes() {
        return 1 << shop.level(3);
    }

    @Override
    protected float getSpeedBonus() {
        return 1F;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        // Coins and repair parts share the same bus. A recipe filter would block deposits.
        return null;
    }

    @Override
    public Collection<RecipeMap<?>> getAvailableRecipeMaps() {
        return Arrays.asList(IceServingRecipes.MAP, Recipemaps.ICE_CREAM_UPGRADES);
    }

    @Override
    public int getPollutionPerSecond(ItemStack stack) {
        return 0;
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

    // ===================== NBT =====================

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        shop.save(tag, false);
        saveRecipient(tag);
    }

    @Override
    public void setItemNBT(NBTTagCompound tag) {
        super.setItemNBT(tag);
        shop.save(tag, true);
        saveRecipient(tag);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        shop.load(tag);
        recipient = tag.hasKey("IceBuyerHi", 4) && tag.hasKey("IceBuyerLo", 4) && shop.order.busy()
            ? new UUID(tag.getLong("IceBuyerHi"), tag.getLong("IceBuyerLo"))
            : null;
        idle(0);
    }

    private UUID recipient;

    private void saveRecipient(NBTTagCompound tag) {
        if (recipient != null && shop.order.busy()) {
            tag.setLong("IceBuyerHi", recipient.getMostSignificantBits());
            tag.setLong("IceBuyerLo", recipient.getLeastSignificantBits());
        } else {
            tag.removeTag("IceBuyerHi");
            tag.removeTag("IceBuyerLo");
        }
    }

    // The GT bus has no ownership history. Only a sole operator of this till at reservation time can receive notices.
    private UUID findRecipient(World world) {
        if (shop.level(2) != 6 || mInputBusses.size() != 1) return null;
        IGregTechTileEntity bus = mInputBusses.get(0)
            .getBaseMetaTileEntity();
        UUID buyer = null;
        for (Object entry : world.playerEntities) {
            if (entry instanceof EntityPlayer player && !(player instanceof FakePlayer)
                && player.openContainer instanceof ModularContainer screen
                && screen.getGuiData() instanceof PosGuiData location
                && location.getTileEntity() == bus
                && bus.isUseableByPlayer(player)) {
                if (buyer != null) return null;
                buyer = player.getUniqueID();
            }
        }
        return buyer;
    }

    private void sendNotice(World world) {
        if (recipient == null || !shop.order.needsNotice() || shop.has(22)) return;
        EntityPlayer buyer = world.func_152378_a(recipient);
        if (buyer == null || buyer.isDead) return;
        buyer.addChatMessage(new ChatComponentTranslation("ote.icm.riskNotice"));
        shop.order.markAttended();
    }

    // ===================== Inventory =====================

    public static final int EU_PER_CUP = 6;
    private final IceShopFront front = new IceShopFront();
    private int status;

    private List<ItemStack> inputs() {
        List<ItemStack> stacks = new ArrayList<>();
        for (MTEHatchInputBus bus : mInputBusses) {
            if (bus == null || !bus.isValid() || bus.getClass() != MTEHatchInputBus.class) continue;
            for (ItemStack input : bus.getRealInventory()) {
                if (input != null && input.stackSize > 0) stacks.add(input);
            }
        }
        return stacks;
    }

    private static int balance(List<ItemStack> inputs) {
        int coins = 0;
        for (ItemStack stack : inputs) {
            if (stack.stackSize > 0 && ItemList.Credit_Greg_Gold.isStackEqual(stack, false, false)) {
                coins += Math.min(Integer.MAX_VALUE - coins, stack.stackSize);
            }
        }
        return coins;
    }

    private void inventoryChanged() {
        updateSlots();
        for (MTEHatchInputBus bus : mInputBusses) {
            if (bus != null && bus.isValid()) bus.getBaseMetaTileEntity()
                .markDirty();
        }
        getBaseMetaTileEntity().markDirty();
    }

    private boolean debit(List<ItemStack> inputs, int amount) {
        if (amount <= 0 || balance(inputs) < amount) return false;
        for (ItemStack stack : inputs) {
            if (stack.stackSize <= 0 || !ItemList.Credit_Greg_Gold.isStackEqual(stack, false, false)) continue;
            int spent = Math.min(amount, stack.stackSize);
            stack.stackSize -= spent;
            amount -= spent;
            if (amount == 0) break;
        }
        inventoryChanged();
        return true;
    }

    private static void split(List<ItemStack> output, ItemStack example, int count) {
        int limit = Math.max(1, example.getMaxStackSize());
        while (count > 0) {
            ItemStack part = example.copy();
            part.stackSize = Math.min(count, limit);
            output.add(part);
            count -= part.stackSize;
        }
    }

    /** Group by menu index. The two item registries have independent metadata ranges. */
    public static ItemStack[] products(IceOrder.Batch batch) {
        int[] quantities = new int[IceOrder.FLAVORS];
        for (int code : batch.flavors) quantities[IceOrder.flavorIndex(code)]++;
        List<ItemStack> output = new ArrayList<>();
        for (int i = 0; i < quantities.length; i++) {
            if (quantities[i] != 0) split(output, IceServingRecipes.serving(i), quantities[i]);
        }
        if (batch.refund > 0) split(output, ItemList.Credit_Greg_Gold.get(1), batch.refund);
        return output.toArray(new ItemStack[0]);
    }

    // ===================== Processing Logic =====================

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        // The till, not a recipe map, issues exactly one persistent reservation for each batch.
        return CheckRecipeResultRegistry.NO_RECIPE;
    }

    private int powerLimit() {
        if (!mMachine || mEnergyHatches.size() != 1
            || !mEnergyHatches.get(0)
                .isValid())
            return 0;
        long available = Math.min(
            getMaxInputEu(),
            mEnergyHatches.get(0)
                .getBaseMetaTileEntity()
                .getStoredEU());
        return (int) Math.max(0, Math.min(256, available / EU_PER_CUP));
    }

    private void idle(int reason) {
        status = reason;
        lEUt = 0;
        mMaxProgresstime = 0;
        mProgresstime = 0;
    }

    @Override
    public void stopMachine(ShutDownReason reason) {
        idle(4);
        // In-flight orders live in IceShop. A structural rescan must not cancel them or disarm the shop.
        if (reason != ShutDownReasonRegistry.STRUCTURE_INCOMPLETE) super.stopMachine(reason);
    }

    private boolean startOrder(IGregTechTileEntity base) {
        if (shop.pending >= 0 || shop.paused) {
            idle(2);
            return false;
        }
        IceOrder order = shop.order;
        List<ItemStack> stacks = inputs();
        int budget = balance(stacks) / order.price(shop);
        int requested = Math.min(getMaxParallelRecipes(), Math.min(budget, powerLimit()));
        if (requested == 0) {
            idle(budget == 0 ? 8 : 6);
            return false;
        }
        boolean extended = requested > order.candidateSize();
        int[] draw = order.candidate(requested, base.getWorld().rand);
        // Shrink the same prefix instead of redrawing until the output filters like the result.
        int low = 1, high = requested;
        IceOrder.Batch chosen = null;
        while (low <= high) {
            int count = high == requested ? requested : (low + high) >>> 1;
            IceOrder.Batch trial = order.quote(shop, draw, count);
            if (!protectsExcessItem() || canOutputAll(products(trial), null)) {
                chosen = trial;
                low = count + 1;
            } else high = count - 1;
        }
        if (chosen == null) {
            // Persist a newly blocked draw even if this chunk would otherwise have no changes.
            if (extended) base.markDirty();
            idle(7);
            return false;
        }
        boolean accepted = order.open(shop, chosen, amount -> debit(stacks, amount));
        if (accepted) recipient = findRecipient(base.getWorld());
        shop.changed();
        base.markDirty();
        if (!accepted) idle(order.jammed ? 3 : 2);
        return accepted;
    }

    private void collect() {
        if (shop.pending >= 0 && shop.collect(fee -> debit(inputs(), fee))) {
            getBaseMetaTileEntity().markDirty();
        }
    }

    @Override
    protected void runMachine(IGregTechTileEntity base, long tick) {
        IceOrder order = shop.order;
        collect();
        if (!base.isAllowedToWork()) {
            idle(4);
            return;
        }
        long day = base.getWorld()
            .getTotalWorldTime() / 24000L;
        boolean changed = order.day(shop, day, base.getWorld().rand);
        if (shop.mechanics.tick(shop, day, base.getWorld().rand) || changed || !shop.opened) {
            shop.opened = true;
            shop.changed();
            base.markDirty();
        }
        if (shop.mechanics.blocked() || order.blocked()) {
            idle(shop.mechanics.blocked() || order.jammed ? 3 : 2);
            return;
        }
        if (!order.busy() && !startOrder(base)) return;
        if (order.progress < IceOrder.DURATION) {
            long power = (long) order.batch.cups * EU_PER_CUP;
            if (powerLimit() < order.batch.cups || !drainEnergyInput(power)) {
                idle(6);
                return;
            }
            status = 1;
            mEfficiency = 10000;
            lEUt = -power;
            mMaxProgresstime = IceOrder.DURATION;
            if (order.progress == IceOrder.DURATION - 1) sendNotice(base.getWorld());
            order.step(shop);
            mProgresstime = order.progress;
            base.markDirty();
            if (order.blocked()) {
                shop.changed();
                idle(2);
                return;
            }
        }
        if (order.ready()) {
            // Standard GT completion semantics, including loss if another writer fills the bus after admission.
            addItemOutputs(products(order.batch));
            boolean next = shop.pending < 0 && !shop.paused && balance(inputs()) >= order.price(shop);
            order.delivered(shop, next);
            recipient = null;
            shop.changed();
            base.markDirty();
            idle(order.blocked() ? 2 : 0);
        }
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        super.onPostTick(base, tick);
        if (!base.isServerSide()) return;
        if (!mMachine) idle(5);
        front.update(base, mMachine ? frontState() : null, tick);
    }

    public int[] frontState() {
        int code = status <= 4 ? status : status == 8 ? IceShopFront.OPEN : IceShopFront.PAUSED;
        return new int[] { shop.order.displayLeft(), shop.has(24) ? shop.order.right : -1, code,
            shop.graduated() ? 1 : 0, decorTier };
    }

    // ===================== GUI and field service =====================

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new OTEIceCreamMachineGui(this);
    }

    private boolean canOperate(EntityPlayer player) {
        IGregTechTileEntity tile = getBaseMetaTileEntity();
        return player != null && !player.isDead
            && tile != null
            && tile.isServerSide()
            && tile.getMetaTileEntity() == this
            && player.worldObj == tile.getWorld()
            && tile.getWorld()
                .getTileEntity(tile.getXCoord(), tile.getYCoord(), tile.getZCoord()) == tile
            && tile.isUseableByPlayer(player);
    }

    public boolean service(int port, EntityPlayer player) {
        if (!mMachine || !canOperate(player) || port < 0 || port > 3) return false;
        if (!shop.mechanics.service(shop, port, player, inputs())) return false;
        shop.changed();
        inventoryChanged();
        player.inventory.markDirty();
        return true;
    }

    /** Revalidate the controller and the drag snapshot on the same server tick as the repair. */
    public void useTool(EntityPlayer player, int action, int part, int slot, ItemStack expected, int revision) {
        if (!mMachine || !shop.opened || revision != shop.revision || !canOperate(player)) return;
        if (!(player.openContainer instanceof ModularContainer screen) || screen.getPlayer() != player
            || !(screen.getGuiData() instanceof PosGuiData location)
            || location.getTileEntity() != getBaseMetaTileEntity()) return;
        boolean used = shop.mechanics.useTool(shop, action, part, player, slot, expected);
        shop.changed();
        shop.result = used ? 5 : 6;
        getBaseMetaTileEntity().markDirty();
        if (used) {
            player.inventory.markDirty();
            screen.detectAndSendChanges();
        }
    }

    public int[] panel() {
        int[] data = new int[IcePanel.SIZE];
        data[REVISION] = shop.revision;
        data[UPGRADES] = (int) shop.upgrades;
        data[UPGRADES_HI] = (int) (shop.upgrades >>> 32);
        data[INCIDENTS] = (int) shop.incidents;
        data[INCIDENTS_HI] = (int) (shop.incidents >>> 32);
        data[REPORTS] = (int) shop.reports;
        data[REPORTS_HI] = (int) (shop.reports >>> 32);
        data[PENDING] = shop.pending;
        data[COINS] = balance(inputs());
        data[CLAIMED] = shop.issued ? 1 : 0;
        data[OPENED] = shop.opened ? 1 : 0;
        data[PAUSED] = shop.paused ? 1 : 0;
        data[POWER_LIMIT] = powerLimit();
        data[STATUS] = mMachine ? status : 5;
        data[COMPLETED] = Long.bitCount(shop.upgrades);
        data[FORMED] = mMachine ? 1 : 0;
        data[ENABLED] = isAllowedToWork() ? 1 : 0;
        data[PROGRESS] = shop.order.progress;
        data[BATCH] = shop.order.busy() ? shop.order.batch.cups : 0;
        data[CAPACITY] = getMaxParallelRecipes();
        data[PRICE] = shop.order.price(shop);
        data[SERVICE] = shop.serviceTask();
        data[DECOR] = decorTier;
        data[RESULT] = shop.result;
        shop.order.panel(data, ORDERS);
        shop.mechanics.panel(data, MECHANICS);
        return data;
    }

    /** Reject stale clicks from another player, an old GUI or a replaced controller. */
    public void act(EntityPlayer player, int action, int value, long revision) {
        if (!canOperate(player) || revision != shop.revision) return;
        int result = perform(player, action, value);
        shop.changed();
        shop.result = result;
        getBaseMetaTileEntity().markDirty();
    }

    private int perform(EntityPlayer player, int action, int value) {
        if (action == SWITCH) {
            if (isAllowedToWork()) disableWorking();
            else enableWorking();
            return 5;
        }
        if (!mMachine || !shop.opened) return 6;
        switch (action) {
            case INSTALL:
                if (!IceShop.prerequisite(shop.upgrades, value) || !shop.evidence(value)) return 8;
                if (value == 8 && shop.mechanics.dailyPart != 0) return 6;
                if (!shop.install(value, () -> IceMaterials.consume(value, inputs(), false))) return 1;
                inventoryChanged();
                return 5;
            case COMMISSION:
                if (!shop.commission(value)) return 8;
                collect();
                return 5;
            case CANCEL:
                return shop.cancel() ? 5 : 6;
            case RESUME:
                if (!shop.paused || shop.pending >= 0) return 6;
                shop.paused = false;
                return 5;
            case CLAIM:
                if (shop.issued) return 7;
                ItemStack certificate = IceMaterials.certificate();
                if (certificate == null || player.inventory.getFirstEmptyStack() < 0
                    || !player.inventory.addItemStackToInventory(certificate)) return 4;
                shop.issued = true;
                player.inventory.markDirty();
                return 5;
            case FEEDBACK:
                return shop.feedback(value) ? 5 : 6;
            default:
                if (action >= 100 && action <= 126) {
                    // Voluntary cancellation changes the entire output type. Recheck coins before authorizing it.
                    if (action == IceOrder.REFUND && shop.order.task() == action
                        && shop.order.busy()
                        && protectsExcessItem()) {
                        List<ItemStack> refunds = new ArrayList<>();
                        split(refunds, ItemList.Credit_Greg_Gold.get(1), shop.order.batch.reserve);
                        if (!canOutputAll(refunds.toArray(new ItemStack[0]), null)) return 9;
                    }
                    if (shop.order.act(shop, action, value)) return 5;
                    return action == IceOrder.VERIFY ? 2 : 6;
                }
                if (action >= 150 && action <= 159 && shop.mechanics.act(shop, action)) return 5;
                return 6;
        }
    }

    // ===================== Structure =====================

    @Override
    public void checkMachine(IGregTechTileEntity base, ItemStack stack, List<StructureError> errors) {
        decorTier = 0;
        if (!checkPiece(MAIN, X, Y, Z, errors)) {
            decorTier = 0;
            if (errors.isEmpty()) errors.add(StructureErrors.of("ote.cm.icm.5"));
            return;
        }
        if (mEnergyHatches.size() != 1 || mInputBusses.size() != 1
            || mOutputBusses.isEmpty()
            || mOutputBusses.size() > 5) {
            decorTier = 0;
            errors.add(StructureErrors.of("ote.cm.icm.6"));
            return;
        }
        repairMachine();
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        return (direction, rotation, flip) -> direction != ForgeDirection.UNKNOWN && direction.offsetY == 0
            && rotation == Rotation.NORMAL
            && flip == Flip.NONE;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(MAIN, stackSize, hintsOnly, X, Y, Z);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        int realBudget = elementBudget >= 200 ? elementBudget : Math.min(200, elementBudget * 5);
        return survivalBuildPiece(MAIN, stackSize, X, Y, Z, realBudget, env, false, true);
    }

    private static List<String> structureHints() {
        return OTHMachineTooltip.structureHints("ote.cm.icm.");
    }

    @Override
    public String[] getStructureDescription(ItemStack trigger) {
        List<String> lines = structureHints();
        lines.add(0, AQUA + text("otht.con") + ": " + text("ote.tn.icm"));
        return lines.toArray(new String[0]);
    }

    @Override
    public IStructureDefinition<OTEIceCreamMachine> getStructureDefinition() {
        return IceShopStructure.definition();
    }

    // ===================== Tooltip =====================

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(text("ote.tm.icm.0"));
        OTHMachineTooltip.addInfoLines(tt, "ote.tm.icm.");
        tt.addSeparator()
            .addInfo(GREEN + "123Technology - " + GRAY + BOLD + "Ice Cream Parlor")
            .beginStructureBlock(7, 5, 5, false)
            .addController(text("ote.tn.icm"));
        for (String hint : structureHints()) tt.addStructureInfo(hint);
        return tt.toolTipFinisher();
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new OTEIceCreamMachine(this.mName);
    }

    // ===================== Textures =====================

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        final ITexture casing = Textures.BlockIcons.getCasingTextureForId(IceShopStructure.casingIndex());
        if (side == facing) {
            if (aActive) return new ITexture[] { casing, TextureFactory.builder()
                .addIcon(Textures.BlockIcons.OVERLAY_FRONT_FRIDGE_ACTIVE)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(Textures.BlockIcons.OVERLAY_FRONT_FRIDGE_ACTIVE_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
            return new ITexture[] { casing, TextureFactory.builder()
                .addIcon(Textures.BlockIcons.OVERLAY_FRONT_FRIDGE)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(Textures.BlockIcons.OVERLAY_FRONT_FRIDGE_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
        }
        return new ITexture[] { casing };
    }
}
