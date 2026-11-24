package edu.hitsz.prop;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.application.MusicManager;

/**
 * 加血道具
 * @author hitsz
 */
public class HpProp extends AbstractProp {
    // 单次加血数值
    private static final int ADD_HP = 30;

    public HpProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void active(HeroAircraft heroAircraft) {
        MusicManager.getInstance().playGetSupply();
        heroAircraft.increaseHp(ADD_HP);
        System.out.println("HpSupply active! 恢复血量" + ADD_HP + "，当前血量：" + heroAircraft.getHp());
    }
}