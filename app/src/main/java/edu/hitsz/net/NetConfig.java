package edu.hitsz.net;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 联机参数配置。
 * <p>
 * 课件 p8 强调「部署位置只改变客户端连的 IP」：
 * 模拟器访问宿主机用 {@code 10.0.2.2}；真机与 PC 在同一 WiFi 时填 PC 的局域网 IP。
 * 所以这里不写死，页面里可以改、并记住上一次填的地址。
 */
public final class NetConfig {

    /** 对战服务端口（与服务端 BattleServer.PORT 一致） */
    public static final int BATTLE_PORT = 8888;

    /** 云排行榜 HTTP 端口（与服务端 RankHttpServer.PORT 一致） */
    public static final int HTTP_PORT = 8080;

    /** 模拟器访问宿主机的固定地址 */
    public static final String DEFAULT_HOST = "10.0.2.2";

    private static final String PREF = "net_config";
    private static final String KEY_HOST = "host";

    private NetConfig() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static String getHost(Context context) {
        return prefs(context).getString(KEY_HOST, DEFAULT_HOST);
    }

    public static void setHost(Context context, String host) {
        prefs(context).edit().putString(KEY_HOST, host).apply();
    }

    public static String httpBase(Context context) {
        return "http://" + getHost(context) + ":" + HTTP_PORT;
    }

    public static String battleBase(Context context) {
        return getHost(context) + ":" + BATTLE_PORT;
    }
}
