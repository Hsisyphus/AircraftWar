package edu.hitsz.factory;

import edu.hitsz.prop.*;

public class PropFactory {
    public static AbstractProp createProp(String propType, int x, int y, int speedX, int speedY) {
        return switch (propType) {
            case "HpProp" -> new HpProp(x, y, speedX, speedY);
            case "FireProp" -> new FireProp(x, y, speedX, speedY);
            case "SuperFireProp" -> new SuperFireProp(x, y, speedX, speedY);
            case "BombProp" -> new BombProp(x, y, speedX, speedY);
            case "FreezeProp" -> new FreezeProp(x, y, speedX, speedY);
            default -> null;
        };
    }
}
