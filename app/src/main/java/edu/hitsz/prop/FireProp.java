package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.application.MusicManager;
import edu.hitsz.strategy.ScatterStrategy;

public class FireProp extends AbstractProp {
    // 散射道具持续时长：5秒（5000毫秒）
    private static final long FIRE_PROP_DURATION = 5000;

    public FireProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void active(HeroAircraft heroAircraft) {
        MusicManager.getInstance().playGetSupply();
        // 先获取旧的线程和Runnable（从HeroAircraft直接拿，无需从Thread获取）
        Thread oldThread = heroAircraft.getFirePropThread();
        FirePropRunnable oldRunnable = heroAircraft.getFirePropRunnable();

        // 加锁切换为散射策略，保证线程安全
        synchronized (heroAircraft.getLock()) {
            heroAircraft.setShootStrategy(new ScatterStrategy(30, -1));
            System.out.println("FireSupply active! 切换为散射弹道，持续" + FIRE_PROP_DURATION/1000 + "秒");
        }

        // 优雅中断旧线程：先标记为被替换，再中断
        if (oldThread != null && oldThread.isAlive() && oldRunnable != null) {
            oldRunnable.markAsReplaced();
            oldThread.interrupt();
        }

        // 启动新的计时线程
        FirePropRunnable newRunnable = new FirePropRunnable(heroAircraft, FIRE_PROP_DURATION, "散射火力道具");
        Thread newThread = new Thread(newRunnable);

        // 更新HeroAircraft中的引用
        heroAircraft.setFirePropRunnable(newRunnable);
        heroAircraft.setFirePropThread(newThread);

        newThread.start();
    }
}