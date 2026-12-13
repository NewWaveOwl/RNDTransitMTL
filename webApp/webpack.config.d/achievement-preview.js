const { DefinePlugin: AchievementPreviewFlag } = require("webpack");
config.plugins.push(new AchievementPreviewFlag({
    RND_ACHIEVEMENT_DEBUG: JSON.stringify(config.mode === "development"),
}));
