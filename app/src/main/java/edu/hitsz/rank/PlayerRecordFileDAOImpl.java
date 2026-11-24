package edu.hitsz.rank;
import java.io.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 基于文件的DAO实现类
 * 每个难度对应独立的存储文件，实现数据分离
 */
public class PlayerRecordFileDAOImpl implements PlayerRecordDAO {
    // 存储文件根路径
    private static final String BASE_PATH = "./rank_data/";

    public PlayerRecordFileDAOImpl() {
        // 初始化存储目录
        File dir = new File(BASE_PATH);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    // 获取对应难度的文件路径
    private String getFilePath(String difficulty) {
        return BASE_PATH + difficulty + ".dat";
    }

    @Override
    public void addRecord(PlayerRecord record) {
        List<PlayerRecord> records = getRecordsByDifficulty(record.getDifficulty());
        records.add(record);
        // 排序后写入文件
        Collections.sort(records);
        writeRecordsToFile(record.getDifficulty(), records);
    }

    @Override
    @SuppressWarnings("unchecked")
    // 说明：这里把反序列化结果强转为 List<PlayerRecord>，是 Windows 版沿用的写法。
    // 真正消除该警告的做法是改用 JSON/Room 的显式 schema，留到实验四做本地存储时一并整改。
    public List<PlayerRecord> getRecordsByDifficulty(String difficulty) {
        File file = new File(getFilePath(difficulty));
        if (!file.exists()) {
            return new ArrayList<>();
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            return (List<PlayerRecord>) ois.readObject();
        } catch (EOFException e) {
            // 文件为空返回空列表
            return new ArrayList<>();
        } catch (IOException | ClassNotFoundException e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    @Override
    public void clearRecords(String difficulty) {
        File file = new File(getFilePath(difficulty));
        if (file.exists()) {
            file.delete();
        }
    }

    // 新增：实现单条记录删除
    @Override
    public void deleteRecord(String difficulty, PlayerRecord record) {
        List<PlayerRecord> records = getRecordsByDifficulty(difficulty);
        records.remove(record);
        writeRecordsToFile(difficulty, records);
    }

    // 将记录写入文件
    private void writeRecordsToFile(String difficulty, List<PlayerRecord> records) {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(getFilePath(difficulty)))) {
            oos.writeObject(records);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}