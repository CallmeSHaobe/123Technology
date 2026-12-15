package com.newmaa.othtech.client.effects;

/** Runs in blackSunCheck, without loading Minecraft, a GL context or any client-only classes. */
public final class BlackSunAnimationCheck {

    private BlackSunAnimationCheck() {}

    private static void near(double expected, double actual) {
        if (!(Math.abs(expected - actual) < 1e-6)) throw new AssertionError(expected + " != " + actual);
    }

    public static void run() {
        BlackSunAnimation loaded = new BlackSunAnimation();
        loaded.tick(true, false, -1);
        loaded.tick(true, true, 1600);
        near(1, loaded.ignition(0));
        near(7, loaded.radius(1));
        for (int i = 0; i < 15; i++) loaded.tick(true, false, 1600);
        if (!loaded.visible() || loaded.reacting()) throw new AssertionError("Lost the paused horizon");
        near(1, loaded.presence(1));
        near(0, loaded.power(1));
        loaded.tick(true, true, 1600);
        near(1, loaded.ignition(0));
        loaded.tick(false, true, 1600);
        if (loaded.visible() || loaded.reacting()) throw new AssertionError("Disabled effect still selected");
        loaded.tick(true, true, 1600);
        near(1, loaded.ignition(0));
        for (int i = 0; i < 16; i++) loaded.tick(true, false, 0);
        if (loaded.visible()) throw new AssertionError("Expired horizon still visible");

        BlackSunAnimation ignition = new BlackSunAnimation();
        ignition.tick(true, false, 0);
        double first = 1600 * Math.pow(1 / 15D, 3);
        for (int tick = 0; tick <= 100; tick++) {
            ignition.tick(true, true, first);
            near(tick * .01, ignition.ignition(0));
            near(1.5, ignition.radius(1));
        }
        ignition.tick(true, true, 1600);
        near(1.515, ignition.radius(.5));
        for (int t = 0; t < 200; t++) ignition.tick(true, true, 1600);
        near(7, ignition.radius(1));
        for (int t = 0; t < 200; t++) ignition.tick(true, false, first);
        near(1.5, ignition.radius(1));

        BlackSunAnimation machine = new BlackSunAnimation();
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 200; j++) machine.tick(true, false, 0);
            if (machine.visible()) throw new AssertionError("Still visible after fade");
            machine.tick(true, true, 0);
            near(.04, machine.power(.5));
            if (!machine.visible()) throw new AssertionError("Cannot restart");
            for (int j = 0; j < 20; j++) machine.tick(true, true, 0);
            near(1, machine.power(1));
        }
        near(1, BlackSunAnimation.fade(128));
        near(.5, BlackSunAnimation.fade(144));
        near(0, BlackSunAnimation.fade(160));
        near(0, BlackSunAnimation.fade(500));
        System.out.println("Black Sun animation regression passed");
    }
}
