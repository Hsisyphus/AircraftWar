package edu.hitsz;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import edu.hitsz.rank.PlayerRecord;
import edu.hitsz.rank.RankService;

/**
 * 排行榜页面（实验四 · 实验内容 1/2/3：开发页面、展示数据、删除数据）。
 * <p>
 * 严格照课件 p10「ListView 用法四步」：
 * ①找到布局中的 ListView → ②初始化数据源 → ③创建 Adapter 实例绑定数据源
 * → ④把 Adapter 绑到 ListView（{@code lvRank.setAdapter(adapter)}）。
 * <p>
 * 删除后按课件 p4 的 ③ 做「同步移除数据源 + 刷新列表」：
 * 数据源 remove 之后调 {@code adapter.notifyDataSetChanged()}。
 */
public class RankActivity extends AppCompatActivity {

    /** 从游戏页传进来的难度 */
    public static final String EXTRA_DIFFICULTY = DifficultySelectActivity.EXTRA_DIFFICULTY;

    private String difficulty = DifficultySelectActivity.DIFFICULTY_EASY;

    private ListView lvRank;
    private TextView tvEmpty;
    private List<PlayerRecord> records;
    private RankAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rank);

        String extra = getIntent().getStringExtra(EXTRA_DIFFICULTY);
        if (extra != null && !extra.isEmpty()) {
            difficulty = extra;
        }
        // 从游戏页跳过来时已经初始化过，这里是幂等兜底（直接打开排行榜也能用）
        RankService.init(getApplicationContext());

        ((TextView) findViewById(R.id.tvRankTitle)).setText("排行榜 · " + difficulty.toUpperCase());

        // ① 找到布局中的 ListView
        lvRank = findViewById(R.id.lvRank);
        tvEmpty = findViewById(R.id.tvEmpty);

        // ② 初始化数据源（已按分数降序、同分按时间升序）
        records = new ArrayList<>(RankService.getInstance().getRankList(difficulty));

        // ③ 创建 Adapter 实例，绑定数据源
        adapter = new RankAdapter(this, records, this::onDeleteClicked);

        // ④ 把 Adapter 绑定到 ListView
        lvRank.setAdapter(adapter);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        // 实验五：进云排行榜（数据来自服务端 HTTP 接口）
        findViewById(R.id.btnCloud).setOnClickListener(v -> {
            Intent intent = new Intent(this, CloudRankActivity.class);
            intent.putExtra(CloudRankActivity.EXTRA_DIFFICULTY, difficulty);
            startActivity(intent);
        });
        findViewById(R.id.btnClear).setOnClickListener(v -> confirmClear());

        refreshEmptyHint();
    }

    /** 课件 p4 的 ③：点击行末删除按钮 → 移除数据源 → 刷新列表 */
    private void onDeleteClicked(PlayerRecord record) {
        RankService.getInstance().deleteGameRecord(difficulty, record);
        records.remove(record);
        adapter.notifyDataSetChanged();
        refreshEmptyHint();
        Toast.makeText(this, "已删除：" + record.getPlayerName(), Toast.LENGTH_SHORT).show();
    }

    private void confirmClear() {
        if (records.isEmpty()) {
            Toast.makeText(this, "当前没有记录", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("清空排行榜")
                .setMessage("确定清空 " + difficulty.toUpperCase() + " 难度的全部记录？")
                .setNegativeButton("取消", null)
                .setPositiveButton("清空", (dialog, which) -> {
                    RankService.getInstance().clearGameRecords(difficulty);
                    records.clear();
                    adapter.notifyDataSetChanged();
                    refreshEmptyHint();
                })
                .show();
    }

    private void refreshEmptyHint() {
        boolean empty = records.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        lvRank.setVisibility(empty ? View.GONE : View.VISIBLE);
    }
}
