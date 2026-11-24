package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.prop.observer.FreezeEventSubject;

/**
 * 冰冻道具
 * @author hitsz
 */
public class FreezeProp extends AbstractProp {
    public FreezeProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void active(HeroAircraft heroAircraft) {
        System.out.println("FreezeProp active! 敌机冻结效果已通过观察者模式实现");
        // 广播冰冻事件
        FreezeEventSubject.getInstance().notifyObservers();
    }
}