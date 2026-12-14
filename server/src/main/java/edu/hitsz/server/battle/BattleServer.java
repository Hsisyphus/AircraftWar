package edu.hitsz.server.battle;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayDeque;
import java.util.Deque;

import edu.hitsz.server.Json;
import edu.hitsz.server.Log;

/**
 * 对战服务器：ServerSocket 监听 8888，凑满 2 人开一局。
 * <p>
 * 分工与课件 p9/p10 一致：主线程只负责 accept，
 * 每个连接开一条独立的读线程（{@link PlayerConn}），互不阻塞。
 */
public class BattleServer {

    public static final int PORT = 8888;

    private static final BattleServer INSTANCE = new BattleServer();

    public static BattleServer getInstance() {
        return INSTANCE;
    }

    /** 等待配对的玩家队列 */
    private final Deque<PlayerConn> waiting = new ArrayDeque<>();

    private BattleServer() {
    }

    /** 启动监听（阻塞式，由 ServerMain 放到独立线程里调用） */
    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            Log.info("Battle server listening on port " + PORT);
            while (true) {
                Socket socket = serverSocket.accept();
                PlayerConn conn = new PlayerConn(socket);
                Log.info("Client connected: " + conn.remote() + " (waiting JOIN)");
                Thread t = new Thread(conn, "client-" + conn.remote());
                t.setDaemon(true);
                t.start();
            }
        } catch (IOException e) {
            Log.error("Battle server stopped: " + e.getMessage());
        }
    }

    /** JOIN 到达：入队，够 2 人就开局 */
    public synchronized void onJoin(PlayerConn conn) {
        PlayerConn other = null;
        for (PlayerConn p : waiting) {
            if (p != conn && !p.isClosed()) {
                other = p;
                break;
            }
        }
        if (other == null) {
            waiting.add(conn);
            conn.send(Json.obj("type", "WAIT"));
            Log.info("Waiting for rival: " + conn.name() + ", queue size=" + waiting.size());
            return;
        }
        waiting.remove(other);
        BattleRoom room = new BattleRoom(other, conn);
        room.start();
    }

    /** 连接断开：从等待队列里摘掉 */
    public synchronized void onLeave(PlayerConn conn) {
        waiting.remove(conn);
    }
}
