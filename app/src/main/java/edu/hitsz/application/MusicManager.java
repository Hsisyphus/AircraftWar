package edu.hitsz.application;

import android.util.Log;

/**
 * 全局音频管理器（课件「4.3 封装音频管理类」）。
 * <p>
 * 本步只落地「音乐开关」的状态与门面（实验三 · 实验内容 3），
 * 真正的播放实现（MediaPlayer / SoundPool）在下一步填入 —— 调用方代码不用改。
 */
public class MusicManager {

    private static final String TAG = "MusicManager";

    // 双重校验锁单例（与 Windows 版一致）
    private static volatile MusicManager instance;

    /** 音乐音效总开关，由难度选择页的 Switch 控制 */
    private volatile boolean soundEnabled = true;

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

    // ==================== 开关（实验内容 3：音乐开关）====================

    public boolean isSoundEnabled() {
        return soundEnabled;
    }

    public void setSoundEnabled(boolean enabled) {
        this.soundEnabled = enabled;
        Log.i(TAG, "音乐音效总开关：" + enabled);
    }

    // ==================== 背景音乐相关接口 ====================

    /** 播放普通游戏背景音乐（循环） */
    public void playNormalBgm() {
    }

    /** 停止普通背景音乐 */
    public void stopNormalBgm() {
    }

    /** 播放Boss专属背景音乐（循环），同时暂停普通 BGM */
    public void playBossBgm() {
    }

    /** 停止Boss背景音乐 */
    public void stopBossBgm() {
    }

    /** Boss击毁后，恢复普通背景音乐 */
    public void resumeBgmAfterBossDead() {
        stopBossBgm();
        playNormalBgm();
    }

    // ==================== 单次音效相关接口 ====================

    /** 子弹击中音效：敌机子弹击中英雄机 / 英雄机子弹击中敌机 */
    public void playBulletHit() {
    }

    /** 炸弹爆炸音效 */
    public void playBombExplosion() {
    }

    /** 道具生效音效 */
    public void playGetSupply() {
    }

    /** 游戏结束音效，自动停止所有bgm */
    public void playGameOver() {
        stopAllBgm();
    }

    // ==================== 工具方法 ====================

    /** 停止所有背景音乐 */
    public void stopAllBgm() {
        stopNormalBgm();
        stopBossBgm();
    }
}
