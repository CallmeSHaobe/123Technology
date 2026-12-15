package com.newmaa.othtech.common.dimensions.solar;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.world.BlockEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import gregtech.api.metatileentity.BaseMetaPipeEntity;

public final class SolarEnvironmentHandler {

    private static final DamageSource HEAT = new DamageSource("othSolarHeat");
    private static final DamageSource ABYSS = new DamageSource("othSolarAbyss");
    private static final String GRACE = "othSolarGraceUntil";
    private static final String VISITED = "othSolarVisited";
    private static final String SUBMERGED = "othSolarAbyssTick";
    private static final int WARN_DISTANCE = 64;
    private static final int REARM_DISTANCE = WARN_DISTANCE + 16;
    private final Set<EntityPlayer> warnOnExit = Collections.newSetFromMap(new WeakHashMap<>());

    @SubscribeEvent
    public void onTransfer(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.player.worldObj.isRemote) return;
        warnOnExit.remove(event.player);
        NBTTagCompound state = event.player.getEntityData();
        state.removeTag(SUBMERGED);
        state.removeTag(GRACE);
        if (event.toDim != SolarCoreLoader.id() || !SolarCoreLoader.isCore(event.player.worldObj)) return;
        NBTTagCompound saved = state.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!saved.getBoolean(VISITED)) {
            saved.setBoolean(VISITED, true);
            state.setTag(EntityPlayer.PERSISTED_NBT_TAG, saved);
            state.setLong(GRACE, event.player.worldObj.getTotalWorldTime() + 60);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || player.worldObj.isRemote
            || !SolarCoreLoader.isCore(player.worldObj)
            || player.isDead
            || player.capabilities.isCreativeMode) return;
        long now = player.worldObj.getTotalWorldTime();
        NBTTagCompound state = player.getEntityData();
        if (player.posY < 0) {
            warnOnExit.remove(player);
            if (!state.hasKey(SUBMERGED) || now >= state.getLong(SUBMERGED)) {
                state.setLong(SUBMERGED, now + 20);
                player.attackEntityFrom(ABYSS, 1_230_123_451F);
            }
            return;
        }
        state.removeTag(SUBMERGED);
        long end = state.getLong(GRACE);
        if ((now - end) % 5 != 0) return;
        double clearance = SolarFieldSavedData.get(player.worldObj)
            .clearance(player.worldObj, player.posX, player.posZ, REARM_DISTANCE);
        if (clearance < 0) {
            warnOnExit.remove(player);
            if (now >= end && (now - end) % 20 == 0) player.attackEntityFrom(HEAT, 114_514F);
        } else if (clearance >= REARM_DISTANCE) {
            warnOnExit.add(player);
        } else if (clearance <= WARN_DISTANCE && warnOnExit.remove(player) && !(player instanceof FakePlayer)) {
            player.addChatMessage(new ChatComponentTranslation("oth.solar.field_edge"));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPlace(BlockEvent.PlaceEvent event) {
        if (event.world.isRemote || !SolarCoreLoader.isCore(event.world) || event.player == null) return;
        // MultiPlaceEvent exposes only the first snapshot through the ordinary PlaceEvent fields.
        if (event instanceof BlockEvent.MultiPlaceEvent multi) {
            for (BlockSnapshot snapshot : multi.getReplacedBlockSnapshots()) bind(event, snapshot);
        } else bind(event, event.blockSnapshot);
    }

    private static void bind(BlockEvent.PlaceEvent event, BlockSnapshot snapshot) {
        // A neighbour's metadata update during placement must not transfer its existing panel.
        if (snapshot.world != event.world || snapshot.replacedBlock == snapshot.getCurrentBlock()) return;
        var tile = event.world.getTileEntity(snapshot.x, snapshot.y, snapshot.z);
        // GT also supports placing a dropped cable with its cover already attached.
        if (tile instanceof BaseMetaPipeEntity pipe) SolarCoverOwner.bind(pipe, event.player);
        else SolarPower.bind(tile, event.player instanceof FakePlayer ? null : event.player.getUniqueID());
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.world.isRemote && SolarCoreLoader.isCore(event.world)) {
            SolarPower.settle(event.world);
        }
    }
}
