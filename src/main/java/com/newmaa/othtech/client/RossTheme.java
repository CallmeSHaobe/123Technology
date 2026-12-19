package com.newmaa.othtech.client;

import java.net.URL;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.sound.PlaySoundEvent17;

import com.newmaa.othtech.client.radio.GameRadioOutput;
import com.newmaa.othtech.common.dimensions.dogma.WorldProviderCentralDogma;
import com.newmaa.othtech.common.dimensions.geofront.WorldProviderGeoFront;
import com.newmaa.othtech.common.dimensions.ross123b.WorldProviderRoss123b;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import paulscode.sound.SoundSystem;
import paulscode.sound.SoundSystemConfig;

/** One client-side Vorbis stream across all three Ross worlds. */
public final class RossTheme {

    private static final String SOURCE = "oth-ross123b-theme";
    private static final String FILE = "komm_susser_tod.ogg";
    private static final URL TRACK = RossTheme.class.getResource("/assets/123technology/sounds/music/" + FILE);
    private static final ResourceLocation SPACE_MUSIC = new ResourceLocation(
        "galacticraftcore",
        "galacticraft.musicSpace");

    private SoundSystem owner;
    private float volume;
    private boolean paused;

    private static boolean active(World world) {
        return TRACK != null && world != null
            && (world.provider instanceof WorldProviderRoss123b || world.provider instanceof WorldProviderGeoFront
                || world.provider instanceof WorldProviderCentralDogma);
    }

    @SubscribeEvent
    public void onSound(PlaySoundEvent17 event) {
        if (event.category != SoundCategory.MUSIC || !active(Minecraft.getMinecraft().theWorld)) return;
        // Galacticraft substitutes its own playlist for the vanilla music ticker on planets.
        ResourceLocation id = event.sound.getPositionedSoundLocation();
        if (SPACE_MUSIC.equals(id)
            || ("minecraft".equals(id.getResourceDomain()) && event.name.startsWith("music.game"))) {
            event.result = null;
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        boolean here = active(mc.theWorld);
        if (!here && owner == null) return;
        SoundSystem engine = GameRadioOutput.current(mc.getSoundHandler());
        // A resource reload disposes the old engine, including its sources.
        if (owner != engine) owner = null;
        if (engine == null) return;
        float gain = mc.gameSettings.getSoundLevel(SoundCategory.MUSIC)
            * com.newmaa.othtech.client.music.output.BackgroundMusicDucker.gain();
        if (!here || gain <= 0 || mc.gameSettings.getSoundLevel(SoundCategory.MASTER) <= 0) {
            if (owner != null) {
                owner.stop(SOURCE);
                owner.removeSource(SOURCE);
                owner = null;
            }
            return;
        }
        if (owner == null) {
            if (mc.isGamePaused()) return;
            // SoundHandler clears its ISounds on each respawn. Own only this source directly so the
            // two passage transfers preserve the decoder position without retaining old world sounds.
            owner = engine;
            volume = gain;
            paused = false;
            owner.newStreamingSource(false, SOURCE, TRACK, FILE, true, 0, 0, 0, SoundSystemConfig.ATTENUATION_NONE, 0);
            owner.setVolume(SOURCE, gain);
            owner.play(SOURCE);
            return;
        }
        if (volume != gain) {
            volume = gain;
            owner.setVolume(SOURCE, gain);
        }
        if (paused != mc.isGamePaused()) {
            paused = mc.isGamePaused();
            if (paused) owner.pause(SOURCE);
            else owner.play(SOURCE);
        }
    }
}
