package entity;

import java.awt.Point;
import java.util.List;

/**
 * 关卡配置实体类：保存每个关卡的名称、速度、通关目标和障碍物布局。
 * 三个关卡的区别全部由这里的数据决定，新增关卡时只需往 GameConfig.LEVELS 里加一项。
 */
public class LevelConfig {
    private final String name;           // 关卡名称
    private final int speedMillis;       // 蛇每次移动的时间间隔（毫秒），越小越快
    private final int targetScore;       // 通关所需得分
    private final List<Point> obstacles; // 本关障碍物坐标集合

    public LevelConfig(String name, int speedMillis, int targetScore, List<Point> obstacles) {
        this.name = name;
        this.speedMillis = speedMillis;
        this.targetScore = targetScore;
        this.obstacles = obstacles;
    }

    public String getName() {
        return name;
    }

    public int getSpeedMillis() {
        return speedMillis;
    }

    public int getTargetScore() {
        return targetScore;
    }

    public List<Point> getObstacles() {
        return obstacles;
    }
}
