package nep.timeline.cirno.services;

import android.content.pm.ApplicationInfo;
import android.os.Process;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import nep.timeline.cirno.entity.AppRecord;
import nep.timeline.cirno.utils.PKGUtils;

public class AppService {
    private static final Map<Integer, Map<String, AppRecord>> APP_RECORD_MAP = new ConcurrentHashMap<>();
    private static final Map<Integer, List<AppRecord>> UID_RECORD_MAP = new ConcurrentHashMap<>();

    public static AppRecord get(String packageName, int userId) {
        if (packageName == null || packageName.equals("android"))
            return null;

        Map<String, AppRecord> appRecords = APP_RECORD_MAP.computeIfAbsent(userId, k -> new ConcurrentHashMap<>());

        AppRecord existing = appRecords.get(packageName);
        if (existing != null)
            return existing;

        ApplicationInfo applicationInfo = ActivityManagerService.getApplicationInfo(packageName, userId);
        if (applicationInfo == null)
            return null;

        AppRecord created = new AppRecord(applicationInfo);
        AppRecord prev = appRecords.putIfAbsent(packageName, created);
        return prev != null ? prev : created;
    }

    public static List<AppRecord> getByUid(int uid) {
        try {
            if (!UID_RECORD_MAP.containsKey(uid))
                putAppToCacheByUid(uid);
            List<AppRecord> records = UID_RECORD_MAP.get(uid);
            if (records == null)
                return new ArrayList<>();
            return records;
        } catch (Throwable ignored) {

        }
        return new ArrayList<>();
    }

    private static synchronized void putAppToCacheByUid(int uid) {
        if (UID_RECORD_MAP.containsKey(uid))
            return;

        if (uid <= Process.SYSTEM_UID) {
            UID_RECORD_MAP.put(uid, new ArrayList<>());
            return;
        }

        if (ActivityManagerService.instance == null) {
            return;
        }

        String[] keys = ActivityManagerService.getPackagesForUid(uid);
        if (keys == null || keys.length == 0) {
            return;
        }

        List<AppRecord> appRecords = new ArrayList<>();
        for (String key : keys) {
            if (key == null || key.isEmpty())
                continue;
            String[] split = key.split(":");
            int userId = PKGUtils.getUserId(uid);
            if (split.length > 1) {
                try {
                    userId = Integer.parseInt(split[1].trim());
                } catch (NumberFormatException ignored) {
                }
            }
            AppRecord record = get(split[0], userId);
            if (record != null)
                appRecords.add(record);
        }

        if (!appRecords.isEmpty()) {
            UID_RECORD_MAP.put(uid, appRecords);
        }
    }
}
