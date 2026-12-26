package view;

import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;

/**
 * 主窗口：用 CardLayout（卡片布局）在 登录界面 / 开始界面 / 游戏界面 / 结算界面 之间切换。
 * 游戏全流程：登录 → 开始界面（选难度、选角色）→ 游戏界面 → 结算界面（提交排行榜）。
 * 游戏面板与结算面板因为携带"难度 / 角色 / 玩家名"参数，每次开局用容器重建，避免残留状态。
 */
public class MainFrame extends JFrame {
    public static final String CARD_LOGIN = "login";
    public static final String CARD_START = "start";
    public static final String CARD_GAME = "game";
    public static final String CARD_RESULT = "result";

    private final CardLayout cards = new CardLayout();
    private final LoginPanel loginPanel = new LoginPanel(this);
    private final StartPanel startPanel = new StartPanel(this);
    private final JPanel gameHolder = new JPanel(new BorderLayout());
    private final JPanel resultHolder = new JPanel(new BorderLayout());

    private String currentPlayer;          // 当前登录玩家
    private int lastDifficultyIndex = 0;  // 上局难度（"再来一局"复用）
    private int lastCharacterIndex = 0;    // 上局角色

    public MainFrame() {
        setTitle("贪吃蛇大冒险 · Java 课程设计");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(cards);
        root.add(loginPanel, CARD_LOGIN);
        root.add(startPanel, CARD_START);
        root.add(gameHolder, CARD_GAME);
        root.add(resultHolder, CARD_RESULT);
        setContentPane(root);

        pack(); // 根据内部组件的期望尺寸自适应
        setLocationRelativeTo(null); // 窗口居中
    }

    /** 登录成功：记录玩家名并进入开始界面 */
    public void onLoginSuccess(String name) {
        currentPlayer = name;
        startPanel.refreshInfo();
        cards.show(getContentPane(), CARD_START);
    }

    /** 显示开始界面 */
    public void showStart() {
        startPanel.refreshInfo();
        cards.show(getContentPane(), CARD_START);
    }

    /** 用当前选择的难度和角色开始新游戏 */
    public void showGame(int difficultyIndex, int characterIndex) {
        lastDifficultyIndex = difficultyIndex;
        lastCharacterIndex = characterIndex;
        gameHolder.removeAll();
        GamePanel gamePanel = new GamePanel(this, difficultyIndex, characterIndex);
        gameHolder.add(gamePanel, BorderLayout.CENTER);
        cards.show(getContentPane(), CARD_GAME);
        // 关键修复：窗口最初是按"开始界面"的尺寸 pack 出来的（游戏卡片当时还是空的），
        // 直接显示游戏面板会把棋盘最下面一行挤到窗口外——食物生成在最后一行时就"看不见"了。
        // 这里按游戏面板的真实期望尺寸重新 pack 并居中，保证 30×22 的棋盘完整显示。
        pack();
        setLocationRelativeTo(null);
        gamePanel.startRun(0);
        gamePanel.requestFocusInWindow();
    }

    /** 结算界面"再来一局"：沿用上局的难度和角色 */
    public void retryLast() {
        showGame(lastDifficultyIndex, lastCharacterIndex);
    }

    /** 进入结算界面并提交排行榜 */
    public void showResult(boolean win, int finalScore, int levelIndex,
                           long elapsedMillis, String difficultyName) {
        resultHolder.removeAll();
        ResultPanel resultPanel = new ResultPanel(this, currentPlayer, difficultyName);
        resultHolder.add(resultPanel, BorderLayout.CENTER);
        resultPanel.showData(win, finalScore, levelIndex, elapsedMillis);
        cards.show(getContentPane(), CARD_RESULT);
    }

    /** 退出登录，回到登录界面 */
    public void logout() {
        currentPlayer = null;
        cards.show(getContentPane(), CARD_LOGIN);
    }

    public String getCurrentPlayer() {
        return currentPlayer;
    }
}
