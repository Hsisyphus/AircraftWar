package edu.hitsz.server.rank;

/**
 * 云排行榜的一条成绩（服务端视角）。
 * <p>
 * 字段与客户端 {@code edu.hitsz.rank.PlayerRecord} 对齐，
 * 但服务端不依赖 Android，所以单独建一个纯 Java 的模型类。
 */
public class RankRecord {

    public String name;
    public int score;
    public String difficulty;
    public String time;

    public RankRecord() {
    }

    public RankRecord(String name, int score, String difficulty, String time) {
        this.name = name;
        this.score = score;
        this.difficulty = difficulty;
        this.time = time;
    }
}
