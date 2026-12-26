package entity;

import java.awt.Color;

/**
 * 角色实体类：三种可选角色（蛇的皮肤）。
 * 除颜色外每个角色还有一个特长：额外得分加成 或 初始生命加成。
 */
public class GameCharacter {
    private final String name;            // 角色名称
    private final Color headColor;        // 蛇头颜色
    private final Color bodyColor;        // 蛇身颜色
    private final int extraLives;         // 初始生命加成
    private final int bonusScorePerFood;  // 每个食物额外得分
    private final String desc;           // 角色特长说明（开始界面展示用）

    public GameCharacter(String name, Color headColor, Color bodyColor,
                         int extraLives, int bonusScorePerFood, String desc) {
        this.name = name;
        this.headColor = headColor;
        this.bodyColor = bodyColor;
        this.extraLives = extraLives;
        this.bonusScorePerFood = bonusScorePerFood;
        this.desc = desc;
    }

    public String getName() {
        return name;
    }

    public Color getHeadColor() {
        return headColor;
    }

    public Color getBodyColor() {
        return bodyColor;
    }

    public int getExtraLives() {
        return extraLives;
    }

    public int getBonusScorePerFood() {
        return bonusScorePerFood;
    }

    public String getDesc() {
        return desc;
    }
}
