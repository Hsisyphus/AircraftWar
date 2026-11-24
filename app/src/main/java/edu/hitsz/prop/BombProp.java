package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.application.MusicManager;
import edu.hitsz.prop.observer.BombEventSubject;

/**
 * 炸弹道具
 * @author hitsz
 */
public class BombProp extends AbstractProp {
    public BombProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void active(HeroAircraft heroAircraft) {
        MusicManager.getInstance().playGetSupply();
        System.out.println("【调试1】炸弹道具触发！active方法执行成功"); // 新增调试
        MusicManager.getInstance().playBombExplosion();
        // 广播炸弹事件
        BombEventSubject.getInstance().notifyObservers();
        System.out.println("【调试1】炸弹事件广播完成"); // 新增调试
    }
}