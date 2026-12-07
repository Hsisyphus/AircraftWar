package edu.hitsz.server;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** 服务端日志：带时间戳，方便联调时在控制台/Logcat 侧对照 */
public final class Log {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private Log() {
    }

    private static void print(String level, String msg) {
        System.out.println(LocalTime.now().format(FMT) + " [" + level + "] " + msg);
    }

    public static void info(String msg) {
        print("INFO", msg);
    }

    public static void warn(String msg) {
        print("WARN", msg);
    }

    public static void error(String msg) {
        print("ERROR", msg);
    }
}
