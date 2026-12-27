package com.newmaa.othtech.common.machine.single;

import static com.newmaa.othtech.utils.OTHLocalization.text;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.newmaa.othtech.common.machine.single.WarpGeneratorCycle.Warp;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Mods;
import gregtech.api.enums.Textures.BlockIcons;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTETieredMachineBlock;
import gregtech.api.render.TextureFactory;
import thaumcraft.common.Thaumcraft;
import thaumcraft.common.lib.network.PacketHandler;
import thaumcraft.common.lib.network.playerdata.PacketSyncWarp;
import thaumcraft.common.lib.research.PlayerKnowledge;

@IMetaTileEntity.SkipGenerateDescription
@IMetaTileEntity.SkipGenerateName
public final class OTEWarpGenerator extends MTETieredMachineBlock {

    // ===================== Tuning Constants =====================

    // BaseMetaTileEntity debits 516 EU for each 512 EU packet it sends at HV.
    private static final long VOLTAGE = GTValues.V[VoltageIndex.HV];
    private static final long PACKET_COST = VOLTAGE + (1L << (VoltageIndex.HV - 1));
    private final WarpGeneratorCycle cycle = new WarpGeneratorCycle();

    // ===================== Constructors =====================

    public OTEWarpGenerator(int id, String name, String regionalName) {
        super(id, name, regionalName, VoltageIndex.HV, 0, new String[0]);
    }

    private OTEWarpGenerator(OTEWarpGenerator prototype) {
        super(prototype.mName, prototype.mTier, 0, prototype.mDescriptionArray, prototype.mTextures);
    }

    // ===================== NBT =====================

    // Only the hidden pool travels with a dismantled generator. A placed machine also saves its current cycle.
    @Override
    public void setItemNBT(NBTTagCompound tag) {
        super.setItemNBT(tag);
        if (cycle.points() > 0) tag.setInteger("warpPoints", cycle.points());
    }

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        tag.setInteger("warpPoints", cycle.points());
        tag.setInteger("warpTicks", cycle.remaining());
        tag.setInteger("warpAmperes", cycle.amperes());
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        cycle.restore(tag.getInteger("warpPoints"), tag.getInteger("warpTicks"), tag.getInteger("warpAmperes"));
    }

    // ===================== Machine Parameters =====================

    @Override
    public boolean isEnetOutput() {
        return true;
    }

    @Override
    public boolean isOutputFacing(ForgeDirection side) {
        return side == getBaseMetaTileEntity().getFrontFacing();
    }

    @Override
    public long maxEUOutput() {
        return VOLTAGE;
    }

    @Override
    public long maxAmperesOut() {
        return cycle.amperes();
    }

    @Override
    public long getMinimumStoredEU() {
        return 0;
    }

    @Override
    public long maxEUStore() {
        return PACKET_COST * Warp.PERMANENT.amperes;
    }

    // ===================== Processing Logic =====================

    @Override
    public void onPreTick(IGregTechTileEntity tile, long tick) {
        if (!(tile.getWorld() instanceof WorldServer world)) return;
        // GT skips network output for the first 20 ticks after loading a tile. Don't spend a saved round then.
        boolean warmingUp = tick <= 20 && (cycle.amperes() > 0 || cycle.remaining() == 1);
        if (!tile.isAllowedToWork() || warmingUp) {
            if (tile.isActive()) tile.setActive(false);
            setEUVar(0);
            return;
        }
        if (cycle.tick(world.rand, () -> drainWarp(world))) {
            WarpTaintSavedData.spread(world, tile.getXCoord(), tile.getZCoord());
            inflictWarp(world);
            // Use GT's machine explosion directly. The separate wire-fire path would emit an extra IV packet.
            doExplosion(VOLTAGE);
            return;
        }
        boolean active = cycle.amperes() > 0;
        if (tile.isActive() != active) tile.setActive(active);
        setEUVar(PACKET_COST * cycle.amperes());
        markDirty();
    }

    @Override
    public void onPostTick(IGregTechTileEntity tile, long tick) {
        // GT dispatched the accepted packets between onPreTick and onPostTick. No credit survives this tick.
        if (tile.isServerSide()) setEUVar(0);
    }

    private static Warp drainWarp(WorldServer world) {
        PlayerKnowledge knowledge = Thaumcraft.proxy.getPlayerKnowledge();
        EntityPlayerMP selected = null;
        Warp source = Warp.NONE;
        int candidates = 0;
        // Reservoir sampling weights each eligible player once, regardless of how many points they have.
        for (Object entry : world.playerEntities) {
            if (!(entry instanceof EntityPlayerMP player) || player instanceof FakePlayer
                || player.worldObj != world
                || !player.isEntityAlive()) continue;
            String name = player.getCommandSenderName();
            Warp warp = Warp
                .first(knowledge.getWarpTemp(name), knowledge.getWarpSticky(name), knowledge.getWarpPerm(name));
            if (warp == Warp.NONE) continue;
            candidates++;
            if (world.rand.nextInt(candidates) != 0) continue;
            selected = player;
            source = warp;
        }
        if (selected == null) return Warp.NONE;

        String name = selected.getCommandSenderName();
        // Thaumcraft.addWarpToPlayer rejects negative permanent warp. PlayerKnowledge accepts all three.
        switch (source) {
            case TEMPORARY -> knowledge.addWarpTemp(name, -1);
            case STICKY -> knowledge.addWarpSticky(name, -1);
            case PERMANENT -> knowledge.addWarpPerm(name, -1);
            default -> throw new IllegalStateException();
        }
        // Don't restart a player's decayed warp events just because they lost a point.
        knowledge.setWarpCounter(name, Math.min(knowledge.getWarpCounter(name), knowledge.getWarpTotal(name)));
        PacketHandler.INSTANCE.sendTo(new PacketSyncWarp(selected, source.packetType), selected);
        return source;
    }

    private static void inflictWarp(WorldServer world) {
        PlayerKnowledge knowledge = Thaumcraft.proxy.getPlayerKnowledge();
        for (Object entry : world.playerEntities) {
            if (!(entry instanceof EntityPlayerMP player) || player instanceof FakePlayer || player.worldObj != world)
                continue;
            String name = player.getCommandSenderName();
            knowledge.setWarpPerm(name, WarpGeneratorCycle.PERMANENT_PENALTY);
            knowledge.setWarpCounter(name, knowledge.getWarpTotal(name));
            PacketHandler.INSTANCE.sendTo(new PacketSyncWarp(player, Warp.PERMANENT.packetType), player);
        }
    }

    // ===================== Tooltip =====================

    @Override
    public String getLocalNameKey() {
        return "ote.tn.wg";
    }

    @Override
    public String getLocalName() {
        return text(getLocalNameKey());
    }

    @Override
    public String[] getDescription() {
        return new String[] { "§5§o" + text("ote.tm.wg.1"), "§5§o" + text("ote.tm.wg.7"), text("ote.tm.wg.2"),
            text("ote.tm.wg.3"), text("ote.tm.wg.4"), text("ote.tm.wg.5"), "§5§o" + text("ote.tm.wg.6"),
            "§e123Technology" };
    }

    // ===================== Standard Overrides =====================

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTEWarpGenerator(this);
    }

    @Override
    public boolean isFacingValid(ForgeDirection side) {
        return side != ForgeDirection.UNKNOWN;
    }

    @Override
    public boolean isValidSlot(int index) {
        return false;
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity tile, int index, ForgeDirection side, ItemStack stack) {
        return false;
    }

    @Override
    public boolean allowPullStack(IGregTechTileEntity tile, int index, ForgeDirection side, ItemStack stack) {
        return false;
    }

    // ===================== Textures =====================

    @Override
    public ITexture[][][] getTextureSet(ITexture[] textures) {
        // The casing's grey values shade this highlight down towards Void Metal #1C0639.
        short[] metal = { 0x4F, 0x2A, 0x7C, 0 };
        ITexture casing = TextureFactory.of(
            BlockIcons.MACHINECASINGS_BOTTOM[mTier],
            BlockIcons.MACHINECASINGS_TOP[mTier],
            BlockIcons.MACHINECASINGS_SIDE[mTier],
            metal);
        ITexture[] output = { casing, BlockIcons.OVERLAYS_ENERGY_OUT[mTier + 1] };
        ITexture[] shell = { casing };
        ITexture[] idlePanel = panel(casing, metal, "Off");
        ITexture[] activePanel = panel(casing, metal, "On");
        // GT renders WEST as the inventory front. Keep the placed generator's output on its facing side.
        ITexture[][] inventory = { shell, shell, shell, shell, activePanel, output };
        return new ITexture[][][] { { output, idlePanel, shell }, { output, activePanel, shell }, inventory };
    }

    private static ITexture[] panel(ITexture casing, short[] metal, String state) {
        String path = "icons/LargeEssentiaSmeltery_" + state;
        return new ITexture[] { casing, TextureFactory.of(BlockIcons.custom(Mods.GregTech.resourceDomain, path), metal),
            TextureFactory.builder()
                .addIcon(BlockIcons.customOptional(Mods.GregTech.resourceDomain, path + "_GLOW"))
                .glow()
                .build() };
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ITexture[] getTexture(IGregTechTileEntity tile, ForgeDirection side, ForgeDirection facing, int color,
        boolean active, boolean redstone) {
        return mTextures[active ? 1 : 0][side == facing ? 0 : side == facing.getOpposite() ? 1 : 2];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ITexture[][] getInventoryTextures() {
        return mTextures[2];
    }
}
