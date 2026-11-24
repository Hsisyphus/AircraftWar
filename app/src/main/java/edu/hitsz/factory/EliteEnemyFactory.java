package edu.hitsz.factory;
import edu.hitsz.aircraft.EliteEnemy;
public class EliteEnemyFactory extends EnemyFactory {
    @Override
    public EliteEnemy createEnemy(int x, int y, int speedX, int speedY, int hp) {
        return new EliteEnemy(x, y, speedX, speedY, hp);
    }
}
