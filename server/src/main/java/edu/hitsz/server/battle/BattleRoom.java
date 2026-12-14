package edu.hitsz.server.battle;

import edu.hitsz.server.Json;
import edu.hitsz.server.Log;

/**
 * 一局对战：两名玩家 + 结算裁决。
 * <p>
 * 对应课件 p5 的服务端职责：
 * ① 配对开局：凑齐 2 人广播 START；
 * ② 消息转发：一方分数变化，实时把新分数推给对端；
 * ③ 结算裁决：两方都阵亡才结束，把双方最终分数一起下发。
 */
public class BattleRoom {

    private final PlayerConn a;
    private final PlayerConn b;

    private boolean aDead = false;
    private boolean bDead = false;
    private boolean finished = false;

    public BattleRoom(PlayerConn a, PlayerConn b) {
        this.a = a;
        this.b = b;
        a.setRoom(this);
        b.setRoom(this);
    }

    /** 开局：双方各自被告知“你叫谁、对手叫什么” */
    public void start() {
        Log.info("Battle started: " + a.name() + " vs " + b.name());
        a.send(Json.obj("type", "START", "you", a.name(), "rival", b.name()));
        b.send(Json.obj("type", "START", "you", b.name(), "rival", a.name()));
    }

    /** 一方分数变化 -> 只推给对端（自己那边本地就是最新值，不用回推） */
    public void onScore(PlayerConn from, int score) {
        if (finished) {
            return;
        }
        PlayerConn to = (from == a) ? b : a;
        to.send(Json.obj("type", "RIVAL_SCORE", "score", score));
        Log.info("Forward score: " + from.name() + "=" + score + " -> " + to.name());
    }

    /** 一方阵亡；两方都死了才结算 */
    public void onDead(PlayerConn from) {
        if (finished) {
            return;
        }
        if (from == a) {
            aDead = true;
        } else {
            bDead = true;
        }
        PlayerConn to = (from == a) ? b : a;
        to.send(Json.obj("type", "RIVAL_DEAD", "name", from.name(), "score", from.score()));
        Log.info("Forward dead: " + from.name() + " -> " + to.name());

        if (aDead && bDead) {
            finish("both dead");
        }
    }

    /** 有人断线：不算正常结算，告知对端即可 */
    public void onLeave(PlayerConn who) {
        if (finished) {
            return;
        }
        PlayerConn to = (who == a) ? b : a;
        to.send(Json.obj("type", "RIVAL_LEFT", "name", who.name()));
        Log.info("Rival left: " + who.name() + ", notify " + to.name());
        finished = true;
    }

    /** 结算：把双方最终分数与胜负一起下发 */
    private void finish(String reason) {
        finished = true;
        int sa = a.score();
        int sb = b.score();
        boolean aWin = sa > sb;
        boolean bWin = sb > sa;
        a.send(Json.obj("type", "RESULT",
                "you", a.name(), "rival", b.name(),
                "myScore", sa, "rivalScore", sb,
                "win", aWin, "draw", sa == sb));
        b.send(Json.obj("type", "RESULT",
                "you", b.name(), "rival", a.name(),
                "myScore", sb, "rivalScore", sa,
                "win", bWin, "draw", sa == sb));
        Log.info("Battle finished (" + reason + "): " + a.name() + "=" + sa + "  " + b.name() + "=" + sb
                + "  winner=" + (sa == sb ? "draw" : (aWin ? a.name() : b.name())));
    }
}
