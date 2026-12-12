package nep.timeline.cirno.configs;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonIOException;
import com.google.gson.JsonSyntaxException;
import com.topjohnwu.superuser.io.SuFile;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;

import nep.timeline.cirno.GlobalVars;
import nep.timeline.cirno.configs.settings.ApplicationSettings;
import nep.timeline.cirno.configs.settings.GlobalSettings;
import nep.timeline.cirno.log.Log;
import nep.timeline.cirno.utils.RWUtils;

public class ConfigManagerJson {
    private final Gson gson = new GsonBuilder().setPrettyPrinting().serializeNulls().create();
    private final String globalSettingsName = "GlobalSettings.json";
    private final String applicationSettingsName = "ApplicationSettings.json";

    private void normalizeSettings() {
        if (GlobalVars.globalSettings == null) {
            GlobalVars.globalSettings = new GlobalSettings();
        }
        if (GlobalVars.applicationSettings == null) {
            GlobalVars.applicationSettings = new ApplicationSettings();
        }
        if (GlobalVars.applicationSettings.whiteApps == null) {
            GlobalVars.applicationSettings.whiteApps = new HashSet<>(Arrays.asList("com.tencent.mm#0", "com.tencent.mm#999"));
        } else {
            GlobalVars.applicationSettings.whiteApps = new HashSet<>(GlobalVars.applicationSettings.whiteApps);
        }
    }

    public void readConfig() {
        boolean needSave = false;
        try {
            File configDir = new File(GlobalVars.CONFIG_DIR);
            if (!configDir.exists()) {
                configDir.mkdirs();
            }
            File globalFile = new File(GlobalVars.CONFIG_DIR, globalSettingsName);
            if (!globalFile.exists()) {
                GlobalVars.globalSettings = new GlobalSettings();
                needSave = true;
            } else {
                String globalData = RWUtils.readConfig(GlobalVars.CONFIG_DIR + "/" + globalSettingsName);
                GlobalVars.globalSettings = gson.fromJson(globalData, GlobalSettings.class);
                if (GlobalVars.globalSettings == null) {
                    GlobalVars.globalSettings = new GlobalSettings();
                    needSave = true;
                }
            }
            File applicationFile = new File(GlobalVars.CONFIG_DIR, applicationSettingsName);
            if (!applicationFile.exists()) {
                GlobalVars.applicationSettings = new ApplicationSettings();
                needSave = true;
            } else {
                String applicationData = RWUtils.readConfig(GlobalVars.CONFIG_DIR + "/" + applicationSettingsName);
                GlobalVars.applicationSettings = gson.fromJson(applicationData, ApplicationSettings.class);
                if (GlobalVars.applicationSettings == null) {
                    GlobalVars.applicationSettings = new ApplicationSettings();
                    needSave = true;
                }
            }
        } catch (JsonSyntaxException | JsonIOException e) {
            GlobalVars.globalSettings = new GlobalSettings();
            GlobalVars.applicationSettings = new ApplicationSettings();
            needSave = true;
        }
        normalizeSettings();
        if (needSave) {
            saveConfig();
        }
    }

    public void saveConfig() {
        try {
            normalizeSettings();
            File configDir = new File(GlobalVars.CONFIG_DIR);
            if (!configDir.exists()) {
                configDir.mkdirs();
            }
            String globalConfigStr = gson.toJson(GlobalVars.globalSettings);
            RWUtils.writeStringToFile(new File(GlobalVars.CONFIG_DIR, globalSettingsName), globalConfigStr);
            String applicationConfigStr = gson.toJson(GlobalVars.applicationSettings);
            RWUtils.writeStringToFile(new File(GlobalVars.CONFIG_DIR, applicationSettingsName), applicationConfigStr);
        } catch (IOException e) {
            Log.e("Save Config", e);
        }
    }

    public boolean readConfigSU() {
        boolean read = true;
        try {
            SuFile configDir = new SuFile(GlobalVars.CONFIG_DIR);
            if (!configDir.exists()) {
                configDir.mkdirs();
            }
            SuFile globalFile = new SuFile(GlobalVars.CONFIG_DIR, globalSettingsName);
            if (!globalFile.exists()) {
                GlobalVars.globalSettings = new GlobalSettings();
                read = false;
            } else {
                String globalData = RWUtils.readConfig(globalFile);
                if (globalData == null || globalData.trim().isEmpty()) {
                    GlobalVars.globalSettings = new GlobalSettings();
                    read = false;
                } else {
                    GlobalVars.globalSettings = gson.fromJson(globalData, GlobalSettings.class);
                    if (GlobalVars.globalSettings == null) {
                        GlobalVars.globalSettings = new GlobalSettings();
                        read = false;
                    }
                }
            }
            SuFile applicationFile = new SuFile(GlobalVars.CONFIG_DIR, applicationSettingsName);
            if (!applicationFile.exists()) {
                GlobalVars.applicationSettings = new ApplicationSettings();
                read = false;
            } else {
                String applicationData = RWUtils.readConfig(applicationFile);
                if (applicationData == null || applicationData.trim().isEmpty()) {
                    GlobalVars.applicationSettings = new ApplicationSettings();
                    read = false;
                } else {
                    GlobalVars.applicationSettings = gson.fromJson(applicationData, ApplicationSettings.class);
                    if (GlobalVars.applicationSettings == null) {
                        GlobalVars.applicationSettings = new ApplicationSettings();
                        read = false;
                    }
                }
            }
        } catch (JsonSyntaxException | JsonIOException e) {
            GlobalVars.globalSettings = new GlobalSettings();
            GlobalVars.applicationSettings = new ApplicationSettings();
            normalizeSettings();
            return false;
        }
        normalizeSettings();
        if (!read) {
            saveConfigSU();
            read = new SuFile(GlobalVars.CONFIG_DIR, applicationSettingsName).exists();
        }
        return read;
    }

    public boolean saveConfigSU() {
        try {
            normalizeSettings();
            SuFile configDir = new SuFile(GlobalVars.CONFIG_DIR);
            if (!configDir.exists()) {
                configDir.mkdirs();
            }
            String globalConfigStr = gson.toJson(GlobalVars.globalSettings);
            RWUtils.writeStringToFileSU(new SuFile(GlobalVars.CONFIG_DIR, globalSettingsName), globalConfigStr, false);
            String applicationConfigStr = gson.toJson(GlobalVars.applicationSettings);
            RWUtils.writeStringToFileSU(new SuFile(GlobalVars.CONFIG_DIR, applicationSettingsName), applicationConfigStr, false);
            return true;
        } catch (IOException e) {
            Log.e("Save Config", e);
            return false;
        }
    }
}
