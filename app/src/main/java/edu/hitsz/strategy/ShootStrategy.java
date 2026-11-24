package edu.hitsz.strategy;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.bullet.BaseBullet;
import java.util.List;

public interface ShootStrategy {
    /**
     * 执行射击逻辑
     * @param aircraft 发射子弹的飞机
     * @return 生成的子弹列表
     */
    List<BaseBullet> shoot(AbstractAircraft aircraft);
}
