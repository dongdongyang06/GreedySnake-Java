package entity;

import java.awt.Point;
import java.util.LinkedList;

/**
 * 蛇实体类：用 LinkedList 保存身体坐标，链表头部（下标 0）是蛇头。
 * 移动 = 头部加入新坐标 + 尾部移除旧坐标；吃到食物时本步不移除尾部，身体即变长。
 */
public class Snake {
    public static final String UP = "U";
    public static final String DOWN = "D";
    public static final String LEFT = "L";
    public static final String RIGHT = "R";

    private final LinkedList<Point> body = new LinkedList<>();
    private String direction = RIGHT;     // 当前实际移动方向
    private String nextDirection = RIGHT; // 下一步移动方向（防止一次移动内连按两次掉头）
    private boolean grew;                 // 本步是否增长（吃到食物时为 true）

    /** 把蛇重置到出生位置（棋盘中部、水平向右的 3 节身体） */
    public void reset(Point headCenter) {
        body.clear();
        body.add(new Point(headCenter));
        body.add(new Point(headCenter.x - 1, headCenter.y));
        body.add(new Point(headCenter.x - 2, headCenter.y));
        direction = RIGHT;
        nextDirection = RIGHT;
        grew = false;
    }

    /** 设置移动方向；与当前实际方向相反（180 度掉头）时直接忽略 */
    public void setDirection(String d) {
        if (d.equals(direction)) {
            return;
        }
        if (d.equals(UP) && direction.equals(DOWN)) return;
        if (d.equals(DOWN) && direction.equals(UP)) return;
        if (d.equals(LEFT) && direction.equals(RIGHT)) return;
        if (d.equals(RIGHT) && direction.equals(LEFT)) return;
        nextDirection = d;
    }

    /** 计算当前方向上的下一个格点坐标 */
    private Point nextPoint(String d) {
        Point head = body.getFirst();
        switch (d) {
            case UP:    return new Point(head.x, head.y - 1);
            case DOWN:  return new Point(head.x, head.y + 1);
            case LEFT:  return new Point(head.x - 1, head.y);
            default:    return new Point(head.x + 1, head.y);
        }
    }

    /** 前进一格：新头加入链表头部；若没有增长则移除尾巴 */
    public void move() {
        direction = nextDirection;
        body.addFirst(nextPoint(direction));
        if (grew) {
            grew = false;
        } else {
            body.removeLast();
        }
    }

    /** 吃到食物后调用：下一步不移除尾巴，实现身体变长 */
    public void grow() {
        grew = true;
    }

    /** 判断蛇头是否撞到自己的身体 */
    public boolean hitsSelf() {
        Point head = body.getFirst();
        for (int i = 1; i < body.size(); i++) {
            if (body.get(i).equals(head)) {
                return true;
            }
        }
        return false;
    }

    public Point getHead() {
        return body.getFirst();
    }

    public LinkedList<Point> getBody() {
        return body;
    }
}
