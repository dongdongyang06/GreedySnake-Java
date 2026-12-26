package view;

import game.GameConfig;
import util.Leaderboard;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

/**
 * 结算界面：显示最终成绩、通关情况、用时，并自动把成绩提交排行榜（前 10 名）。
 */
public class ResultPanel extends JPanel {

    private final MainFrame mainFrame;
    private final String playerName;      // 当前玩家名（排行榜署名）
    private final String difficultyName; // 本局难度（排行榜记录）
    private final JLabel lblTitle = new JLabel("", SwingConstants.CENTER);
    private final JTextArea lblInfo = new JTextArea(8, 34);
    private final JLabel lblRank = new JLabel("", SwingConstants.CENTER);

    public ResultPanel(MainFrame mainFrame, String playerName, String difficultyName) {
        this.mainFrame = mainFrame;
        this.playerName = playerName;
        this.difficultyName = difficultyName;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(new Color(245, 247, 250));
        setPreferredSize(new Dimension(GameConfig.COLS * GameConfig.CELL, 480));
        setBorder(BorderFactory.createEmptyBorder(40, 0, 0, 0));

        lblTitle.setFont(new Font("微软雅黑", Font.BOLD, 34));
        lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        add(lblTitle);
        add(Box.createVerticalStrut(18));

        lblInfo.setFont(new Font("微软雅黑", Font.PLAIN, 17));
        lblInfo.setEditable(false);
        lblInfo.setFocusable(false);
        lblInfo.setOpaque(false);
        lblInfo.setAlignmentX(Component.CENTER_ALIGNMENT);
        add(lblInfo);
        add(Box.createVerticalStrut(8));

        lblRank.setFont(new Font("微软雅黑", Font.BOLD, 15));
        lblRank.setForeground(new Color(230, 126, 34));
        lblRank.setAlignmentX(Component.CENTER_ALIGNMENT);
        add(lblRank);
        add(Box.createVerticalStrut(24));

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        JButton btnRetry = new JButton("再来一局");
        JButton btnRank = new JButton("查看排行榜");
        JButton btnMenu = new JButton("返回主菜单");
        btnRetry.setFont(new Font("微软雅黑", Font.BOLD, 14));
        btnRank.setFont(new Font("微软雅黑", Font.BOLD, 14));
        btnMenu.setFont(new Font("微软雅黑", Font.BOLD, 14));
        btnRetry.addActionListener(e -> mainFrame.retryLast());
        btnRank.addActionListener(e -> JOptionPane.showMessageDialog(this,
                Leaderboard.format(), "排行榜（前 10 名）", JOptionPane.INFORMATION_MESSAGE));
        btnMenu.addActionListener(e -> mainFrame.showStart());
        buttons.add(btnRetry);
        buttons.add(btnRank);
        buttons.add(btnMenu);
        add(buttons);
    }

    /**
     * 展示结算数据并提交排行榜。
     * @param win           是否三关全部通关
     * @param finalScore    最终得分（各关累计）
     * @param levelIndex    结束时的关卡下标（0 起）
     * @param elapsedMillis 一局总用时（毫秒）
     */
    public void showData(boolean win, int finalScore, int levelIndex, long elapsedMillis) {
        long minutes = elapsedMillis / 60000;
        long seconds = elapsedMillis / 1000 % 60;

        lblTitle.setText(win ? "恭喜通关！" : "游戏结束");
        lblTitle.setForeground(win ? new Color(39, 174, 96) : new Color(192, 57, 43));

        // 自动提交排行榜（拓展功能：成绩持久化）
        int rank = Leaderboard.add(playerName, finalScore, difficultyName, (int) (elapsedMillis / 1000));
        if (rank > 0) {
            lblRank.setText("成绩已进入排行榜第 " + rank + " 名！");
        } else {
            lblRank.setText("很遗憾，未能进入前 10 名，再接再厉！");
        }

        StringBuilder sb = new StringBuilder();
        sb.append("玩家：").append(playerName).append("（").append(difficultyName).append("难度）\n");
        sb.append("通关情况：").append(win ? "三关全部通关" : "止步于" + GameConfig.LEVELS[levelIndex].getName()).append("\n");
        sb.append("最终得分：").append(finalScore).append(" 分\n");
        sb.append("游戏用时：").append(minutes).append(" 分 ").append(seconds).append(" 秒\n");
        lblInfo.setText(sb.toString());
    }
}
