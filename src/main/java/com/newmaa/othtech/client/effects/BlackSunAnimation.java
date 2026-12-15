package com.newmaa.othtech.client.effects;

/** Visual clock only. No world, packet or production dependencies. Durations are in client ticks. */
final class BlackSunAnimation {

    private boolean observed;
    private boolean hadMass;
    private int ignition = 100;
    private double previousRadius;
    private double radius;
    private double previousPower;
    private double power;
    private double previousPresence;
    private double presence;

    void tick(boolean enabled, boolean active, double mass) {
        if (mass < 0) return;
        boolean exists = mass > 0;
        boolean running = active && enabled;
        // Only an observed transition can be ignition. Joining, changing dimensions and toggling effects
        // must never re-play the collapse of an existing hole.
        if (!running || !exists) ignition = 100;
        else if (observed && !hadMass) ignition = 0;
        else if (ignition < 100) ignition++;
        observed = true;
        hadMass = exists;
        previousPower = power;
        previousPresence = presence;
        previousRadius = radius;
        if (!enabled) {
            previousPower = power = previousPresence = presence = 0;
            return;
        }
        power = approach(power, running ? 1 : 0, running ? .08 : .1);
        presence = approach(presence, exists || running ? 1 : 0, .08);
        if (exists) {
            double target = 1.5 + 5.5 * Math.max(0, Math.min(1, (15 * Math.cbrt(mass / 1600) - 1) / 14));
            if (previousPresence == 0) previousRadius = radius = target;
            radius = approach(radius, target, .03);
        }
    }

    boolean visible() {
        return presence > 0 || previousPresence > 0;
    }

    boolean reacting() {
        return power > 0 || previousPower > 0;
    }

    double radius(double partial) {
        return previousRadius + (radius - previousRadius) * partial;
    }

    double power(double partial) {
        return previousPower + (power - previousPower) * partial;
    }

    double presence(double partial) {
        return previousPresence + (presence - previousPresence) * partial;
    }

    double ignition(double partial) {
        return Math.min(1, (ignition + partial) * .01);
    }

    static double fade(double distance) {
        return Math.min(1, Math.max(0, (160 - distance) / 32));
    }

    static double ramp(double t, double a, double b) {
        double x = Math.max(0, Math.min(1, (t - a) / (b - a)));
        return x * x * (3 - 2 * x);
    }

    private static double approach(double from, double to, double step) {
        return from < to ? Math.min(to, from + step) : Math.max(to, from - step);
    }
}
