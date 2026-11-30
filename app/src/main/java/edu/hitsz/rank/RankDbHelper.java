package edu.hitsz.rank;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * 排行榜数据库帮助类（实验四 · 课件 p15「SQLiteOpenHelper」）。
 * <p>
 * 课件要点：管理数据库创建与版本升级；{@code onCreate()} 首次创建时建表，
 * {@code onUpgrade()} 版本号升高时做迁移；数据库文件落在
 * {@code data/data/[App包名]/databases/rank.db}，默认私有。
 * <p>
 * 与课件示例的差异（有意为之，写清楚便于答辩）：
 * 1. 课件建表是 {@code _id INTEGER PRIMARY KEY}，这里加 {@code AUTOINCREMENT}，
 *    否则 insert 不传 _id 时主键会是 NULL；
 * 2. 课件表只有 name/score/time，这里多一列 {@code difficulty} —— 我们的排行榜是
 *    「每种难度各一张榜」，必须在库里区分难度，否则跨难度的成绩会混在一起。
 */
public class RankDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "rank.db";
    public static final int DB_VERSION = 1;

    public static final String TABLE = "rank";
    public static final String COL_ID = "_id";
    public static final String COL_NAME = "name";
    public static final String COL_SCORE = "score";
    public static final String COL_TIME = "time";
    public static final String COL_DIFFICULTY = "difficulty";

    public RankDbHelper(Context context) {
        // 课件 p15：super(context, DB_NAME, null, DB_VERSION)
        super(context, DB_NAME, null, DB_VERSION);
    }

    /** 首次创建数据库时调用，执行建表 SQL */
    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + TABLE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + COL_NAME + " TEXT NOT NULL,"
                + COL_SCORE + " INTEGER NOT NULL,"
                + COL_TIME + " TEXT NOT NULL,"
                + COL_DIFFICULTY + " TEXT NOT NULL)";
        db.execSQL(sql);
    }

    /** 数据库版本升级时调用（课件示例就是 DROP 后重建） */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }
}
