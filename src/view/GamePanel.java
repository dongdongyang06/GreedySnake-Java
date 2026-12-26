package view;

import entity.Food;
import entity.GameCharacter;
import entity.LevelConfig;
import entity.Prop;
import entity.Snake;
import game.GameConfig;
import util.SoundUtil;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/**
 * 游戏主界面：游戏核心循环（移动、碰撞检测、得分、道具、关卡切换）+ 绘制 + 键盘监听。
 * 拓展功能：难度调速、角色特长、三类道具（双倍得分 / 护盾 / 减速）、
 * 食物脉动 / 得分飘字 / 关卡横幅 / 死亡红闪等动画、程序合成音效。
 */
public class GamePanel extends JPanel {

    // 界面配色：像素扁平风（浅灰白通栏 + 深灰蓝棋盘 + 纯色方块，无渐变无描边）
    private static final Color BAR_BG = new Color(245, 245, 247);    // 顶部信息栏 / 底部提示栏底色
    private static final Color TEXT_DARK = new Color(30, 41, 59);    // 状态栏文字（深炭黑）
    private static final Color BOARD_BG = new Color(36, 43, 54);     // 棋盘底色
    private static final Color OBSTACLE = new Color(100, 110, 123);  // 障碍物中灰
    private static final Color FOOD_RED = new Color(229, 57, 53);    // 食物正红
    private static final Color HINT_TEXT = new Color(148, 163, 184); // 底部提示浅灰蓝

    private final MainFrame mainFrame;
    private final entity.Difficulty difficulty; // 本局所选难度（决定速度）
    private final GameCharacter character;   // 本局所选角色（决定蛇的配色与特长）
    private final Snake snake = new Snake();
    private final Food food = new Food();

    // 顶部信息栏
    private final JLabel lblLevel = new JLabel("", SwingConstants.CENTER);
    private final JLabel lblScore = new JLabel("", SwingConstants.CENTER);
    private final JLabel lblLives = new JLabel("", SwingConstants.CENTER);
    private final JLabel lblProps = new JLabel("", SwingConstants.CENTER);

    // 游戏状态数据：全部通过变量 / 集合 / 对象管理
    private LevelConfig level;      // 当前关卡配置（对象）
    private int levelIndex;             // 当前关卡下标
    private int score;                  // 本关得分
    private int totalScore;             // 一局累计得分
    private int lives;                  // 剩余生命值
    private long runStartTime;          // 一局开始时间（统计通关时间）
    private boolean paused;             // 是否暂停

    // 道具状态
    private Prop prop;                  // 场上的道具（最多一个）
    private boolean shieldOn;           // 护盾是否生效
    private long doubleScoreUntil;      // 双倍得分截止时间
    private long slowUntil;             // 时间减速截止时间
    private boolean slowActive;         // 减速是否生效中
    private int baseDelay;              // 本关基础移动间隔（经难度调整后）

    // 动画状态
    private final List<ScorePopup> popups = new ArrayList<>(); // 得分飘字集合
    private long deathFlashUntil;       // 死亡红闪截止时间
    private String bannerText;          // 关卡横幅文字
    private long bannerUntil;           // 关卡横幅截止时间

    private final Timer gameTimer;      // 游戏主循环定时器
    private final Timer animTimer;      // 动画刷新定时器（100ms 一次重绘 + 刷新道具倒计时）

    /** 得分飘字：吃食物 / 拾取道具时飘出的提示文字 */
    private static class ScorePopup {
        final Point cell;
        final String text;
        final long born;

        ScorePopup(Point cell, String text, long born) {
            this.cell = cell;
            this.text = text;
            this.born = born;
        }
    }

    public GamePanel(MainFrame mainFrame, int difficultyIndex, int characterIndex) {
        this.mainFrame = mainFrame;
        this.character = GameConfig.CHARACTERS[characterIndex];
        this.difficulty = GameConfig.DIFFICULTIES[difficultyIndex];
        setFocusable(true);
        setLayout(new BorderLayout());
        setBackground(BAR_BG);

        // 顶部信息栏：关卡 / 得分 / 生命 / 道具。
        // 用 GridBagLayout 按比例分栏：关卡名最长，单独给足 38% 宽度并左对齐，
        // 得分、生命居中，道具靠右——这样“关卡：第 X 关 · 关卡名”和“得分：xx/目标分”
        // 都能完整显示，不会再被裁成“第 3 关 · 极...”。
        JPanel hud = new JPanel(new GridBagLayout());
        hud.setBackground(BAR_BG);
        hud.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        JLabel[] labels = {lblLevel, lblScore, lblLives, lblProps};
        double[] weights = {0.38, 0.22, 0.18, 0.22};
        int[] aligns = {SwingConstants.LEFT, SwingConstants.CENTER,
                SwingConstants.CENTER, SwingConstants.RIGHT};
        for (int i = 0; i < labels.length; i++) {
            labels[i].setFont(new Font("微软雅黑", Font.BOLD, 14));
            labels[i].setForeground(TEXT_DARK);
            labels[i].setHorizontalAlignment(aligns[i]);
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = i;
            gbc.weightx = weights[i];
            gbc.fill = GridBagConstraints.HORIZONTAL;
            hud.add(labels[i], gbc);
        }
        // 信息栏宽度锁在棋盘宽度内，避免长关卡名把整个窗口撑宽
        hud.setPreferredSize(new Dimension(GameConfig.COLS * GameConfig.CELL, hud.getPreferredSize().height));
        add(hud, BorderLayout.NORTH);

        // 中间棋盘画布：按可用空间等比缩放并居中绘制，
        // 保证无论窗口多大，22 行 × 30 列的棋盘都完整可见（不会裁掉最下面一行）
        JPanel canvas = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int bw = GameConfig.COLS * GameConfig.CELL;
                int bh = GameConfig.ROWS * GameConfig.CELL;
                double scale = Math.min(getWidth() / (double) bw, getHeight() / (double) bh);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.translate((getWidth() - bw * scale) / 2.0, (getHeight() - bh * scale) / 2.0);
                g2.scale(scale, scale);
                drawPlayField(g2);
                g2.dispose();
            }
        };
        canvas.setPreferredSize(new Dimension(GameConfig.COLS * GameConfig.CELL, GameConfig.ROWS * GameConfig.CELL));
        canvas.setBackground(BOARD_BG);
        add(canvas, BorderLayout.CENTER);

        // 底部操作提示
        JLabel hint = new JLabel("方向键 / WASD 移动 · 空格暂停", SwingConstants.CENTER);
        hint.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        hint.setForeground(HINT_TEXT);
        hint.setBorder(BorderFactory.createEmptyBorder(4, 0, 6, 0));
        add(hint, BorderLayout.SOUTH);

        gameTimer = new Timer(220, e -> tick()); // 初始间隔同第 1 关普通难度，进关卡后会按配置重设
        animTimer = new Timer(100, e -> {
            repaint();     // 驱动脉动 / 飘字 / 横幅等动画
            refreshHud();  // 刷新双倍、减速剩余秒数
        });

        // 键盘监听：方向键 + WASD + 空格暂停
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                handleKey(e);
            }
        });
    }

    /** 开始一局新游戏（从指定关卡开始） */
    public void startRun(int fromLevel) {
        levelIndex = fromLevel;
        totalScore = 0;
        runStartTime = System.currentTimeMillis();
        initLevel();
        animTimer.start();
    }

    /** 初始化当前关卡（失败后重开当前关时同样复用本方法） */
    private void initLevel() {
        level = GameConfig.LEVELS[levelIndex];
        score = 0;
        lives = GameConfig.MAX_LIVES + character.getExtraLives(); // 角色特长：初始生命加成
        paused = false;
        prop = null;
        shieldOn = false;
        doubleScoreUntil = 0;
        slowUntil = 0;
        slowActive = false;
        popups.clear();
        snake.reset(new Point(GameConfig.COLS / 2, GameConfig.ROWS / 2));
        food.spawn(snake, level.getObstacles(), propCell(), GameConfig.COLS, GameConfig.ROWS);
        // 难度决定实际速度：基础间隔按难度百分比换算
        baseDelay = difficulty.adjustDelay(level.getSpeedMillis());
        gameTimer.setDelay(baseDelay);
        gameTimer.start();
        // 关卡横幅动画
        bannerText = level.getName() + "（" + difficulty.getName() + "难度）";
        bannerUntil = System.currentTimeMillis() + 1500;
        refreshHud();
        repaint();
        requestFocusInWindow();
    }

    /** 游戏核心逻辑：移动一步 → 碰撞检测 → 道具拾取 → 吃食物 → 判断通关 */
    private void tick() {
        if (paused) {
            return;
        }
        long now = System.currentTimeMillis();

        // 道具到时自动消失
        if (prop != null && now > prop.getExpireTime()) {
            prop = null;
        }
        // 时间减速到时恢复速度
        if (slowActive && now > slowUntil) {
            gameTimer.setDelay(baseDelay);
            slowActive = false;
        }

        snake.move();
        Point head = snake.getHead();
        List<Point> obstacles = level.getObstacles();

        // 碰撞检测：撞墙 / 撞障碍物 / 咬到自己
        boolean hitWall = head.x < 0 || head.x >= GameConfig.COLS
                || head.y < 0 || head.y >= GameConfig.ROWS;
        if (hitWall || obstacles.contains(head) || snake.hitsSelf()) {
            onDeath();
            return;
        }

        // 拾取道具
        if (prop != null && head.equals(prop.getPosition())) {
            applyProp(now);
        }

        // 吃到食物：得分（角色特长 + 双倍道具）、身体变长、重新生成食物、概率刷道具
        if (head.equals(food.getPosition())) {
            snake.grow();
            int gain = GameConfig.SCORE_PER_FOOD + character.getBonusScorePerFood();
            if (now < doubleScoreUntil) {
                gain *= 2;
            }
            score += gain;
            popups.add(new ScorePopup(new Point(head), "+" + gain, now));
            SoundUtil.playEat();
            food.spawn(snake, obstacles, propCell(), GameConfig.COLS, GameConfig.ROWS);
            spawnProp(now);
            refreshHud();

            // 达到目标分数：进入下一关或通关
            if (score >= level.getTargetScore()) {
                totalScore += score;
                if (levelIndex >= GameConfig.LEVELS.length - 1) {
                    settle(true);
                } else {
                    SoundUtil.playLevelClear();
                    levelIndex++;
                    initLevel();
                }
                return;
            }
        }
        repaint();
    }

    /** 场上道具所在格（无道具时返回 null）：食物生成时需避开，防止被道具图形遮挡 */
    private Point propCell() {
        return prop == null ? null : prop.getPosition();
    }

    /** 按概率在场上空格生成一个随机类型的道具 */
    private void spawnProp(long now) {
        if (prop != null) {
            return; // 场上最多一个道具
        }
        Random rnd = new Random();
        if (rnd.nextInt(100) >= GameConfig.PROP_SPAWN_CHANCE) {
            return;
        }
        Point p;
        int guard = 0;
        do {
            p = new Point(rnd.nextInt(GameConfig.COLS), rnd.nextInt(GameConfig.ROWS));
            guard++;
        } while (isOccupied(p) && guard < 500);
        if (!isOccupied(p)) {
            prop = new Prop(p, rnd.nextInt(3), now + GameConfig.PROP_ON_BOARD_MS);
        }
    }

    /** 判断某格是否已被蛇身 / 障碍物 / 食物占用 */
    private boolean isOccupied(Point p) {
        return snake.getBody().contains(p)
                || level.getObstacles().contains(p)
                || p.equals(food.getPosition());
    }

    /** 应用道具效果 */
    private void applyProp(long now) {
        int type = prop.getType();
        if (type == Prop.DOUBLE_SCORE) {
            doubleScoreUntil = now + GameConfig.PROP_EFFECT_MS;
            popups.add(new ScorePopup(new Point(snake.getHead()), "双倍得分 10 秒！", now));
        } else if (type == Prop.SHIELD) {
            shieldOn = true;
            popups.add(new ScorePopup(new Point(snake.getHead()), "护盾生效！", now));
        } else {
            slowUntil = now + GameConfig.PROP_EFFECT_MS;
            gameTimer.setDelay(baseDelay * 3 / 2); // 减速：间隔延长一半
            slowActive = true;
            popups.add(new ScorePopup(new Point(snake.getHead()), "时间减速 10 秒！", now));
        }
        SoundUtil.playProp();
        prop = null;
        refreshHud();
        repaint();
    }

    /** 碰撞处理：护盾可抵挡一次；否则扣生命，生命用完进入结算 */
    private void onDeath() {
        long now = System.currentTimeMillis();
        deathFlashUntil = now + 300; // 死亡红闪动画
        if (shieldOn) {
            // 护盾破碎：不扣生命，回到出生点继续
            shieldOn = false;
            snake.reset(new Point(GameConfig.COLS / 2, GameConfig.ROWS / 2));
            food.spawn(snake, level.getObstacles(), propCell(), GameConfig.COLS, GameConfig.ROWS);
            popups.add(new ScorePopup(new Point(snake.getHead()), "护盾破碎", now));
            SoundUtil.playShieldBreak();
            refreshHud();
            repaint();
            return;
        }
        lives--;
        if (lives <= 0) {
            settle(false);
        } else {
            SoundUtil.playDeath();
            snake.reset(new Point(GameConfig.COLS / 2, GameConfig.ROWS / 2));
            food.spawn(snake, level.getObstacles(), propCell(), GameConfig.COLS, GameConfig.ROWS);
            refreshHud();
            repaint();
        }
    }

    /** 结算：停止游戏循环，把成绩交给结算界面（提交排行榜） */
    private void settle(boolean win) {
        gameTimer.stop();
        animTimer.stop();
        if (win) {
            SoundUtil.playWin();
        } else {
            SoundUtil.playGameOver();
        }
        int finalScore = totalScore + score;
        long elapsedMillis = System.currentTimeMillis() - runStartTime;
        mainFrame.showResult(win, finalScore, levelIndex, elapsedMillis, difficulty.getName());
    }

    /** 键盘事件处理 */
    private void handleKey(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP:
            case KeyEvent.VK_W:
                snake.setDirection(Snake.UP);
                break;
            case KeyEvent.VK_DOWN:
            case KeyEvent.VK_S:
                snake.setDirection(Snake.DOWN);
                break;
            case KeyEvent.VK_LEFT:
            case KeyEvent.VK_A:
                snake.setDirection(Snake.LEFT);
                break;
            case KeyEvent.VK_RIGHT:
            case KeyEvent.VK_D:
                snake.setDirection(Snake.RIGHT);
                break;
            case KeyEvent.VK_SPACE:
                paused = !paused;
                repaint();
                break;
            default:
                break;
        }
    }

    /** 刷新顶部信息栏（含道具剩余时间倒计时） */
    private void refreshHud() {
        long now = System.currentTimeMillis();
        lblLevel.setText("关卡：" + level.getName());
        lblScore.setText("得分：" + score + "/" + level.getTargetScore()
                + (now < doubleScoreUntil ? " ×2" : ""));
        lblLives.setText("生命：" + lives + (shieldOn ? "（护盾）" : ""));
        StringBuilder props = new StringBuilder("道具：");
        boolean any = false;
        if (shieldOn) {
            props.append("护盾 ");
            any = true;
        }
        if (now < doubleScoreUntil) {
            props.append("双倍").append((doubleScoreUntil - now) / 1000).append("s ");
            any = true;
        }
        if (slowActive && now < slowUntil) {
            props.append("减速").append((slowUntil - now) / 1000).append("s ");
            any = true;
        }
        if (!any) {
            props.append("无");
        }
        lblProps.setText(props.toString());
    }

    /** 绘制棋盘：背景、障碍物、食物（脉动）、道具、蛇、护盾光环、飘字、横幅、红闪、暂停遮罩 */
    private void drawPlayField(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        long now = System.currentTimeMillis();
        int w = GameConfig.COLS * GameConfig.CELL;
        int h = GameConfig.ROWS * GameConfig.CELL;
        int cell = GameConfig.CELL;

        // 背景
        g2.setColor(BOARD_BG);
        g2.fillRect(0, 0, w, h);

        if (level == null) {
            return;
        }

        // 障碍物（直角灰色方块，无间隙无描边）
        g2.setColor(OBSTACLE);
        for (Point p : level.getObstacles()) {
            g2.fillRect(p.x * cell, p.y * cell, cell, cell);
        }

        // 食物：纯红实心圆，无描边、无柔光、无渐变（保留轻微的脉动动画）
        Point f = food.getPosition();
        int pad = 1 + (int) (Math.abs(Math.sin(now / 300.0)) * 2);
        g2.setColor(FOOD_RED);
        g2.fillOval(f.x * cell + pad, f.y * cell + pad, cell - 2 * pad, cell - 2 * pad);

        // 道具（临近消失时闪烁）
        if (prop != null) {
            boolean blink = now > prop.getExpireTime() - 2000 && (now / 200) % 2 == 0;
            if (!blink) {
                drawProp(g2, prop, cell);
            }
        }

        // 蛇身：直角正方形、紧密排列无间隙，蛇头比蛇身略亮（颜色由所选角色决定）
        for (int i = snake.getBody().size() - 1; i >= 0; i--) {
            Point p = snake.getBody().get(i);
            g2.setColor(i == 0 ? character.getHeadColor() : character.getBodyColor());
            g2.fillRect(p.x * cell, p.y * cell, cell, cell);
        }

        // 护盾光环（围绕蛇头的青色圆环）
        if (shieldOn) {
            Point hd = snake.getHead();
            g2.setColor(new Color(102, 187, 209, 220));
            g2.setStroke(new BasicStroke(2));
            g2.drawOval(hd.x * cell, hd.y * cell, cell, cell);
        }

        // 得分飘字动画（上升并淡出，900ms 后移除）
        g2.setFont(new Font("微软雅黑", Font.BOLD, 13));
        Iterator<ScorePopup> it = popups.iterator();
        while (it.hasNext()) {
            ScorePopup p = it.next();
            long age = now - p.born;
            if (age > 900) {
                it.remove();
                continue;
            }
            int alpha = (int) (255 - age * 255 / 900);
            g2.setColor(new Color(255, 235, 59, alpha));
            g2.drawString(p.text, p.cell.x * cell + 2, p.cell.y * cell - (int) (age / 40));
        }

        // 关卡横幅动画（进场 1.5 秒）：只画"带黑色描边的白字"，不再铺一条黑条。
        // 旧版铺黑条会把刚生成的食物盖住（看起来像食物没出现），现在文字不挡图形，
        // 食物、蛇、道具全部清晰可见，文字靠深色描边保证可读性。
        if (bannerText != null && now < bannerUntil) {
            g2.setFont(new Font("微软雅黑", Font.BOLD, 24));
            FontMetrics fm = g2.getFontMetrics();
            int tx = (w - fm.stringWidth(bannerText)) / 2;
            int ty = h / 2 + 8;
            g2.setColor(new Color(0, 0, 0, 210));
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    if (dx != 0 || dy != 0) {
                        g2.drawString(bannerText, tx + dx, ty + dy);
                    }
                }
            }
            g2.setColor(Color.WHITE);
            g2.drawString(bannerText, tx, ty);
        }

        // 死亡红闪动画
        if (now < deathFlashUntil) {
            g2.setColor(new Color(214, 69, 65, 90));
            g2.fillRect(0, 0, w, h);
        }

        // 暂停遮罩
        if (paused) {
            g2.setColor(new Color(255, 255, 255, 170));
            g2.fillRect(0, 0, w, h);
            g2.setColor(Color.DARK_GRAY);
            g2.setFont(new Font("微软雅黑", Font.BOLD, 28));
            FontMetrics fm = g2.getFontMetrics();
            String text = "已暂停（按空格继续）";
            g2.drawString(text, (w - fm.stringWidth(text)) / 2, h / 2);
        }
    }

    /** 按类型绘制道具图形：橙菱形 / 青圆环 / 紫圆角方块 */
    private void drawProp(Graphics2D g2, Prop prop, int cell) {
        Point p = prop.getPosition();
        int cx = p.x * cell + cell / 2;
        int cy = p.y * cell + cell / 2;
        int r = cell / 2 - 3;
        switch (prop.getType()) {
            case Prop.DOUBLE_SCORE:
                // 橙色菱形
                g2.setColor(new Color(230, 126, 34));
                g2.fillPolygon(new int[]{cx, cx + r, cx, cx - r}, new int[]{cy - r, cy, cy + r, cy}, 4);
                break;
            case Prop.SHIELD:
                // 青色圆环
                g2.setColor(new Color(26, 188, 156));
                g2.setStroke(new BasicStroke(3));
                g2.drawOval(cx - r + 2, cy - r + 2, 2 * r - 4, 2 * r - 4);
                break;
            default:
                // 紫色圆角方块
                g2.setColor(new Color(155, 89, 182));
                g2.fillRoundRect(cx - r + 2, cy - r + 2, 2 * r - 4, 2 * r - 4, 5, 5);
                break;
        }
    }
}
