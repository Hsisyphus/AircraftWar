package edu.hitsz.prop.observer;

import java.util.ArrayList;
import java.util.List;

/**
 * 冰冻道具事件主题（具体主题）
 * 单例实现，统一管理冰冻事件的观察者与事件广播
 * <p>
 * 迁移新增：clear()（原因同 BombEventSubject）。
 */
public class FreezeEventSubject implements PropEventSubject {

    // 单例实例
    private static final FreezeEventSubject INSTANCE = new FreezeEventSubject();

    // 观察者列表
    private final List<PropEffectObserver> observers = new ArrayList<>();

    // 私有构造，禁止外部实例化
    private FreezeEventSubject() {}

    /**
     * 获取单例实例
     */
    public static FreezeEventSubject getInstance() {
        return INSTANCE;
    }

    @Override
    public synchronized void registerObserver(PropEffectObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    @Override
    public synchronized void removeObserver(PropEffectObserver observer) {
        observers.remove(observer);
    }

    @Override
    public synchronized void notifyObservers() {
        // 遍历所有观察者，触发冰冻生效响应
        for (PropEffectObserver observer : observers) {
            observer.onFreezeActive();
        }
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
