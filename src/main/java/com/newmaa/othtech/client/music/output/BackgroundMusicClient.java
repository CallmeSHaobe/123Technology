package com.newmaa.othtech.client.music.output;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.resources.IReloadableResourceManager;

import com.newmaa.othtech.api.music.LoopMode;
import com.newmaa.othtech.api.music.MusicRequest;
import com.newmaa.othtech.api.music.OTHMusic;
import com.newmaa.othtech.api.music.OTHScoreResource;
import com.newmaa.othtech.client.music.engine.MusicEngine;
import com.newmaa.othtech.client.music.resource.ClientSamples;
import com.newmaa.othtech.client.music.resource.ScoreResourceManager;
import com.newmaa.othtech.client.music.session.MusicSessionManager;
import com.newmaa.othtech.client.radio.GameRadioOutput;
import com.newmaa.othtech.common.music.registry.ScoreDefinition;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import paulscode.sound.SoundSystem;

public final class BackgroundMusicClient implements MusicSessionManager.Backend {

    private final Minecraft mc = Minecraft.getMinecraft();
    private final MusicSessionManager sessions = new MusicSessionManager(this);
    private final ThreadPoolExecutor loader = workers("load", 1), audio = workers("mix", 2);
    private final ClientSamples samples;
    private ScoreResourceManager resources;
    private SoundSystem sound;
    private volatile boolean reload = true, disconnected;
    private int missingWorld;

    public BackgroundMusicClient(ClientSamples samples) {
        this.samples = samples;
        OTHMusic.installClient(sessions);
        if (mc.getResourceManager() instanceof IReloadableResourceManager) {
            ((IReloadableResourceManager) mc.getResourceManager()).registerReloadListener(m -> reload = true);
        }
    }

    // The old producer can be blocked on a full queue while its replacement prebuffers.
    private static ThreadPoolExecutor workers(String job, int count) {
        ThreadPoolExecutor pool = new ThreadPoolExecutor(
            count,
            count,
            15,
            TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(4),
            work -> {
                Thread thread = new Thread(work, "OTH background " + job);
                thread.setDaemon(true);
                return thread;
            });
        pool.allowCoreThreadTimeOut(true);
        return pool;
    }

    @Override
    public ScoreDefinition definition(MusicRequest request) {
        if (resources == null) resources = new ScoreResourceManager(mc.getResourceManager(), samples);
        return resources.definition(request);
    }

    @Override
    public Future<MusicEngine> load(OTHScoreResource id, ScoreDefinition definition) throws Exception {
        loader.purge();
        return loader.submit(resources.snapshot(id, definition));
    }

    @Override
    public void failed(OTHScoreResource id, Exception error) {
        if (resources != null) resources.warn(id + ": " + error);
    }

    @Override
    public MusicSessionManager.Output open(MusicEngine engine, long from, LoopMode loop, long completed) {
        if (sound == null) return null;
        audio.purge();
        MusicPcmOutput pcm = new MusicPcmOutput(sound, engine, from, audio, loop, completed, false);
        return new MusicSessionManager.Output() {

            private void check() {
                if (pcm.error != null) throw new IllegalStateException("PCM output failed", pcm.error);
            }

            @Override
            public boolean ready() {
                check();
                return pcm.ready() || pcm.endedBeforeStart();
            }

            @Override
            public boolean tick(float gain) {
                check();
                return pcm.tick(gain);
            }

            @Override
            public boolean lost() {
                return pcm.lost();
            }

            @Override
            public void pause(boolean paused) {
                pcm.output.paused(paused);
            }

            @Override
            public long position() {
                return pcm.position();
            }

            @Override
            public long passes() {
                return pcm.passes();
            }

            @Override
            public void close() {
                pcm.close(sound);
            }
        };
    }

    @SubscribeEvent
    public void disconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        disconnected = true;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (mc.theWorld != null) missingWorld = 0;
        else if (missingWorld <= 40) missingWorld++;
        SoundSystem previous = sound;
        sound = GameRadioOutput.current(mc.getSoundHandler());
        if (disconnected || missingWorld > 40) {
            if (disconnected || resources != null) {
                sessions.clear();
                resources = null;
                samples.invalidate();
                disconnected = false;
            }
            return;
        }
        if (reload || previous != null && previous != sound) {
            reload = false;
            resources = null;
            samples.invalidate();
            sessions.reload();
        }
        float gain = mc.gameSettings.getSoundLevel(SoundCategory.MASTER) <= 0 ? 0
            : mc.gameSettings.getSoundLevel(SoundCategory.MUSIC) * BackgroundMusicDucker.gain();
        sessions.tick(mc.isGamePaused(), gain, System.nanoTime() / 1000000L);
    }
}
