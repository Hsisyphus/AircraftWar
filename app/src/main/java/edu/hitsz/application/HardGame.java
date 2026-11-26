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
 * 困难难度游戏（模板方法模式的具体子类），从 Windows 版 HardGame 迁入。
 * <p>
 * 规则与 Windows 版一致：同屏最多 12 架敌机、刷怪/射击周期 15；
 * Boss 分数达 30 触发，且**每次触发血量递增**（500 + 200 × 生成次数）；每 80 分难度系数 +0.15。
 */
public class HardGame extends BaseGame {

    /** Boss 基础血量 */
    private static final int BOSS_BASE_HP = 500;
    /** Boss 每次生成的额外血量 */
    private static final int BOSS_HP_INCREMENT = 200;
    /** Boss 生成的基础分数阈值 */
    private static final int BOSS_SPAWN_BASE_SCORE = 30;

    /** 难度递增系数 */
    private double difficultyFactor = 1.0;
    /** Boss 已生成次数（血量随次数递增） */
    private int bossSpawnCount = 0;

    public HardGame(Context context) {
        super(context);
    }

    @Override
    protected void initDifficultyParams() {
        this.enemyMaxNumber = 12;
        this.enemySpawnCycle = 15;
        this.shootCycle = 15;
        this.currentBossSpawnScore = BOSS_SPAWN_BASE_SCORE;
        this.difficultyFactor = 1.0;
        this.bossSpawnCount = 0;
    }

    @Override
    protected void initBackground() {
        this.currentBackground = ImageManager.BACKGROUND_IMAGE3;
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

        if (prob < 0.20) {
            factory = new MobEnemyFactory();
            speedX = 0;
            speedY = (int) (10 * difficultyFactor);
            hp = (int) (30 * difficultyFactor);
        } else if (prob < 0.40) {
            factory = new EliteEnemyFactory();
            speedX = (int) (Math.random() * 3) - 1;
            speedY = (int) (9 * difficultyFactor);
            hp = (int) (60 * difficultyFactor);
        } else if (prob < 0.70) {
            factory = new ElitePlusEnemyFactory();
            speedX = (int) (Math.random() * 3) - 1;
            speedY = (int) (8 * difficultyFactor);
            hp = (int) (100 * difficultyFactor);
        } else {
            factory = new SpeedEnemyFactory();
            speedX = (int) (Math.random() * 3) - 1;
            speedY = (int) (12 * difficultyFactor);
            hp = (int) (50 * difficultyFactor);
        }

        EnemyAircraft enemy = factory.createEnemy(x, y, speedX, speedY, hp);
        registerEnemy(enemy);
    }

    @Override
    protected void spawnBoss() {
        int bossHp = BOSS_BASE_HP + bossSpawnCount * BOSS_HP_INCREMENT;
        BossEnemy boss = new BossEnemy(LOGIC_W / 2, 100, 3, 0, bossHp);
        registerEnemy(boss);
        bossSpawnCount++;
        MusicManager.getInstance().playBossBgm();
    }

    @Override
    protected boolean checkBossSpawnCondition() {
        return score >= currentBossSpawnScore && !bossSpawned;
    }

    @Override
    protected void updateDifficulty() {
        if (score % 80 == 0 && score > 0) {
            difficultyFactor += 0.15;
            this.enemySpawnCycle = Math.max(10, 15 - (difficultyFactor - 1) * 3);
            this.shootCycle = Math.max(10, 15 - (difficultyFactor - 1) * 3);
            this.currentBossSpawnScore += 400;
        }
    }
}
