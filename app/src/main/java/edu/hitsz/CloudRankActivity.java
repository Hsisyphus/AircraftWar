package edu.hitsz;

import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import edu.hitsz.net.CloudRankClient;
import edu.hitsz.net.NetConfig;
import edu.hitsz.rank.PlayerRecord;
import edu.hitsz.rank.RankService;

/**
 * 云排行榜（实验五 · 其他网络功能：云排行榜）。
 * <p>
 * 与实验四的本地榜对比着看，正好体现课件 p6/p7 的选型：
 * <ul>
 *   <li>本地榜（Data 在沙箱 SQLite）→ 自定义 {@code BaseAdapter}（行内有删除按钮，需要交互）；</li>
 *   <li>云榜单（Data 在服务端，页面只读）→ {@link ArrayAdapter}（纯文字单列，不需要交互）。</li>
 * </ul>
 * 网络请求全部走 {@link CloudRankClient}：子线程发请求、回调切回主线程再刷列表。
 */
public class CloudRankActivity extends AppCompatActivity {

    private static final String TAG = "CloudRankActivity";

    public static final String EXTRA_DIFFICULTY = DifficultySelectActivity.EXTRA_DIFFICULTY;

    private String difficulty = DifficultySelectActivity.DIFFICULTY_EASY;

    private final List<String> rows = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cloud_rank);

        RankService.init(getApplicationContext());

        String extra = getIntent().getStringExtra(EXTRA_DIFFICULTY);
        if (extra != null && !extra.isEmpty()) {
            difficulty = extra;
        }
        tvStatus = findViewById(R.id.tvCloudStatus);
        ((TextView) findViewById(R.id.tvCloudTitle)).setText("云排行榜 · " + difficulty.toUpperCase());

        ListView listView = findViewById(R.id.lvCloud);
        // 课件 p7：纯文字单列列表用 ArrayAdapter 最省事
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, rows);
        listView.setAdapter(adapter);

        findViewById(R.id.btnCloudRefresh).setOnClickListener(v -> loadCloudRank());
        findViewById(R.id.btnCloudUpload).setOnClickListener(v -> uploadLocalBest());
        findViewById(R.id.btnCloudBack).setOnClickListener(v -> finish());

        loadCloudRank();
    }

    /** GET /api/ranks：拉取云端榜单（服务端已按分数降序） */
    private void loadCloudRank() {
        tvStatus.setText("加载中…（" + NetConfig.httpBase(this) + "）");
        CloudRankClient.fetchTop(NetConfig.httpBase(this), difficulty, 20,
                new CloudRankClient.Callback<List<CloudRankClient.CloudRecord>>() {
                    @Override
                    public void onSuccess(List<CloudRankClient.CloudRecord> data) {
                        rows.clear();
                        int rank = 1;
                        for (CloudRankClient.CloudRecord r : data) {
                            rows.add(rank++ + ".  " + r.name + "    " + r.score + "    " + r.time);
                        }
                        adapter.notifyDataSetChanged();
                        tvStatus.setText(data.isEmpty()
                                ? "云端暂无记录，可点「上传本机最高分」"
                                : "来自服务端，共 " + data.size() + " 条");
                        Log.i(TAG, "云榜单已刷新：" + data.size() + " 条");
                    }

                    @Override
                    public void onError(String message) {
                        tvStatus.setText(message + "\n（先确认 PC 上已运行 gradlew :server:run）");
                        Toast.makeText(CloudRankActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }

    /** POST /api/ranks：把本机该难度的最高分上传到云端 */
    private void uploadLocalBest() {
        List<PlayerRecord> local = RankService.getInstance().getRankList(difficulty);
        if (local.isEmpty()) {
            Toast.makeText(this, "本机还没有 " + difficulty + " 难度的成绩", Toast.LENGTH_SHORT).show();
            return;
        }
        PlayerRecord best = local.get(0);
        tvStatus.setText("上传中：" + best.getPlayerName() + " / " + best.getScore());
        CloudRankClient.upload(NetConfig.httpBase(this), best.getPlayerName(), best.getScore(), difficulty,
                new CloudRankClient.Callback<String>() {
                    @Override
                    public void onSuccess(String data) {
                        Toast.makeText(CloudRankActivity.this, "上传成功，正在刷新…", Toast.LENGTH_SHORT).show();
                        loadCloudRank();
                    }

                    @Override
                    public void onError(String message) {
                        tvStatus.setText(message);
                        Toast.makeText(CloudRankActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }
}
