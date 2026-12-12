package nep.timeline.cirno.utils;

public class FrozenRW {
    public static final String cgroupV2 = "/sys/fs/cgroup";

    public static boolean frozen(int uid, int pid) {
        return RWUtils.writeFrozen(cgroupV2 + "/uid_" + uid + "/pid_" + pid + "/cgroup.freeze", 1);
    }

    public static boolean thaw(int uid, int pid) {
        return RWUtils.writeFrozen(cgroupV2 + "/uid_" + uid + "/pid_" + pid + "/cgroup.freeze", 0);
    }
}
