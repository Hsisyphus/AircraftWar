package edu.hitsz.rank;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 基于 SQLite 的 DAO 实现（实验四 · 实验内容 4「改用 SQLite 数据库存储排行榜数据」）。
 * <p>
 * 课件 p14 的改造思路：「文件存储与数据库存储对外提供**同一套 DAO 接口**，
 * 只需替换实现类，Activity 与 Adapter 无需改动」—— 本类与
 * {@link PlayerRecordFileDAOImpl} 实现同一个 {@link PlayerRecordDAO}，
 * 换存储只改 {@code RankService} 里一行 new。
 * <p>
 * 课件 p16「数据库 CRUD」的四个方法都用到了：
 * insert / query（ORDER BY score DESC）/ delete，批量写入用事务。
 */
public class PlayerRecordSqliteDAOImpl implements PlayerRecordDAO {

    private static final String TAG = "RankSqliteDAO";

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final RankDbHelper helper;

    public PlayerRecordSqliteDAOImpl(Context context) {
        this.helper = new RankDbHelper(context.getApplicationContext());
    }

    /** 新增一条记录（内部走单元素事务，与批量写入同一套逻辑） */
    @Override
    public void addRecord(PlayerRecord record) {
        addRecords(Collections.singletonList(record));
    }

    /**
     * 批量写入：课件 p16 的「事务」一行 —— beginTransaction → setTransactionSuccessful → endTransaction，
     * 既提速又保证一致性。
     */
    public void addRecords(List<PlayerRecord> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            for (PlayerRecord r : records) {
                ContentValues values = new ContentValues();
                values.put(RankDbHelper.COL_NAME, r.getPlayerName());
                values.put(RankDbHelper.COL_SCORE, r.getScore());
                values.put(RankDbHelper.COL_TIME, r.getGameTime().format(FMT));
                values.put(RankDbHelper.COL_DIFFICULTY, r.getDifficulty());
                long rowId = db.insert(RankDbHelper.TABLE, null, values);
                if (rowId == -1) {
                    Log.w(TAG, "插入失败：" + r.getPlayerName());
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /**
     * 查询某难度的排行榜：orderBy 直接传 "score DESC, time ASC" 得到榜单顺序（课件 p16）。
     * Cursor 用完必须 close()。
     */
    @Override
    public List<PlayerRecord> getRecordsByDifficulty(String difficulty) {
        List<PlayerRecord> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = db.query(
                RankDbHelper.TABLE,
                null,
                RankDbHelper.COL_DIFFICULTY + "=?",
                new String[]{difficulty},
                null,
                null,
                RankDbHelper.COL_SCORE + " DESC, " + RankDbHelper.COL_TIME + " ASC");
        try {
            while (cursor.moveToNext()) {
                String name = cursor.getString(cursor.getColumnIndexOrThrow(RankDbHelper.COL_NAME));
                int score = cursor.getInt(cursor.getColumnIndexOrThrow(RankDbHelper.COL_SCORE));
                String time = cursor.getString(cursor.getColumnIndexOrThrow(RankDbHelper.COL_TIME));
                list.add(new PlayerRecord(name, score, LocalDateTime.parse(time, FMT), difficulty));
            }
        } catch (Exception e) {
            Log.e(TAG, "查询排行榜失败", e);
        } finally {
            cursor.close();
        }
        return list;
    }

    /** 清空某难度的所有记录 */
    @Override
    public void clearRecords(String difficulty) {
        SQLiteDatabase db = helper.getWritableDatabase();
        int rows = db.delete(RankDbHelper.TABLE,
                RankDbHelper.COL_DIFFICULTY + "=?",
                new String[]{difficulty});
        Log.i(TAG, "清空难度 " + difficulty + " 的记录 " + rows + " 条");
    }

    /**
     * 删除单条记录：用「姓名+分数+时间+难度」定位，与文件实现的
     * {@code PlayerRecord.equals()} 判定口径一致。
     */
    @Override
    public void deleteRecord(String difficulty, PlayerRecord record) {
        SQLiteDatabase db = helper.getWritableDatabase();
        int rows = db.delete(RankDbHelper.TABLE,
                RankDbHelper.COL_NAME + "=? AND " + RankDbHelper.COL_SCORE + "=? AND "
                        + RankDbHelper.COL_TIME + "=? AND " + RankDbHelper.COL_DIFFICULTY + "=?",
                new String[]{
                        record.getPlayerName(),
                        String.valueOf(record.getScore()),
                        record.getGameTime().format(FMT),
                        difficulty
                });
        if (rows <= 0) {
            Log.w(TAG, "未删除任何记录：" + record.getPlayerName());
        }
    }
}
