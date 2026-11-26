package edu.hitsz.application;

import android.content.Context;

import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.aircraft.EnemyAircraft;
import edu.hitsz.factory.EliteEnemyFactory;
import edu.hitsz.factory.ElitePlusEnemyFactory;
import edu.hitsz.factory.EnemyFactory;
import edu.hitsz.factory.MobEnemyFactory;
import edu.hitsz.factory.SpeedEnemyFactory;

/**
 * 普通难度游戏（模板方法模式的具体子类），从 Windows 版 NormalGame 迁入。
 * <p>
 * 规则与 Windows 版一致：同屏最多 10 架敌机、刷怪周期 20、射击周期 20；
 * 有 Boss（血量固定 500，分数达 50 触发）；每 100 分难度系数 +0.1。
 * <p>
 * 与 Windows 版的差别只有两处（都是迁移必须）：
 * 1. 继承的是 SurfaceView 子类 BaseGame，不再是 JPanel；
 * 2. 刷怪/刷 Boss 统一走父类的 registerEnemy()，保证敌机与 Boss 都被注册成
 *    炸弹/冰冻事件的观察者（Windows 版子类这里漏了注册）。
 */
public class NormalGame extends BaseGame {

    private static final String TAG = "NormalGame";

    /** Boss 固定血量 */
    private static final int BOSS_FIXED_HP = 500;
    /** Boss 生成的基础分数阈值 */
    private static final int BOSS_SPAWN_BASE_SCORE = 50;

    /** 难度递增系数 */
    private double difficultyFactor = 1.0;

    public NormalGame(Context context) {
        super(context);
    }

    @Override
    protected void initDifficultyParams() {
        this.enemyMaxNumber = 10;
        this.enemySpawnCycle = 20;
        this.shootCycle = 20;
        this.currentBossSpawnScore = BOSS_SPAWN_BASE_SCORE;
        this.difficultyFactor = 1.0;
    }

    @Override
    protected void initBackground() {
        this.currentBackground = ImageManager.BACKGROUND_IMAGE2;
    }

    @Override
    protected void spawnRandomEnemy() {
        int x = (int) (Math.random() * (LOGIC_W - ImageManager.MOB_ENEMY_IMAGE.getWidth()));
        int y = (int) (Math.random() * LOGIC_H * 0.05);
        double prob = Math.random();
        EnemyFactory factory;
        int speedX;
        int speedY;
        int hp;

        if (prob < 0.30) {
            factory = new MobEnemyFactory();
            speedX = 0;
            speedY = (int) (10 * difficultyFactor);
            hp = (int) (30 * difficultyFactor);
        } else if (prob < 0.55) {
            factory = new EliteEnemyFactory();
            speedX = (int) (Math.random() * 3) - 1;
            speedY = (int) (8 * difficultyFactor);
            hp = (int) (60 * difficultyFactor);
        } else if (prob < 0.75) {
            factory = new ElitePlusEnemyFactory();
            speedX = (int) (Math.random() * 3) - 1;
            speedY = (int) (6 * difficultyFactor);
            hp = (int) (100 * difficultyFactor);
        } else {
            factory = new SpeedEnemyFactory();
            speedX = (int) (Math.random() * 3) - 1;
            speedY = (int) (10 * difficultyFactor);
            hp = (int) (50 * difficultyFactor);
        }

        EnemyAircraft enemy = factory.createEnemy(x, y, speedX, speedY, hp);
        registerEnemy(enemy);
    }

    @Override
    protected void spawnBoss() {
        BossEnemy boss = new BossEnemy(LOGIC_W / 2, 100, 3, 0, BOSS_FIXED_HP);
        registerEnemy(boss);
        MusicManager.getInstance().playBossBgm();
    }

    @Override
    protected boolean checkBossSpawnCondition() {
        return score >= currentBossSpawnScore && !bossSpawned;
    }

    @Override
    protected void updateDifficulty() {
        if (score % 100 == 0 && score > 0) {
            difficultyFactor += 0.1;
            this.enemySpawnCycle = Math.max(15, 20 - (difficultyFactor - 1) * 2);
            this.currentBossSpawnScore += 500;
        }
    }
}
