package edu.hitsz.aircraft;

import android.os.Handler;
import android.os.Looper;

import edu.hitsz.strategy.ScatterStrategy;

/**
 * 精锐敌机
 * <p>
 * 迁移说明：javax.swing.Timer -> Handler.postDelayed，冰冻时长保持 3s。
 *
 * @author hitsz
 */
public class ElitePlusEnemy extends EnemyAircraft {

    /** 冰冻时长，与原版 new Timer(3000, ...) 一致 */
    private static final long FREEZE_MILLIS = 3000L;

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    public ElitePlusEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootStrategy = new ScatterStrategy(15, 1);
    }

    @Override
    public String dropProp() {
        return Math.random() < 0.5 ? "SuperFireProp" : null;
    }

    // 炸弹：直接坠毁
    @Override
    public void onBombActive() {
        if (!notValid()) {
            this.vanish();
        }
    }

    // 冰冻：静止3s后恢复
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
