package edu.hitsz;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.Log;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.application.BaseGame;
import edu.hitsz.application.EasyGame;
import edu.hitsz.application.HardGame;
import edu.hitsz.application.NormalGame;
import edu.hitsz.net.BattleClient;
import edu.hitsz.rank.RankService;

/**
 * 游戏页（课件 p30 思考题里叫 GameActivity，本工程沿用实验二就有的 MainActivity 命名，职责相同）。
 * <p>
 * <ul>
 *   <li>入口：由 {@link DifficultySelectActivity} 通过显式 Intent 启动；</li>
 *   <li>难度：从 Intent 的 extra 取（课件 p17 putExtra / getStringExtra）；</li>
 *   <li>游戏结束：按课件 p30–p32 的写法，子线程的 BaseGame 通过 {@link Message}
 *       把「游戏结束」发给本页（主线程）创建的 {@link Handler}，由 handleMessage 处理。
 *       这就回答了课件的思考题「游戏结束时如何跳转到排行榜页面」——换页面/弹窗必须回主线程做。</li>
 * </ul>
 */
public class MainActivity extends AppCompatActivity implements BattleClient.Listener {

    private static final String TAG = "MainActivity";

    /** 实验五：是否为联机对战（由 BattleActivity 配对成功后传入） */
    public static final String EXTRA_ONLINE = "online";

    /** 实验五：联机时的昵称 */
    public static final String EXTRA_NICKNAME = "nickname";

    /** 昵称为空时的默认值 */
    private static final String DEFAULT_PLAYER_NAME = "玩家";

    /** 记住上一次输入的昵称，省得每局都敲 */
    private String lastPlayerName = DEFAULT_PLAYER_NAME;

    private BaseGame game;

    /** 联机模式标记 */
    private boolean online = false;

    /** 联机模式下"等待对手结束"的弹窗 */
    private AlertDialog waitingDialog;

    /** 当前难度，默认简单模式（直接启动本页时兜底） */
    private String difficulty = DifficultySelectActivity.DIFFICULTY_EASY;

    /**
     * 课件 p32：在主线程 Activity 中创建 Handler 类的对象，重写 handleMessage() 方法。
     * 系统自动为 UI 线程初始化了 Looper，所以直接用 Looper.getMainLooper()。
     */
    private final Handler mHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(@NonNull Message msg) {
            if (msg.what == BaseGame.MSG_GAME_OVER) {
                // msg.arg1 携带了本局得分
                showGameOverDialog(msg.arg1);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 实验四：排行榜服务需要一个 Context 才能拿到沙箱目录 / 数据库，先初始化
        RankService.init(getApplicationContext());

        // 游戏过程中不要锁屏
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        // 课件 p17：接收上一个页面 putExtra 传过来的难度
        String extra = getIntent().getStringExtra(DifficultySelectActivity.EXTRA_DIFFICULTY);
        if (extra != null && !extra.isEmpty()) {
            difficulty = extra;
        }

        // 实验五：联机对战模式（由 BattleActivity 配对成功后带过来）
        online = getIntent().getBooleanExtra(EXTRA_ONLINE, false);
        String nick = getIntent().getStringExtra(EXTRA_NICKNAME);
        if (nick != null && !nick.isEmpty()) {
            lastPlayerName = nick;
        }
        if (online) {
            // 联机固定普通难度，双方节奏一致；监听器交给本页收结算结果
            difficulty = DifficultySelectActivity.DIFFICULTY_NORMAL;
            BattleClient.getInstance().setListener(this);
        }
        Log.i(TAG, "本局难度：" + difficulty + (online ? "（联机对战）" : "（单机）"));

        // 按难度创建对应的游戏实现类（模板方法模式的具体子类）
        game = createGame(difficulty);

        // 实验五：联机模式 —— HUD 显示对手分数，分数变化实时上报
        game.setOnline(online);

        // 把主线程的 Handler 交给游戏线程，游戏结束时由它 sendMessage 回来
        game.setGameOverHandler(mHandler);

        setContentView(game);

        // ⚠️ 顺序不能颠倒：沉浸式全屏必须放在 setContentView() 之后。
        // 原因：PhoneWindow 的 DecorView 是在 setContentView() 时才创建的，
        // 在此之前调用 getWindow().getInsetsController() 会走到
        // PhoneWindow.getInsetsController() -> getDecorView().getWindowInsetsController()，
        // 而 getDecorView() 此时返回 null，于是抛 NullPointerException，
        // 表现为「装上但一启动就闪退」（RuntimeException: Unable to start activity）。
        // 这个坑是在真机（应用宝 Androws 环境）上实际踩到并用 logcat 堆栈定位的。
        WindowInsetsController controller = getWindow().getInsetsController();
        if (controller != null) {
            controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
            controller.setSystemBarsBehavior(
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
    }

    /** 按难度字符串创建对应的游戏对象 */
    private BaseGame createGame(String difficulty) {
        switch (difficulty) {
            case DifficultySelectActivity.DIFFICULTY_HARD:
                return new HardGame(this);
            case DifficultySelectActivity.DIFFICULTY_NORMAL:
                return new NormalGame(this);
            case DifficultySelectActivity.DIFFICULTY_EASY:
            default:
                return new EasyGame(this);
        }
    }

    /**
     * 游戏结束弹窗（在主线程执行）。
     * <p>
     * 实验四接入：弹窗里输入昵称 → 通过 {@link RankService} 存进数据库 → 跳排行榜页面。
     * 课件 p30 那道思考题「游戏结束时如何跳转到排行榜页面」到这里就闭环了：
     * 子线程发消息（BaseGame L625）→ 主线程 handleMessage → 这里 startActivity(RankActivity)。
     */
    private void showGameOverDialog(int score) {
        Log.i(TAG, "handleMessage 收到游戏结束消息，得分：" + score);

        // 实验五：联机模式下不走"存排行榜"，而是上报阵亡、等对手也结束，由服务端结算
        if (online) {
            showOnlineGameOver(score);
            return;
        }

        EditText nameInput = new EditText(this);
        nameInput.setHint("输入你的昵称");
        nameInput.setText(lastPlayerName);
        nameInput.setSelection(nameInput.getText().length());

        new AlertDialog.Builder(this)
                .setTitle("游戏结束")
                .setMessage("本局得分：" + score + "\n难度：" + difficulty)
                .setView(nameInput)
                .setCancelable(false)
                .setPositiveButton("保存并看排行榜", (dialog, which) -> {
                    String name = nameInput.getText().toString().trim();
                    if (name.isEmpty()) {
                        name = DEFAULT_PLAYER_NAME;
                    }
                    lastPlayerName = name;
                    RankService.getInstance().addGameRecord(name, score, difficulty);
                    Log.i(TAG, "已保存成绩：" + name + " / " + score + " / " + difficulty);

                    Intent intent = new Intent(this, RankActivity.class);
                    intent.putExtra(RankActivity.EXTRA_DIFFICULTY, difficulty);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("再来一局", (dialog, which) -> recreate())
                .show();
    }

    // ==================================================================
    // 实验五 · 联机对战：阵亡上报、等待对手、结算展示
    // ==================================================================

    /** 自己先死了：告诉服务端，然后等对手也死（服务端两方都死才结算） */
    private void showOnlineGameOver(int score) {
        BattleClient client = BattleClient.getInstance();
        Log.i(TAG, "联机模式本局结束，上报阵亡，得分：" + score);
        client.sendDead();

        if (isFinishing() || isDestroyed()) {
            return;
        }
        waitingDialog = new AlertDialog.Builder(this)
                .setTitle("本局结束")
                .setMessage("你的得分：" + score + "\n对手：" + client.getRivalName()
                        + "（当前 " + client.getRivalScore() + " 分）\n\n等待对手也结束…")
                .setCancelable(false)
                .create();
        waitingDialog.show();
    }

    /** 服务端结算到达：双方最终分数 + 胜负（课件 p4：两方都死亡，页面同步展示最终分数） */
    private void showBattleResult(int myScore, int rivalScore, boolean win, boolean draw) {
        if (!online) {
            return;
        }
        if (waitingDialog != null) {
            waitingDialog.dismiss();
            waitingDialog = null;
        }
        String rival = BattleClient.getInstance().getRivalName();
        String title = draw ? "平局" : (win ? "你赢了" : "你输了");
        Log.i(TAG, "对战结算：" + myScore + " vs " + rivalScore + " -> " + title);

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage("你（" + BattleClient.getInstance().getYouName() + "）：" + myScore
                        + "\n" + rival + "：" + rivalScore)
                .setCancelable(false)
                .setPositiveButton("返回大厅", (dialog, which) -> {
                    BattleClient.getInstance().disconnect();
                    finish();
                })
                .show();
    }

    // ================== BattleClient.Listener（回调都在主线程） ==================

    @Override
    public void onWaiting() {
    }

    @Override
    public void onStart(String you, String rival) {
        // 对局已经在本页进行中，重复 START 只记日志
        Log.i(TAG, "START：" + you + " vs " + rival);
    }

    @Override
    public void onRivalScore(int score) {
        // HUD 每帧直接读 BattleClient.getRivalScore()，这里只记日志，避免多余 UI 操作
        Log.d(TAG, "对手分数更新：" + score);
    }

    @Override
    public void onRivalDead(String name, int score) {
        Log.i(TAG, "对手阵亡：" + name + " 得分=" + score);
    }

    @Override
    public void onRivalLeft(String name) {
        if (!online || isFinishing()) {
            return;
        }
        if (waitingDialog != null) {
            waitingDialog.dismiss();
            waitingDialog = null;
        }
        new AlertDialog.Builder(this)
                .setTitle("对战中段")
                .setMessage(name + " 已离开，本局不再结算")
                .setCancelable(false)
                .setPositiveButton("返回大厅", (dialog, which) -> finish())
                .show();
    }

    @Override
    public void onResult(int myScore, int rivalScore, boolean win, boolean draw) {
        showBattleResult(myScore, rivalScore, win, draw);
    }

    @Override
    public void onError(String message) {
        Log.w(TAG, "网络错误：" + message);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 回到前台：若 Surface 仍有效则恢复绘制线程与 BGM
        if (game != null) {
            game.resumeGame();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // 切到后台：停掉绘制线程、暂停 BGM，避免后台空转耗电
        if (game != null) {
            game.pauseGame();
        }
    }
}
