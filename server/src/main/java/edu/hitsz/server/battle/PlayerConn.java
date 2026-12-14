package edu.hitsz.server.battle;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import edu.hitsz.server.Json;
import edu.hitsz.server.Log;

/**
 * 一个客户端连接：包住 Socket 的读写，并记住自己所在的对战房间。
 * <p>
 * 课件 p10 的关键约定：TCP 只传字节流、没有消息边界，
 * 所以统一用 {@code println + readLine}（一行一帧 JSON）来分帧。
 */
public class PlayerConn implements Runnable {

    private final Socket socket;
    private final PrintWriter out;
    private final BufferedReader in;
    private final String remote;

    /** 昵称，JOIN 报文到达后才有值 */
    private String name = "?";

    /** 所在房间，配对成功前为 null */
    private volatile BattleRoom room;

    /** 本局最新得分（服务端也留一份，结算时用它仲裁） */
    private volatile int score = 0;

    private volatile boolean closed = false;

    public PlayerConn(Socket socket) throws IOException {
        this.socket = socket;
        this.remote = socket.getRemoteSocketAddress().toString();
        this.out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
    }

    public String remote() {
        return remote;
    }

    public String name() {
        return name;
    }

    public int score() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public BattleRoom room() {
        return room;
    }

    public void setRoom(BattleRoom room) {
        this.room = room;
    }

    public boolean isClosed() {
        return closed;
    }

    /** 发一行 JSON（自带换行 = 一帧）；写操作串行化，避免两个线程交叉写坏报文 */
    public synchronized void send(String json) {
        if (closed) {
            return;
        }
        out.println(json);
        if (out.checkError()) {
            Log.warn("Send failed, connection may be closed: " + remote);
            close();
        }
    }

    @Override
    public void run() {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                handle(line);
            }
        } catch (IOException e) {
            Log.warn("Read error " + remote + " : " + e.getMessage());
        } finally {
            close();
        }
    }

    private void handle(String line) {
        Map<String, String> msg = Json.parse(line);
        String type = Json.getString(msg, "type", "");
        switch (type) {
            case "JOIN" -> {
                name = Json.getString(msg, "name", "玩家");
                Log.info("Player joined: " + name + " (" + remote + ")");
                BattleServer.getInstance().onJoin(this);
            }
            case "SCORE" -> {
                int s = Json.getInt(msg, "score", 0);
                setScore(s);
                BattleRoom r = room;
                if (r != null) {
                    r.onScore(this, s);
                }
            }
            case "DEAD" -> {
                Log.info("Player dead: " + name + " score=" + score);
                BattleRoom r = room;
                if (r != null) {
                    r.onDead(this);
                }
            }
            case "LEAVE" -> close();
            default -> Log.warn("Unknown message type: " + type + " <- " + line);
        }
    }

    /** 关闭连接并通知房间（对手能看到「对手已离开」） */
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        try {
            socket.close();
        } catch (IOException ignored) {
        }
        BattleServer.getInstance().onLeave(this);
        BattleRoom r = room;
        if (r != null) {
            r.onLeave(this);
        }
        Log.info("Connection closed: " + name + " (" + remote + ")");
    }

    /** 给 HUD / 日志用的简单快照 */
    public Map<String, Object> snapshot() {
        Map<String, Object> m = new HashMap<>();
        m.put("name", name);
        m.put("score", score);
        m.put("remote", remote);
        return m;
    }
}
