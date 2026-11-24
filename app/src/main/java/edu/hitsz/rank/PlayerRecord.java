package edu.hitsz.rank;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * 玩家游戏记录实体类
 */
public class PlayerRecord implements Serializable, Comparable<PlayerRecord> {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private String playerName;
    private int score;
    private LocalDateTime gameTime;
    private String difficulty;

    public PlayerRecord() {}
    public PlayerRecord(String playerName, int score, LocalDateTime gameTime, String difficulty) {
        this.playerName = playerName;
        this.score = score;
        this.gameTime = gameTime;
        this.difficulty = difficulty;
    }

    // 按得分降序排序，得分相同按游戏时间升序
    @Override
    public int compareTo(PlayerRecord o) {
        if (this.score != o.score) {
            return Integer.compare(o.score, this.score);
        }
        return this.gameTime.compareTo(o.gameTime);
    }

    // 新增：重写equals和hashCode，保证List.remove()能正确匹配记录
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PlayerRecord that = (PlayerRecord) o;
        return score == that.score
                && Objects.equals(playerName, that.playerName)
                && Objects.equals(gameTime, that.gameTime)
                && Objects.equals(difficulty, that.difficulty);
    }

    @Override
    public int hashCode() {
        return Objects.hash(playerName, score, gameTime, difficulty);
    }

    // Getter & Setter 保持不变
    public String getPlayerName() {
        return playerName;
    }
    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }
    public int getScore() {
        return score;
    }
    public void setScore(int score) {
        this.score = score;
    }
    public LocalDateTime getGameTime() {
        return gameTime;
    }
    public void setGameTime(LocalDateTime gameTime) {
        this.gameTime = gameTime;
    }
    public String getDifficulty() {
        return difficulty;
    }
    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    @Override
    public String toString() {
        return String.format("%s\t%d\t%s", playerName, score, gameTime.format(FORMATTER));
    }
}