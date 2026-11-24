package edu.hitsz.prop.observer;

/**
 * 道具事件主题接口（抽象主题）
 * 定义观察者注册、移除、事件通知的规范
 */
public interface PropEventSubject {
    /**
     * 注册观察者
     * @param observer 待注册的观察者实例
     */
    void registerObserver(PropEffectObserver observer);

    /**
     * 移除观察者
     * @param observer 待移除的观察者实例
     */
    void removeObserver(PropEffectObserver observer);

    /**
     * 广播事件，通知所有注册的观察者
     */
    void notifyObservers();
}