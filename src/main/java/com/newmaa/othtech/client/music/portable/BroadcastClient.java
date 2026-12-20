package com.newmaa.othtech.client.music.portable;

import static com.newmaa.othtech.network.music.BroadcastPacket.Action.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import com.cleanroommc.modularui.screen.ModularScreen;
import com.google.gson.Gson;
import com.newmaa.othtech.Config;
import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.client.SpeakingStoneDisplay;
import com.newmaa.othtech.client.music.engine.MusicEngine;
import com.newmaa.othtech.client.music.engine.MusicMixer;
import com.newmaa.othtech.client.music.engine.MusicScheduler;
import com.newmaa.othtech.client.music.output.MusicPcmOutput;
import com.newmaa.othtech.client.music.sample.SampleResolver;
import com.newmaa.othtech.client.radio.GameRadioOutput;
import com.newmaa.othtech.common.machine.single.OTERedstoneMusicPlayer;
import com.newmaa.othtech.common.music.broadcast.BroadcastCatalog;
import com.newmaa.othtech.common.music.broadcast.BroadcastClock;
import com.newmaa.othtech.common.music.broadcast.BroadcastSong;
import com.newmaa.othtech.common.music.broadcast.BroadcastState;
import com.newmaa.othtech.common.music.broadcast.ScoreTransfer;
import com.newmaa.othtech.network.music.BroadcastNetwork;
import com.newmaa.othtech.network.music.BroadcastPacket;
import com.newmaa.othtech.network.music.BroadcastPacket.Reply;
import com.newmaa.othtech.utils.OTHLocalization;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import paulscode.sound.SoundSystem;

/** A single public voice per listener. No session data is installed in the private library. */
public final class BroadcastClient {

    static final Gson JSON = new Gson();
    private static final Minecraft MC = Minecraft.getMinecraft();
    private static boolean audible;
    final BroadcastCatalog local = new BroadcastCatalog(
        Loader.instance()
            .getConfigDir()
            .toPath(),
        s -> OTHTechnology.LOG.warn(s));
    final ExecutorService io = PortablePlayerClient.worker("broadcast files");
    final ConcurrentLinkedQueue<Runnable> tasks = new ConcurrentLinkedQueue<>();
    private final ExecutorService audio = PortablePlayerClient.worker("broadcast mix");
    private final ArrayBlockingQueue<Reply> packets = new ArrayBlockingQueue<>(256);
    private final Map<UUID, Station> stations = new HashMap<>();
    private final Map<String, byte[]> cache = new LinkedHashMap<>(16, .75f, true);
    private volatile boolean disconnected, reload;
    private boolean scanning, loading;
    private World world;
    private Station selected;
    private String current = "";
    private int serial, age, retry, deadline, cacheSize;
    private volatile int generation;
    private ScoreTransfer receiving;
    private MusicPcmOutput pcm;
    private MusicEngine engine;
    private float rate = 1;
    private boolean enhanced;

    static final class Station {

        final BroadcastPacket address;
        BroadcastState state;
        long updated;
        int seen;

        Station(BroadcastPacket address) {
            this.address = address;
        }

        double distance() {
            return Math.sqrt(MC.thePlayer.getDistanceSq(address.x + .5, address.y + .5, address.z + .5));
        }

        boolean exists() {
            if (MC.theWorld == null || MC.thePlayer == null
                || MC.thePlayer.dimension != address.dim
                || !MC.theWorld.blockExists(address.x, address.y, address.z)) return false;
            TileEntity t = MC.theWorld.getTileEntity(address.x, address.y, address.z);
            return t instanceof IGregTechTileEntity && !t.isInvalid()
                && ((IGregTechTileEntity) t).getMetaTileEntity() instanceof OTERedstoneMusicPlayer;
        }

        long position() {
            return Math
                .min(state.length, state.position + (state.active ? (BroadcastNetwork.now() - updated) / 1000 : 0));
        }

        float gain() {
            return state.active ? state.volume * .01f * BroadcastClock.attenuation(distance(), state.radius) : 0;
        }

        void send(BroadcastPacket.Action action, int value, String key) {
            BroadcastNetwork.send(address.copy(action, value, key));
        }
    }

    public static void install() {
        BroadcastClient client = new BroadcastClient();
        BroadcastNetwork.receive = client.packets::offer;
        FMLCommonHandler.instance()
            .bus()
            .register(client);
        MinecraftForge.EVENT_BUS.register(client);
        if (MC.getResourceManager() instanceof IReloadableResourceManager)
            ((IReloadableResourceManager) MC.getResourceManager()).registerReloadListener(m -> client.reload = true);
    }

    static boolean audible() {
        return audible;
    }

    float[] bands(Station station) {
        return selected == station && pcm != null ? pcm.bands : null;
    }

    void scan() {
        if (scanning) return;
        scanning = true;
        io.execute(() -> {
            try {
                local.scan();
            } finally {
                tasks.add(() -> scanning = false);
            }
        });
    }

    @SubscribeEvent
    public void disconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        disconnected = true;
    }

    @SubscribeEvent
    public void labels(RenderWorldLastEvent event) {
        Entity viewer = MC.renderViewEntity;
        if (viewer == null || MC.thePlayer == null || !Config.broadcastLabels || world != MC.theWorld) return;
        float f = event.partialTicks;
        for (Station s : stations.values()) {
            BroadcastState a = s.state;
            if (!a.label || a.song.isEmpty() || s.distance() > Math.min(16, a.radius)) continue;
            String status = a.lowPower ? OTHLocalization.text("oth.mv.power")
                : !a.active ? OTHLocalization.text("oth.mv.paused")
                    : time(s.position()) + " / " + time(a.length) + (a.enhanced ? "  OTH" : "  NBS");
            SpeakingStoneDisplay.musicLabel(
                s.address.x + .5 - viewer.lastTickPosX - (viewer.posX - viewer.lastTickPosX) * f,
                s.address.y + 1.32 - viewer.lastTickPosY - (viewer.posY - viewer.lastTickPosY) * f,
                s.address.z + .5 - viewer.lastTickPosZ - (viewer.posZ - viewer.lastTickPosZ) * f,
                a.title + (a.author.isEmpty() ? "" : " - " + a.author),
                status);
        }
    }

    static String time(long us) {
        long sec = us / 1000000;
        return sec / 60 + ":" + (sec % 60 < 10 ? "0" : "") + sec % 60;
    }

    private void accept(Reply p) throws IOException {
        if (p.dim != MC.thePlayer.dimension) return;
        if (p.action == STATE || p.action == OPEN) {
            BroadcastState s = JSON.fromJson(new String(p.data, StandardCharsets.UTF_8), BroadcastState.class);
            if (s == null || s.mix == null
                || s.mix.length > 1024
                || s.radius < 1
                || s.radius > 128
                || s.song == null
                || s.title == null
                || s.author == null
                || s.volume < 0
                || s.volume > 100) return;
            Station station = stations.computeIfAbsent(p.machine, k -> new Station(p));
            station.state = s;
            station.updated = BroadcastNetwork.now();
            station.seen = age;
            if (p.action == OPEN && station.exists() && station.distance() <= 8) BroadcastScreen.open(this, station);
            return;
        }
        if (p.action == PART || p.action == DOWNLOAD) {
            if (selected == null || !selected.address.machine.equals(p.machine)
                || !current.equals(p.key)
                || !Config.receiveMusicScores
                || !selected.state.transfer
                || deadline == 0) return;
            if (p.action == DOWNLOAD) receiving = new ScoreTransfer(p.key, p.value);
            else if (receiving != null && receiving.accept(p.key, p.value, p.data)) {
                byte[] data = receiving.data;
                receiving = null;
                deadline = 0;
                prepare(data);
            }
            return;
        }
        if (ModularScreen.getCurrent() instanceof BroadcastScreen)
            ((BroadcastScreen) ModularScreen.getCurrent()).receive(p);
    }

    private void stop() {
        if (pcm != null) pcm.close(GameRadioOutput.current(MC.getSoundHandler()));
        pcm = null;
        engine = null;
        receiving = null;
        deadline = retry = 0;
        rate = 1;
        generation++;
        selected = null;
        current = "";
        audible = loading = false;
    }

    private void prepare(byte[] bytes) {
        int ticket = ++generation;
        String key = current;
        boolean mode = enhanced;
        PortablePlayerClient player = PortablePlayerClient.instance;
        SampleResolver resolver = player.resolver();
        int voices = player.settings.polyphony;
        loading = true;
        io.execute(() -> {
            try {
                if (ticket != generation) return;
                BroadcastSong song = null;
                if (bytes == null) {
                    if (!local.ready) local.scan();
                    BroadcastCatalog.Entry entry = local.get(key);
                    if (entry != null) {
                        song = BroadcastSong.read(entry.source, false);
                        if (!song.id.equals(key)) song = null;
                    }
                } else song = BroadcastSong.unpack(bytes, key);
                if (song == null) {
                    tasks.add(() -> {
                        if (ticket != generation) return;
                        loading = false;
                        if (Config.receiveMusicScores && selected.state.transfer) {
                            selected.send(DOWNLOAD, 0, key);
                            deadline = age + 1000;
                        } else retry = age + 600;
                    });
                    return;
                }
                if (ticket != generation) return;
                MusicEngine ready = new MusicEngine(song.score, resolver.resolve(song.score), mode, voices);
                tasks.add(() -> {
                    if (ticket != generation) return;
                    if (bytes != null && !cache.containsKey(key)) {
                        while (cacheSize + bytes.length > 64 * 1024 * 1024) cacheSize -= cache.remove(
                            cache.keySet()
                                .iterator()
                                .next()).length;
                        cache.put(key, bytes);
                        cacheSize += bytes.length;
                    }
                    loading = false;
                    engine = ready;
                });
            } catch (Exception bad) {
                tasks.add(() -> {
                    if (ticket != generation) return;
                    loading = false;
                    retry = age + 300;
                    OTHTechnology.LOG.warn("Cannot prepare public score", bad);
                });
            }
        });
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        BroadcastNetwork.pause(MC.isIntegratedServerRunning() && MC.isGamePaused());
        if (world != MC.theWorld || disconnected || reload) {
            stop();
            if (world != MC.theWorld || disconnected) stations.clear();
            if (disconnected) {
                packets.clear();
                cache.clear();
                cacheSize = 0;
                disconnected = false;
            }
            world = MC.theWorld;
            reload = false;
        }
        if (world == null || MC.thePlayer == null) return;
        age++;
        try {
            for (int i = 0; i < 64; i++) {
                Reply packet = packets.poll();
                if (packet == null) break;
                accept(packet);
            }
            for (Runnable task; (task = tasks.poll()) != null;) task.run();
            if (age % 5 == 0) stations.values()
                .removeIf(s -> !s.exists() || age - s.seen > 340);
            play();
        } catch (Exception ex) {
            OTHTechnology.LOG.warn("Public player stopped", ex);
            stop();
        }
    }

    private void play() {
        SoundSystem sound = GameRadioOutput.current(MC.getSoundHandler());
        float level = MC.gameSettings.getSoundLevel(SoundCategory.RECORDS) * Config.broadcastVolume * .01f;
        Station best = null;
        float loudest = 0;
        if (sound != null && level > 0
            && !PortablePlayerClient.instance.playing
            && !MC.isGamePaused()
            && MC.gameSettings.getSoundLevel(SoundCategory.MASTER) > 0) for (Station s : stations.values()) {
                float gain = s.gain() * (s == selected ? 1.1f : 1);
                if (gain > loudest) {
                    best = s;
                    loudest = gain;
                }
            }
        if (best != selected || best != null && (!best.state.song.equals(current) || best.state.enhanced != enhanced)
            || pcm != null && (!pcm.output.belongsTo(sound) || pcm.error != null)) {
            stop();
            if (best != null) {
                selected = best;
                current = best.state.song;
                enhanced = best.state.enhanced;
            }
        }
        if (best == null) return;
        BroadcastState s = best.state;
        if (deadline > 0 && age >= deadline) {
            deadline = 0;
            receiving = null;
        }
        if (engine == null) {
            if (!loading && deadline == 0 && age >= retry) prepare(cache.get(current));
            return;
        }
        for (int i = 0; i < Math.min(engine.mixer.channels.length, s.mix.length); i++) {
            MusicMixer.Channel channel = engine.mixer.channels[i];
            channel.gain = (s.mix[i] & 255) / 100f;
            channel.mute = (s.mix[i] & 256) != 0;
            channel.solo = (s.mix[i] & 512) != 0;
        }
        long target = MusicScheduler.frame(best.position());
        if (target >= engine.schedule.length) {
            audible = false;
            return;
        }
        if (pcm != null && (serial != s.serial || pcm.started && Math.abs(target - pcm.position()) > 11025)) {
            pcm.close(sound);
            pcm = null;
        }
        if (pcm == null) {
            serial = s.serial;
            rate = 1;
            pcm = new MusicPcmOutput(sound, engine, target, audio);
        }
        if (pcm.tick(level * best.gain())) {
            pcm.close(sound);
            pcm = null;
            audible = false;
            return;
        }
        audible = pcm.started;
        if (audible) {
            long drift = target - pcm.position();
            float next = Math.abs(drift) <= 2205 ? 1 : drift > 0 ? 1.005f : .995f;
            if (next != rate) pcm.output.playbackRate(rate = next);
        }
    }
}
