package com.newmaa.othtech.common.machine.bureau;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.world.BlockEvent;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchMuffler;

/** All effects happen on the server. No explosion entity, blast radius, fire, or damage calculation. */
public final class BureauEnforcement {

    private BureauEnforcement() {}

    public static void announce(IGregTechTileEntity base, int tier, String key, Object... args) {
        int x = base.getXCoord() >> 4;
        int z = base.getZCoord() >> 4;
        for (Object entity : base.getWorld().playerEntities) {
            if (entity instanceof EntityPlayer player
                && BureauDistrict.contains(tier, player.chunkCoordX - x, player.chunkCoordZ - z)) {
                player.addChatMessage(new ChatComponentTranslation("ote.eb.chat." + key, args));
            }
        }
    }

    public static void enforce(IGregTechTileEntity base, BureauEvidence.Snapshot snapshot, IGregTechTileEntity roof) {
        int stopped = snapshot.shutdownDistrict();
        int removed = 0;
        for (IGregTechTileEntity outlet : snapshot.mufflers()) {
            if (outlet == roof || !(outlet.getMetaTileEntity() instanceof MTEHatchMuffler)) continue;
            if (remove(base.getWorld(), outlet, true)) removed++;
        }
        announce(base, snapshot.tier(), "raid", stopped, removed);
    }

    public static void closeOffice(IGregTechTileEntity base, IGregTechTileEntity roof) {
        World world = base.getWorld();
        if (roof == null || !(roof.getMetaTileEntity() instanceof MTEHatchMuffler)) return;
        if (remove(world, roof, false)) remove(world, base, false);
    }

    private static boolean remove(World world, IGregTechTileEntity target, boolean external) {
        int x = target.getXCoord();
        int y = target.getYCoord();
        int z = target.getZCoord();
        if (!(world instanceof WorldServer server) || target.getWorld() != world
            || !world.blockExists(x, y, z)
            || world.getTileEntity(x, y, z) != target) return false;
        // Allow protection handlers to veto dismantling a factory's outlet, even with its owner offline.
        if (external && MinecraftForge.EVENT_BUS.post(
            new BlockEvent.BreakEvent(
                x,
                y,
                z,
                world,
                world.getBlock(x, y, z),
                world.getBlockMetadata(x, y, z),
                FakePlayerFactory.getMinecraft(server))))
            return false;
        if (world.getTileEntity(x, y, z) != target || !world.setBlockToAir(x, y, z)) return false;
        world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.explode", 1.0F, 0.9F);
        server.func_147487_a("largeexplode", x + 0.5, y + 0.5, z + 0.5, 1, 0, 0, 0, 0);
        return true;
    }
}
