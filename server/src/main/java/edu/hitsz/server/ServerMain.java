package edu.hitsz.server;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.nio.file.Path;
import java.util.Enumeration;

import edu.hitsz.server.battle.BattleServer;
import edu.hitsz.server.rank.RankFileDao;
import edu.hitsz.server.rank.RankHttpServer;

/**
 * 服务端入口：同时启动两个服务。
 * <p>
 * ① {@link BattleServer}：TCP 8888，双人联机对战（配对战、转发分数、结算裁决）
 * ② {@link RankHttpServer}：HTTP 8080，云排行榜（POST 上传 / GET 拉取）
 * <p>
 * 运行方式（在工程根目录）：
 * <pre>gradlew :server:run</pre>
 * 部署位置只改变客户端填的 IP：模拟器用 10.0.2.2，真机用本机局域网 IP（启动时会打印出来）。
 */
public class ServerMain {

    public static void main(String[] args) {
        Log.info("========================================");
        Log.info(" AircraftWar server starting");
        Log.info(" Local IP (use this from a real phone): " + localIp());
        Log.info(" Emulator: client should connect to 10.0.2.2");
        Log.info("========================================");

        // 数据目录跟随"运行目录"：gradle :server:run 时 user.dir = server/，
// 直接用 "server", "data" 会变成 server/server/data（联调时踩到过）
        Path dataDir = Path.of(System.getProperty("user.dir"), "data");
        RankHttpServer http;
        try {
            http = new RankHttpServer(new RankFileDao(dataDir.resolve("cloud_rank.tsv")));
            http.start();
        } catch (Exception e) {
            Log.error("Cloud rank service failed to start: " + e.getMessage());
            return;
        }

        // 对战服务是阻塞的，放主线程跑；HTTP 服务已在自己的线程池里
        BattleServer.getInstance().start();
    }

    /** 取本机局域网 IPv4（给真机联机用） */
    private static String localIp() {
        try {
            Enumeration<NetworkInterface> nifs = NetworkInterface.getNetworkInterfaces();
            while (nifs.hasMoreElements()) {
                NetworkInterface nif = nifs.nextElement();
                if (!nif.isUp() || nif.isLoopback()) {
                    continue;
                }
                Enumeration<InetAddress> addrs = nif.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "127.0.0.1";
    }
}
