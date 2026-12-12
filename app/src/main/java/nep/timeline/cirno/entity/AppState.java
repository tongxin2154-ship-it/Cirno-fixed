package nep.timeline.cirno.entity;

import android.os.IBinder;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import lombok.Getter;

@Getter
public class AppState {
    private final AppRecord parent;
    private volatile boolean visible = false;
    private volatile boolean location = false;
    private volatile boolean audio = false;
    private volatile boolean recording = false;
    private volatile boolean vpn = false;
    private final Set<IBinder> activities = ConcurrentHashMap.newKeySet();
    private final Set<IBinder> locationListeners = ConcurrentHashMap.newKeySet();
    private final Set<Integer> interfaceIds = ConcurrentHashMap.newKeySet();
    private final Set<Integer> recodingIds = ConcurrentHashMap.newKeySet();

    public AppState(AppRecord appRecord) {
        this.parent = appRecord;
    }

    public synchronized boolean setVisible(boolean value) {
        if (visible == value)
            return false;
        visible = value;
        return true;
    }

    public synchronized boolean setLocation(boolean value) {
        if (location == value)
            return false;
        location = value;
        return true;
    }

    public synchronized boolean setAudio(boolean value) {
        if (audio == value)
            return false;
        audio = value;
        return true;
    }

    public synchronized boolean setRecording(boolean value) {
        if (recording == value)
            return false;
        recording = value;
        return true;
    }

    public synchronized boolean setVpn(boolean value) {
        if (vpn == value)
            return false;
        vpn = value;
        return true;
    }
}
