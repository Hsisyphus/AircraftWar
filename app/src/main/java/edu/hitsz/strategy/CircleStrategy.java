package edu.hitsz.strategy;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.bullet.BaseBullet;

import java.util.LinkedList;
import java.util.List;

public class CircleStrategy implements ShootStrategy {
    private final int power;
    private final int direction;
    private final int bulletNum; // 环射子弹数

    public CircleStrategy(int power, int direction, int bulletNum) {
        this.power = power;
        this.direction = direction;
        this.bulletNum = bulletNum;
    }

    @Override
    public List<BaseBullet> shoot(AbstractAircraft aircraft) {
        List<BaseBullet> res = new LinkedList<>();
        int x = aircraft.getLocationX();
        int y = aircraft.getLocationY();
        double angleStep = 2 * Math.PI / bulletNum;
        for (int i = 0; i < bulletNum; i++) {
            double angle = i * angleStep;
            int speedX = (int) (5 * Math.cos(angle));
            int speedY = (int) (5 * Math.sin(angle) * direction);
            res.add(aircraft.createBullet(x, y, speedX, speedY, power));
        }
        return res;
    }
}