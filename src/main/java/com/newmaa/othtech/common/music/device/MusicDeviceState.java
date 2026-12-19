package com.newmaa.othtech.common.music.device;

import java.util.UUID;

public final class MusicDeviceState {

    public final UUID id;
    public final int token;
    public final PortablePlayerPower power = new PortablePlayerPower();

    public MusicDeviceState(UUID id, int token) {
        this.id = id;
        this.token = token;
    }

    public boolean matches(UUID device, int request) {
        return id.equals(device) && token == request;
    }
}
