package edu.hitsz;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.Switch;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.application.MusicManager;

/**
 * 难度选择页（实验三 · 实验内容 1「开发难度选择页面」）。
 * <p>
 * 对照课件：
 * <ul>
 *   <li>p8「在 XML 中声明布局元素，在 activity 中展示布局页面」：
 *       onCreate() 里调 setContentView(R.layout.activity_difficulty_select) 加载布局；</li>
 *   <li>p13「2.1.2 Activity 作为事件监听器」：本类 implements View.OnClickListener，
 *       注册时传 this，在 onClick(View) 里用 v.getId() 分发三个按钮；</li>
 *   <li>p17「3. 页面跳转」：创建 Intent 指定目标 Activity、putExtra 传难度、startActivity 启动；</li>
 *   <li>实验内容 3「添加音乐开关」：Switch 的 OnCheckedChangeListener 直接改 MusicManager 的开关状态。</li>
 * </ul>
 */
public class DifficultySelectActivity extends AppCompatActivity implements View.OnClickListener {

    /** Intent 里携带难度参数的 key */
    public static final String EXTRA_DIFFICULTY = "difficulty";

    /** 三个难度的取值 */
    public static final String DIFFICULTY_EASY = "easy";
    public static final String DIFFICULTY_NORMAL = "normal";
    public static final String DIFFICULTY_HARD = "hard";

    private static final String TAG = "DifficultySelect";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 课件 p8：加载 XML 布局
        setContentView(R.layout.activity_difficulty_select);

        // 课件 p13 步骤①：拿到控件
        Button easyBtn = findViewById(R.id.easyBtn);
        Button normalBtn = findViewById(R.id.normalBtn);
        Button hardBtn = findViewById(R.id.hardBtn);
        Switch musicSwitch = findViewById(R.id.musicSwitch);
        Button onlineBtn = findViewById(R.id.onlineBtn);

        // 课件 p13 步骤②：为事件源注册监听器，参数是 this
        easyBtn.setOnClickListener(this);
        normalBtn.setOnClickListener(this);
        hardBtn.setOnClickListener(this);
        // 实验五：联机对战入口
        onlineBtn.setOnClickListener(v -> startActivity(new Intent(this, BattleActivity.class)));

        // 音乐开关：CompoundButton 用的是 OnCheckedChangeListener，与 OnClickListener 不是同一个接口
        musicSwitch.setChecked(MusicManager.getInstance().isSoundEnabled());
        musicSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            MusicManager.getInstance().setSoundEnabled(isChecked);
            Log.i(TAG, "音乐音效开关：" + isChecked);
            Toast.makeText(this, isChecked ? "音乐音效：开" : "音乐音效：关", Toast.LENGTH_SHORT).show();
        });
    }

    /**
     * 课件 p13 步骤③：重写事件处理方法，事件源作为参数传入，用 v.getId() 区分是哪个按钮。
     */
    @Override
    public void onClick(View v) {
        String difficulty;
        int id = v.getId();
        if (id == R.id.easyBtn) {
            difficulty = DIFFICULTY_EASY;
        } else if (id == R.id.normalBtn) {
            difficulty = DIFFICULTY_NORMAL;
        } else if (id == R.id.hardBtn) {
            difficulty = DIFFICULTY_HARD;
        } else {
            return;
        }

        Log.i(TAG, "选择难度：" + difficulty);

        // 课件 p17：①创建 Intent 指定目标 Activity，②putExtra 传数据，③startActivity 启动
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(EXTRA_DIFFICULTY, difficulty);
        startActivity(intent);
    }
}
