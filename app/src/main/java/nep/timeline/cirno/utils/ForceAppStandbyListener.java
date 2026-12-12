package nep.timeline.cirno.utils;

import de.robv.android.xposed.XposedHelpers;
import lombok.Setter;
import nep.timeline.cirno.entity.AppRecord;
import nep.timeline.cirno.log.Log;

public class ForceAppStandbyListener {
    @Setter
    private static volatile Object instance;

    public static void removeAlarmsForUid(AppRecord appRecord) {
        Object listener = instance;
        if (listener == null || appRecord == null)
            return;

        try {
            XposedHelpers.callMethod(listener, "removeAlarmsForUid", appRecord.getUid());
            Log.d(appRecord.getPackageNameWithUser() + " 移除Alarms");
        } catch (Throwable t) {
            Log.e("移除Alarms失败", t);
        }
    }
}
