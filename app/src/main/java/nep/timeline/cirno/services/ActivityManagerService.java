package nep.timeline.cirno.services;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import de.robv.android.xposed.XposedHelpers;
import lombok.Setter;

public class ActivityManagerService {
    @Setter
    public static volatile Object instance;

    public static Context getContext() {
        Object ams = instance;
        if (ams == null)
            return null;
        return (Context) XposedHelpers.getObjectField(ams, "mContext");
    }

    public static ApplicationInfo getApplicationInfo(String packageName, int userId) {
        try {
            Context context = getContext();
            if (context == null)
                return null;
            PackageManager packageManager = context.getPackageManager();
            if (packageManager == null)
                return null;
            return (ApplicationInfo) XposedHelpers.callMethod(packageManager, "getApplicationInfoAsUser", packageName, PackageManager.GET_META_DATA | PackageManager.GET_SIGNING_CERTIFICATES, userId);
        } catch (Throwable ignored) {

        }
        return null;
    }

    public static int getCurrentOrTargetUserId() {
        Object ams = instance;
        if (ams == null)
            return 0;
        try {
            Object userController = XposedHelpers.getObjectField(ams, "mUserController");
            if (userController == null)
                return 0;
            return (int) XposedHelpers.callMethod(userController, "getCurrentOrTargetUserId");
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static String[] getPackagesForUid(int uid) {
        Context context = getContext();
        if (context == null)
            return null;

        PackageManager packageManager = context.getPackageManager();
        if (packageManager == null)
            return null;

        return packageManager.getPackagesForUid(uid);
    }

    public static Object getPidsSelfLocked() {
        Object ams = instance;
        if (ams == null)
            return null;
        return XposedHelpers.getObjectField(ams, "mPidsSelfLocked");
    }
}
