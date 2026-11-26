package edu.hitsz.music;

import android.content.Context;
import android.media.MediaPlayer;
import android.util.Log;

/**
 * 用 MediaPlayer 播放**长音频**（游戏 BGM、Boss BGM）。
 * <p>
 * 对照课件 p19「4.1 MediaPlayer」：
 * 本地资源用 {@code MediaPlayer.create()} 静态方法，把「构造 + setDataSource + prepare」三步合并，
 * 直接拿到可播放实例；循环播放用 {@code setLooping(true)}；暂停/恢复用 {@code pause()/start()}；
 * 彻底释放用 {@code release()}。
 */
public class MyMediaPlayer {

    private static final String TAG = "MyMediaPlayer";

    private final Context appContext;
    private MediaPlayer player;
    /** 当前是否处于暂停状态（pause 之后可以直接 start 恢复） */
    private boolean paused = false;

    public MyMediaPlayer(Context context) {
        // 用 ApplicationContext，避免被长生命周期的播放器持有 Activity（课件坑⑤）
        this.appContext = context.getApplicationContext();
    }

    /**
     * 播放指定资源。会先停掉当前音频再播新的。
     *
     * @param resId res/raw 下的音频资源
     * @param loop  是否循环
     */
    public void play(int resId, boolean loop) {
        stop();
        try {
            player = MediaPlayer.create(appContext, resId);
            if (player == null) {
                Log.w(TAG, "MediaPlayer.create 返回 null，资源：" + resId);
                return;
            }
            player.setLooping(loop);
            player.start();
            paused = false;
            Log.d(TAG, "开始播放：" + resId + " loop=" + loop);
        } catch (Exception e) {
            Log.e(TAG, "播放失败：" + resId, e);
            stop();
        }
    }

    /** 暂停（课件 p19：pause 之后可以直接 start 恢复） */
    public void pause() {
        if (player != null && player.isPlaying()) {
            player.pause();
            paused = true;
        }
    }

    /** 从暂停恢复 */
    public void resume() {
        if (player != null && paused) {
            player.start();
            paused = false;
        }
    }

    /**
     * 停止并彻底释放。
     * 课件 p19 提醒：stop() 之后不能直接 start()，必须重新 prepare()，
     * 所以这里干脆停止 + release，下次播放重新 create。
     */
    public void stop() {
        if (player != null) {
            try {
                player.stop();
            } catch (IllegalStateException e) {
                // 已经 stop 过或未 prepare，忽略
            }
            player.release();
            player = null;
        }
        paused = false;
    }

    public boolean isPlaying() {
        return player != null && player.isPlaying();
    }
}
