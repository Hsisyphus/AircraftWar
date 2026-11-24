package edu.hitsz.aircraft;

import android.os.Handler;
import android.os.Looper;

import edu.hitsz.strategy.SingleStraightStrategy;

/**
 * 精英敌机
 * <p>
 * 迁移说明：原版用 javax.swing.Timer 做“冰冻 4s 后恢复”，
 * Android 无 Swing，改为 Handler.postDelayed（等价的最小改动）。
 *
 * @author hitsz
 */
public class EliteEnemy extends EnemyAircraft {

    /** 冰冻时长，与原版 new Timer(4000, ...) 一致 */
    private static final long FREEZE_MILLIS = 4000L;

    /** 进程内共享一个主线程 Handler，避免每次结冰都新建 */
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    public EliteEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootStrategy = new SingleStraightStrategy(10, 1);
    }

    @Override
    public String dropProp() {
        return Math.random() < 0.3 ? "FireProp" : null;
    }

    // 炸弹：直接坠毁
    @Override
    public void onBombActive() {
        if (!notValid()) {
            this.vanish();
        }
    }

    // 冰冻：静止4s后恢复
    @Override
    public void onFreezeActive() {
        if (!notValid() && !isFrozen) {
            this.isFrozen = true;
            this.freezeSavedSpeedX = this.speedX;
            this.freezeSavedSpeedY = this.speedY;
            this.speedX = 0;
            this.speedY = 0;

            MAIN_HANDLER.postDelayed(() -> {
                if (!notValid()) {
                    recoverFromFreeze();
                }
            }, FREEZE_MILLIS);
        }
    }
}
