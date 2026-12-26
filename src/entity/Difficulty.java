package entity;

/**
 * 难度实体类：三档难度（普通 / 中等 / 困难）。
 * speedPercent 表示相对基础速度的百分比：普通 100、中等 120、困难 150。
 */
public class Difficulty {
    private final String name;        // 难度名称
    private final int speedPercent;   // 相对基础速度的百分比，数值越大蛇跑得越快
    private final String desc;       // 难度说明（开始界面展示用）

    public Difficulty(String name, int speedPercent, String desc) {
        this.name = name;
        this.speedPercent = speedPercent;
        this.desc = desc;
    }

    /** 根据难度换算实际移动间隔：百分比越大，间隔越小（速度越快） */
    public int adjustDelay(int baseMillis) {
        return Math.max(40, baseMillis * 100 / speedPercent);
    }

    public String getName() {
        return name;
    }

    public String getDesc() {
        return desc;
    }
}
