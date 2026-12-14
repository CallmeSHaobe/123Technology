package com.newmaa.othtech.client;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;

/** No game, Angelica jar or GL context required. Exercises the same reflective path as the client. */
public final class StartupShaderReloadCheck {

    private static final Object WORLD = new Object();
    private static final Object OTHER = new Object();

    public static void main(String[] args) throws Exception {
        Iris.manager = null;
        check(!capture().pending(), "Created a manager with Iris disabled");
        Iris.manager = new Manager();
        check(!capture().pending(), "Attempted reload before Iris initialized");
        Iris.manager.pipeline = new Object();
        StartupShaderReload disabled = capture();
        Iris.manager.pipeline = new ShaderPipeline();
        disabled.rendered(WORLD);
        check(!disabled.onTick(WORLD) && Iris.calls == 0, "Enabling shaders later is not a cold start");

        StartupShaderReload request = capture();
        check(request.pending() && !request.onTick(WORLD), "Reloaded before first render");
        request.rendered(WORLD);
        check(!request.onTick(null), "Reloaded under a loading screen or after disconnect");
        request.rendered(WORLD);
        check(!request.onTick(OTHER) && !request.onTick(WORLD), "Replayed stale frame");
        request.rendered(WORLD);
        request.rendered(WORLD);
        check(Iris.calls == 0 && request.onTick(WORLD) && Iris.calls == 1, "Did not reload after first frame");
        request.rendered(OTHER);
        check(!request.onTick(OTHER) && !request.pending() && Iris.calls == 1, "Reloaded on rejoin");

        for (Object replacement : new Object[] { new ShaderPipeline(), new Object(), null }) {
            Iris.manager.pipeline = new ShaderPipeline();
            request = capture();
            request.rendered(WORLD);
            Iris.manager.pipeline = replacement;
            check(!request.onTick(WORLD) && !request.pending() && Iris.calls == 1, "Overrode a manual switch");
        }
        Iris.manager.pipeline = new ShaderPipeline();
        Iris.fail = true;
        request = capture();
        request.rendered(WORLD);
        try {
            request.onTick(WORLD);
            throw new AssertionError("Ignored reload failure");
        } catch (InvocationTargetException expected) {
            check(expected.getCause() instanceof IOException, "Wrong exception");
        }
        request.rendered(WORLD);
        check(!request.pending() && !request.onTick(WORLD) && Iris.calls == 2, "Retried failed reload");
        System.out.println("Angelica startup: timing, disabled shaders, manual changes, rejoin and failure verified");
    }

    private static StartupShaderReload capture() throws ReflectiveOperationException {
        return new StartupShaderReload(Iris.class, ShaderPipeline.class);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static final class Iris {

        private static Manager manager;
        private static int calls;
        private static boolean fail;

        public static Manager getPipelineManagerNullable() {
            return manager;
        }

        public static void reload() throws IOException {
            calls++;
            if (fail) throw new IOException("Simulated failure");
            manager.pipeline = new ShaderPipeline();
        }
    }

    public static final class Manager {

        private Object pipeline;

        public Object getPipelineNullable() {
            return pipeline;
        }
    }

    private static final class ShaderPipeline {
    }
}
