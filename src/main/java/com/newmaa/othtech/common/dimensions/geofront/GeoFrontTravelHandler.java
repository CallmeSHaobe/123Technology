package com.newmaa.othtech.common.dimensions.geofront;

import static com.newmaa.othtech.common.dimensions.RegisterDimensions.GEOFRONT_ID;
import static com.newmaa.othtech.common.dimensions.dogma.PassageTravel.*;
import static com.newmaa.othtech.common.dimensions.geofront.NorthTransit.*;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import com.newmaa.othtech.common.dimensions.RegisterDimensions;
import com.newmaa.othtech.common.dimensions.dogma.CentralDogmaTransit.Action;

/** Called by the shared server END-tick dispatcher for the north route. */
public final class GeoFrontTravelHandler {

    private static final String EXIT = "oth.geofront.return";
    private final Map<EntityPlayerMP, NorthTransit> tracks = new WeakHashMap<>();
    private final boolean enabled;

    public GeoFrontTravelHandler(boolean enabled) {
        this.enabled = enabled;
    }

    public void reset(EntityPlayerMP player) {
        tracks.remove(player);
    }

    public void loggedIn(EntityPlayerMP player) {
        reset(player);
        tell(player, EXIT);
    }

    public void tick(MinecraftServer server, EntityPlayerMP player, boolean lower) {
        NorthTransit track = tracks.computeIfAbsent(player, ignored -> new NorthTransit());
        Action action = track.sample(lower, player.posX, player.posY, player.posZ, player.isSneaking(), enabled);
        if (action == Action.NONE) return;
        if (action == Action.CLOSED) {
            tell(player, "oth.geofront.closed");
            return;
        }
        World source = player.worldObj;
        boolean escape = action == Action.ESCAPE;
        if (escape) {
            if (source.getBlock(EXIT_X, BOTTOM - 1, EXIT_Z) != Blocks.lapis_block) {
                tell(player, "oth.geofront.pad");
                return;
            }
        }
        int id = lower ? RegisterDimensions.ID_DIM + 1 : GEOFRONT_ID;
        WorldServer target = destination(player, id, "oth.geofront.");
        if (target == null) return;
        double x = escape ? SURFACE_X + 0.5 : mapX(player.posX, lower);
        double y = escape ? TOP : player.posY + feet(!lower) - feet(lower);
        double z = escape ? SAFE_Z + 0.5 : mapZ(player.posZ, lower);
        if (!safe(target, player, x, y, z, feet(!lower) - 1)) {
            tell(player, escape ? "oth.geofront.rescue" : lower ? EXIT : "oth.geofront.unsafe");
            return;
        }
        transfer(server, player, target, x, y, z);
        reset(player);
        if (!lower) tell(player, EXIT);
    }
}
