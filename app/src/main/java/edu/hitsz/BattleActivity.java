package edu.hitsz;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.net.BattleClient;
import edu.hitsz.net.NetConfig;

/**
 * 联机对战大厅（实验五 · 联机对战）。
 * <p>
 * 流程对应课件 p4 的需求：填昵称 → 连接服务端（{@code Socket}，后台线程）→
 * 进入等待队列 → 服务端凑齐两人下发 {@code START} → 直接进入对局页。
 * <p>
 * 所有网络回调都由 {@link BattleClient} 切回主线程后才到这里，
 * 所以这里可以放心改 UI（课件 p13 硬约束②）。
 */
public class BattleActivity extends AppCompatActivity implements BattleClient.Listener {

    private static final String TAG = "BattleActivity";

    private TextView tvStatus;
    private EditText etNick;
    private EditText etHost;
    private Button btnConnect;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_battle);

        tvStatus = findViewById(R.id.tvStatus);
        etNick = findViewById(R.id.etNick);
        etHost = findViewById(R.id.etHost);
        btnConnect = findViewById(R.id.btnConnect);

        // 记住上一次填的地址（真机联机时换成 PC 的局域网 IP）
        etHost.setText(NetConfig.getHost(this));
        etHost.setSelection(etHost.getText().length());

        BattleClient.getInstance().setListener(this);

        btnConnect.setOnClickListener(v -> connect());
        findViewById(R.id.btnBattleBack).setOnClickListener(v -> {
            BattleClient.getInstance().disconnect();
            finish();
        });
    }

    private void connect() {
        String host = etHost.getText().toString().trim();
        String nick = etNick.getText().toString().trim();
        if (host.isEmpty()) {
            Toast.makeText(this, "请填写服务端地址", Toast.LENGTH_SHORT).show();
            return;
        }
        if (nick.isEmpty()) {
            nick = "玩家";
        }
        NetConfig.setHost(this, host);
        btnConnect.setEnabled(false);
        updateStatus("正在连接 " + host + ":" + NetConfig.BATTLE_PORT + " …");

        BattleClient client = BattleClient.getInstance();
        if (client.isConnected()) {
            // 已经连着（比如从对局返回大厅），直接重发 JOIN 重新匹配
            client.disconnect();
        }
        client.connect(host, NetConfig.BATTLE_PORT, nick, this);
    }

    private void updateStatus(String text) {
        tvStatus.setText(text);
        Log.i(TAG, "状态：" + text);
    }

    // ================== BattleClient.Listener（都在主线程） ==================

    @Override
    public void onWaiting() {
        btnConnect.setEnabled(false);
        updateStatus("已连接服务端，等待对手加入…（再开一个客户端即可配对）");
    }

    @Override
    public void onStart(String you, String rival) {
        updateStatus("配对成功：" + you + " VS " + rival + "，进入对局");
        Toast.makeText(this, "对手：" + rival, Toast.LENGTH_SHORT).show();

        // 实验五：联机对战固定普通难度，保证双方节奏一致
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(DifficultySelectActivity.EXTRA_DIFFICULTY,
                DifficultySelectActivity.DIFFICULTY_NORMAL);
        intent.putExtra(MainActivity.EXTRA_ONLINE, true);
        intent.putExtra(MainActivity.EXTRA_NICKNAME, you);
        startActivity(intent);
        finish();
    }

    @Override
    public void onRivalScore(int score) {
        // 大厅阶段不需要展示，进游戏后由 HUD 直接读 BattleClient
    }

    @Override
    public void onRivalDead(String name, int score) {
    }

    @Override
    public void onRivalLeft(String name) {
        btnConnect.setEnabled(true);
        updateStatus("对手已离开，可重新匹配");
        Toast.makeText(this, name + " 已离开", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onResult(int myScore, int rivalScore, boolean win, boolean draw) {
    }

    @Override
    public void onError(String message) {
        btnConnect.setEnabled(true);
        updateStatus("连接失败：" + message);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 只有回调还挂在本页时才解绑（配对成功后已把监听交给 MainActivity）
        if (BattleClient.getInstance().getListener() == this) {
            BattleClient.getInstance().setListener(null);
        }
    }
}
