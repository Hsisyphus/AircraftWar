package edu.hitsz.application;

/**
 * 全局常量。
 * <p>
 * 迁移说明：Windows 版这里还带 main() 方法（Swing 启动入口），
 * Android 没有 main 方法，入口是 MainActivity，因此只保留常量。
 * <p>
 * WINDOW_WIDTH / WINDOW_HEIGHT 是**逻辑坐标系**的尺寸，与 Windows 版完全一致。
 * 真实屏幕尺寸在 BaseGame.surfaceChanged() 里获取，绘制时按比例缩放，
 * 这样领域层所有坐标与碰撞判定都无需改动，也不会出现“坐标写死像素”的问题。
 */
public class Main {

    /** 逻辑坐标系宽度（与 Windows 版一致） */
    public static final int WINDOW_WIDTH = 512;

    /** 逻辑坐标系高度（与 Windows 版一致） */
    public static final int WINDOW_HEIGHT = 768;
}
