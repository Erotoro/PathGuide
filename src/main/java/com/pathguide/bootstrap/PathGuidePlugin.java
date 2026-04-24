package com.pathguide.bootstrap;

import org.bukkit.plugin.java.JavaPlugin;

public final class PathGuidePlugin extends JavaPlugin {

    private PathGuideApplication application;

    @Override
    public void onEnable() {
        PathGuideApplication bootstrapped = PathGuideApplication.bootstrap(this);
        bootstrapped.bindCommands(this);
        bootstrapped.registerListeners(this);
        application = bootstrapped;
    }

    @Override
    public void onDisable() {
        if (application != null) {
            application.close();
            application = null;
        }
    }

    public boolean reloadApplication() {
        reloadConfig();
        PathGuideApplication oldApp = application;
        PathGuideApplication newApp = null;

        try {
            newApp = PathGuideApplication.bootstrap(this);
            newApp.bindCommands(this);
            if (oldApp != null) {
                oldApp.unregisterListeners();
            }
            newApp.registerListeners(this);

            application = newApp;
            if (oldApp != null) {
                oldApp.close();
            }
            return true;
        } catch (Exception e) {
            if (newApp != null) {
                try {
                    newApp.close();
                } catch (Exception ignored) {
                    // Suppressed during rollback to preserve the previous running app.
                }
            }

            if (oldApp != null) {
                try {
                    oldApp.bindCommands(this);
                    oldApp.registerListeners(this);
                } catch (Exception restoreException) {
                    getLogger().severe("Failed to restore previous command/listener bindings after reload error.");
                    getLogger().severe(restoreException.getMessage());
                }
            }

            getLogger().severe("Reload failed: " + e.getMessage());
            getLogger().severe("Plugin continues running with previous configuration.");
            return false;
        }
    }
}
