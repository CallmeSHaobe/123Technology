package com.newmaa.othtech.client;

/** One attempt per client, and only for the actual shader pipeline built before world loading. */
final class StartupShaderReload {

    private final Class<?> iris;
    private final Class<?> shaderPipeline;
    private Object startup;
    private Object renderedWorld;

    // Angelica is optional. Do not link it or ask Iris to create a manager when shaders are disabled.
    StartupShaderReload(Class<?> iris, Class<?> shaderPipeline) throws ReflectiveOperationException {
        this.iris = iris;
        this.shaderPipeline = shaderPipeline;
        Object pipeline = currentPipeline();
        if (shaderPipeline.isInstance(pipeline)) startup = pipeline;
    }

    private Object currentPipeline() throws ReflectiveOperationException {
        Object manager = iris.getMethod("getPipelineManagerNullable")
            .invoke(null);
        return manager == null ? null
            : manager.getClass()
                .getMethod("getPipelineNullable")
                .invoke(manager);
    }

    boolean pending() {
        return startup != null;
    }

    void rendered(Object world) {
        if (pending()) renderedWorld = world;
    }

    /** Never destroy a pipeline from inside a render pass. Consume the request before entering Iris. */
    boolean onTick(Object readyWorld) throws ReflectiveOperationException {
        if (!pending() || renderedWorld == null) return false;
        Object world = renderedWorld;
        renderedWorld = null;
        if (world != readyWorld) return false;

        Object original = startup;
        startup = null;
        // Manual reload, shader toggle or a dimension change already replaced the startup pipeline.
        if (currentPipeline() != original) return false;
        iris.getMethod("reload")
            .invoke(null);
        Object replacement = currentPipeline();
        if (replacement == original || !shaderPipeline.isInstance(replacement)) {
            throw new IllegalStateException("Iris did not produce a replacement shader pipeline");
        }
        return true;
    }
}
