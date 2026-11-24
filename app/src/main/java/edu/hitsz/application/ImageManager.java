package edu.hitsz.application;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;

import java.util.HashMap;
import java.util.Map;

import edu.hitsz.R;
import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.aircraft.EliteEnemy;
import edu.hitsz.aircraft.ElitePlusEnemy;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.aircraft.MobEnemy;
import edu.hitsz.aircraft.SpeedEnemy;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;
import edu.hitsz.prop.BombProp;
import edu.hitsz.prop.FireProp;
import edu.hitsz.prop.FreezeProp;
import edu.hitsz.prop.HpProp;
import edu.hitsz.prop.SuperFireProp;

/**
 * 综合管理图片的加载，访问。
 * <p>
 * 迁移说明（Windows -> Android）：
 * <ul>
 *   <li>ImageIO.read(new FileInputStream("src/images/xx.png")) -> BitmapFactory.decodeResource()</li>
 *   <li>BufferedImage -> Bitmap</li>
 *   <li>“类名 -> 图片”的映射结构与 get(Object) 接口原样保留，调用方零改动</li>
 * </ul>
 * 图片来源：res/drawable（文件名全部小写，符合课程要求）。
 * 只加载一次并缓存，绝不在绘制循环里 decode —— 对应课件的坑 #2。
 */
public class ImageManager {

    private static final String TAG = "ImageManager";

    /**
     * 类名-图片 映射，存储各基类的图片 <br>
     * 可使用 CLASSNAME_IMAGE_MAP.get( obj.getClass().getName() ) 获得 obj 所属基类对应的图片
     */
    private static final Map<String, Bitmap> CLASSNAME_IMAGE_MAP = new HashMap<>();

    /** 是否已加载，避免 surfaceCreated 反复进入时重复 decode */
    private static volatile boolean loaded = false;

    // ===================== 背景图片 =====================
    public static Bitmap BACKGROUND_IMAGE;
    // 备用多背景（实验三做难度选择时使用）
    public static Bitmap BACKGROUND_IMAGE2;
    public static Bitmap BACKGROUND_IMAGE3;
    public static Bitmap BACKGROUND_IMAGE4;
    public static Bitmap BACKGROUND_IMAGE5;

    // ===================== 飞机图片 =====================
    public static Bitmap HERO_IMAGE;
    public static Bitmap MOB_ENEMY_IMAGE;
    public static Bitmap ELITE_ENEMY_IMAGE;
    public static Bitmap ELITE_PLUS_ENEMY_IMAGE;
    public static Bitmap BOSS_ENEMY_IMAGE;
    public static Bitmap SPEED_ENEMY_IMAGE;

    // ===================== 子弹图片 =====================
    public static Bitmap HERO_BULLET_IMAGE;
    public static Bitmap ENEMY_BULLET_IMAGE;

    // ===================== 道具图片 =====================
    public static Bitmap HP_PROP_IMAGE;
    public static Bitmap BOMB_PROP_IMAGE;
    public static Bitmap FIRE_PROP_IMAGE;
    public static Bitmap SUPER_FIRE_PROP_IMAGE;
    /** 冰冻道具图片（Windows 版字段名就叫 SPEED_PROP_IMAGE，为保持调用方不变沿用） */
    public static Bitmap SPEED_PROP_IMAGE;

    private ImageManager() {
    }

    /**
     * 加载全部图片。必须在绘制线程开始前调用一次（本项目在 surfaceCreated 中调用）。
     *
     * @param context 建议传 getApplicationContext()，避免把 Activity 长期持有
     */
    public static synchronized void load(Context context) {
        if (loaded) {
            return;
        }
        Resources res = context.getResources();

        // 1. 背景图片（尺寸本身就是 512x768，与逻辑坐标系一致，无需 inSampleSize 缩放）
        BACKGROUND_IMAGE = decode(res, R.drawable.bg, "bg");
        BACKGROUND_IMAGE2 = decode(res, R.drawable.bg2, "bg2");
        BACKGROUND_IMAGE3 = decode(res, R.drawable.bg3, "bg3");
        BACKGROUND_IMAGE4 = decode(res, R.drawable.bg4, "bg4");
        BACKGROUND_IMAGE5 = decode(res, R.drawable.bg5, "bg5");

        // 2. 飞机图片
        HERO_IMAGE = decode(res, R.drawable.hero, "hero");
        MOB_ENEMY_IMAGE = decode(res, R.drawable.mob, "mob");
        ELITE_ENEMY_IMAGE = decode(res, R.drawable.elite, "elite");
        ELITE_PLUS_ENEMY_IMAGE = decode(res, R.drawable.elite_plus, "elite_plus");
        BOSS_ENEMY_IMAGE = decode(res, R.drawable.boss, "boss");
        SPEED_ENEMY_IMAGE = decode(res, R.drawable.elite_pro, "elite_pro");

        // 3. 子弹图片
        HERO_BULLET_IMAGE = decode(res, R.drawable.bullet_hero, "bullet_hero");
        ENEMY_BULLET_IMAGE = decode(res, R.drawable.bullet_enemy, "bullet_enemy");

        // 4. 道具图片
        HP_PROP_IMAGE = decode(res, R.drawable.prop_blood, "prop_blood");
        BOMB_PROP_IMAGE = decode(res, R.drawable.prop_bomb, "prop_bomb");
        FIRE_PROP_IMAGE = decode(res, R.drawable.prop_bullet, "prop_bullet");
        SUPER_FIRE_PROP_IMAGE = decode(res, R.drawable.prop_bullet_plus, "prop_bullet_plus");
        SPEED_PROP_IMAGE = decode(res, R.drawable.prop_freeze, "prop_freeze");

        // ===================== 类名-图片映射注册 =====================
        // 飞机类映射
        CLASSNAME_IMAGE_MAP.put(HeroAircraft.class.getName(), HERO_IMAGE);
        CLASSNAME_IMAGE_MAP.put(MobEnemy.class.getName(), MOB_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(EliteEnemy.class.getName(), ELITE_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(ElitePlusEnemy.class.getName(), ELITE_PLUS_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BossEnemy.class.getName(), BOSS_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(SpeedEnemy.class.getName(), SPEED_ENEMY_IMAGE);

        // 子弹类映射
        CLASSNAME_IMAGE_MAP.put(HeroBullet.class.getName(), HERO_BULLET_IMAGE);
        CLASSNAME_IMAGE_MAP.put(EnemyBullet.class.getName(), ENEMY_BULLET_IMAGE);

        // 道具类映射
        CLASSNAME_IMAGE_MAP.put(HpProp.class.getName(), HP_PROP_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BombProp.class.getName(), BOMB_PROP_IMAGE);
        CLASSNAME_IMAGE_MAP.put(FireProp.class.getName(), FIRE_PROP_IMAGE);
        CLASSNAME_IMAGE_MAP.put(SuperFireProp.class.getName(), SUPER_FIRE_PROP_IMAGE);
        CLASSNAME_IMAGE_MAP.put(FreezeProp.class.getName(), SPEED_PROP_IMAGE);

        loaded = true;
        Log.i(TAG, "ImageManager 图片加载完成，映射 " + CLASSNAME_IMAGE_MAP.size() + " 项");
    }

    /**
     * 统一解码入口；解不出来直接抛错，避免后面用到时才 NPE（黑屏很难查）。
     * <p>
     * inScaled = false 是必须的：res/drawable 没有密度限定符时会被当作 mdpi(160dpi)，
     * 在 420dpi 的手机上 decodeResource 会自动放大 2.625 倍——
     * 512x768 的背景会变成 1344x2016（10.8MB/张，5 张就 54MB），低内存机型直接 OOM 闪退。
     * 我们的逻辑坐标系固定 512x768，绘制时已经按 scale 等比映射过，这里不能再缩放一次。
     */
    private static Bitmap decode(Resources res, int resId, String name) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inScaled = false;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;

        Bitmap bitmap = BitmapFactory.decodeResource(res, resId, options);
        if (bitmap == null) {
            throw new IllegalStateException("图片解码失败：" + name + "，请检查 res/drawable 下是否存在且命名合法（全小写）");
        }
        return bitmap;
    }

    public static Bitmap get(String className) {
        Bitmap bitmap = CLASSNAME_IMAGE_MAP.get(className);
        if (bitmap == null) {
            Log.w(TAG, "未找到类 " + className + " 对应的图片，请检查映射注册");
        }
        return bitmap;
    }

    public static Bitmap get(Object obj) {
        if (obj == null) {
            return null;
        }
        return get(obj.getClass().getName());
    }
}
