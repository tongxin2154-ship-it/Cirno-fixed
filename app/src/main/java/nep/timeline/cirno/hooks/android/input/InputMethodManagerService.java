package nep.timeline.cirno.hooks.android.input;

import android.os.Build;
import android.view.inputmethod.InputMethodInfo;

import java.util.Map;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import nep.timeline.cirno.entity.AppRecord;
import nep.timeline.cirno.framework.AbstractMethodHook;
import nep.timeline.cirno.framework.MethodHook;
import nep.timeline.cirno.services.ActivityManagerService;
import nep.timeline.cirno.services.AppService;
import nep.timeline.cirno.services.FreezerService;
import nep.timeline.cirno.threads.FreezerHandler;
import nep.timeline.cirno.utils.InputMethodData;

public class InputMethodManagerService extends MethodHook {
    public InputMethodManagerService(ClassLoader classLoader) {
        super(classLoader);
    }

    @Override
    public String getTargetClass() {
        return "com.android.server.inputmethod.InputMethodManagerService";
    }

    @Override
    public String getTargetMethod() {
        return "setInputMethodLocked";
    }

    @Override
    public Object[] getTargetParam() {
        return new Object[] { String.class, int.class };
    }

    @SuppressWarnings("unchecked")
    private Map<String, InputMethodInfo> loadInputMethodMap(Object serviceInstance, int userId) {
        Object settings = null;
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Class<?> repo = XposedHelpers.findClassIfExists("com.android.server.inputmethod.InputMethodSettingsRepository", classLoader);
            if (repo != null) {
                settings = XposedHelpers.callStaticMethod(repo, "get", userId);
            }
        }
        if (settings == null) {
            settings = XposedHelpers.getObjectField(serviceInstance, "mSettings");
        }
        if (settings == null)
            return null;

        Object map = XposedHelpers.getObjectField(settings, "mMethodMap");
        if (map == null)
            return null;

        if (map.getClass().getTypeName().equals("com.android.server.inputmethod.InputMethodMap"))
            return (Map<String, InputMethodInfo>) XposedHelpers.getObjectField(map, "mMap");
        return (Map<String, InputMethodInfo>) map;
    }

    @Override
    public XC_MethodHook getTargetHook() {
        return new AbstractMethodHook() {
            @Override
            protected void beforeMethod(MethodHookParam param) {
                String id = (String) param.args[0];
                if (id == null)
                    return;

                int userId = ActivityManagerService.getCurrentOrTargetUserId();

                synchronized (InputMethodData.class) {
                    if (InputMethodData.instance == null) {
                        InputMethodData.instance = param.thisObject;
                    }

                    Map<String, InputMethodInfo> inputMethodMap = InputMethodData.inputMethods;
                    if (inputMethodMap == null || !inputMethodMap.containsKey(id)) {
                        inputMethodMap = loadInputMethodMap(param.thisObject, userId);
                        InputMethodData.inputMethods = inputMethodMap;
                    }

                    if (inputMethodMap == null)
                        return;

                    InputMethodInfo inputMethodInfo = inputMethodMap.get(id);

                    if (inputMethodInfo != null && !inputMethodInfo.equals(InputMethodData.currentInputMethodInfo)) {
                        InputMethodData.currentInputMethodInfo = inputMethodInfo;
                        AppRecord appRecord = AppService.get(inputMethodInfo.getPackageName(), userId);
                        if (appRecord != InputMethodData.currentInputMethodApp) {
                            AppRecord oldApp = InputMethodData.currentInputMethodApp;
                            InputMethodData.currentInputMethodApp = appRecord;
                            if (appRecord != null)
                                FreezerService.thaw(appRecord);
                            if (oldApp != null)
                                FreezerHandler.sendFreezeMessage(oldApp, 3000);
                        }
                    }
                }
            }
        };
    }
}
