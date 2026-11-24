package edu.hitsz.application;

import android.util.Log;

/**
 * 全局音频管理器。
 * <p>
 * 迁移说明：实验二不要求音效（实验三用 MediaPlayer + SoundPool 落地）。
 * 这里先把**方法签名完整保留**、内部空实现，好处是：
 * BombProp / HpProp / BaseGame 等所有调用方代码零改动，
 * 到实验三只需把这个类的方法体填上，不必回头改业务代码。
 * —— 这就是“保留接口、只换实现”的迁移策略。
 */
public class MusicManager {

    private static final String TAG = "MusicManager";

    // 双重校验锁单例（与 Windows 版一致）
    private static volatile MusicManager instance;

    private MusicManager() {}

    public static MusicManager getInstance() {
        if (instance == null) {
            synchronized (MusicManager.class) {
                if (instance == null) {
                    instance = new MusicManager();
                }
            }
        }
        return instance;
    }

    // ==================== 背景音乐相关接口（实验三实现）====================

    /** 播放普通游戏背景音乐（循环） */
    public void playNormalBgm() {
        Log.d(TAG, "playNormalBgm() 待实验三实现（MediaPlayer）");
    }

    /** 停止普通背景音乐 */
    public void stopNormalBgm() {
    }

    /** 播放Boss专属背景音乐（循环） */
    public void playBossBgm() {
        Log.d(TAG, "playBossBgm() 待实验三实现（MediaPlayer）");
    }

    /** 停止Boss背景音乐 */
    public void stopBossBgm() {
    }

    /** Boss击毁后，恢复普通背景音乐 */
    public void resumeBgmAfterBossDead() {
    }

    // ==================== 单次音效相关接口（实验三实现）====================

    /** 子弹击中敌机音效 */
    public void playBulletHit() {
        // 命中频率很高，实验三用 SoundPool 池化，这里留空以免刷屏
    }

    /** 炸弹爆炸音效 */
    public void playBombExplosion() {
    }

    /** 道具拾取/生效音效 */
    public void playGetSupply() {
    }

    /** 游戏结束音效，自动停止所有bgm */
    public void playGameOver() {
    }

    // ==================== 工具方法 ====================

    /** 停止所有背景音乐 */
    public void stopAllBgm() {
        stopNormalBgm();
        stopBossBgm();
    }
}
