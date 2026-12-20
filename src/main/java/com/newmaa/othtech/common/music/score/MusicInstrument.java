package com.newmaa.othtech.common.music.score;

public final class MusicInstrument {

    public final String name, sound;
    public final int key;
    public final boolean pressKey;

    public MusicInstrument(String name, String sound, int key, boolean pressKey) {
        this.name = name;
        this.sound = sound;
        this.key = key;
        this.pressKey = pressKey;
    }

    public boolean isTempoChanger() {
        return "Tempo Changer".equals(name) && sound.isEmpty();
    }
}
