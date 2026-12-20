package com.newmaa.othtech.api.music;

import java.util.Objects;

/** Background slot. Only the client main thread has a player, including in an integrated game. */
public final class OTHMusic {

    public interface Player {

        MusicHandle play(MusicRequest request);

        void stopBackground(int fadeMs);

        boolean isPlaying(OTHScoreResource resource);
    }

    private static final ThreadLocal<Player> CLIENT = new ThreadLocal<>();
    private static final MusicHandle SILENT = new MusicHandle() {};

    private OTHMusic() {}

    public static void installClient(Player player) {
        if (CLIENT.get() != null) throw new IllegalStateException("Music player already installed");
        CLIENT.set(Objects.requireNonNull(player));
    }

    public static MusicHandle playBackground(OTHScoreResource resource) {
        return play(
            MusicRequest.builder(resource)
                .build());
    }

    public static MusicHandle play(MusicRequest request) {
        Player player = CLIENT.get();
        return player == null ? SILENT : player.play(request);
    }

    public static void stopBackground(int fadeMs) {
        Player player = CLIENT.get();
        if (player != null) player.stopBackground(fadeMs);
    }

    public static boolean isPlaying(OTHScoreResource resource) {
        Player player = CLIENT.get();
        return player != null && player.isPlaying(resource);
    }
}
