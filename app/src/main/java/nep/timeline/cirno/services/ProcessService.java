package nep.timeline.cirno.services;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import de.robv.android.xposed.XposedHelpers;
import nep.timeline.cirno.entity.AppRecord;
import nep.timeline.cirno.threads.FreezerHandler;
import nep.timeline.cirno.utils.FrozenRW;
import nep.timeline.cirno.virtuals.ProcessRecord;

public class ProcessService {
    private static final Map<String, Map<Integer, ProcessRecord>> PROCESS_NAME_MAP = new ConcurrentHashMap<>();
    private static final Object lock = new Object();

    public static void addProcessRecord(Object record) {
        if (record == null)
            return;
        ProcessRecord processRecord = new ProcessRecord(record);
        AppRecord appRecord = processRecord.getAppRecord();
        if (appRecord == null || processRecord.getProcessName() == null)
            return;

        synchronized (lock) {
            ProcessRecord old = PROCESS_NAME_MAP
                    .computeIfAbsent(processRecord.getProcessName(), k -> new ConcurrentHashMap<>())
                    .put(processRecord.getRunningUid(), processRecord);
            if (old != null && old != processRecord) {
                appRecord.getProcessRecords().remove(old);
            }
            appRecord.getProcessRecords().remove(processRecord);
            appRecord.getProcessRecords().add(processRecord);
        }

        FreezerHandler.sendFreezeMessage(appRecord, 3000);
    }

    public static void removeProcessRecord(ProcessRecord processRecord) {
        if (processRecord == null)
            return;
        removeProcessRecord(processRecord.getProcessName(), processRecord.getRunningUid());
    }

    public static void removeProcessRecord(String name, int uid) {
        if (name == null)
            return;
        synchronized (lock) {
            Map<Integer, ProcessRecord> map = PROCESS_NAME_MAP.get(name);
            if (map != null) {
                ProcessRecord processRecord = map.remove(uid);
                if (map.isEmpty()) {
                    PROCESS_NAME_MAP.remove(name);
                }
                if (processRecord == null)
                    return;
                if (processRecord.isFrozen()) {
                    FrozenRW.thaw(processRecord.getRunningUid(), processRecord.getPid());
                    processRecord.setFrozen(false);
                }
                AppRecord appRecord = processRecord.getAppRecord();
                if (appRecord == null)
                    return;
                appRecord.getProcessRecords().remove(processRecord);
                if (appRecord.getProcessRecords().isEmpty())
                    appRecord.reset();
            }
        }
    }

    public static ProcessRecord getProcessRecord(Object record) {
        if (record == null)
            return null;
        ProcessRecord processRecord = new ProcessRecord(record);
        return getProcessRecord(processRecord.getProcessName(), processRecord.getRunningUid());
    }

    public static ProcessRecord getProcessRecord(String processName, int uid) {
        if (processName == null || processName.isEmpty())
            return null;
        Map<Integer, ProcessRecord> map = PROCESS_NAME_MAP.get(processName);
        if (map == null)
            return null;
        return map.get(uid);
    }

    public static ProcessRecord getProcessRecordByPid(int pid) {
        Object mPidsSelfLocked = ActivityManagerService.getPidsSelfLocked();
        if (mPidsSelfLocked == null)
            return null;
        synchronized (mPidsSelfLocked) {
            return getProcessRecord(XposedHelpers.callMethod(mPidsSelfLocked, "get", pid));
        }
    }
}
