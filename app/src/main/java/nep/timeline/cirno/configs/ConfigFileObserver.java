package nep.timeline.cirno.configs;

import android.os.FileObserver;
import android.os.Handler;

import java.io.File;

import nep.timeline.cirno.GlobalVars;
import nep.timeline.cirno.threads.Handlers;

public class ConfigFileObserver extends FileObserver {
    public ConfigFileObserver() {
        super(new File(GlobalVars.CONFIG_DIR), DELETE | DELETE_SELF | MODIFY | CLOSE_WRITE | MOVED_TO | MOVE_SELF);
        reInit();
        ConfigManager.readConfig();
    }

    @Override
    public void onEvent(int event, String path) {
        Handler handler = Handlers.config;
        handler.removeCallbacksAndMessages(null);
        switch (event & ALL_EVENTS) {
            case DELETE:
            case DELETE_SELF: {
                handler.postDelayed(() -> {
                    reInit();
                    ConfigManager.readConfig();
                }, 1000);
                break;
            }
            case MODIFY:
            case CLOSE_WRITE:
            case MOVED_TO:
            case MOVE_SELF: {
                handler.postDelayed(ConfigManager::readConfig, 1000);
                break;
            }
        }
    }

    public void reInit() {
        File configDir = new File(GlobalVars.CONFIG_DIR);
        if (!configDir.exists())
            configDir.mkdirs();
        File logDir = new File(GlobalVars.LOG_DIR);
        if (!logDir.exists())
            logDir.mkdirs();
    }
}
