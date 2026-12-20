package com.newmaa.othtech.common.machine.single;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.newmaa.othtech.common.machine.machineclass.OTHSingleMachineBase;
import com.newmaa.othtech.common.music.broadcast.BroadcastCatalog;
import com.newmaa.othtech.common.music.broadcast.BroadcastCatalog.Entry;
import com.newmaa.othtech.common.music.broadcast.BroadcastClock;
import com.newmaa.othtech.common.music.broadcast.BroadcastState;
import com.newmaa.othtech.network.music.BroadcastNetwork;
import com.newmaa.othtech.network.music.BroadcastPacket;
import com.newmaa.othtech.network.music.BroadcastPacket.Action;

import gregtech.api.enums.SoundResource;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapBuilder;

@IMetaTileEntity.SkipGenerateDescription
public final class OTERedstoneMusicPlayer extends OTHSingleMachineBase {

    private static final RecipeMap<?> EMPTY = RecipeMapBuilder.of("otht.recipe.redstone_music_player")
        .maxIO(1, 1, 0, 0)
        .disableRegisterNEI()
        .build();
    public final BroadcastState state = new BroadcastState();
    public final List<String> queue = new ArrayList<>();
    private final BroadcastClock clock = new BroadcastClock();
    private final Set<UUID> nearby = new HashSet<>();
    private UUID id = UUID.randomUUID();
    private int lastInput = -1, pulse, output;
    private boolean changed = true;

    public OTERedstoneMusicPlayer(int id, String name, String regionalName) {
        super(
            id,
            name,
            regionalName,
            2,
            new String[0],
            EMPTY,
            0,
            0,
            false,
            false,
            SoundResource.NONE,
            SpecialEffects.NONE,
            othOverlays("music_player"));
    }

    private OTERedstoneMusicPlayer(OTERedstoneMusicPlayer prototype) {
        super(prototype);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new OTERedstoneMusicPlayer(this);
    }

    @Override
    public String[] getDescription() {
        return new String[] { EnumChatFormatting.YELLOW + "123Technology" };
    }

    @Override
    public void onClientSoundStateChanged() {}

    @Override
    public boolean showPipeFacing() {
        return false;
    }

    @Override
    public void onUnload() {
        clock.run(false, BroadcastNetwork.now());
        nearby.clear();
        changed = true;
        super.onUnload();
    }

    @Override
    public long maxAmperesIn() {
        return 1;
    }

    @Override
    public long maxEUInput() {
        return 128;
    }

    @Override
    public long maxEUStore() {
        return 128000;
    }

    @Override
    public int checkRecipe() {
        return DID_NOT_FIND_RECIPE;
    }

    @Override
    protected boolean useMui2() {
        return true;
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity tile, EntityPlayer player) {
        if (player instanceof EntityPlayerMP) send((EntityPlayerMP) player, Action.OPEN);
        return true;
    }

    public UUID identity() {
        return id;
    }

    public boolean owner(EntityPlayerMP p) {
        return BroadcastNetwork.operator(p) || p.getUniqueID()
            .equals(getBaseMetaTileEntity().getOwnerUuid());
    }

    public void send(EntityPlayerMP p, Action action) {
        IGregTechTileEntity tile = getBaseMetaTileEntity();
        state.position = clock.position(BroadcastNetwork.now());
        state.energy = (int) tile.getStoredEU();
        state.owner = owner(p);
        state.edit = state.unlocked || state.owner;
        state.upload = BroadcastNetwork.canUpload(p);
        state.transfer = com.newmaa.othtech.Config.allowMusicTransfer;
        BroadcastNetwork.sendJson(p, new BroadcastPacket(tile, id, action), state);
    }

    private void update() {
        changed = true;
        markDirty();
    }

    private void seek(long us) {
        clock.seek(us, BroadcastNetwork.now());
        state.serial++;
        update();
    }

    private void bind(Entry e) {
        state.title = e.title;
        state.author = e.author;
        state.instruments = e.instruments;
        state.hasEnhancement = e.enhancedLength > 0;
        state.enhanced &= state.hasEnhancement;
        state.length = state.enhanced ? e.enhancedLength : e.length;
        if (state.mix.length != e.tracks.size()) state.reset(e.tracks.size());
    }

    private void play(String key) {
        Entry e = BroadcastNetwork.catalog()
            .get(key);
        if (e == null || e.length <= 0) return;
        if (!key.equals(state.song)) {
            state.enhanced = false;
            state.reset(e.tracks.size());
        }
        state.song = key;
        bind(e);
        state.enabled = true;
        seek(0);
    }

    private void step(int direction, boolean end) {
        if (end && state.mode == 1) {
            seek(0);
            return;
        }
        List<Entry> songs = BroadcastNetwork.catalog().rows;
        int n = queue.size(), at = queue.indexOf(state.song);
        if (n == 0) {
            n = songs.size();
            for (int i = 0; i < n; i++) if (songs.get(i).id.equals(state.song)) at = i;
        }
        if (at < 0 && direction < 0) at = 0;
        if (state.mode == 3 && n > 1) at = (at + getBaseMetaTileEntity().getWorld().rand.nextInt(n - 1)) % n;
        for (int i = 0; i < n; i++) {
            at += direction;
            if (end && state.mode == 0 && at >= n) break;
            at = Math.floorMod(at, n);
            String key = queue.isEmpty() ? songs.get(at).id : queue.get(at);
            if (BroadcastNetwork.catalog()
                .get(key) != null) {
                play(key);
                return;
            }
        }
        if (end) {
            state.enabled = false;
            seek(0);
        }
    }

    private void toggle() {
        if (state.song.isEmpty()) step(1, false);
        else state.enabled = !state.enabled;
    }

    public void control(BroadcastPacket packet, EntityPlayerMP p) {
        if (!owner(p) && (!state.unlocked || packet.action == Action.ACCESS)) return;
        int v = packet.value;
        Entry entry = BroadcastNetwork.catalog()
            .get(packet.key);
        switch (packet.action) {
            case PLAY:
                play(packet.key);
                break;
            case TOGGLE:
                toggle();
                break;
            case STOP:
                state.enabled = false;
                seek(0);
                break;
            case STEP:
                step(v < 0 ? -1 : 1, false);
                break;
            case SEEK:
                if (packet.key.equals(state.song)) seek(state.length * clamp(v, 0, 9999) / 10000);
                break;
            case MODE:
                state.mode = clamp(v, 0, 3);
                break;
            case ENHANCE:
                if (entry == null || !packet.key.equals(state.song) || !state.hasEnhancement) return;
                state.enhanced = !state.enhanced;
                bind(entry);
                seek(Math.min(clock.position(BroadcastNetwork.now()), state.length));
                break;
            case ADD:
                if (entry != null && queue.size() < 128 && !queue.contains(packet.key)) queue.add(packet.key);
                break;
            case REMOVE:
                queue.remove(packet.key);
                break;
            case CLEAR:
                queue.clear();
                break;
            case MIX:
                int i = v >>> 16, value = v & 65535;
                if (!state.song.equals(packet.key) || i >= state.mix.length || !BroadcastState.validMix(value)) return;
                state.mix[i] = value;
                break;
            case RESET:
                state.reset(state.mix.length);
                break;
            case RADIUS:
                state.radius = clamp(v, 1, 128);
                break;
            case VOLUME:
                state.volume = clamp(v, 0, 100);
                break;
            case ACCESS:
                state.unlocked = !state.unlocked;
                break;
            case LABEL:
                state.label = !state.label;
                break;
            case RESUME:
                state.resume = !state.resume;
                break;
            case EMPTY:
                state.autoPause = !state.autoPause;
                break;
            case SIGNAL:
                state.signal = clamp(v, 0, 6);
                lastInput = -1;
                break;
            case COMPARATOR:
                state.comparator = clamp(v, 0, 3);
                break;
            default:
                return;
        }
        update();
    }

    private void signal(int input) {
        if (lastInput == input) return;
        if (state.signal == 6) {
            if (input == 0 || input > queue.size()) state.enabled = false;
            else if (lastInput != -1 || !state.song.equals(queue.get(input - 1))) play(queue.get(input - 1));
        } else if (lastInput == 0 && input > 0) {
            if (state.signal == 3) toggle();
            if (state.signal == 4) step(1, false);
            if (state.signal == 5) play(state.song);
        }
        lastInput = input;
        if (state.signal != 0) update();
    }

    @Override
    public byte getComparatorValue(ForgeDirection side) {
        return (byte) output;
    }

    @Override
    public void onPostTick(IGregTechTileEntity tile, long tick) {
        if (!tile.isServerSide()) return;
        BroadcastCatalog catalog = BroadcastNetwork.catalog();
        if (catalog == null || !catalog.ready) return;
        long now = BroadcastNetwork.now();
        signal(tile.getStrongestRedstone());
        if (pulse > 0) pulse--;
        Entry e = catalog.get(state.song);
        if (e == null && !state.song.isEmpty()) {
            state.enabled = state.enhanced = state.hasEnhancement = false;
            state.song = state.author = "";
            state.title = "";
            state.length = 0;
            state.reset(0);
            seek(0);
        } else if (e != null && state.length == 0) bind(e);
        if (state.active && !state.song.isEmpty() && clock.position(now) >= state.length) {
            pulse = 4;
            step(1, true);
        }
        World world = tile.getWorld();
        if (tick % 10 == 0 || changed) {
            int count = 0;
            for (Object o : world.playerEntities)
                if (o instanceof EntityPlayerMP && within((EntityPlayerMP) o, state.radius)) count++;
            state.listeners = count;
        }
        boolean requested = state.enabled && !state.song.isEmpty()
            && tile.isAllowedToWork()
            && (!state.autoPause || state.listeners > 0)
            && (state.signal != 1 || lastInput > 0)
            && (state.signal != 2 || lastInput == 0);
        boolean active = requested && tile.getStoredEU() >= state.radius
            && tile.decreaseStoredEnergyUnits(state.radius, false);
        if (requested && !active && !state.resume) state.enabled = false;
        if (state.lowPower != (requested && !active) || state.active != active) update();
        state.lowPower = requested && !active;
        state.active = active;
        clock.run(active, now);
        if (tile.isActive() != active) tile.setActive(active);
        int level = state.comparator == 3 ? (pulse > 0 ? 15 : 0)
            : !active ? 0
                : state.comparator == 1 ? (int) Math.min(15, clock.position(now) * 16 / Math.max(1, state.length))
                    : state.comparator == 2 ? Math.min(15, queue.indexOf(state.song) + 1) : 15;
        if (level != output) {
            output = level;
            int x = tile.getXCoord(), y = tile.getYCoord(), z = tile.getZCoord();
            world.func_147453_f(x, y, z, world.getBlock(x, y, z));
        }
        if (active && tick % 100 == 0) markDirty();
        if (changed || tick % 10 == 0 && (active || !nearby.isEmpty() || !state.song.isEmpty())) {
            Set<UUID> next = new HashSet<>();
            for (Object o : world.playerEntities) if (o instanceof EntityPlayerMP) {
                EntityPlayerMP p = (EntityPlayerMP) o;
                boolean inside = within(p, Math.max(8, state.radius));
                if (inside) next.add(p.getUniqueID());
                boolean was = nearby.contains(p.getUniqueID());
                if ((inside || was) && (changed || was != inside || tick % 100 == 0)) send(p, Action.STATE);
            }
            nearby.clear();
            nearby.addAll(next);
            changed = false;
        }
    }

    public boolean within(EntityPlayerMP p, int radius) {
        IGregTechTileEntity t = getBaseMetaTileEntity();
        return p.worldObj == t.getWorld()
            && p.getDistanceSq(t.getXCoord() + .5, t.getYCoord() + .5, t.getZCoord() + .5) <= radius * radius;
    }

    private static int clamp(int n, int low, int high) {
        return Math.max(low, Math.min(high, n));
    }

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        super.saveNBTData(nbt);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Id", id.toString());
        tag.setString("Song", state.song);
        tag.setLong("Position", clock.position(BroadcastNetwork.now()));
        tag.setBoolean("Enabled", state.enabled);
        tag.setBoolean("Enhanced", state.enhanced);
        tag.setBoolean("Public", state.unlocked);
        tag.setBoolean("Label", state.label);
        tag.setBoolean("Resume", state.resume);
        tag.setBoolean("Empty", state.autoPause);
        tag.setInteger("Radius", state.radius);
        tag.setInteger("Volume", state.volume);
        tag.setInteger("Mode", state.mode);
        tag.setInteger("Signal", state.signal);
        tag.setInteger("Comparator", state.comparator);
        tag.setIntArray("Mix", state.mix.clone());
        NBTTagList list = new NBTTagList();
        for (String key : queue) list.appendTag(new NBTTagString(key));
        tag.setTag("Queue", list);
        nbt.setTag("MusicPlayer", tag);
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        super.loadNBTData(nbt);
        if (!nbt.hasKey("MusicPlayer", 10)) return;
        NBTTagCompound tag = nbt.getCompoundTag("MusicPlayer");
        try {
            id = UUID.fromString(tag.getString("Id"));
        } catch (IllegalArgumentException ignored) {
            id = UUID.randomUUID();
        }
        state.song = tag.getString("Song");
        clock.seek(Math.min(86400000000L, tag.getLong("Position")), BroadcastNetwork.now());
        state.enabled = tag.getBoolean("Enabled");
        state.enhanced = tag.getBoolean("Enhanced");
        state.unlocked = tag.getBoolean("Public");
        state.label = tag.getBoolean("Label");
        state.resume = tag.getBoolean("Resume");
        state.autoPause = tag.getBoolean("Empty");
        state.radius = clamp(tag.getInteger("Radius"), 1, 128);
        state.volume = clamp(tag.getInteger("Volume"), 0, 100);
        state.mode = clamp(tag.getInteger("Mode"), 0, 3);
        state.signal = clamp(tag.getInteger("Signal"), 0, 6);
        state.comparator = clamp(tag.getInteger("Comparator"), 0, 3);
        int[] mix = tag.getIntArray("Mix");
        if (mix.length <= 1024) {
            state.mix = mix;
            for (int i = 0; i < mix.length; i++) if (!BroadcastState.validMix(mix[i])) mix[i] = 100;
        }
        queue.clear();
        NBTTagList list = tag.getTagList("Queue", 8);
        for (int i = 0; i < Math.min(128, list.tagCount()); i++) {
            String key = list.getStringTagAt(i);
            if (key.matches("[0-9a-f]{128}")) queue.add(key);
        }
    }
}
