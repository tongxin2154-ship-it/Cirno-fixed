package nep.timeline.cirno.hooks.android.broadcast;

import android.content.Intent;
import android.os.Build;

import java.lang.reflect.Method;

import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import nep.timeline.cirno.GlobalVars;
import nep.timeline.cirno.entity.AppRecord;
import nep.timeline.cirno.framework.AbstractMethodHook;
import nep.timeline.cirno.log.Log;
import nep.timeline.cirno.services.AppService;
import nep.timeline.cirno.services.FreezerService;

public class BroadcastIntentHook {
    public BroadcastIntentHook(ClassLoader classLoader) {
        try {
            Class<?> clazz = XposedHelpers.findClassIfExists("com.android.server.am.ActivityManagerService", classLoader);
            if (Build.VERSION.SDK_INT > Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                Class<?> controller = XposedHelpers.findClassIfExists("com.android.server.am.BroadcastController", classLoader);
                if (controller != null)
                    clazz = controller;
            }

            if (clazz == null) {
                Log.e("无法监听广播意图!");
                return;
            }

            Method targetMethod = null;
            for (Method method : clazz.getDeclaredMethods())
                if (method.getName().equals("broadcastIntentLocked") && (targetMethod == null || targetMethod.getParameterTypes().length < method.getParameterTypes().length))
                    targetMethod = method;

            if (targetMethod == null) {
                Log.e("无法监听广播意图!");
                return;
            }

            Class<?>[] paramTypes = targetMethod.getParameterTypes();
            int detectedIntentIndex = -1;
            for (int i = 0; i < paramTypes.length; i++) {
                if (paramTypes[i] == Intent.class) {
                    detectedIntentIndex = i;
                    break;
                }
            }
            final int intentArgsIndex = detectedIntentIndex >= 0 ? detectedIntentIndex : 3;

            int defaultUserIdIndex = 19;
            if (Build.VERSION.SDK_INT > Build.VERSION_CODES.S_V2 && Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
                defaultUserIdIndex = 20;
            if (Build.VERSION.SDK_INT > Build.VERSION_CODES.TIRAMISU)
                defaultUserIdIndex = 21;

            int detectedUserIdIndex = defaultUserIdIndex;
            if (detectedUserIdIndex >= paramTypes.length || (paramTypes[detectedUserIdIndex] != int.class && paramTypes[detectedUserIdIndex] != Integer.class)) {
                detectedUserIdIndex = -1;
                for (int i = paramTypes.length - 1; i >= 0; i--) {
                    if (paramTypes[i] == int.class || paramTypes[i] == Integer.class) {
                        detectedUserIdIndex = i;
                        break;
                    }
                }
            }
            final int userIdIndex = detectedUserIdIndex;

            XposedBridge.hookMethod(targetMethod, new AbstractMethodHook() {
                @Override
                protected void beforeMethod(MethodHookParam param) {
                    if (intentArgsIndex < 0 || userIdIndex < 0
                            || param.args.length <= intentArgsIndex
                            || param.args.length <= userIdIndex)
                        return;

                    Object intentObj = param.args[intentArgsIndex];
                    Object userIdObj = param.args[userIdIndex];
                    if (!(intentObj instanceof Intent intent) || !(userIdObj instanceof Integer userId))
                        return;

                    String action = intent.getAction();
                    if (action == null)
                        return;

                    boolean isPush = action.endsWith(".android.c2dm.intent.RECEIVE")
                            || action.equals("org.unifiedpush.android.connector.MESSAGE")
                            || action.equals("com.meizu.flyme.push.intent.MESSAGE");

                    if (!isPush)
                        return;

                    String packageName = (intent.getComponent() == null ? intent.getPackage() : intent.getComponent().getPackageName());
                    if (packageName == null)
                        return;

                    AppRecord appRecord = AppService.get(packageName, userId);
                    if (appRecord == null)
                        return;

                    FreezerService.temporaryUnfreezeIfNeed(appRecord, "MESSAGE PUSH", 3000);
                }
            });

            Log.i("监听广播意图");
        } catch (Throwable throwable) {
            XposedBridge.log(GlobalVars.TAG + " -> 无法监听广播意图, 异常:");
            XposedBridge.log(throwable);
            Log.e("监听广播意图失败", throwable);
        }
    }
}
