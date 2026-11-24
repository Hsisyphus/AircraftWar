package edu.hitsz.aircraft;

import edu.hitsz.strategy.NoShootStrategy;

/**
 * 普通敌机
 * @author hitsz
 */
public class MobEnemy extends EnemyAircraft {
    public MobEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootStrategy = new NoShootStrategy();
    }

    @Override
    public String dropProp() {
        return Math.random() < 0.1 ? "HpProp" : null;
    }


    @Override
    public void onBombActive() {
        System.out.println("普通敌机收到炸弹事件，执行坠毁！");
        if (!notValid()) {
            this.vanish();
        }
    }

    // 冰冻：永久静止
    @Override
    public void onFreezeActive() {
        if (!notValid() && !isFrozen) {
            this.isFrozen = true;
            this.speedX = 0;
            this.speedY = 0;
        }
    }
}