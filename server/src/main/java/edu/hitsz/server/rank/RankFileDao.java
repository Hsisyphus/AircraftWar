package edu.hitsz.server.rank;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import edu.hitsz.server.Log;

/**
 * 云排行榜的文件实现：一行一条记录，字段用 \t 分隔。
 * <p>
 * 为什么先不上 SQLite/MySQL：服务端要「零依赖、老师拿到就能跑」，
 * 文件实现足够表达「入库 + 按分排序」这两个接口语义；
 * 换成数据库只需再写一个 {@link RankDao} 实现，路由代码一行不改。
 */
public class RankFileDao implements RankDao {

    private final Path file;

    public RankFileDao(Path file) {
        this.file = file;
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            if (!Files.exists(file)) {
                Files.createFile(file);
            }
        } catch (IOException e) {
            Log.error("Init rank file failed: " + e.getMessage());
        }
    }

    @Override
    public synchronized void insert(RankRecord record) {
        String line = record.time + "\t" + record.name + "\t" + record.score + "\t"
                + (record.difficulty == null ? "normal" : record.difficulty) + System.lineSeparator();
        try {
            Files.writeString(file, line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            Log.info("Rank inserted: " + record.name + " / " + record.score + " / " + record.difficulty);
        } catch (IOException e) {
            Log.error("Insert failed: " + e.getMessage());
        }
    }

    @Override
    public synchronized List<RankRecord> queryTop(String difficulty, int limit) {
        List<RankRecord> all = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String[] parts = line.split("\t");
                if (parts.length < 4) {
                    continue;
                }
                RankRecord r = new RankRecord(parts[1], Integer.parseInt(parts[2].trim()), parts[3], parts[0]);
                if (difficulty == null || difficulty.isEmpty() || difficulty.equalsIgnoreCase(r.difficulty)) {
                    all.add(r);
                }
            }
        } catch (IOException | NumberFormatException e) {
            Log.error("Read failed: " + e.getMessage());
        }
        // 排序放服务端（课件 p18：别让手机全表排序）
        all.sort(Comparator.comparingInt((RankRecord r) -> r.score).reversed()
                .thenComparing(r -> r.time));
        return all.size() > limit ? new ArrayList<>(all.subList(0, limit)) : all;
    }
}
