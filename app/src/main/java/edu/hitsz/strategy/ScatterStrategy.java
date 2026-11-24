package edu.hitsz.strategy;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.bullet.BaseBullet;

import java.util.LinkedList;

import java.util.List;

public class ScatterStrategy implements ShootStrategy {
    private final int power;
    private final int direction;
    private final int bulletNum = 5; // 散射5颗子弹

    public ScatterStrategy(int power, int direction) {
        this.power = power;
        this.direction = direction;
    }

    @Override
    public List<BaseBullet> shoot(AbstractAircraft aircraft) {
        List<BaseBullet> res = new LinkedList<>();
        int x = aircraft.getLocationX();
        int y = aircraft.getLocationY() + direction * 2;
        int baseSpeedY = aircraft.getSpeedY() + direction * 5;
        for (int i = 0; i < bulletNum; i++) {
            int speedX = (i - 2) * 2; // 横向速度梯度
            int speedY = baseSpeedY;
            res.add(aircraft.createBullet(x + (i*2 - bulletNum +1)*10, y, speedX, speedY, power));
        }
        return res;
    }
}
