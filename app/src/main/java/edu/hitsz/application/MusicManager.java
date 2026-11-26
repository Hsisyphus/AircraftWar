package edu.hitsz.application;

import android.content.Context;
import android.util.Log;

import edu.hitsz.R;
import edu.hitsz.music.MyMediaPlayer;
import edu.hitsz.music.MySoundPool;

/**
 * 全局音频管理器（课件 p21「4.3 封装音频管理类」）。
 * <p>
 * 分工按课件：<b>MediaPlayer 放 BGM</b>（普通 BGM + Boss BGM），<b>SoundPool 放音效</b>。
 * 好处也和课件一致：音频逻辑与 Activity 解耦、符合单一职责、资源统一管理、后续扩展灵活。
 * <p>
 * 业务代码（BaseGame、HpProp、BombProp…）只调本类的方法，完全不知道底层用的是哪个播放器。
 */
public class MusicManager {

    private static final String TAG = "MusicManager";

    // 双重校验锁单例
    private static volatile MusicManager instance;

    /** 音乐音效总开关，由难度选择页的 Switch 控制 */
    private volatile boolean soundEnabled = true;

    private MyMediaPlayer bgmPlayer;
    private MyMediaPlayer bossBgmPlayer;
    private MySoundPool soundPool;
    private volatile boolean initialized = false;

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

    /**
     * 初始化播放器，全局只需一次。由 BaseGame.surfaceCreated 调用（那时才有 Context）。
     */
    public synchronized void init(Context context) {
        if (initialized) {
            return;
        }
        Context app = context.getApplicationContext();
        bgmPlayer = new MyMediaPlayer(app);
        bossBgmPlayer = new MyMediaPlayer(app);
        soundPool = new MySoundPool(app);
        initialized = true;
        Log.i(TAG, "音频初始化完成（MediaPlayer×2 + SoundPool）");
    }

    // ==================== 开关（实验内容 3：音乐开关）====================

    public boolean isSoundEnabled() {
        return soundEnabled;
    }

    public void setSoundEnabled(boolean enabled) {
        this.soundEnabled = enabled;
        if (!enabled) {
            stopAllBgm();
        }
        Log.i(TAG, "音乐音效总开关：" + enabled);
    }

    // ==================== 背景音乐（MediaPlayer）====================

    /** 播放普通游戏背景音乐（循环） */
    public void playNormalBgm() {
        if (!initialized || !soundEnabled) {
            return;
        }
        bgmPlayer.play(R.raw.bgm, true);
    }

    /** 停止普通背景音乐 */
    public void stopNormalBgm() {
        if (bgmPlayer != null) {
            bgmPlayer.stop();
        }
    }

    /**
     * 播放 Boss 专属背景音乐（循环）。
     * 课件 p22 明确要求：<b>Boss 机背景音乐出现时，要暂停游戏背景音乐</b> —— 所以先停普通 BGM。
     */
    public void playBossBgm() {
        stopNormalBgm();
        if (!initialized || !soundEnabled) {
            return;
        }
        bossBgmPlayer.play(R.raw.bgm_boss, true);
    }

    /** 停止 Boss 背景音乐 */
    public void stopBossBgm() {
        if (bossBgmPlayer != null) {
            bossBgmPlayer.stop();
        }
    }

    /** Boss 击毁后恢复普通背景音乐 */
    public void resumeBgmAfterBossDead() {
        stopBossBgm();
        playNormalBgm();
    }

    /** 切到后台时暂停 BGM（保留播放进度） */
    public void pauseBgm() {
        if (bgmPlayer != null) {
            bgmPlayer.pause();
        }
        if (bossBgmPlayer != null) {
            bossBgmPlayer.pause();
        }
    }

    /** 回到前台时恢复 BGM */
    public void resumeBgm() {
        if (!soundEnabled) {
            return;
        }
        if (bgmPlayer != null) {
            bgmPlayer.resume();
        }
        if (bossBgmPlayer != null) {
            bossBgmPlayer.resume();
        }
    }

    // ==================== 音效（SoundPool）====================

    /** 子弹击中：敌机子弹击中英雄机 / 英雄机子弹击中敌机（课件 p23 给了两个时机） */
    public void playBulletHit() {
        playEffect(R.raw.bullet_hit);
    }

    /** 炸弹爆炸：英雄机和炸弹道具碰撞时 */
    public void playBombExplosion() {
        playEffect(R.raw.bomb_explosion);
    }

    /** 道具生效：英雄机和非炸弹道具碰撞时 */
    public void playGetSupply() {
        playEffect(R.raw.get_supply);
    }

    /** 游戏结束：先停 BGM 再播音效 */
    public void playGameOver() {
        stopAllBgm();
        playEffect(R.raw.game_over);
    }

    private void playEffect(int resId) {
        if (!initialized || !soundEnabled) {
            return;
        }
        soundPool.play(resId);
    }

    // ==================== 工具方法 ====================

    /** 停止所有背景音乐 */
    public void stopAllBgm() {
        stopNormalBgm();
        stopBossBgm();
    }
}
