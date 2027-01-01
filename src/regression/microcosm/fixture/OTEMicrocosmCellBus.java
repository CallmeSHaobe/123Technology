package com.newmaa.othtech.common.machine.hatch;

import com.newmaa.othtech.common.machine.machineclass.microcosm.MicrocosmManifest;

public final class OTEMicrocosmCellBus {

    private final MicrocosmManifest manifest;
    private String binding = "";

    public OTEMicrocosmCellBus(MicrocosmManifest manifest) { this.manifest = manifest; }
    public MicrocosmManifest inspect() { return manifest; }
    public boolean locked() { return !binding.isEmpty(); }
    public boolean matches(String token) { return locked() && binding.equals(token); }
    public void lock(String token) { binding = token; }

    public void release(String token) {
        if (!matches(token)) throw new AssertionError("Wrong lock");
        binding = "";
    }
}
