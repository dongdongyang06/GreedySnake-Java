package entity;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 食物实体类：负责随机生成食物位置，保证不与蛇身、障碍物、场上道具重叠。
 *
 * 修复记录（第三版）：
 * 1) 早期版本用"随机 1000 次仍可能撞车"的写法，理论上存在生成在占用格上的可能；
 * 2) 更关键的是：旧版允许食物生成在蛇头紧邻的格子上（包括蛇头正前方一格），
 *    蛇下一步就直接吃掉，玩家几乎看不到食物，表现为"食物有时候出现不了"。
 * 现改为：先把棋盘上所有"合法空格"收集成列表再随机挑一个，并强制避开
 * 蛇头周围 3×3 区域（HEAD_SAFE_ZONE），保证食物至少离蛇头 2 格、能稳定被看到。
 */
public class Food {
    /** 食物与蛇头之间至少间隔的格数（切比雪夫距离），避免刚出生就被一口吃掉 */
    private static final int HEAD_SAFE_ZONE = 1;

    private final Point position = new Point();
    private final Random rnd = new Random();

    /**
     * 在棋盘内重新生成食物位置。
     * @param avoid 需要额外避开的格子（场上道具的位置，可为 null）
     */
    public void spawn(Snake snake, List<Point> obstacles, Point avoid, int cols, int rows) {
        List<Point> body = snake.getBody();
        Point head = snake.getHead();

        // 1. 收集所有可用空格：不在蛇身上、不在障碍物上、不和道具重叠、且离蛇头足够远
        List<Point> free = new ArrayList<>();
        for (int x = 0; x < cols; x++) {
            for (int y = 0; y < rows; y++) {
                Point p = new Point(x, y);
                if (body.contains(p)) {
                    continue;
                }
                if (obstacles != null && obstacles.contains(p)) {
                    continue;
                }
                if (avoid != null && p.equals(avoid)) {
                    continue;
                }
                if (Math.abs(x - head.x) <= HEAD_SAFE_ZONE && Math.abs(y - head.y) <= HEAD_SAFE_ZONE) {
                    continue; // 避开蛇头周围 3×3 区域
                }
                free.add(p);
            }
        }

        // 2. 从可用空格中均匀随机挑一个（真正随机数方式）
        if (free.isEmpty()) {
            return; // 极端情况（棋盘几乎被占满）保留原位置，不会抛异常
        }
        position.setLocation(free.get(rnd.nextInt(free.size())));
    }

    public Point getPosition() {
        return position;
    }
}
