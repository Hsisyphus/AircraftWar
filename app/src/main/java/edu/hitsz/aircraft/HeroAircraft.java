package edu.hitsz.aircraft;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.HeroBullet;
import edu.hitsz.prop.FirePropRunnable; // 新增导入
import edu.hitsz.strategy.SingleStraightStrategy;

public class HeroAircraft extends AbstractAircraft {
    private HeroAircraft(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootStrategy = new SingleStraightStrategy(30, -1);
    }

    private static class HeroAircraftInstanceHolder {
        private static final HeroAircraft INSTANCE = new HeroAircraft(0, 0, 0, 0, 100);
    }

    public static HeroAircraft getInstance() {
        return HeroAircraftInstanceHolder.INSTANCE;
    }

    // ========== 修改：同时存储 Thread 和 Runnable ==========
    private Thread firePropThread;
    private FirePropRunnable firePropRunnable; // 新增：存储 Runnable 引用
    private final Object lock = new Object();

    public Object getLock() {
        return lock;
    }

    public Thread getFirePropThread() {
        return firePropThread;
    }

    public void setFirePropThread(Thread firePropThread) {
        this.firePropThread = firePropThread;
    }

    // 新增：Runnable 的 getter/setter
    public FirePropRunnable getFirePropRunnable() {
        return firePropRunnable;
    }

    public void setFirePropRunnable(FirePropRunnable firePropRunnable) {
        this.firePropRunnable = firePropRunnable;
    }

    public void reset(int locationX, int locationY, int speedX, int speedY, int hp) {
        this.setLocation(locationX, locationY);
        this.speedX = speedX;
        this.speedY = speedY;
        this.hp = hp;
        this.maxHp = hp;
        this.isValid = true;
        this.shootStrategy = new SingleStraightStrategy(30, -1);

        // 重置时中断线程（游戏结束，需要恢复）
        if (firePropThread != null && firePropThread.isAlive()) {
            // 注意：reset 时不标记为 replaced，让它正常恢复
            firePropThread.interrupt();
        }
        firePropThread = null;
        firePropRunnable = null;
    }

    @Override
    public void forward() {
        // 英雄机由鼠标控制
    }

    @Override
    public BaseBullet createBullet(int x, int y, int speedX, int speedY, int power) {
        return new HeroBullet(x, y, speedX, speedY, power);
    }

    public void increaseHp(int addHp) {
        this.hp = Math.min(this.hp + addHp, this.maxHp);
    }
}