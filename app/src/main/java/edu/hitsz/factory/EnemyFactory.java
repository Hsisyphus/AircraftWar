package edu.hitsz.factory;

import edu.hitsz.aircraft.EnemyAircraft;

public abstract class EnemyFactory {
    public abstract EnemyAircraft createEnemy(int x, int y, int speedX, int speedY, int hp);
}