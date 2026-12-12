package nep.timeline.cirno.configs.checkers;

import java.util.Arrays;
import java.util.HashSet;

import nep.timeline.cirno.GlobalVars;
import nep.timeline.cirno.configs.settings.ApplicationSettings;

public class AppConfigs {
    private static void ensureInitialized() {
        if (GlobalVars.applicationSettings == null) {
            GlobalVars.applicationSettings = new ApplicationSettings();
        }
        if (GlobalVars.applicationSettings.whiteApps == null) {
            GlobalVars.applicationSettings.whiteApps = new HashSet<>(Arrays.asList("com.tencent.mm#0", "com.tencent.mm#999"));
        } else if (!(GlobalVars.applicationSettings.whiteApps instanceof HashSet)) {
            GlobalVars.applicationSettings.whiteApps = new HashSet<>(GlobalVars.applicationSettings.whiteApps);
        }
    }

    public static boolean isWhiteApp(String pkg, int userId) {
        if (pkg == null)
            return false;
        ensureInitialized();
        return GlobalVars.applicationSettings.whiteApps.contains(pkg + "#" + userId);
    }

    public static void setWhiteApp(String pkg, int userId, boolean enabled) {
        if (pkg == null)
            return;
        ensureInitialized();
        String key = pkg + "#" + userId;
        if (enabled) {
            GlobalVars.applicationSettings.whiteApps.add(key);
        } else {
            GlobalVars.applicationSettings.whiteApps.remove(key);
        }
    }
}
