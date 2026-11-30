package edu.hitsz.rank;

import android.content.Context;
import android.util.Log;

import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 基于文件的 DAO 实现（实验四 · 文件存储）。
 * <p>
 * 迁移说明：Windows 版把成绩存在工程目录下的 {@code ./rank_data/} 里，
 * Android 上当前工作目录不可写，必须落到**应用私有沙箱**：
 * 课件 p11 明确要求「存储路径不要硬编码，通过 context.getFilesDir() 获取沙箱中文件存储的路径
 * （data/data/[App包名]/files）」。
 * <p>
 * 每个难度一个文件，实现数据分离（沿用 Windows 版设计）。
 */
public class PlayerRecordFileDAOImpl implements PlayerRecordDAO {

    private static final String TAG = "RankFileDAO";

    /** 沙箱下的子目录：files/rank_data/ */
    private static final String SUB_DIR = "rank_data";

    private final File baseDir;

    public PlayerRecordFileDAOImpl(Context context) {
        // 课件 p11：用 getFilesDir() 拿沙箱路径，不用硬编码
        this.baseDir = new File(context.getApplicationContext().getFilesDir(), SUB_DIR);
        if (!baseDir.exists() && !baseDir.mkdirs()) {
            Log.w(TAG, "创建排行榜目录失败：" + baseDir.getAbsolutePath());
        }
    }

    private File fileOf(String difficulty) {
        return new File(baseDir, difficulty + ".dat");
    }

    @Override
    public void addRecord(PlayerRecord record) {
        List<PlayerRecord> records = getRecordsByDifficulty(record.getDifficulty());
        records.add(record);
        Collections.sort(records);
        writeRecordsToFile(record.getDifficulty(), records);
    }

    @Override
    @SuppressWarnings("unchecked")
    // 说明：反序列化强转是 Windows 版沿用的写法；实验四改用 SQLite 实现后，
    // 这条路只作为「文件存储」的对照实现保留（课件 p14 讲了文件存储的局限）。
    public List<PlayerRecord> getRecordsByDifficulty(String difficulty) {
        File file = fileOf(difficulty);
        if (!file.exists()) {
            return new ArrayList<>();
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            return (List<PlayerRecord>) ois.readObject();
        } catch (EOFException e) {
            return new ArrayList<>();
        } catch (IOException | ClassNotFoundException e) {
            Log.e(TAG, "读取排行榜文件失败", e);
            return new ArrayList<>();
        }
    }

    @Override
    public void clearRecords(String difficulty) {
        File file = fileOf(difficulty);
        if (file.exists() && !file.delete()) {
            Log.w(TAG, "删除排行榜文件失败：" + file.getAbsolutePath());
        }
    }

    @Override
    public void deleteRecord(String difficulty, PlayerRecord record) {
        List<PlayerRecord> records = getRecordsByDifficulty(difficulty);
        records.remove(record);
        writeRecordsToFile(difficulty, records);
    }

    private void writeRecordsToFile(String difficulty, List<PlayerRecord> records) {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(fileOf(difficulty)))) {
            oos.writeObject(records);
        } catch (IOException e) {
            Log.e(TAG, "写入排行榜文件失败", e);
        }
    }
}
