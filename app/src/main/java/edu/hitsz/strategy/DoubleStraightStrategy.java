package edu.hitsz.strategy;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.bullet.BaseBullet;

import java.util.LinkedList;
import java.util.List;

public class DoubleStraightStrategy implements ShootStrategy {
    private final int power;
    private final int direction;

    public DoubleStraightStrategy(int power, int direction) {
        this.power = power;
        this.direction = direction;
    }

    @Override
    public List<BaseBullet> shoot(AbstractAircraft aircraft) {
        List<BaseBullet> res = new LinkedList<>();
        int x = aircraft.getLocationX();
        int y = aircraft.getLocationY() + direction * 2;
        int speedX = 0;
        int speedY = aircraft.getSpeedY() + direction * 5;
        res.add(aircraft.createBullet(x - 10, y, speedX, speedY, power));
        res.add(aircraft.createBullet(x + 10, y, speedX, speedY, power));
        return res;
    }
}
