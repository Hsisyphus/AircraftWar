package edu.hitsz.music;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.util.Log;

import java.util.HashMap;
import java.util.Map;

import edu.hitsz.R;

/**
 * 用 SoundPool 播放**短音效**（子弹击中、炸弹爆炸、道具生效、游戏结束）。
 * <p>
 * 对照课件 p20「4.2 SoundPool」：预加载解码、延迟低、支持并发播放；
 * 构造用 {@code new SoundPool.Builder().setAudioAttributes(...).setMaxStreams(n).build()}；
 * 加载用 {@code load(context, R.raw.xxx, 1)}，播放用 {@code play(soundId, 音量, 音量, 优先级, 循环, 速率)}。
 * <p>
 * 这里在构造时就把 4 个音效全部 load 好（池化），游戏中只调 play，不重复解码。
 */
public class MySoundPool {

    private static final String TAG = "MySoundPool";

    /** 同时可播放的流数量 */
    private static final int MAX_STREAMS = 6;

    private final SoundPool soundPool;
    /** resId -> soundId 的映射 */
    private final Map<Integer, Integer> soundIdMap = new HashMap<>();

    public MySoundPool(Context context) {
        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        soundPool = new SoundPool.Builder()
                .setAudioAttributes(attributes)
                .setMaxStreams(MAX_STREAMS)
                .build();

        Context app = context.getApplicationContext();
        load(app, R.raw.bullet_hit);
        load(app, R.raw.bomb_explosion);
        load(app, R.raw.get_supply);
        load(app, R.raw.game_over);
        Log.i(TAG, "SoundPool 初始化完成，已加载 " + soundIdMap.size() + " 个音效");
    }

    private void load(Context context, int resId) {
        soundIdMap.put(resId, soundPool.load(context, resId, 1));
    }

    /** 播放一个音效（失败时静默，不影响游戏） */
    public void play(int resId) {
        Integer soundId = soundIdMap.get(resId);
        if (soundId == null) {
            return;
        }
        soundPool.play(soundId, 1.0f, 1.0f, 1, 0, 1.0f);
    }

    public void release() {
        soundPool.release();
    }
}
