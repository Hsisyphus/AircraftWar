package edu.hitsz.factory;
import edu.hitsz.aircraft.ElitePlusEnemy;
public class ElitePlusEnemyFactory extends EnemyFactory {
    @Override
    public ElitePlusEnemy createEnemy(int x, int y, int speedX, int speedY, int hp) {
        return new ElitePlusEnemy(x, y, speedX, speedY, hp);
    }
}
