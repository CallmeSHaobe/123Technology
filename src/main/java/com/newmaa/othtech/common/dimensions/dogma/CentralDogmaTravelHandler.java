package com.newmaa.othtech.common.dimensions.dogma;

import static com.newmaa.othtech.common.dimensions.RegisterDimensions.GEOFRONT_ID;
import static com.newmaa.othtech.common.dimensions.dogma.CentralDogmaTransit.*;
import static com.newmaa.othtech.common.dimensions.dogma.PassageTravel.*;
import static com.newmaa.othtech.common.dimensions.dogma.RegisterCentralDogma.ID;
import static com.newmaa.othtech.common.dimensions.dogma.RegisterCentralDogma.ROSS;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.common.dimensions.geofront.GeoFrontTravelHandler;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Transfers run after world ticking, never while iterating a world's loaded entities. */
public final class CentralDogmaTravelHandler {

    private static final String EXIT = "oth.dogma.return";
    private static final String SOS = "oth.dogma.rescue";
    private final Map<EntityPlayerMP, CentralDogmaTransit> tracks = new WeakHashMap<>();
    private final GeoFrontTravelHandler north;
    private final boolean splitEnabled;

    CentralDogmaTravelHandler(boolean northEnabled, boolean splitEnabled) {
        this.splitEnabled = splitEnabled;
        north = new GeoFrontTravelHandler(northEnabled);
    }

    private void reset(EntityPlayerMP player) {
        tracks.remove(player);
        north.reset(player);
    }

    @SubscribeEvent
    public void changed(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP player) reset(player);
    }

    @SubscribeEvent
    public void loggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP player) {
            reset(player);
            if (owns(player.worldObj, ID)) tell(player, EXIT);
            if (owns(player.worldObj, GEOFRONT_ID)) north.loggedIn(player);
        }
    }

    @SubscribeEvent
    public void loggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP player) reset(player);
    }

    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.player instanceof EntityPlayerMP player) reset(player);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = MinecraftServer.getServer();
        for (Object entry : server.getConfigurationManager().playerEntityList) {
            if (!(entry instanceof EntityPlayerMP player) || player instanceof FakePlayer) continue;
            int id = player.dimension;
            if (!owns(player.worldObj, id) || !player.isEntityAlive()
                || player.ridingEntity != null
                || player.riddenByEntity != null
                || player.isPlayerSleeping()
                || player.timeUntilPortal > 0
                || player.playerNetServerHandler == null
                || player.noClip) {
                reset(player);
                continue;
            }
            boolean northRoute = false;
            try {
                // The two routes do not overlap. Sample only one, even in the shared middle world.
                northRoute = id == ROSS || id == GEOFRONT_ID && player.posZ < -400;
                if (northRoute) {
                    tracks.remove(player);
                    north.tick(server, player, id == GEOFRONT_ID);
                    continue;
                }
                north.reset(player);
                if (id != ID && id != GEOFRONT_ID) {
                    tracks.remove(player);
                    continue;
                }
                CentralDogmaTransit track = tracks.computeIfAbsent(player, ignored -> new CentralDogmaTransit());
                Action action = track
                    .sample(id == ID, player.posX, player.posY, player.posZ, player.isSneaking(), splitEnabled);
                if (action != Action.NONE) travel(server, player, id == ID, action);
            } catch (RuntimeException failure) {
                reset(player);
                OTHTechnology.LOG.error("Passage travel failed; inspect the player and destination", failure);
                tell(player, northRoute ? "oth.geofront.rescue" : SOS);
            }
        }
    }

    private void travel(MinecraftServer server, EntityPlayerMP player, boolean lower, Action action) {
        World source = player.worldObj;
        boolean escape = action == Action.ESCAPE;
        if (escape) {
            if (source.getBlock(EXIT_X, BOTTOM - 1, EXIT_Z) != Blocks.lapis_block) {
                tell(player, "oth.dogma.pad");
                return;
            }
        }
        if (action == Action.CLOSED) {
            tell(player, "oth.dogma.closed");
            return;
        }
        WorldServer target = destination(player, lower ? GEOFRONT_ID : ID, "oth.dogma.");
        if (target == null) return;
        double x = escape ? SAFE_X + 0.5 : player.posX;
        double z = escape ? SAFE_Z + 0.5 : player.posZ;
        double y = escape ? SAFE_Y : mapHeight(player.posY, lower);
        int floor = (escape ? SAFE_Y : feet(!lower)) - 1;
        if (!safe(target, player, x, y, z, floor)) {
            tell(player, escape ? SOS : lower ? EXIT : "oth.dogma.unsafe");
            return;
        }
        transfer(server, player, target, x, y, z);
        reset(player);
        if (!lower) tell(player, EXIT);
    }
}
