package edu.hitsz.rank;

import android.content.Context;
import android.util.Log;

import java.util.List;

/**
 * 排行榜服务类，封装业务逻辑（业务门面）。
 * <p>
 * 实验四的关键改造（课件 p14）：「文件存储与数据库存储对外提供**同一套 DAO 接口**，
 * 只需替换实现类，Activity 与 Adapter 无需改动——这正是面向接口编程的价值。」
 * <p>
 * 所以这里把 {@link PlayerRecordDAO} 做成**可注入**的：换存储只要换一行 new，
 * 上层 {@code RankActivity} / {@code RankAdapter} / {@code BaseGame} 完全不动。
 */
public class RankService {

    private static final String TAG = "RankService";

    private static volatile RankService instance;

    /** 数据访问接口（实现类可换：文件 / SQLite / 将来的网络 DAO） */
    private final PlayerRecordDAO recordDAO;

    private RankService(PlayerRecordDAO recordDAO) {
        this.recordDAO = recordDAO;
    }

    /**
     * 初始化单例（幂等）。需要 Context 才能拿到沙箱/数据库，所以不能靠无参构造。
     * 由 Activity 的 onCreate 调用。
     */
    public static synchronized void init(Context context) {
        if (instance == null) {
            Context app = context.getApplicationContext();
            // 实验内容 4：只替换实现类 —— 文件存储换成 SQLite，上层一行都不用改
            instance = new RankService(new PlayerRecordSqliteDAOImpl(app));
            Log.i(TAG, "RankService 初始化完成，存储实现：PlayerRecordSqliteDAOImpl");
        }
    }

    public static RankService getInstance() {
        if (instance == null) {
            throw new IllegalStateException("RankService 未初始化，请先调用 RankService.init(context)");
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
     * 获取指定难度的排行榜（已按分数降序、同分按时间升序）
     * @param difficulty 游戏难度
     */
    public List<PlayerRecord> getRankList(String difficulty) {
        return recordDAO.getRecordsByDifficulty(difficulty);
    }

    /**
     * 删除单条游戏记录
     */
    public void deleteGameRecord(String difficulty, PlayerRecord record) {
        recordDAO.deleteRecord(difficulty, record);
    }

    /**
     * 清空某个难度的所有记录
     */
    public void clearGameRecords(String difficulty) {
        recordDAO.clearRecords(difficulty);
    }
}
