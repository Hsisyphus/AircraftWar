package edu.hitsz.aircraft;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.application.Main;
import edu.hitsz.prop.observer.PropEffectObserver;
import edu.hitsz.strategy.ShootStrategy;
import java.util.List;

/**
 * 敌机抽象类，实现道具效果观察者接口
 * @author hitsz
 */
public abstract class EnemyAircraft extends AbstractAircraft implements PropEffectObserver {
    // 冰冻前的速度备份，用于恢复
    protected int freezeSavedSpeedX;
    protected int freezeSavedSpeedY;
    // 冰冻状态标记
    protected boolean isFrozen = false;

    public EnemyAircraft(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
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
        // 出屏销毁逻辑
        if (this.getLocationY() >= Main.WINDOW_HEIGHT + 100) {
            this.vanish();
        }
    }

    @Override
    public BaseBullet createBullet(int x, int y, int speedX, int speedY, int power) {
        return new EnemyBullet(x, y, speedX, speedY, power);
    }

    /**
     * 道具掉落抽象方法
     */
    public abstract String dropProp();

    // 速度setter同步备份，保证冰冻恢复的准确性
    @Override
    public void setSpeedX(int speedX) {
        super.setSpeedX(speedX);
        if (!isFrozen) {
            this.freezeSavedSpeedX = speedX;
        }
    }

    @Override
    public void setSpeedY(int speedY) {
        super.setSpeedY(speedY);
        if (!isFrozen) {
            this.freezeSavedSpeedY = speedY;
        }
    }

    // 炸弹事件默认实现，子类按需重写
    @Override
    public void onBombActive() {}

    // 冰冻事件默认实现，子类按需重写
    @Override
    public void onFreezeActive() {}

    /**
     * 从冰冻状态恢复
     */
    protected void recoverFromFreeze() {
        this.isFrozen = false;
        this.speedX = freezeSavedSpeedX;
        this.speedY = freezeSavedSpeedY;
    }
}