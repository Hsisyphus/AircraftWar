package edu.hitsz.net;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 联机对战客户端（实验五 · 联机对战）。
 * <p>
 * 严格照课件 p10 / p13 / p15 的三条硬约束来做：
 * ① **联网放子线程**：{@code new Socket(...)} 与 {@code readLine()} 都在后台线程，
 * 主线程碰网络会抛 {@code NetworkOnMainThreadException}；
 * ② **子线程不碰 UI**：收到的每条报文都通过主线程 Handler 投递（{@code runOnUiThread} 等价物）；
 * ③ **一行一帧**：TCP 没有消息边界，发送用 {@code println}、接收用 {@code readLine} 分帧。
 * <p>
 * 报文（客户端 → 服务端）：{@code JOIN{name}}、{@code SCORE{score}}、{@code DEAD}、{@code LEAVE}
 * <br>报文（服务端 → 客户端）：{@code WAIT}、{@code START{you,rival}}、{@code RIVAL_SCORE{score}}、
 * {@code RIVAL_DEAD{name,score}}、{@code RIVAL_LEFT{name}}、{@code RESULT{myScore,rivalScore,win,draw}}
 */
public class BattleClient {

    /** 回调一律在主线程触发，实现方可以直接刷 UI */
    public interface Listener {
        void onWaiting();

        void onStart(String you, String rival);

        void onRivalScore(int score);

        void onRivalDead(String name, int score);

        void onRivalLeft(String name);

        void onResult(int myScore, int rivalScore, boolean win, boolean draw);

        void onError(String message);
    }

    private static final String TAG = "BattleClient";

    private static final BattleClient INSTANCE = new BattleClient();

    public static BattleClient getInstance() {
        return INSTANCE;
    }

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /**
     * 写线程：所有报文都排到这里串行发送。
     * <p>
     * 为什么必须有它：{@code sendDead()} 是游戏结束时由主线程（Handler.handleMessage）调的，
     * 直接在 UI 线程写 Socket 会抛 {@code NetworkOnMainThreadException} ——
     * 这就是课件 p13「主线程不能联网」那条硬约束。统一走单线程队列后，
     * 调用方在主线程、子线程都能安全发报文。
     */
    private final ExecutorService writerPool = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "battle-writer");
        t.setDaemon(true);
        return t;
    });

    private volatile Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private Thread readerThread;

    private volatile Listener listener;

    private volatile String youName = "我";
    private volatile String rivalName = "对手";
    private volatile int rivalScore = 0;
    private volatile boolean connected = false;
    private volatile boolean matched = false;
    private volatile int lastSentScore = -1;

    private BattleClient() {
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    /** 当前监听者，页面销毁时用它判断"回调是不是还该给我" */
    public Listener getListener() {
        return listener;
    }

    /** 已连上服务端（还没配对） */
    public boolean isConnected() {
        return connected;
    }

    /** 已经配对、可以开局 */
    public boolean isMatched() {
        return matched;
    }

    public String getYouName() {
        return youName;
    }

    public String getRivalName() {
        return rivalName;
    }

    public int getRivalScore() {
        return rivalScore;
    }

    /**
     * 连接服务端并发送 JOIN。整个过程在后台线程，不会阻塞 UI。
     */
    public void connect(String host, int port, String name, Listener listener) {
        this.listener = listener;
        this.youName = (name == null || name.trim().isEmpty()) ? "玩家" : name.trim();
        disconnect(false);

        new Thread(() -> {
            try {
                Socket s = new Socket();
                s.connect(new InetSocketAddress(host, port), 5000);
                s.setSoTimeout(0);
                socket = s;
                out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
                in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                connected = true;
                Log.i(TAG, "已连接 " + host + ":" + port);
                post(() -> {
                    Listener l = listener;
                    if (l != null) {
                        l.onWaiting();
                    }
                });
                writeLine("{\"type\":\"JOIN\",\"name\":" + JSONObject.quote(youName) + "}");
                readLoop();
            } catch (IOException e) {
                Log.e(TAG, "连接失败", e);
                connected = false;
                post(() -> {
                    Listener l = listener;
                    if (l != null) {
                        l.onError("连接失败：" + e.getMessage());
                    }
                });
            }
        }, "battle-connect").start();
    }

    /** 读线程：一直 readLine，收到一行就解析成事件投到主线程 */
    private void readLoop() {
        readerThread = Thread.currentThread();
        try {
            String line;
            while ((line = in.readLine()) != null) {
                handle(line);
            }
        } catch (IOException e) {
            Log.w(TAG, "读取结束：" + e.getMessage());
        } finally {
            boolean wasConnected = connected;
            connected = false;
            closeSocketQuietly();
            if (wasConnected) {
                post(() -> {
                    Listener l = listener;
                    if (l != null) {
                        l.onRivalLeft("连接已断开");
                    }
                });
            }
        }
    }

    private void handle(String line) {
        Log.d(TAG, "收: " + line);
        JSONObject json;
        try {
            json = new JSONObject(line);
        } catch (Exception e) {
            Log.w(TAG, "报文不是合法 JSON：" + line);
            return;
        }
        String type = json.optString("type");
        switch (type) {
            case "WAIT" -> post(() -> {
                Listener l = listener;
                if (l != null) {
                    l.onWaiting();
                }
            });
            case "START" -> {
                matched = true;
                rivalName = json.optString("rival", "对手");
                youName = json.optString("you", youName);
                rivalScore = 0;
                post(() -> {
                    Listener l = listener;
                    if (l != null) {
                        l.onStart(youName, rivalName);
                    }
                });
            }
            case "RIVAL_SCORE" -> {
                rivalScore = json.optInt("score", 0);
                post(() -> {
                    Listener l = listener;
                    if (l != null) {
                        l.onRivalScore(rivalScore);
                    }
                });
            }
            case "RIVAL_DEAD" -> {
                String name = json.optString("name", "对手");
                int score = json.optInt("score", 0);
                post(() -> {
                    Listener l = listener;
                    if (l != null) {
                        l.onRivalDead(name, score);
                    }
                });
            }
            case "RIVAL_LEFT" -> {
                String name = json.optString("name", "对手");
                post(() -> {
                    Listener l = listener;
                    if (l != null) {
                        l.onRivalLeft(name);
                    }
                });
            }
            case "RESULT" -> {
                int my = json.optInt("myScore", 0);
                int rival = json.optInt("rivalScore", 0);
                boolean win = json.optBoolean("win", false);
                boolean draw = json.optBoolean("draw", false);
                post(() -> {
                    Listener l = listener;
                    if (l != null) {
                        l.onResult(my, rival, win, draw);
                    }
                });
            }
            default -> Log.w(TAG, "未知报文：" + type);
        }
    }

    /** 分数变化才上报，避免每帧都发（40ms 一帧，全发会把链路撑爆） */
    public void sendScore(int score) {
        if (!connected || score == lastSentScore) {
            return;
        }
        lastSentScore = score;
        send("{\"type\":\"SCORE\",\"score\":" + score + "}");
    }

    /** 自己阵亡 */
    public void sendDead() {
        send("{\"type\":\"DEAD\"}");
    }

    private void send(String json) {
        writerPool.execute(() -> writeLine(json));
    }

    /** 真正的写操作，只在 battle-writer 线程上执行 */
    private synchronized void writeLine(String json) {
        PrintWriter w = out;
        if (w == null) {
            return;
        }
        Log.d(TAG, "发: " + json);
        w.println(json);
    }

    /** 主动断开：先发 LEAVE 让对端知情，再关连接（都在写线程上按顺序做） */
    public void disconnect() {
        disconnect(true);
    }

    private void disconnect(boolean notifyServer) {
        matched = false;
        lastSentScore = -1;
        final boolean notify = notifyServer && connected;
        connected = false;
        writerPool.execute(() -> {
            if (notify) {
                writeLine("{\"type\":\"LEAVE\"}");
            }
            closeSocketQuietly();
        });
    }

    private void closeSocketQuietly() {
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
        socket = null;
        in = null;
        out = null;
    }

    private void post(Runnable r) {
        mainHandler.post(r);
    }
}
