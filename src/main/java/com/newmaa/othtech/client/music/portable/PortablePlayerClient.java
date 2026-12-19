package com.newmaa.othtech.client.music.portable;

import static com.newmaa.othtech.network.music.PortablePlayerNetwork.ALLOW;
import static com.newmaa.othtech.network.music.PortablePlayerNetwork.BEAT;
import static com.newmaa.othtech.network.music.PortablePlayerNetwork.EMPTY;
import static com.newmaa.othtech.network.music.PortablePlayerNetwork.Reply;
import static com.newmaa.othtech.network.music.PortablePlayerNetwork.START;
import static com.newmaa.othtech.network.music.PortablePlayerNetwork.STOP;
import static com.newmaa.othtech.network.music.PortablePlayerNetwork.send;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;

import com.newmaa.othtech.OTHTechnology;
import com.newmaa.othtech.client.music.engine.MusicEngine;
import com.newmaa.othtech.client.music.engine.MusicScheduler;
import com.newmaa.othtech.client.music.output.BackgroundMusicDucker;
import com.newmaa.othtech.client.music.output.MusicPcmOutput;
import com.newmaa.othtech.client.music.sample.InstrumentSample;
import com.newmaa.othtech.client.music.sample.SampleBank;
import com.newmaa.othtech.client.music.sample.SampleResolver;
import com.newmaa.othtech.client.music.sample.VanillaAssetDownloader;
import com.newmaa.othtech.client.radio.GameRadioOutput;
import com.newmaa.othtech.common.ModConfigDirectory;
import com.newmaa.othtech.common.item.itemMisc.ItemPortableMusicPlayer;
import com.newmaa.othtech.common.item.itemMisc.PortablePlayerInventory;
import com.newmaa.othtech.common.music.registry.MusicEntry;
import com.newmaa.othtech.common.music.score.MusicLayer;
import com.newmaa.othtech.common.music.score.MusicMetadata;
import com.newmaa.othtech.common.music.score.MusicScore;
import com.newmaa.othtech.common.music.score.NoteEvent;
import com.newmaa.othtech.common.music.score.TempoMap;
import com.newmaa.othtech.network.music.PortablePlayerNetwork;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import ic2.api.item.ElectricItem;
import paulscode.sound.SoundSystem;

public final class PortablePlayerClient {

    private static final int OPEN = 0, TOGGLE = 1, PREVIOUS = 2;
    private static final int SLOT_SYNC_TICKS = 6;
    private static Path config;
    public static PortablePlayerClient instance;
    private final Minecraft mc = Minecraft.getMinecraft();
    private final Path root = ModConfigDirectory.root(config), dir = root.resolve("music-player");
    private final VanillaAssetDownloader downloader = new VanillaAssetDownloader(root);
    private final ExecutorService audio = worker("mix"), audition = worker("preview"), io = worker("load"),
        network = worker("assets"), indexer = worker("index");
    private final Queue<Runnable> tasks = new ConcurrentLinkedQueue<>();
    private final KeyBinding[] keys = new KeyBinding[4];
    final Map<String, Song> songs = new LinkedHashMap<>();
    final MusicPreferences.Settings settings = MusicPreferences
        .read(dir.resolve("settings.json"), MusicPreferences.Settings.class, new MusicPreferences.Settings());
    final MusicPreferences prefs = MusicPreferences
        .read(dir.resolve("preferences.json"), MusicPreferences.class, new MusicPreferences());
    final MusicPlaylist list = MusicPreferences
        .read(dir.resolve("playlists.json"), MusicPlaylist.class, new MusicPlaylist());
    private UUID device;
    private int token, age, beat, request, loops, missingTicks;
    private volatile int scan;
    private volatile int consent;
    private volatile boolean disconnected;
    private boolean requested, granted, paused, initialized, resumeOnLoad;
    private MusicPcmOutput preview;
    private String pendingSong;
    private String side = "";
    private Map<String, byte[]> resources = Collections.emptyMap();
    private double fade = 1;
    private Runnable afterFade;
    MusicScore score;
    MusicEngine engine;
    MusicPcmOutput pcm;
    SampleBank bank;
    long position;
    boolean enhanced, loading, playing, downloading;
    int charge;
    volatile int downloaded;
    String message = "";

    static final class Song {

        String id, title, author = "";
        long duration;
        boolean broken, enhanced, missing, compatible;
        int version, count;

        Song(MusicEntry entry, SampleBank available, SampleResolver resolver) {
            id = title = entry.id;
            try {
                MusicScore s = entry.loadForPlayback(PortablePlayerClient::warn, h -> {}, warning -> compatible = true);
                if (!s.metadata.title.trim()
                    .isEmpty()) title = s.metadata.title;
                author = s.metadata.author;
                duration = s.timeline.timeUs(s.timeline.lengthTicks);
                enhanced = s.oth != null;
                int[] ids = s.notes.stream()
                    .mapToInt(n -> n.instrument)
                    .distinct()
                    .filter(id -> !s.isTempoChanger(id))
                    .toArray();
                count = ids.length;
                missing = Arrays.stream(ids)
                    .anyMatch(id -> id < 20 && available.get(id).id != id) || resolver.hasMissingCustom(s, ids);
                try (InputStream in = Files.newInputStream(entry.file)) {
                    if (in.read() == 0 && in.read() == 0) version = in.read();
                }
            } catch (Exception e) {
                broken = true;
                warn(entry.file.getFileName() + ": " + e);
            }
        }
    }

    private static ExecutorService worker(String name) {
        return Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "OTH music " + name);
            t.setDaemon(true);
            return t;
        });
    }

    private static void warn(String message) {
        OTHTechnology.LOG.warn("Portable audio: " + message);
    }

    public static void configure(Path path) {
        config = path;
    }

    public static void install() {
        instance = new PortablePlayerClient();
        FMLCommonHandler.instance()
            .bus()
            .register(instance);
        PortablePlayerNetwork.receive = r -> instance.tasks.add(() -> instance.replyReceived(r));
        IResourceManager manager = instance.mc.getResourceManager();
        if (manager instanceof IReloadableResourceManager) ((IReloadableResourceManager) manager)
            .registerReloadListener(m -> { if (instance.initialized) instance.tasks.add(instance::reload); });
    }

    private PortablePlayerClient() {
        settings.validate();
        if (prefs.selected == null) prefs.selected = "";
        if (prefs.positions == null) prefs.positions = new HashMap<>();
        if (prefs.mixes == null) prefs.mixes = new HashMap<>();
        if (prefs.enhanced == null) prefs.enhanced = new HashSet<>();
        if (list.queue == null) list.queue = new ArrayList<>();
        if (list.favorites == null) list.favorites = new HashSet<>();
        list.mode = Math.floorMod(list.mode, 4);
        String[] names = { "open", "toggle", "prev", "next" };
        for (int i = 0; i < keys.length; i++) {
            keys[i] = new KeyBinding("oth.music." + names[i], 0, "oth.music.keys");
            ClientRegistry.registerKeyBinding(keys[i]);
        }
        try {
            MusicPreferences.initialize(dir);
        } catch (IOException e) {
            warn(e.toString());
        }
    }

    public boolean playing(UUID id) {
        return playing && id != null && id.equals(device);
    }

    public void open(ItemStack stack, boolean quick) {
        activate(stack, quick ? TOGGLE : OPEN);
    }

    private void activate(ItemStack stack, int action) {
        UUID id = ItemPortableMusicPlayer.id(stack);
        if (id == null) return;
        if (device != null && !id.equals(device)) stop(false);
        device = id;
        missingTicks = 0;
        if (!initialized) {
            initialized = true;
            capture();
            refresh();
            if (action == OPEN && !prefs.selected.isEmpty()) select(prefs.selected, false);
        }
        if (action == OPEN) PortablePlayerScreen.open(this);
        else if (action == TOGGLE) toggle();
        else step(action == PREVIOUS ? -1 : 1, false);
    }

    private SoundSystem sound() {
        return GameRadioOutput.current(mc.getSoundHandler());
    }

    private byte[] readSound(String domain, String path) throws IOException {
        try (InputStream in = mc.getResourceManager()
            .getResource(new ResourceLocation(domain, path))
            .getInputStream()) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] block = new byte[8192];
            for (int k; (k = in.read(block)) != -1;) {
                if (bytes.size() + k > 524288) throw new IOException("Oversized resource");
                bytes.write(block, 0, k);
            }
            return bytes.toByteArray();
        }
    }

    private void capture() {
        Map<String, byte[]> map = new HashMap<>();
        for (int i = 0; i < 20; i++)
            for (String domain : new String[] { "minecraft", "minecraft_1.21.10", "etfuturum" }) {
                String path = "sounds/note/" + SampleResolver.name(i) + ".ogg";
                try {
                    map.put(domain + ":" + path, readSound(domain, path));
                } catch (IOException | RuntimeException ignored) {
                    map.put(domain + ":" + path, null);
                }
            }
        resources = map;
    }

    private SampleResolver resolver() {
        Map<String, byte[]> snapshot = resources;
        Path assets = null;
        try {
            if (!settings.assets.trim()
                .isEmpty()) assets = Paths.get(settings.assets);
        } catch (InvalidPathException e) {
            warn(e.toString());
        }
        return new SampleResolver(dir.resolve("instruments"), assets, (domain, path) -> {
            String key = domain + ":" + path;
            if (snapshot.containsKey(key)) return snapshot.get(key);
            // Custom paths are discovered on the worker, but resource packs belong to the client thread.
            FutureTask<byte[]> read = new FutureTask<>(() -> snapshot == resources ? readSound(domain, path) : null);
            tasks.add(read);
            try {
                return read.get(2, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread()
                    .interrupt();
                throw new IOException(e);
            } catch (ExecutionException | TimeoutException e) {
                throw new IOException(e);
            } finally {
                read.cancel(false);
            }
        }, downloader);
    }

    void reload() {
        boolean resume = playing || pcm != null || loading && resumeOnLoad;
        stop(false);
        capture();
        refresh();
        if (!prefs.selected.isEmpty()) select(prefs.selected, resume);
    }

    void refresh() {
        final int ticket = ++scan;
        songs.clear();
        SampleResolver resolver = resolver();
        indexer.execute(() -> {
            OTHTechnology.MUSIC.index(config);
            SampleBank available = resolver.resolve(null);
            tasks.add(() -> {
                if (ticket == scan && engine == null) {
                    bank = available;
                    if (message.isEmpty()) fill();
                }
            });
            for (MusicEntry entry : OTHTechnology.MUSIC.entries()
                .values()) {
                if (ticket != scan) return;
                Song song = new Song(entry, available, resolver);
                tasks.add(() -> { if (ticket == scan) songs.put(song.id, song); });
            }
        });
    }

    void authorize(boolean allow) {
        settings.asked = true;
        settings.online = allow;
        consent++;
        downloading = false;
        save();
        if (allow) fill();
    }

    void clearCache() {
        authorize(false);
        network.execute(() -> {
            try {
                downloader.clear();
                tasks.add(this::reload);
            } catch (IOException e) {
                warn(e.toString());
            }
        });
    }

    void fill() {
        if (!settings.online || bank == null
            || downloading
            || bank.missing()
                .isEmpty())
            return;
        if (message.equals("failed")) message = "";
        List<Integer> ids = bank.missing();
        int ticket = consent;
        downloading = true;
        downloaded = 0;
        network.execute(() -> {
            try {
                downloader.fill(ids, () -> consent == ticket, id -> {
                    try {
                        InstrumentSample s = InstrumentSample
                            .decode(downloader.cached(downloader.cachedIndex(), id), id, "26.1");
                        tasks.add(
                            () -> { if (consent == ticket && bank != null && bank.get(id).id != id) bank.put(s); });
                        downloaded++;
                    } catch (IOException e) {
                        warn(e.toString());
                    }
                });
            } catch (Exception e) {
                warn(e.toString());
                tasks.add(() -> { if (consent == ticket) message = "failed"; });
            } finally {
                tasks.add(() -> {
                    if (consent == ticket) {
                        downloading = false;
                        if (downloaded > 0) refresh();
                    }
                });
            }
        });
    }

    void select(String id, boolean start) {
        stop(false);
        int ticket = ++request;
        loading = true;
        pendingSong = id;
        resumeOnLoad = start;
        message = "loading";
        loops = 0;
        SampleResolver resolver = resolver();
        int limit = settings.polyphony;
        MusicPreferences snapshot = new MusicPreferences();
        snapshot.enhanced.addAll(prefs.enhanced);
        io.execute(() -> {
            try {
                MusicEntry entry = OTHTechnology.MUSIC.entries()
                    .get(id);
                if (entry == null) throw new IOException("Missing score");
                String[] hash = { "" };
                MusicScore s = entry.loadForPlayback(PortablePlayerClient::warn, h -> hash[0] = h, warning -> {});
                SampleBank samples = resolver.resolve(s);
                boolean mode = snapshot.enabled(s.nbsSha256, hash[0]);
                MusicEngine loaded = new MusicEngine(s, samples, mode, limit);
                tasks.add(() -> {
                    if (ticket != request) return;
                    score = s;
                    side = hash[0];
                    bank = samples;
                    enhanced = mode;
                    engine = loaded;
                    loading = false;
                    message = "";
                    prefs.selected = id;
                    prefs.apply(s.nbsSha256, loaded.mixer);
                    Long saved = prefs.positions.get(s.nbsSha256);
                    position = saved == null ? 0 : Math.max(0, saved);
                    if (position >= loaded.schedule.length) position = 0;
                    if (resumeOnLoad) start();
                    fill();
                });
            } catch (Exception e) {
                warn(e.toString());
                tasks.add(() -> {
                    if (ticket == request) {
                        loading = false;
                        score = null;
                        engine = null;
                        enhanced = false;
                        position = 0;
                        message = "broken";
                    }
                });
            }
        });
    }

    void save() {
        if (score != null) {
            prefs.positions.put(score.nbsSha256, position);
            prefs.mixes.put(score.nbsSha256, engine.mixer.channels);
        }
        try {
            MusicPreferences.save(dir.resolve("settings.json"), settings);
            MusicPreferences.save(dir.resolve("preferences.json"), prefs);
            MusicPreferences.save(dir.resolve("playlists.json"), list);
        } catch (Exception e) {
            warn(e.toString());
        }
    }

    void toggle() {
        if (loading && !resumeOnLoad) {
            resumeOnLoad = true;
            return;
        }
        if (pcm != null || loading) {
            stop(false);
            return;
        }
        if (engine != null) start();
        else {
            String id = prefs.selected;
            if (!OTHTechnology.MUSIC.entries()
                .containsKey(id))
                id = list.next(
                    OTHTechnology.MUSIC.entries()
                        .keySet(),
                    "",
                    1,
                    false);
            if (id != null) select(id, true);
            else message = "empty";
        }
    }

    void step(int direction, boolean automatic) {
        if (automatic && score != null
            && score.timeline.loop
            && (score.timeline.maxLoops == 0 || loops < score.timeline.maxLoops)) {
            loops++;
            seek(MusicScheduler.frame(score.timeline.timeUs(score.timeline.loopStart)));
            return;
        }
        Set<String> valid = new LinkedHashSet<>(
            OTHTechnology.MUSIC.entries()
                .keySet());
        for (Song song : songs.values()) if (song.broken) valid.remove(song.id);
        String id = list.next(valid, loading ? pendingSong : prefs.selected, direction, automatic);
        if (automatic || id == null) stop(automatic);
        if (id != null) select(id, true);
    }

    private void start() {
        if (device == null || sound() == null || engine == null || engine.schedule.length == 0) {
            message = "failed";
            return;
        }
        if (position >= engine.schedule.length) position = 0;
        closePreview();
        token++;
        requested = granted = playing = paused = false;
        age = beat = 0;
        fade = 1;
        message = "loading";
        pcm = new MusicPcmOutput(sound(), engine, position, audio);
    }

    void seek(long target) {
        boolean resume = pcm != null;
        stop(false);
        position = Math.max(0, Math.min(target, engine.schedule.length - 1));
        if (resume) start();
    }

    void mode() {
        if (score == null || score.oth == null) return;
        Runnable change = () -> {
            String key = score.nbsSha256 + ":" + side;
            if (enhanced) prefs.enhanced.remove(key);
            else prefs.enhanced.add(key);
            select(prefs.selected, pcm != null);
        };
        if (playing) afterFade = change;
        else change.run();
    }

    void stop(boolean reset) {
        request++;
        loading = false;
        message = "";
        afterFade = null;
        if (requested && mc.getNetHandler() != null) send(device, token, STOP);
        if (pcm != null) {
            position = pcm.position();
            pcm.close(sound());
            pcm = null;
        }
        playing = requested = granted = false;
        if (reset) {
            position = 0;
            loops = 0;
        }
        save();
    }

    void preview(int id) {
        if (bank == null || sound() == null) return;
        closePreview();
        MusicScore note = new MusicScore(
            new MusicMetadata("", "", "", "", false, 1, 4, 0, 0, 0, 0, 0, ""),
            new TempoMap(1000, 12, false, 0, 0),
            Collections.singletonList(new MusicLayer(0, "", false, 100, 100)),
            Collections.emptyList(),
            Collections.singletonList(new NoteEvent(0, 0, id, 45, 90, 100, 0)),
            null,
            null);
        preview = new MusicPcmOutput(sound(), new MusicEngine(note, bank, false, 32), 0, audition);
    }

    private void closePreview() {
        if (preview != null) {
            preview.close(sound());
            preview = null;
        }
    }

    private void replyReceived(Reply r) {
        if (!requested || r.token != token || !r.device.equals(device)) return;
        if (r.op == ALLOW) {
            granted = true;
            age = 0;
            return;
        }
        stop(false);
        message = r.op == EMPTY ? "power" : "removed";
        if (mc.thePlayer != null) mc.thePlayer.addChatMessage(new ChatComponentTranslation("oth.music." + message));
    }

    @SubscribeEvent
    public void disconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent e) {
        disconnected = true;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        try {
            for (int i = 0; i < 24; i++) {
                Runnable r = tasks.poll();
                if (r == null) break;
                r.run();
            }
            if (disconnected || mc.thePlayer == null && mc.theWorld == null) {
                if (device != null) {
                    requested = false;
                    stop(false);
                    closePreview();
                    device = null;
                }
                if (initialized) {
                    scan++;
                    initialized = false;
                    engine = null;
                    score = null;
                    bank = null;
                    resources = Collections.emptyMap();
                    songs.clear();
                }
                disconnected = false;
                return;
            }
            if (mc.thePlayer == null) return;
            PortablePlayerInventory inventory = device == null ? null : new PortablePlayerInventory(mc.thePlayer);
            ItemStack stack = inventory == null ? null : inventory.find(device);
            // Baubles and vanilla slots arrive in separate packets. Keep the same UUID until both settle.
            missingTicks = device != null && stack == null ? missingTicks + 1 : 0;
            if (mc.currentScreen == null) for (int i = 0; i < keys.length; i++) if (keys[i].isPressed()) {
                if (missingTicks > 0) continue;
                if (inventory == null) inventory = new PortablePlayerInventory(mc.thePlayer);
                if (stack == null) stack = inventory.find(null);
                if (stack != null) activate(stack, i);
            }
            if (device == null) return;
            if (missingTicks > SLOT_SYNC_TICKS || mc.thePlayer.isDead || mc.thePlayer.getHealth() <= 0) {
                stop(false);
                closePreview();
                device = null;
                PortablePlayerScreen.closeIfOpen();
                return;
            }
            if (stack != null) charge = (int) ElectricItem.manager.getCharge(stack);
            float gain = settings.volume * mc.gameSettings.getSoundLevel(SoundCategory.RECORDS);
            if (preview != null && (!preview.output.belongsTo(sound()) || preview.error != null || preview.tick(gain)))
                closePreview();
            if (pcm == null) return;
            if (!pcm.output.belongsTo(sound()) || pcm.error != null) {
                if (pcm.error != null) warn(pcm.error.toString());
                stop(false);
                message = "failed";
                return;
            }
            if (mc.isGamePaused() != paused) {
                paused = mc.isGamePaused();
                pcm.output.paused(paused);
            }
            if (paused) return;
            if (!requested && pcm.ready()) {
                send(device, token, START);
                requested = true;
            }
            if (requested && ++age > 80) {
                stop(false);
                message = "failed";
                return;
            }
            if (!granted) return;
            if (afterFade != null) {
                fade -= .5;
                if (fade <= 0) {
                    afterFade.run();
                    return;
                }
            }
            if (pcm.tick((float) (gain * fade))) {
                step(1, true);
                return;
            }
            position = pcm.position();
            if (!playing && pcm.started) {
                playing = true;
                message = "";
            }
            if (playing && beat++ % 20 == 0) send(device, token, BEAT);
        } catch (Exception ex) {
            warn(ex.toString());
            stop(false);
            closePreview();
            message = "failed";
        } finally {
            BackgroundMusicDucker.update(mc, playing && !paused, settings.duck);
        }
    }
}
