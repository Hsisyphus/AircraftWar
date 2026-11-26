package edu.hitsz;

import android.os.Bundle;
import android.util.Log;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.application.BaseGame;
import edu.hitsz.application.EasyGame;
import edu.hitsz.application.HardGame;
import edu.hitsz.application.NormalGame;

/**
 * 游戏页（课件 p30 思考题里叫 GameActivity，本工程沿用实验二就有的 MainActivity 命名，职责相同）。
 * <p>
 * 迁移说明（Windows -> Android）：
 * <ul>
 *   <li>Windows 版入口是 Main.main() 里 new DifficultySelectFrame()；Android 的入口是
 *       {@link DifficultySelectActivity}，本页由它通过显式 Intent 启动。</li>
 *   <li>难度参数由 Intent 的 extra 传进来（课件 p17：putExtra / getStringExtra）。</li>
 *   <li>游戏画面用 SurfaceView 而不是 layout 里的普通 View。</li>
 * </ul>
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private BaseGame game;

    /** 当前难度，默认简单模式（直接启动本页时兜底） */
    private String difficulty = DifficultySelectActivity.DIFFICULTY_EASY;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 游戏过程中不要锁屏
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        // 课件 p17：接收上一个页面 putExtra 传过来的难度
        String extra = getIntent().getStringExtra(DifficultySelectActivity.EXTRA_DIFFICULTY);
        if (extra != null && !extra.isEmpty()) {
            difficulty = extra;
        }
        Log.i(TAG, "本局难度：" + difficulty);

        // 按难度创建对应的游戏实现类（模板方法模式的具体子类）
        game = createGame(difficulty);

        // 游戏结束的回调发生在绘制子线程，必须 runOnUiThread 切回主线程才能弹 UI
        game.setGameOverListener(score -> runOnUiThread(() ->
                Toast.makeText(MainActivity.this,
                        "游戏结束，得分：" + score + "（点击屏幕重新开始）",
                        Toast.LENGTH_SHORT).show()));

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

    @Override
    protected void onResume() {
        super.onResume();
        // 回到前台：若 Surface 仍有效则恢复绘制线程
        if (game != null) {
            game.resumeGame();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // 切到后台：停掉绘制线程，避免后台空转耗电、也避免 Surface 失效后还在 lockCanvas
        if (game != null) {
            game.pauseGame();
        }
    }
}
