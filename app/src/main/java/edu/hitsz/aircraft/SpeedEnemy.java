package edu.hitsz.aircraft;

import android.os.Handler;
import android.os.Looper;

import edu.hitsz.strategy.DoubleStraightStrategy;

/**
 * 高速敌机（王牌敌机）
 * <p>
 * 迁移说明：javax.swing.Timer -> Handler.postDelayed，冰冻时长保持 5s。
 * <p>
 * 已知遗留问题（保持与 Windows 版行为一致，不在本次实验范围内修改）：
 * 这里把速度减半并置 isFrozen = true，但父类 EnemyAircraft.forward() 开头就
 * if (isFrozen) return，因此“减速”实际表现为“完全静止”。
 *
 * @author hitsz
 */
public class SpeedEnemy extends EnemyAircraft {

    /** 冰冻时长，与原版 new Timer(5000, ...) 一致 */
    private static final long FREEZE_MILLIS = 5000L;

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    public SpeedEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootStrategy = new DoubleStraightStrategy(12, 1);
    }

    @Override
    public String dropProp() {
        return Math.random() < 0.4 ? "BombProp" : null;
    }

    // 炸弹：固定掉血50点
    @Override
    public void onBombActive() {
        if (!notValid()) {
            this.decreaseHp(50);
        }
    }

    // 冰冻：减速5s后恢复
    @Override
    public void onFreezeActive() {
        if (!notValid() && !isFrozen) {
            this.isFrozen = true;
            this.freezeSavedSpeedX = this.speedX;
            this.freezeSavedSpeedY = this.speedY;
            this.speedX = freezeSavedSpeedX / 2;
            this.speedY = freezeSavedSpeedY / 2;

            MAIN_HANDLER.postDelayed(() -> {
                if (!notValid()) {
                    recoverFromFreeze();
                }
            }, FREEZE_MILLIS);
        }
    }
}
