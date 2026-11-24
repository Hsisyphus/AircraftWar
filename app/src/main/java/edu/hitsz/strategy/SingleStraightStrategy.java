package edu.hitsz.strategy;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.bullet.BaseBullet;

import java.util.List;

public class SingleStraightStrategy implements ShootStrategy {
    private final int power;
    private final int direction; // 1向下(敌机)，-1向上(英雄)

    public SingleStraightStrategy(int power, int direction) {
        this.power = power;
        this.direction = direction;
    }

    @Override
    public List<BaseBullet> shoot(AbstractAircraft aircraft) {
        int x = aircraft.getLocationX();
        int y = aircraft.getLocationY() + direction * 2;
        int speedX = 0;
        int speedY = aircraft.getSpeedY() + direction * 5;
        return List.of(aircraft.createBullet(x, y, speedX, speedY, power));
    }
}