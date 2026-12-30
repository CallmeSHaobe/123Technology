package com.newmaa.othtech.common.machine.hatch;

import static com.newmaa.othtech.common.machine.machineclass.hyperology.ProbabilityInterference.*;
import static com.newmaa.othtech.utils.OTHChatFormatting.*;
import static com.newmaa.othtech.utils.OTHLocalization.format;
import static com.newmaa.othtech.utils.OTHLocalization.text;

import java.lang.ref.WeakReference;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.DoubleSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.LongSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.StringSyncValue;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyTooltip;
import com.newmaa.othtech.common.machine.machineclass.hyperology.RPPort;
import com.newmaa.othtech.common.world.RPData;

import gregtech.api.enums.Textures;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.render.TextureFactory;
import gregtech.common.misc.spaceprojects.SpaceProjectManager;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public final class OTEProbabilityInterferenceHatch extends MTEHatch {

    private static final String GUI = "ote.gui.rph.";
    private final ITexture front;
    private WeakReference<RPPort> host = new WeakReference<>(null);
    private int mode, target = CERTAIN;
    private int before, after, parallels, lastWeight = 1;
    private long delta;

    public OTEProbabilityInterferenceHatch(int id, String name, String local) {
        super(id, name, local, VoltageIndex.UHV, 0, new String[0]);
        front = TextureFactory
            .of(Textures.BlockIcons.custom(OTHTechnology.MODID, "basicmachines/hyperology/rp/OVERLAY_FRONT"));
    }

    private OTEProbabilityInterferenceHatch(OTEProbabilityInterferenceHatch prototype) {
        super(prototype.mName, prototype.mTier, 0, prototype.mDescriptionArray, prototype.mTextures);
        front = prototype.front;
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity base) {
        return new OTEProbabilityInterferenceHatch(this);
    }

    // ===================== Processing Logic =====================
    private boolean canInterfere(UUID team) {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        return isValid() && team != null && team.equals(RPData.team(base)) && base.isAllowedToWork();
    }

    /** A running water cycle can still change. Looking at it must never commit a roll or reserve RP. */
    public int preview(UUID team, int chance, int count, int weight) {
        if (!canInterfere(team)) return chance;
        return calculate(
            chance,
            count,
            weight,
            mode,
            target,
            RPData.get(getBaseMetaTileEntity().getWorld())
                .balance(team)).after;
    }

    /** The host owns the batch. A detached hatch or a different team cannot spend its RP. */
    public Result interfere(UUID team, int chance, int count, int weight) {
        if (!canInterfere(team)) return null;
        Result result = RPData.get(getBaseMetaTileEntity().getWorld())
            .interfere(team, chance, count, weight, mode, target);
        before = result.before;
        after = result.after;
        parallels = result.parallels;
        lastWeight = weight;
        delta = result.delta;
        markDirty();
        return result;
    }

    private String balance() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        UUID team = RPData.team(base);
        return team == null ? "-"
            : particles(
                RPData.get(base.getWorld())
                    .balance(team));
    }

    // ===================== NBT =====================
    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        tag.setInteger("rpMode", mode);
        tag.setInteger("rpTarget", target);
        tag.setInteger("rpBefore", before);
        tag.setInteger("rpAfter", after);
        tag.setInteger("rpParallels", parallels);
        tag.setInteger("rpWeight", lastWeight);
        tag.setLong("rpDelta", delta);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        int saved = tag.getInteger("rpMode");
        mode = saved == STORE || saved == SPEND ? saved : OFF;
        target = tag.hasKey("rpTarget") ? Math.max(0, Math.min(CERTAIN, tag.getInteger("rpTarget"))) : CERTAIN;
        before = tag.getInteger("rpBefore");
        after = tag.getInteger("rpAfter");
        parallels = tag.getInteger("rpParallels");
        lastWeight = Math.max(1, tag.getInteger("rpWeight"));
        delta = tag.getLong("rpDelta");
    }

    // ===================== GUI =====================
    private boolean mayConfigure(EntityPlayer player) {
        UUID team = RPData.team(getBaseMetaTileEntity());
        return team != null && team.equals(SpaceProjectManager.getLeader(player.getUniqueID()));
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity base, EntityPlayer player) {
        if (base.isServerSide()) {
            if (mayConfigure(player)) openGui(player);
            else player.addChatMessage(new ChatComponentTranslation(GUI + "team"));
        }
        return true;
    }

    @Override
    protected boolean forceUseMui2() {
        return true;
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager sync, UISettings settings) {
        IntSyncValue direction = new IntSyncValue(() -> mode, value -> {
            if (value < OFF || value > SPEND || !mayConfigure(sync.getPlayer())) return;
            mode = value;
            markDirty();
        }).allowC2S();
        DoubleSyncValue goal = new DoubleSyncValue(() -> target / 100.0, value -> {
            if (!Double.isFinite(value) || value < 0 || value > 100 || !mayConfigure(sync.getPlayer())) return;
            target = (int) Math.round(value * 100);
            markDirty();
        }).allowC2S();
        StringSyncValue account = new StringSyncValue(this::balance);
        IntSyncValue original = new IntSyncValue(() -> before);
        IntSyncValue effective = new IntSyncValue(() -> after);
        IntSyncValue count = new IntSyncValue(() -> parallels);
        IntSyncValue weight = new IntSyncValue(() -> lastWeight);
        LongSyncValue change = new LongSyncValue(() -> delta);
        sync.syncValue("direction", direction);
        sync.syncValue("goal", goal);
        sync.syncValue("balance", account);
        sync.syncValue("before", original);
        sync.syncValue("after", effective);
        sync.syncValue("count", count);
        sync.syncValue("weight", weight);
        sync.syncValue("change", change);
        NumberFormat amount = NumberFormat.getNumberInstance();
        return ModularPanel.defaultPanel("probabilityInterference", 238, 116)
            .child(
                IKey.lang("ote.tn.rph")
                    .asWidget()
                    .pos(10, 8))
            .child(IKey.dynamic(() -> {
                String raw = account.getStringValue();
                String current = raw == null || raw.isEmpty() || "-".equals(raw) ? "-"
                    : amount.format(new BigDecimal(raw));
                long value = change.getLongValue();
                String signed = (value > 0 ? "+" : "") + amount.format(
                    BigDecimal.valueOf(value)
                        .divide(BigDecimal.valueOf(EIGHTHS)));
                return format(GUI + "balance", current, signed);
            })
                .asWidget()
                .maxWidth(218)
                .pos(10, 24))
            .child(
                new ButtonWidget<>().pos(10, 49)
                    .size(100, 19)
                    .overlay(IKey.lang(() -> GUI + "mode." + direction.getIntValue()))
                    .onMousePressed(button -> {
                        direction.setIntValue((direction.getIntValue() + (button == 1 ? 2 : 1)) % 3, false, true);
                        return true;
                    }))
            .child(
                IKey.lang(GUI + "target")
                    .asWidget()
                    .pos(119, 54))
            .child(
                new TextFieldWidget().value(goal)
                    .numbersDouble(0, 100)
                    .setMaxLength(6)
                    .autoUpdateOnChange(false)
                    .size(52, 17)
                    .pos(166, 50))
            .child(
                IKey.str("%")
                    .asWidget()
                    .pos(220, 54))
            .child(
                IKey.dynamic(
                    () -> format(GUI + "chance", percent(original.getIntValue()), percent(effective.getIntValue())))
                    .asWidget()
                    .pos(10, 79))
            .child(
                IKey.dynamic(
                    () -> format(GUI + "parallel", count.getIntValue())
                        + (count.getIntValue() > 0 ? "    N = " + weight.getIntValue() : ""))
                    .asWidget()
                    .scale(.9f)
                    .pos(10, 96));
    }

    // ===================== Waila =====================
    public void bind(RPPort port) {
        if (host.get() != port) host = new WeakReference<>(port);
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        RPPort port = host.get();
        if (port == null) return;
        int chance = port.currentChance(this);
        if (chance < 0) return;
        tag.setInteger("othRPChance", chance);
        tag.setBoolean("othRPEstimate", port.isEstimate());
    }

    @Override
    public void getWailaBody(ItemStack itemStack, List<String> tip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaBody(itemStack, tip, accessor, config);
        NBTTagCompound tag = accessor.getNBTData();
        if (!tag.hasKey("othRPChance")) return;
        String key = tag.getBoolean("othRPEstimate") ? "ote.waila.rph.estimate" : "ote.waila.rph.chance";
        tip.add(format(key, percent(tag.getInteger("othRPChance"))));
    }

    // ===================== Standard Overrides =====================
    @Override
    public String[] getDescription() {
        return new String[] { YELLOW + text("ote.tm.rph.0"), GRAY + ITALIC + text("ote.tm.rph.1"),
            AQUA + text("ote.tm.rph.formula"), text("ote.cm.rph.0"), GRAY + text("ote.tm.rph.weight"),
            HyperologyTooltip.signature("ProbabilityInterferenceHatch") };
    }

    @Override
    public boolean isFacingValid(ForgeDirection facing) {
        return facing != null && facing != ForgeDirection.UNKNOWN;
    }

    @Override
    public boolean isValidSlot(int slot) {
        return false;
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
    public void onPostTick(IGregTechTileEntity base, long tick) {
        super.onPostTick(base, tick);
        if (base.isServerSide() && tick % 10 == 0) base.setActive(mode != OFF && base.isAllowedToWork());
    }

    @Override
    public ITexture[] getTexturesActive(ITexture baseTexture) {
        return getTexturesInactive(baseTexture);
    }

    @Override
    public ITexture[] getTexturesInactive(ITexture baseTexture) {
        return new ITexture[] { baseTexture, front };
    }
}
