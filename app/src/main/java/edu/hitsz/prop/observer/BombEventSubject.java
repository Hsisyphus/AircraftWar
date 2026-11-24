package edu.hitsz.prop.observer;

import java.util.ArrayList;
import java.util.List;

/**
 * 炸弹道具事件主题（具体主题）
 * 单例实现，统一管理炸弹事件的观察者与事件广播
 * <p>
 * 迁移新增：clear()。原版把观察者列表放在静态单例里，
 * 但重启一局时没有地方清空，上一局的敌机/子弹会残留在广播列表中。
 * Android 上 Activity 会反复重建、游戏可随时重开，必须显式清理。
 */
public class BombEventSubject implements PropEventSubject {

    // 单例实例
    private static final BombEventSubject INSTANCE = new BombEventSubject();

    // 观察者列表
    private final List<PropEffectObserver> observers = new ArrayList<>();

    // 私有构造，禁止外部实例化
    private BombEventSubject() {}

    /**
     * 获取单例实例
     */
    public static BombEventSubject getInstance() {
        return INSTANCE;
    }

    @Override
    public synchronized void registerObserver(PropEffectObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    @Override
    public synchronized void notifyObservers() {
        // 遍历所有观察者，触发炸弹生效响应
        for (PropEffectObserver observer : observers) {
            observer.onBombActive();
        }
    }

    @Override
    public synchronized void removeObserver(PropEffectObserver observer) {
        observers.remove(observer);
    }

    /**
     * 迁移新增：清空所有观察者（重开一局时调用）
     */
    public synchronized void clear() {
        observers.clear();
    }

    /**
     * 当前观察者数量，供日志排查使用
     */
    public synchronized int size() {
        return observers.size();
    }
}
