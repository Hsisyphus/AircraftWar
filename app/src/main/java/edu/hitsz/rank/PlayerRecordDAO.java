package edu.hitsz.rank;
import java.util.List;

/**
 * 玩家记录DAO接口，定义数据访问规范
 */
public interface PlayerRecordDAO {
    /**
     * 新增一条游戏记录
     * @param record 玩家记录
     */
    void addRecord(PlayerRecord record);

    /**
     * 根据难度获取所有游戏记录
     * @param difficulty 游戏难度
     * @return 排序后的记录列表
     */
    List<PlayerRecord> getRecordsByDifficulty(String difficulty);

    /**
     * 清空指定难度的所有记录
     * @param difficulty 游戏难度
     */
    void clearRecords(String difficulty);

    /**
     * 新增：删除指定难度的单条记录
     * @param difficulty 游戏难度
     * @param record 要删除的玩家记录
     */
    void deleteRecord(String difficulty, PlayerRecord record);
}