package edu.hitsz.server;

import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;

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
 * 部署位置只改变客户端填的 IP：模拟器用 10.0.2.2，真机用本机局域网 IP（启动时会打印候选列表）。
 */
public class ServerMain {

    /** 虚拟机/容器类网卡的名字特征：这些地址本机可达、但对手机不可达，必须排到后面并标注 */
    private static final String[] VIRTUAL_HINTS = {
            "vmware", "virtualbox", "hyper-v", "vethernet", "docker", "wsl",
            "tailscale", "zerotier", "loopback", "bluetooth", "蓝牙", "虚拟"
    };

    public static void main(String[] args) {
        Log.info("========================================");
        Log.info(" AircraftWar server starting");
        printLocalIps();
        Log.info(" Emulator (AVD): client connects to 10.0.2.2");
        Log.info(" Real phone    : use the address marked [LAN] below");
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

    /**
     * 打印本机所有可用 IPv4，并把「真机该填哪个」标出来。
     * <p>
     * 为什么要打印全部而不是只挑一个：一台开发机常见 4~5 个网卡
     * （WLAN、以太网、VMware VMnet1/8、Hyper-V vEthernet、蓝牙……），
     * 取"第一个非回环地址"很容易撞上 **host-only 虚拟网卡**（如 192.168.59.1 属于 VMware VMnet1），
     * 那个地址本机能通、手机在 WiFi 上根本没有到它的路由 —— 联调时踩过这个坑。
     */
    private static void printLocalIps() {
        String defaultRouteIp = defaultRouteIp();
        List<Candidate> list = candidates();

        // 排序：默认路由所在网卡最优先，其次非虚拟网卡，最后虚拟机/容器网卡
        list.sort(Comparator
                .comparing((Candidate c) -> !c.ip.equals(defaultRouteIp))
                .thenComparing(c -> c.virtual));

        if (list.isEmpty()) {
            Log.warn(" No usable LAN IPv4 found; use 10.0.2.2 (emulator) or adb reverse (USB).");
            return;
        }
        Log.info(" Local IPv4 candidates:");
        for (Candidate c : list) {
            String tag = c.ip.equals(defaultRouteIp) ? "[LAN] " : (c.virtual ? "[virtual] " : "[LAN?] ");
            Log.info("   " + tag + c.ip + "   (" + c.nifName + ")");
        }
        Log.info(" If the phone still cannot connect: same WiFi? firewall 8888/8080 open? AP isolation?");
        Log.info(" Fallback without WiFi: adb reverse tcp:8888 tcp:8888, then use 127.0.0.1 in the app.");
    }

    /** 通过"连一个外网地址但不发包"的技巧拿到默认路由用的本机 IP（离线时返回 null） */
    private static String defaultRouteIp() {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.connect(InetAddress.getByName("8.8.8.8"), 53);
            String ip = socket.getLocalAddress().getHostAddress();
            return "0.0.0.0".equals(ip) ? null : ip;
        } catch (Exception e) {
            return null;
        }
    }

    private static List<Candidate> candidates() {
        List<Candidate> list = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> nifs = NetworkInterface.getNetworkInterfaces();
            while (nifs.hasMoreElements()) {
                NetworkInterface nif = nifs.nextElement();
                if (!nif.isUp() || nif.isLoopback()) {
                    continue;
                }
                String display = nif.getDisplayName() == null ? nif.getName() : nif.getDisplayName();
                boolean virtual = isVirtual(display);
                Enumeration<InetAddress> addrs = nif.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (!(addr instanceof Inet4Address) || addr.isLoopbackAddress()) {
                        continue;
                    }
                    // 169.254.x.x 是「没拿到 DHCP」的自分配地址，没用
                    if (addr.isLinkLocalAddress()) {
                        continue;
                    }
                    list.add(new Candidate(addr.getHostAddress(), display, virtual));
                }
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private static boolean isVirtual(String name) {
        String lower = name.toLowerCase();
        for (String hint : VIRTUAL_HINTS) {
            if (lower.contains(hint)) {
                return true;
            }
        }
        return false;
    }

    private record Candidate(String ip, String nifName, boolean virtual) {
    }
}
