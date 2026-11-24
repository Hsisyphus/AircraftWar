package edu.hitsz;

import android.os.Bundle;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.application.EasyGame;

/**
 * 程序入口。
 * <p>
 * 迁移说明（Windows -> Android）：
 * <ul>
 *   <li>Windows 版入口是 Main.main() 里 new DifficultySelectFrame()；
 *       Android 没有 main 方法，入口是本 Activity（LAUNCHER）。</li>
 *   <li>实验二先按课件示例直接加载简单模式：setContentView(new EasyGame(this))，
 *       难度选择页面与页面跳转留到实验三。</li>
 *   <li>游戏画面用 SurfaceView 而不是 layout 里的普通 View。</li>
 * </ul>
 */
public class MainActivity extends AppCompatActivity {

    private EasyGame game;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 游戏过程中不要锁屏
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        // 加载游戏画面（自定义 SurfaceView）
        game = new EasyGame(this);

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
