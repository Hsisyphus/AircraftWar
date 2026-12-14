package edu.hitsz.server.rank;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import edu.hitsz.server.Json;
import edu.hitsz.server.Log;

/**
 * 云排行榜 HTTP 服务（JDK 自带 {@link HttpServer}，零依赖）。
 * <p>
 * 对应课件 p16–p18：
 * POST /api/ranks 上传一条成绩；GET /api/ranks 按分数降序返回榜单。
 * 一个路由按请求方法分流，排序与存储都在服务端完成。
 */
public class RankHttpServer {

    public static final int PORT = 8080;

    private final RankDao dao;

    public RankHttpServer(RankDao dao) {
        this.dao = dao;
    }

    public void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/api/ranks", this::handleRanks);
        server.setExecutor(null);
        server.start();
        Log.info("Cloud rank HTTP server listening on port " + PORT + " (POST/GET /api/ranks)");
    }

    private void handleRanks(HttpExchange ex) throws IOException {
        try {
            String method = ex.getRequestMethod();
            if ("POST".equalsIgnoreCase(method)) {
                String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                var fields = Json.parse(body);
                String name = Json.getString(fields, "name", "玩家");
                int score = Json.getInt(fields, "score", 0);
                String difficulty = Json.getString(fields, "difficulty", "normal");
                dao.insert(new RankRecord(name, score, difficulty, now()));
                reply(ex, 200, Json.obj("code", 200, "message", "ok"));
            } else if ("GET".equalsIgnoreCase(method)) {
                Query q = Query.of(ex.getRequestURI());
                List<RankRecord> list = dao.queryTop(q.difficulty, q.limit);
                reply(ex, 200, toJsonArray(list));
            } else if ("OPTIONS".equalsIgnoreCase(method)) {
                reply(ex, 204, "");
            } else {
                reply(ex, 405, Json.obj("code", 405, "message", "Only GET/POST supported"));
            }
        } catch (Exception e) {
            Log.error("Request failed: " + e);
            reply(ex, 500, Json.obj("code", 500, "message", "server error"));
        } finally {
            ex.close();
        }
    }

    private String toJsonArray(List<RankRecord> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            RankRecord r = list.get(i);
            if (i > 0) {
                sb.append(',');
            }
            sb.append(Json.obj("name", r.name, "score", r.score,
                    "difficulty", r.difficulty, "time", r.time));
        }
        return sb.append(']').toString();
    }

    private void reply(HttpExchange ex, int code, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        // 方便手机端直接调试；生产环境别这么放开
        ex.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        ex.sendResponseHeaders(code, bytes.length);
        if (bytes.length > 0) {
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    private static String now() {
        return java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /** 极简 query 解析：difficulty=hard&limit=20 */
    private static final class Query {
        String difficulty = "";
        int limit = 20;

        static Query of(URI uri) {
            Query q = new Query();
            String raw = uri.getQuery();
            if (raw == null || raw.isEmpty()) {
                return q;
            }
            for (String kv : raw.split("&")) {
                int i = kv.indexOf('=');
                if (i <= 0) {
                    continue;
                }
                String k = kv.substring(0, i);
                String v = kv.substring(i + 1);
                if ("difficulty".equals(k)) {
                    q.difficulty = v;
                } else if ("limit".equals(k)) {
                    try {
                        q.limit = Integer.parseInt(v);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            return q;
        }
    }
}
