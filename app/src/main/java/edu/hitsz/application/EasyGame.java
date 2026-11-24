package edu.hitsz.application;

import edu.hitsz.aircraft.EnemyAircraft;
import edu.hitsz.factory.MobEnemyFactory;

/**
 * 简单难度游戏（模板方法模式的具体子类）。
 * <p>
 * 规则与 Windows 版 EasyGame 完全一致：
 * 屏幕最多 8 架敌机、生成周期 25 帧、射击周期 25 帧、不生成 Boss、只刷普通敌机。
 * <p>
 * 与 Windows 版的差异只有两处，都是平台/结构原因：
 * 1. 不再继承 JPanel，改为继承 SurfaceView 的基类 BaseGame；
 * 2. 刷怪时调用父类的 registerEnemy()，保证敌机同时被注册为
 * 炸弹/冰冻事件的观察者（Windows 版这里漏了注册，见 BaseGame 的说明）。
 *
 * @author hitsz
 */
public class EasyGame extends BaseGame {

    public EasyGame(android.content.Context context) {
        super(context);
    }

    @Override
    protected void initDifficultyParams() {
        this.enemyMaxNumber = 8;        // 敌机最大数量少
        this.enemySpawnCycle = 25;      // 敌机生成周期长
        this.shootCycle = 25;           // 射击周期长
        this.currentBossSpawnScore = Integer.MAX_VALUE; // 无 Boss
    }

    @Override
    protected void initBackground() {
        this.currentBackground = ImageManager.BACKGROUND_IMAGE;
    }

    @Override
    protected void spawnRandomEnemy() {
        // 仅生成普通敌机
        int x = (int) (Math.random() * (LOGIC_W - ImageManager.MOB_ENEMY_IMAGE.getWidth()));
        int y = (int) (Math.random() * LOGIC_H * 0.05);
        EnemyAircraft enemy = new MobEnemyFactory().createEnemy(x, y, 0, 8, 30);
        registerEnemy(enemy);
    }
}
