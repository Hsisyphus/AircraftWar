package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.strategy.SingleStraightStrategy;

/**
 * 火力道具计时任务：等待指定时长后恢复英雄机直射策略
 */
public class FirePropRunnable implements Runnable {
    private final HeroAircraft heroAircraft;
    private final long duration;
    private final String propType;
    // 新增：标记是否被新道具替换
    private volatile boolean isReplaced = false;

    public FirePropRunnable(HeroAircraft heroAircraft, long duration, String propType) {
        this.heroAircraft = heroAircraft;
        this.duration = duration;
        this.propType = propType;
    }

    // 新增：供外部调用，标记该线程被新道具替换
    public void markAsReplaced() {
        this.isReplaced = true;
    }

    @Override
    public void run() {
        try {
            Thread.sleep(duration);

            // 只有未被替换时，才恢复直射
            if (!isReplaced) {
                synchronized (heroAircraft.getLock()) {
                    heroAircraft.setShootStrategy(new SingleStraightStrategy(30, -1));
                    System.out.println(propType + "效果结束，恢复为直射弹道！");
                }
            }
        } catch (InterruptedException e) {
            // 如果是被新道具替换（isReplaced=true），不做任何恢复操作
            if (!isReplaced) {
                synchronized (heroAircraft.getLock()) {
                    heroAircraft.setShootStrategy(new SingleStraightStrategy(30, -1));
                    System.out.println(propType + "效果被中断，恢复为直射弹道！");
                }
            } else {
                System.out.println(propType + "效果被新道具覆盖！");
            }
            Thread.currentThread().interrupt();
        }
    }
}