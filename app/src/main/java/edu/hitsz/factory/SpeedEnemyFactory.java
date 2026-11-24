package edu.hitsz.factory;
import edu.hitsz.aircraft.SpeedEnemy;
public class SpeedEnemyFactory extends EnemyFactory {
    @Override
    public SpeedEnemy createEnemy(int x, int y, int speedX, int speedY, int hp) {
        return new SpeedEnemy(x, y, speedX, speedY, hp);
    }
}