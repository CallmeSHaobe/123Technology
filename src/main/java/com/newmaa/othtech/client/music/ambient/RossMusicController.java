package com.newmaa.othtech.client.music.ambient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.sound.PlaySoundEvent17;

import com.newmaa.othtech.api.music.MusicHandle;
import com.newmaa.othtech.api.music.MusicState;
import com.newmaa.othtech.api.music.OTHMusic;
import com.newmaa.othtech.common.dimensions.dogma.WorldProviderCentralDogma;
import com.newmaa.othtech.common.dimensions.geofront.WorldProviderGeoFront;
import com.newmaa.othtech.common.dimensions.ross123b.WorldProviderRoss123b;
import com.newmaa.othtech.common.music.registry.OTHScores;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;

/** The three Ross worlds form one music region, independent of World object identity. */
public final class RossMusicController {

    private static final ResourceLocation SPACE = new ResourceLocation("galacticraftcore", "galacticraft.musicSpace");
    private final Minecraft mc = Minecraft.getMinecraft();
    private volatile boolean disconnected, reload;
    private MusicHandle theme;
    private ISound previous;
    private int absent;

    public RossMusicController() {
        if (mc.getResourceManager() instanceof IReloadableResourceManager) {
            ((IReloadableResourceManager) mc.getResourceManager()).registerReloadListener(m -> reload = true);
        }
    }

    private static boolean inside(World world) {
        return world != null
            && (world.provider instanceof WorldProviderRoss123b || world.provider instanceof WorldProviderGeoFront
                || world.provider instanceof WorldProviderCentralDogma);
    }

    @SubscribeEvent
    public void onSound(PlaySoundEvent17 event) {
        if (event.category != SoundCategory.MUSIC || event.result == null) return;
        ResourceLocation id = event.result.getPositionedSoundLocation();
        if (!SPACE.equals(id) && !("minecraft".equals(id.getResourceDomain()) && id.getResourcePath()
            .startsWith("music.game"))) return;
        if (inside(mc.theWorld) && OTHMusic.isPlaying(OTHScores.ROSS_THEME)) event.result = null;
        else previous = event.result;
    }

    @SubscribeEvent
    public void disconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        disconnected = true;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (disconnected) {
            disconnected = false;
            previous = null;
            theme = null;
            return;
        }
        if (mc.theWorld == null && absent < 40) {
            absent++;
            return;
        }
        if (mc.theWorld != null) absent = 0;
        if (!inside(mc.theWorld)) {
            if (theme != null) theme.stop(1500);
            theme = null;
            return;
        }
        // Do not fight an explicit stop/replacement or retry a broken pack every tick.
        if (theme == null || reload && theme.getState() == MusicState.FAILED) {
            theme = OTHMusic.playBackground(OTHScores.ROSS_THEME);
        }
        reload = false;
        if (previous != null && OTHMusic.isPlaying(OTHScores.ROSS_THEME)) {
            mc.getSoundHandler()
                .stopSound(previous);
            previous = null;
        }
    }
}
