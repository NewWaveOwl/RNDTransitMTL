if (config.mode === "production") {
    // Kotlin already removes dead code in its production executable.
    // Avoid a second whole-bundle optimization pass over Compose and MapLibre.
    config.optimization = { ...config.optimization, minimize: false };
    config.devtool = false;
    config.plugins = config.plugins.filter(plugin => plugin.constructor.name !== "SourceMapDevToolPlugin");
    config.module.rules = config.module.rules.filter(rule => !rule.use?.includes("source-map-loader"));
}
