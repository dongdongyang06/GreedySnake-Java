package entity;

import java.awt.Point;

/**
 * 道具实体类：吃到后获得对应增益效果。
 * 三种道具：双倍得分（限时）、护盾（挡一次碰撞）、时间减速（限时）。
 */
public class Prop {
    public static final int DOUBLE_SCORE = 0; // 双倍得分：10 秒内每个食物得分翻倍
    public static final int SHIELD = 1;       // 护盾：抵挡一次碰撞
    public static final int SLOW = 2;         // 时间减速：10 秒内移动速度变慢

    private final Point position;    // 道具所在格
    private final int type;          // 道具类型（上面的三个常量）
    private final long expireTime;   // 场上消失时间（时间戳，超时未被拾取则消失）

    public Prop(Point position, int type, long expireTime) {
        this.position = position;
        this.type = type;
        this.expireTime = expireTime;
    }

    /** 道具中文名（界面提示用） */
    public String getName() {
        switch (type) {
            case DOUBLE_SCORE: return "双倍得分";
            case SHIELD:       return "护盾";
            default:           return "时间减速";
        }
    }

    public Point getPosition() {
        return position;
    }

    public int getType() {
        return type;
    }

    public long getExpireTime() {
        return expireTime;
    }
}
