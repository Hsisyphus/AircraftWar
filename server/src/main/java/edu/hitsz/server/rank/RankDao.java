package edu.hitsz.server.rank;

import java.util.List;

/**
 * 云排行榜存储接口（服务端侧的 DAO）。
 * <p>
 * 与客户端同一套思路：对外只暴露接口，换存储（文件 / SQLite / MySQL）只换实现类。
 */
public interface RankDao {

    /** 新增一条成绩 */
    void insert(RankRecord record);

    /** 按分数降序取前 limit 条；difficulty 为空表示不按难度过滤 */
    List<RankRecord> queryTop(String difficulty, int limit);
}
