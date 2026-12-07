package edu.hitsz.net;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 云排行榜客户端（实验五 · 其他网络功能：云排行榜）。
 * <p>
 * 用 JDK 自带的 {@link HttpURLConnection}（课件 p6：原生 API，手工发 HTTP 请求），
 * 不额外引 OkHttp —— 本项目零第三方网络依赖，老师拿到就能编。
 * <p>
 * 与课件 p17 的流程一一对应：
 * 建连接 → 造请求（POST 装 JSON body / GET）→ 发请求 → 读响应 → **切主线程**回调刷 UI。
 */
public final class CloudRankClient {

    private static final String TAG = "CloudRankClient";

    /** 回调统一在主线程执行 */
    public interface Callback<T> {
        void onSuccess(T data);

        void onError(String message);
    }

    /** 云端一条成绩 */
    public static class CloudRecord {
        public String name;
        public int score;
        public String difficulty;
        public String time;

        @Override
        public String toString() {
            return name + "|" + score + "|" + difficulty + "|" + time;
        }
    }

    private static final ExecutorService POOL = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private CloudRankClient() {
    }

    /** POST /api/ranks —— 上传一条成绩 */
    public static void upload(String baseUrl, String name, int score, String difficulty, Callback<String> cb) {
        POOL.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("name", name);
                body.put("score", score);
                body.put("difficulty", difficulty);
                String resp = request("POST", baseUrl + "/api/ranks", body.toString());
                Log.i(TAG, "上传成功：" + resp);
                deliver(() -> cb.onSuccess(resp));
            } catch (Exception e) {
                Log.e(TAG, "上传失败", e);
                deliver(() -> cb.onError("上传失败：" + e.getMessage()));
            }
        });
    }

    /** GET /api/ranks —— 拉取榜单（服务端已按分数降序排好） */
    public static void fetchTop(String baseUrl, String difficulty, int limit, Callback<List<CloudRecord>> cb) {
        POOL.execute(() -> {
            try {
                String url = baseUrl + "/api/ranks?limit=" + limit
                        + (difficulty == null || difficulty.isEmpty() ? "" : "&difficulty=" + difficulty);
                String resp = request("GET", url, null);
                List<CloudRecord> list = parseArray(resp);
                Log.i(TAG, "拉取到 " + list.size() + " 条云端成绩");
                deliver(() -> cb.onSuccess(list));
            } catch (Exception e) {
                Log.e(TAG, "拉取失败", e);
                deliver(() -> cb.onError("拉取失败：" + e.getMessage()));
            }
        });
    }

    private static List<CloudRecord> parseArray(String json) throws Exception {
        List<CloudRecord> list = new ArrayList<>();
        JSONArray array = new JSONArray(json);
        for (int i = 0; i < array.length(); i++) {
            JSONObject o = array.getJSONObject(i);
            CloudRecord r = new CloudRecord();
            r.name = o.optString("name");
            r.score = o.optInt("score");
            r.difficulty = o.optString("difficulty");
            r.time = o.optString("time");
            list.add(r);
        }
        return list;
    }

    /** 同步发一次 HTTP 请求（必须在子线程调用） */
    private static String request(String method, String urlStr, String jsonBody) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        try {
            conn.setRequestMethod(method);
            conn.setConnectTimeout(4000);
            conn.setReadTimeout(4000);
            conn.setRequestProperty("Accept", "application/json");
            if (jsonBody != null) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
                }
            }
            int code = conn.getResponseCode();
            InputStream input = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            String text = input == null ? "" : readAll(input);
            if (code < 200 || code >= 300) {
                throw new IOException("HTTP " + code + " " + text);
            }
            return text;
        } finally {
            conn.disconnect();
        }
    }

    private static String readAll(InputStream input) throws IOException {
        try (InputStream in = input; ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            return bos.toString(StandardCharsets.UTF_8.name());
        }
    }

    private static void deliver(Runnable r) {
        MAIN.post(r);
    }
}
