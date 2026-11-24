package edu.hitsz.aircraft;

import edu.hitsz.strategy.CircleStrategy;
import java.util.Random;

/**
 * Boss敌机
 * @author hitsz
 */
public class BossEnemy extends EnemyAircraft {
    private static final Random random = new Random();
    private final int leftBound = 50;
    private final int rightBound = edu.hitsz.application.Main.WINDOW_WIDTH - 50;

    public BossEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootStrategy = new CircleStrategy(20, 1, 20);
    }

    @Override
    public void forward() {
        if (isFrozen) return;
        super.forward();
        this.setLocation(this.getLocationX(), 100);
        if (this.getLocationX() <= leftBound || this.getLocationX() >= rightBound) {
            this.speedX = -this.speedX;
        }
    }

    @Override
    public String dropProp() {
        String[] props = {"HpProp", "FireProp", "SuperFireProp", "BombProp", "FreezeProp"};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            sb.append(props[random.nextInt(props.length)]);
            if (i < 2) sb.append(",");
        }
        return sb.toString();
    }

    // Boss不受炸弹影响
    @Override
    public void onBombActive() {}

    // Boss不受冰冻影响
    @Override
    public void onFreezeActive() {}
}