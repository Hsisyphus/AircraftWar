package edu.hitsz.bullet;

import android.os.Handler;
import android.os.Looper;

import edu.hitsz.prop.observer.PropEffectObserver;

/**
 * 敌机子弹，实现道具效果观察者接口
 * <p>
 * 迁移说明：原版用 javax.swing.Timer 做“冰冻 5s 后恢复”，
 * Android 改为 Handler.postDelayed。
 *
 * @Author hitsz
 */
public class EnemyBullet extends BaseBullet implements PropEffectObserver {

    /** 冰冻时长，与原版 new Timer(5000, ...) 一致 */
    private static final long FREEZE_MILLIS = 5000L;

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    // 冰冻前的速度备份
    private int freezeSavedSpeedX;
    private int freezeSavedSpeedY;
    // 冰冻状态标记
    private boolean isFrozen = false;

    public EnemyBullet(int locationX, int locationY, int speedX, int speedY, int power) {
        super(locationX, locationY, speedX, speedY, power);
        this.freezeSavedSpeedX = speedX;
        this.freezeSavedSpeedY = speedY;
    }

    @Override
    public void forward() {
        // 冰冻状态下禁止移动
        if (isFrozen) {
            return;
        }
        super.forward();
    }

    // 炸弹事件：子弹直接消失
    @Override
    public void onBombActive() {
        this.vanish();
    }

    // 冰冻事件：静止5s后恢复
    @Override
    public void onFreezeActive() {
        if (isFrozen || notValid()) {
            return;
        }
        this.isFrozen = true;
        // 备份当前速度并置0
        this.freezeSavedSpeedX = this.speedX;
        this.freezeSavedSpeedY = this.speedY;
        this.speedX = 0;
        this.speedY = 0;

        // 原版用 Swing Timer 保证线程安全，这里换成主线程 Handler，语义等价
        MAIN_HANDLER.postDelayed(() -> {
            if (!notValid()) {
                recoverFromFreeze();
            }
        }, FREEZE_MILLIS);
    }

    /**
     * 从冰冻状态恢复
     */
    private void recoverFromFreeze() {
        this.isFrozen = false;
        this.speedX = freezeSavedSpeedX;
        this.speedY = freezeSavedSpeedY;
    }
}
