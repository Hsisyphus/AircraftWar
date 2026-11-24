package edu.hitsz.factory;
import edu.hitsz.aircraft.MobEnemy;
public class MobEnemyFactory extends EnemyFactory {
    @Override
    public MobEnemy createEnemy(int x, int y, int speedX, int speedY, int hp) {
        return new MobEnemy(x, y, speedX, speedY, hp);
    }
}
