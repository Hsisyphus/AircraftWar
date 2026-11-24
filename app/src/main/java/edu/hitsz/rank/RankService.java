package edu.hitsz.rank;
import java.util.List;

/**
 * 排行榜服务类，封装业务逻辑
 */
public class RankService {
    // 单例实例
    private static RankService instance;
    private final PlayerRecordDAO recordDAO;

    // 私有构造方法
    private RankService() {
        this.recordDAO = new PlayerRecordFileDAOImpl();
    }

    // 双重校验锁单例
    public static RankService getInstance() {
        if (instance == null) {
            synchronized (RankService.class) {
                if (instance == null) {
                    instance = new RankService();
                }
            }
        }
        return instance;
    }

    /**
     * 新增游戏记录
     * @param playerName 玩家名
     * @param score 游戏得分
     * @param difficulty 游戏难度
     */
    public void addGameRecord(String playerName, int score, String difficulty) {
        PlayerRecord record = new PlayerRecord(
                playerName,
                score,
                java.time.LocalDateTime.now(),
                difficulty
        );
        recordDAO.addRecord(record);
    }

    /**
     * 获取指定难度的排行榜
     * @param difficulty 游戏难度
     * @return 排序后的记录列表
     */
    public List<PlayerRecord> getRankList(String difficulty) {
        return recordDAO.getRecordsByDifficulty(difficulty);
    }

    /**
     * 控制台打印排行榜
     * @param difficulty 游戏难度
     */
    public void printRankList(String difficulty) {
        List<PlayerRecord> rankList = getRankList(difficulty);
        System.out.println("=========================================");
        System.out.printf("           %s难度排行榜\n", difficulty.toUpperCase());
        System.out.println("=========================================");
        System.out.printf("%-4s\t%-10s\t%-6s\t%-20s\n", "名次", "玩家名", "得分", "游戏时间");
        System.out.println("-----------------------------------------");
        for (int i = 0; i < rankList.size(); i++) {
            PlayerRecord record = rankList.get(i);
            System.out.printf("%-4d\t%-10s\t%-6d\t%-20s\n",
                    i+1,
                    record.getPlayerName(),
                    record.getScore(),
                    record.getGameTime().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
            );
        }
        System.out.println("=========================================");
    }

    // 新增：删除单条游戏记录
    public void deleteGameRecord(String difficulty, PlayerRecord record) {
        recordDAO.deleteRecord(difficulty, record);
    }
}