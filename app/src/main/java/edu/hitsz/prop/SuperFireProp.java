package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.application.MusicManager;
import edu.hitsz.strategy.CircleStrategy;

public class SuperFireProp extends AbstractProp {
    // 超级环射道具持续时长：8秒（8000毫秒）
    private static final long SUPER_FIRE_PROP_DURATION = 8000;

    public SuperFireProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void active(HeroAircraft heroAircraft) {
        MusicManager.getInstance().playGetSupply();
        // 先获取旧的线程和Runnable
        Thread oldThread = heroAircraft.getFirePropThread();
        FirePropRunnable oldRunnable = heroAircraft.getFirePropRunnable();

        // 加锁切换为环射策略
        synchronized (heroAircraft.getLock()) {
            heroAircraft.setShootStrategy(new CircleStrategy(30, -1, 16));
            System.out.println("SuperFireSupply active! 切换为环射弹道，持续" + SUPER_FIRE_PROP_DURATION/1000 + "秒");
        }

        // 优雅中断旧线程
        if (oldThread != null && oldThread.isAlive() && oldRunnable != null) {
            oldRunnable.markAsReplaced();
            oldThread.interrupt();
        }

        // 启动新线程
        FirePropRunnable newRunnable = new FirePropRunnable(heroAircraft, SUPER_FIRE_PROP_DURATION, "超级环射火力道具");
        Thread newThread = new Thread(newRunnable);

        heroAircraft.setFirePropRunnable(newRunnable);
        heroAircraft.setFirePropThread(newThread);
        newThread.start();
    }
}