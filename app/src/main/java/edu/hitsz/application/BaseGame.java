package edu.hitsz.application;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Message;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.LinkedList;
import java.util.List;

import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.aircraft.EnemyAircraft;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.factory.PropFactory;
import edu.hitsz.net.BattleClient;
import edu.hitsz.prop.AbstractProp;
import edu.hitsz.prop.observer.BombEventSubject;
import edu.hitsz.prop.observer.FreezeEventSubject;

/**
 * 游戏基类：SurfaceView + 子线程游戏循环（模板方法模式）。
 * <p>
 * 迁移说明（Windows -> Android）：
 * <ul>
 *   <li>原来 AbstractGame extends JPanel + paint(Graphics) + java.util.Timer(40ms)
 *       -> 现在 BaseGame extends SurfaceView + SurfaceHolder.Callback + Runnable，
 *          在子线程里 lockCanvas -> 绘制 -> unlockCanvasAndPost；</li>
 *   <li>鼠标拖拽（MouseAdapter）-> setOnTouchListener，并把触摸点换算回逻辑坐标；</li>
 *   <li>窗口固定 512x768 -> 逻辑坐标系仍是 512x768，真实屏幕尺寸在 surfaceChanged 里
 *       取到后按比例缩放（课件坑 #3：不写死像素）；</li>
 *   <li>游戏主循环的骨架（生成敌机 -> 射击 -> 移动 -> 碰撞 -> 清理 -> 判定结束）
 *       与 Windows 版逐行一致，可变步骤仍由三个难度子类实现。</li>
 * </ul>
 *
 * @author hitsz
 */
public abstract class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    private static final String TAG = "BaseGame";

    /** 逻辑坐标系尺寸：与 Windows 版完全一致，领域层代码因此无需改动 */
    public static final int LOGIC_W = Main.WINDOW_WIDTH;
    public static final int LOGIC_H = Main.WINDOW_HEIGHT;

    /** 一帧的逻辑时长，与 Windows 版 Timer(40ms) 一致（约 25 帧/秒） */
    protected static final int TIME_INTERVAL = 40;

    /** 英雄机初始血量：与 Windows 版一致，靠 decreaseHp(Integer.MAX_VALUE) 表达“碰撞即死” */
    protected static final int HERO_HP = 1000000;

    /** 游戏结束的消息类型（课件 p31–p32：子线程 sendMessage，主线程 handleMessage 接收） */
    public static final int MSG_GAME_OVER = 1;

    /**
     * 主线程的 Handler。课件 p30 的思考题「游戏结束时如何跳转到排行榜页面」给的答案就是这条路：
     * BaseGame 跑在子线程无法直接更新 UI，所以把消息发给主线程的 Activity，由它去弹窗/跳页面。
     */
    private Handler gameOverHandler;

    // ==================== 绘制相关 ====================
    protected final SurfaceHolder surfaceHolder;
    private Thread gameThread;
    private volatile boolean running = false;
    private volatile boolean surfaceValid = false;

    // 屏幕映射：真实像素 = 逻辑坐标 * scale + offset
    private float scale = 1f;
    private float offsetX = 0f;
    private float offsetY = 0f;

    /**
     * 逻辑高度：宽度按 512 等比铺满屏幕后，纵向能容纳的逻辑高度。
     * 长屏手机（如 1080x2400，比例 20:9）上它会比 LOGIC_H=768 大，
     * 这样玩法区铺满全屏、不会在底部留下黑边。
     */
    private float logicH = LOGIC_H;

    /** 触屏抬升量：手指按下会挡住英雄机，需要把英雄机画在手指上方 */
    private float touchLift = 0f;

    /** 实验五：联机模式（HUD 显示对手分数、分数变化实时上报服务端） */
    private boolean online = false;

    public void setOnline(boolean online) {
        this.online = online;
    }

    public boolean isOnline() {
        return online;
    }

    private final Paint hudPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint overlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    // ==================== 游戏状态（照搬 Windows 版 AbstractGame）====================
    protected HeroAircraft heroAircraft;
    protected final List<EnemyAircraft> enemyAircrafts = new LinkedList<>();
    protected final List<BaseBullet> heroBullets = new LinkedList<>();
    protected final List<BaseBullet> enemyBullets = new LinkedList<>();
    protected final List<AbstractProp> props = new LinkedList<>();

    protected int enemyMaxNumber;
    protected double enemySpawnCycle;
    protected int enemySpawnCounter = 0;
    protected double shootCycle;
    protected int shootCounter = 0;
    protected int score = 0;
    protected volatile boolean gameOverFlag = false;
    protected int backGroundTop = 0;
    protected Bitmap currentBackground;

    /** Boss 相关状态：简单模式不生成 Boss，留给实验三的普通/困难模式 */
    protected boolean bossSpawned = false;
    protected int currentBossSpawnScore = Integer.MAX_VALUE;

    public BaseGame(Context context) {
        super(context);
        surfaceHolder = getHolder();
        surfaceHolder.addCallback(this);

        setFocusable(true);
        setKeepScreenOn(true);

        initPaints();

        // 触屏事件替换 Windows 版的 MouseAdapter.mouseDragged
        setOnTouchListener((v, event) -> {
            handleTouch(event);
            return true;
        });
    }

    // ==================================================================
    // SurfaceHolder.Callback
    // ==================================================================

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        // 一次性加载并缓存图片（课件坑 #2：循环里只绘制，不要每帧 decode）
        ImageManager.load(getContext().getApplicationContext());
        // 初始化音频（MediaPlayer + SoundPool），全局只做一次
        MusicManager.getInstance().init(getContext());
        touchLift = ImageManager.HERO_IMAGE.getHeight() / 2f + 10f;

        // 首次进入才初始化；从后台回来（surface 重建）要保留当前进度
        if (heroAircraft == null) {
            initGame();
        }
        surfaceValid = true;
        startLoop();
        Log.i(TAG, "surfaceCreated：绘制线程已启动");
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        // 适配：宽度铺满屏幕，逻辑高度按屏幕实际比例推出，纵向不留黑边
        // （如果仍用 min 缩放，1080x2400 上会上下各留 390px 黑边）
        scale = width / (float) LOGIC_W;
        logicH = height / scale;
        offsetX = 0f;
        offsetY = 0f;
        Log.i(TAG, "surfaceChanged：" + width + "x" + height
                + " scale=" + scale + " logicH=" + logicH
                + " offset=(" + offsetX + "," + offsetY + ")");
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        // Surface 即将销毁，必须先把绘制线程停干净（课件坑 #4）
        surfaceValid = false;
        stopLoop();
        Log.i(TAG, "surfaceDestroyed：绘制线程已停止");
    }

    // ==================================================================
    // 游戏循环（子线程）：只负责“算”和“画”，不直接操作任何控件
    // ==================================================================

    @Override
    public void run() {
        Log.d(TAG, "绘制线程开始：" + Thread.currentThread().getName());
        while (running && surfaceValid) {
            long begin = System.currentTimeMillis();
            try {
                if (!gameOverFlag) {
                    logicTick();
                }
                drawFrame();
            } catch (Exception e) {
                Log.e(TAG, "游戏循环异常", e);
            }
            // 固定 40ms 一帧，与 Windows 版节拍一致
            long cost = System.currentTimeMillis() - begin;
            if (cost < TIME_INTERVAL) {
                try {
                    Thread.sleep(TIME_INTERVAL - cost);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        Log.d(TAG, "绘制线程退出：" + Thread.currentThread().getName());
    }

    /**
     * 一帧的逻辑更新：算法骨架与 Windows 版 action() 一致
     */
    private void logicTick() {
        enemySpawnCounter++;
        if (enemySpawnCounter >= enemySpawnCycle && enemyAircrafts.size() < enemyMaxNumber) {
            enemySpawnCounter = 0;
            spawnRandomEnemy();
        }
        shootAction();
        bulletsMoveAction();
        aircraftsMoveAction();
        propsMoveAction();
        crashCheckAction();
        postProcessAction();
        updateDifficulty();
        checkGameOver();
    }

    private void drawFrame() {
        Canvas canvas = null;
        try {
            canvas = surfaceHolder.lockCanvas();
            if (canvas == null) {
                return;
            }
            // 清屏：letterbox 的黑边
            canvas.drawColor(Color.BLACK);
            canvas.save();
            canvas.translate(offsetX, offsetY);
            canvas.scale(scale, scale);
            render(canvas);
            canvas.restore();
        } finally {
            // 忘记 unlockCanvasAndPost 就会一直黑屏（课件排错第 3 条）
            if (canvas != null) {
                surfaceHolder.unlockCanvasAndPost(canvas);
            }
        }
    }

    // ==================================================================
    // 绘制：把 Graphics 换成 Canvas，绘制顺序与 Windows 版 paint() 一致
    // ==================================================================

    private void render(Canvas canvas) {
        if (currentBackground == null || heroAircraft == null) {
            return;
        }
        // 1. 滚动背景：铺 3 张，保证长屏手机上纵向也盖满（不留黑边）
        canvas.drawBitmap(currentBackground, 0, backGroundTop - LOGIC_H, null);
        canvas.drawBitmap(currentBackground, 0, backGroundTop, null);
        canvas.drawBitmap(currentBackground, 0, backGroundTop + LOGIC_H, null);
        backGroundTop += 1;
        if (backGroundTop >= LOGIC_H) {
            backGroundTop = 0;
        }

        // 2. 各类飞行物
        drawObjects(canvas, enemyBullets);
        drawObjects(canvas, heroBullets);
        drawObjects(canvas, props);
        drawObjects(canvas, enemyAircrafts);

        // 3. 英雄机
        Bitmap heroBmp = heroAircraft.getImage();
        if (heroBmp != null) {
            canvas.drawBitmap(heroBmp,
                    heroAircraft.getLocationX() - heroBmp.getWidth() / 2f,
                    heroAircraft.getLocationY() - heroBmp.getHeight() / 2f, null);
        }

        // 4. 得分与血量
        drawHud(canvas);

        // 5. 结束遮罩
        if (gameOverFlag) {
            drawGameOverOverlay(canvas);
        }
    }

    private void drawObjects(Canvas canvas, List<? extends AbstractFlyingObject> objects) {
        if (objects.isEmpty()) {
            return;
        }
        for (AbstractFlyingObject object : objects) {
            Bitmap bitmap = object.getImage();
            if (bitmap == null) {
                continue;
            }
            canvas.drawBitmap(bitmap,
                    object.getLocationX() - bitmap.getWidth() / 2f,
                    object.getLocationY() - bitmap.getHeight() / 2f, null);
        }
    }

    private void drawHud(Canvas canvas) {
        hudPaint.setColor(Color.RED);
        hudPaint.setTextSize(22f);
        hudPaint.setFakeBoldText(true);
        hudPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText("SCORE: " + score, 10f, 25f, hudPaint);
        canvas.drawText("LIFE: " + heroAircraft.getHp(), 10f, 45f, hudPaint);

        // 实验五 · 联机对战：右上角实时显示对手分数
        // 值来自服务端转发（BattleClient 收到后写入 volatile 字段），这里只读，不碰网络
        if (online) {
            BattleClient client = BattleClient.getInstance();
            hudPaint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText("RIVAL " + client.getRivalName(), LOGIC_W - 10f, 25f, hudPaint);
            canvas.drawText("SCORE: " + client.getRivalScore(), LOGIC_W - 10f, 45f, hudPaint);
            hudPaint.setTextAlign(Paint.Align.LEFT);
        }
    }

    private void drawGameOverOverlay(Canvas canvas) {
        overlayPaint.setColor(Color.argb(150, 0, 0, 0));
        canvas.drawRect(0f, 0f, LOGIC_W, logicH, overlayPaint);

        overlayPaint.setColor(Color.WHITE);
        overlayPaint.setFakeBoldText(true);
        overlayPaint.setTextAlign(Paint.Align.CENTER);
        overlayPaint.setTextSize(52f);
        canvas.drawText("GAME OVER", LOGIC_W / 2f, logicH / 2f - 30f, overlayPaint);
        overlayPaint.setTextSize(30f);
        canvas.drawText("本局得分：" + score, LOGIC_W / 2f, logicH / 2f + 30f, overlayPaint);
        overlayPaint.setFakeBoldText(false);
        overlayPaint.setTextSize(24f);
        canvas.drawText("点击屏幕重新开始", LOGIC_W / 2f, logicH / 2f + 100f, overlayPaint);
    }

    // ==================================================================
    // 输入：触摸替换鼠标
    // ==================================================================

    private void handleTouch(MotionEvent event) {
        int action = event.getActionMasked();

        if (gameOverFlag) {
            if (action == MotionEvent.ACTION_DOWN) {
                restartGame();
            }
            return;
        }
        if (action != MotionEvent.ACTION_DOWN && action != MotionEvent.ACTION_MOVE) {
            return;
        }
        if (heroAircraft == null || scale <= 0f) {
            return;
        }
        // 真实触摸点 -> 逻辑坐标，并减去抬升量，避免手指挡住飞机
        float lx = (event.getX() - offsetX) / scale;
        float ly = (event.getY() - offsetY) / scale - touchLift;

        // 边界限制（与 Windows 版 HeroController 的越界判断等价）
        if (lx < 0) {
            lx = 0;
        } else if (lx > LOGIC_W) {
            lx = LOGIC_W;
        }
        if (ly < 0) {
            ly = 0;
        } else if (ly > logicH) {
            ly = logicH;
        }
        heroAircraft.setLocation(lx, ly);
    }

    // ==================================================================
    // 生命周期：由 MainActivity 调用，避免切后台后线程还在跑
    // ==================================================================

    /** Activity.onPause -> 停线程（同时停止逻辑与绘制） */
    public void pauseGame() {
        stopLoop();
        MusicManager.getInstance().pauseBgm();
        Log.i(TAG, "pauseGame");
    }

    /** Activity.onResume -> 若 Surface 还在则恢复线程；已结束的一局不再自动重开 */
    public void resumeGame() {
        if (surfaceValid && heroAircraft != null) {
            startLoop();
            MusicManager.getInstance().resumeBgm();
            Log.i(TAG, "resumeGame");
        }
    }

    private void startLoop() {
        if (gameThread != null && gameThread.isAlive()) {
            return;
        }
        running = true;
        gameThread = new Thread(this, "game-loop");
        gameThread.start();
    }

    private void stopLoop() {
        running = false;
        Thread thread = gameThread;
        if (thread != null) {
            try {
                // 等线程真正结束再返回，否则可能在 Surface 失效后继续 lockCanvas
                thread.join(800);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (thread.isAlive()) {
                Log.w(TAG, "绘制线程未在 800ms 内退出");
            }
            gameThread = null;
        }
    }

    // ==================================================================
    // 模板方法：初始化
    // ==================================================================

    /** 由子类实现的可变步骤 */
    protected abstract void initDifficultyParams();

    protected abstract void initBackground();

    protected abstract void spawnRandomEnemy();

    /** Boss 生成条件：简单模式恒 false；普通/困难模式留给实验三 */
    protected boolean checkBossSpawnCondition() {
        return false;
    }

    /** Boss 生成：默认空实现，留给实验三 */
    protected void spawnBoss() {
    }

    /** 难度曲线更新：简单模式不变；普通/困难模式留给实验三 */
    protected void updateDifficulty() {
    }

    /**
     * 初始化一局游戏。注意：必须等图片加载完成后才能调用
     * （Windows 版在构造函数里做，Android 上要移到 surfaceCreated 之后）。
     */
    protected void initGame() {
        initDifficultyParams();
        initBackground();
        resetHero();
        MusicManager.getInstance().playNormalBgm();
    }

    protected void resetHero() {
        heroAircraft = HeroAircraft.getInstance();
        heroAircraft.reset(LOGIC_W / 2,
                (int) (logicH - ImageManager.HERO_IMAGE.getHeight()),
                0, 0, HERO_HP);
    }

    /** 点击屏幕重新开始 */
    public void restartGame() {
        // 单例观察者列表必须清空，否则上一局的敌机/子弹会残留（Windows 版遗留问题）
        BombEventSubject.getInstance().clear();
        FreezeEventSubject.getInstance().clear();

        enemyAircrafts.clear();
        heroBullets.clear();
        enemyBullets.clear();
        props.clear();

        score = 0;
        shootCounter = 0;
        enemySpawnCounter = 0;
        backGroundTop = 0;
        bossSpawned = false;
        gameOverFlag = false;

        initDifficultyParams();
        initBackground();
        resetHero();
        Log.i(TAG, "重新开始一局");
    }

    public void setGameOverHandler(Handler handler) {
        this.gameOverHandler = handler;
    }

    public int getScore() {
        return score;
    }

    // ==================================================================
    // 通用游戏动作（与 Windows 版一致）
    // ==================================================================

    protected void shootAction() {
        shootCounter++;
        if (shootCounter >= shootCycle) {
            shootCounter = 0;
            heroBullets.addAll(heroAircraft.shoot());

            for (EnemyAircraft enemy : enemyAircrafts) {
                List<BaseBullet> enemyShootBullets = enemy.shoot();
                // 敌机子弹注册为炸弹/冰冻事件的观察者
                for (BaseBullet bullet : enemyShootBullets) {
                    if (bullet instanceof EnemyBullet) {
                        BombEventSubject.getInstance().registerObserver((EnemyBullet) bullet);
                        FreezeEventSubject.getInstance().registerObserver((EnemyBullet) bullet);
                    }
                }
                enemyBullets.addAll(enemyShootBullets);
            }

            // 检查 Boss 生成（简单模式不会触发）
            if (checkBossSpawnCondition() && !bossSpawned) {
                spawnBoss();
                bossSpawned = true;
            }
        }
    }

    protected void bulletsMoveAction() {
        for (BaseBullet bullet : heroBullets) {
            bullet.forward();
        }
        for (BaseBullet bullet : enemyBullets) {
            bullet.forward();
        }
    }

    protected void aircraftsMoveAction() {
        for (EnemyAircraft enemy : enemyAircrafts) {
            enemy.forward();
        }
    }

    protected void propsMoveAction() {
        for (AbstractProp prop : props) {
            prop.forward();
        }
    }

    protected void crashCheckAction() {
        // 敌机子弹碰撞英雄机
        for (BaseBullet bullet : enemyBullets) {
            if (bullet.notValid()) {
                continue;
            }
            if (heroAircraft.crash(bullet)) {
                heroAircraft.decreaseHp(bullet.getPower());
                bullet.vanish();
                // 课件 p23：bullet_hit 的两个播放时机之一 —— 敌机子弹击中英雄机
                MusicManager.getInstance().playBulletHit();
            }
        }

        // 英雄机子弹碰撞敌机
        for (BaseBullet bullet : heroBullets) {
            if (bullet.notValid()) {
                continue;
            }
            for (EnemyAircraft enemy : enemyAircrafts) {
                if (enemy.notValid()) {
                    continue;
                }
                if (enemy.crash(bullet)) {
                    enemy.decreaseHp(bullet.getPower());
                    bullet.vanish();
                    MusicManager.getInstance().playBulletHit();

                    // 敌机被击毁
                    if (enemy.notValid()) {
                        score += enemy instanceof BossEnemy ? 100 : 10;
                        if (online) {
                            // 实验五：分数一变就上报，服务端立即转发给对端（课件 p4「实时同步」）
                            BattleClient.getInstance().sendScore(score);
                        }
                        String propClassNames = enemy.dropProp();
                        if (propClassNames != null) {
                            String[] propsArr = propClassNames.split(",");
                            for (int i = 0; i < propsArr.length; i++) {
                                spawnProp(propsArr[i],
                                        enemy.getLocationX() + (i - 1) * 30,
                                        enemy.getLocationY());
                            }
                        }
                        if (enemy instanceof BossEnemy) {
                            bossSpawned = false;
                            currentBossSpawnScore += 500;
                            MusicManager.getInstance().resumeBgmAfterBossDead();
                        }
                    }
                }
                // 敌机碰撞英雄机
                if (enemy.crash(heroAircraft) || heroAircraft.crash(enemy)) {
                    enemy.vanish();
                    heroAircraft.decreaseHp(Integer.MAX_VALUE);
                }
            }
        }

        // 道具碰撞英雄机
        for (AbstractProp prop : props) {
            if (prop.notValid()) {
                continue;
            }
            if (heroAircraft.crash(prop)) {
                prop.active(heroAircraft);
                prop.vanish();
            }
        }
    }

    protected void postProcessAction() {
        // 移除失效子弹，同时取消订阅
        enemyBullets.removeIf(bullet -> {
            if (bullet.notValid()) {
                if (bullet instanceof EnemyBullet) {
                    BombEventSubject.getInstance().removeObserver((EnemyBullet) bullet);
                    FreezeEventSubject.getInstance().removeObserver((EnemyBullet) bullet);
                }
                return true;
            }
            return false;
        });
        heroBullets.removeIf(AbstractFlyingObject::notValid);

        // 移除失效敌机，同时取消订阅
        enemyAircrafts.removeIf(enemy -> {
            if (enemy.notValid()) {
                BombEventSubject.getInstance().removeObserver(enemy);
                FreezeEventSubject.getInstance().removeObserver(enemy);
                return true;
            }
            return false;
        });
        props.removeIf(AbstractFlyingObject::notValid);
    }

    protected void checkGameOver() {
        if (heroAircraft.getHp() <= 0 && !gameOverFlag) {
            gameOverFlag = true;
            MusicManager.getInstance().playGameOver();
            Log.i(TAG, "Game Over! 最终得分：" + score);
            if (gameOverHandler != null) {
                // 课件 p31：子线程用 sendMessage 把消息发给主线程，不能直接碰 UI
                Message message = Message.obtain(gameOverHandler, MSG_GAME_OVER, score, 0);
                message.sendToTarget();
            }
        }
    }

    /**
     * 敌机入表并注册为炸弹/冰冻事件的观察者。
     * 迁移修复：Windows 版父类的 spawnRandomEnemy() 是 private，
     * 子类同名方法并未真正覆写，且子类版本漏了观察者注册；
     * 这里把它抽成统一入口，父类与所有子类都调用它。
     */
    protected final void registerEnemy(EnemyAircraft enemy) {
        enemyAircrafts.add(enemy);
        BombEventSubject.getInstance().registerObserver(enemy);
        FreezeEventSubject.getInstance().registerObserver(enemy);
    }

    protected void spawnProp(String propClassName, int x, int y) {
        String propType = propClassName.substring(propClassName.lastIndexOf('.') + 1);
        AbstractProp prop = PropFactory.createProp(propType, x, y, 0, 4);
        if (prop != null) {
            props.add(prop);
        }
    }

    private void initPaints() {
        hudPaint.setStrokeWidth(1f);
        overlayPaint.setStyle(Paint.Style.FILL);
    }
}
