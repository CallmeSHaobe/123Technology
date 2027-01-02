package com.newmaa.othtech.recipe.hyperology;

import static gtnhlanth.common.beamline.Particle.*;

import com.newmaa.othtech.common.machine.machineclass.hyperology.HyperologyLedger;
import com.newmaa.othtech.common.machine.machineclass.hyperology.ProbabilityInterference;

import gregtech.api.enums.GTValues;
import gtnhlanth.common.beamline.BeamInformation;
import gtnhlanth.common.beamline.Particle;

/** Stable recipe names are persisted for both the next order and the committed batch. */
public enum HyperologyCollision {

    PLASMA(510, 51000, 4, true, null, 1000),
    LAMBDA_BEAM(51, 5100, 1, false, LAMBDA, 1000),
    MUON_BEAM(51, 5100, 1, false, MUON, 300),
    TAU_BEAM(51, 5100, 1, false, TAU, 1800),
    NEUTRINOS(51, 5100, 1, false, MUONNEUTRINO, 900),
    FLAVOURS(51, 5100, 1, false, ELECTRONNEUTRINO, 50, TAUNEUTRINO, 30),
    ETA_BEAM(255, 25500, 2, false, ETA, 2000),
    CHARM(255, 25500, 2, false, JPSI, 2000),
    BOTTOM(255, 25500, 2, false, UPSILON, 400),
    STRANGE(255, 25500, 2, false, OMEGA, 750),
    LHCB(255, 25500, 2, false, UPSILON, 750, OMEGA, 750),
    MESONS(255, 25500, 2, false, ETA, 1000, JPSI, 1000),
    HIGGS_BEAM(510, 51000, 4, true, HIGGS, 50),
    GRAVITY(510, 51000, 4, true, GRAVITON, 50),
    BOSONS(510, 51000, 4, true, GRAVITON, 50, HIGGS, 5),
    RANDOMNESS_UMV(510, 51000, 12, 128),
    RANDOMNESS_UXV(5100, 510000, 13, 2048);

    public static final HyperologyCollision[] ALL = values();
    public static final int TICKS = 20, FOCUS = 100;
    public static final int LOG_EXPERIMENTS = Math.toIntExact(ProbabilityInterference.OBSERVATION / RANDOMNESS_UXV.rp);
    public final int gev, rate, tier, amps, bs, bn, amount, secondAmount, trials;
    public final long eu, rp;
    public final Particle first, second;

    HyperologyCollision(int gev, int rate, int amps, boolean dual, Particle first, int amount) {
        this(gev, rate, amps, dual, first, amount, null, 0);
    }

    HyperologyCollision(int gev, int rate, int amps, boolean dual, Particle first, int amount, Particle second,
        int secondAmount) {
        this(gev, rate, 12, amps, dual, first, amount, second, secondAmount, 0);
    }

    HyperologyCollision(int gev, int rate, int tier, int trials) {
        this(gev, rate, tier, 4, true, null, 0, null, 0, trials);
    }

    HyperologyCollision(int gev, int rate, int tier, int amps, boolean dual, Particle first, int amount,
        Particle second, int secondAmount, int trials) {
        this.gev = gev;
        this.rate = rate;
        this.tier = tier;
        this.amps = amps;
        this.bs = HyperologyLedger.field(tier);
        this.bn = dual ? bs : 0;
        this.eu = GTValues.VP[tier] * amps * TICKS;
        this.trials = trials;
        // Either outcome of an unbiased two-state observation leaves the same unused probability.
        this.rp = trials * (ProbabilityInterference.PARTICLES / 2);
        this.first = first;
        this.amount = amount;
        this.second = second;
        this.secondAmount = secondAmount;
    }

    public boolean accepts(BeamInformation packet) {
        return packet != null && packet.getParticle() == PROTON
            && packet.getRate() >= rate
            && Float.isFinite(packet.getEnergy())
            && packet.getEnergy() >= gev * 1000000f
            && packet.getFocus() == FOCUS;
    }

    public static HyperologyCollision saved(String id) {
        for (var mode : ALL) if (mode.name()
            .equals(id)) return mode;
        return null;
    }
}
