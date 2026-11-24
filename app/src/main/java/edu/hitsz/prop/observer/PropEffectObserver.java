package edu.hitsz.prop.observer;

/**
 * 道具效果观察者接口（抽象观察者）
 * 定义炸弹、冰冻道具生效时的响应规范
 */
public interface PropEffectObserver {
    /**
     * 炸弹道具生效时的响应逻辑
     */
    void onBombActive();

    /**
     * 冰冻道具生效时的响应逻辑
     */
    void onFreezeActive();
}