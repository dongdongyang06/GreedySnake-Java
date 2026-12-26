package game;

import java.awt.Color;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

import entity.Difficulty;
import entity.GameCharacter;
import entity.LevelConfig;

/**
 * 全局配置类：棋盘尺寸、生命值上限、三个关卡的难度配置，
 * 以及拓展功能的三档难度、三种可选角色、道具与音效常量。
 * 关卡的"区别"体现在：移动速度（speedMillis）、目标分数（targetScore）、障碍物数量（obstacles）三个方面。
 */
public class GameConfig {
    public static final int COLS = 30;            // 棋盘横向格数
    public static final int ROWS = 22;            // 棋盘纵向格数
    public static final int CELL = 20;            // 每格像素大小
    public static final int SCORE_PER_FOOD = 10;  // 每吃到一个食物的基础得分
    public static final int MAX_LIVES = 3;        // 每关基础生命值

    /**
     * 三关配置：速度逐渐加快、目标分逐渐提高、障碍物逐渐变多。
     * 速度整体下调过一轮（原为 150 / 120 / 90 毫秒/步），玩起来更从容：
     * 数值是"每走一格的间隔毫秒数"，越大越慢。
     */
    public static final LevelConfig[] LEVELS = {
            new LevelConfig("第 1 关 · 新手上路", 220, 60, buildObstacles(0)),
            new LevelConfig("第 2 关 · 障碍初现", 185, 80, buildObstacles(2)),
            new LevelConfig("第 3 关 · 极限冲刺", 150, 100, buildObstacles(4)),
    };

    /** 三档难度：speedPercent 越大蛇跑得越快（100 = 标准，120 = 提速 20%，150 = 提速 50%） */
    public static final Difficulty[] DIFFICULTIES = {
            new Difficulty("普通", 100, "标准速度"),
            new Difficulty("中等", 120, "速度提升 20%"),
            new Difficulty("困难", 150, "速度提升 50%"),
    };

    /** 三种可选角色：颜色不同、各有一个特长 */
    public static final GameCharacter[] CHARACTERS = {
            new GameCharacter("翠竹青蛇",
                    new Color(46, 204, 113), new Color(39, 174, 96),
                    0, 0, "均衡型，无特长"),
            new GameCharacter("熔岩赤蛇",
                    new Color(231, 76, 60), new Color(192, 57, 43),
                    0, 2, "每个食物额外 +2 分"),
            new GameCharacter("靛海蓝蛇",
                    new Color(52, 152, 219), new Color(41, 128, 185),
                    1, 0, "初始生命 +1"),
    };

    /** 道具常量 */
    public static final int PROP_SPAWN_CHANCE = 30;    // 每次吃到食物后生成道具的概率（%）
    public static final long PROP_ON_BOARD_MS = 8000;  // 道具在场上最多停留时间（毫秒）
    public static final long PROP_EFFECT_MS = 10000;   // 双倍得分 / 时间减速的持续时间（毫秒）

    /**
     * 生成关卡障碍物：在棋盘中部摆 rowCount 行、每行 7 格的横向障碍带。
     * 行位置在棋盘内均匀分布，并避开蛇的出生行（ROWS / 2）。
     */
    private static List<Point> buildObstacles(int rowCount) {
        List<Point> obstacles = new ArrayList<>();
        for (int i = 0; i < rowCount; i++) {
            int row;
            if (rowCount == 1) {
                row = 3;
            } else {
                row = 3 + (int) Math.round(i * (ROWS - 7.0) / (rowCount - 1));
            }
            if (row == ROWS / 2) {
                row = ROWS / 2 + 1; // 避开蛇的出生行，保证开局安全
            }
            for (int col = COLS / 2 - 3; col <= COLS / 2 + 3; col++) {
                obstacles.add(new Point(col, row));
            }
        }
        return obstacles;
    }
}
