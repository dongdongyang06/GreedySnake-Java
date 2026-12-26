package view;

import game.GameConfig;
import util.Leaderboard;
import util.SoundUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * 开始界面：登录后的主菜单。
 * 拓展功能入口：三档难度选择、三种角色选择、排行榜查看、音效开关、退出登录。
 */
public class StartPanel extends JPanel {

    private final MainFrame mainFrame;
    private final JLabel lblPlayer = new JLabel("", SwingConstants.CENTER);
    private final JComboBox<String> comboDifficulty = new JComboBox<>();
    private final JComboBox<String> comboCharacter = new JComboBox<>();
    private final JButton btnSound = new JButton();

    public StartPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        setLayout(new GridBagLayout());
        setBackground(new Color(245, 247, 250));
        setPreferredSize(new Dimension(GameConfig.COLS * GameConfig.CELL, 480));

        // 下拉框数据来自 GameConfig 的配置数组（数据驱动）
        for (entity.Difficulty d : GameConfig.DIFFICULTIES) {
            comboDifficulty.addItem(d.getName() + "（" + d.getDesc() + "）");
        }
        for (entity.GameCharacter c : GameConfig.CHARACTERS) {
            comboCharacter.addItem(c.getName() + "：" + c.getDesc());
        }

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 0, 8, 0);

        JLabel lblTitle = new JLabel("贪吃蛇大冒险", SwingConstants.CENTER);
        lblTitle.setFont(new Font("微软雅黑", Font.BOLD, 36));
        lblTitle.setForeground(new Color(44, 62, 80));
        add(lblTitle, gbc);

        lblPlayer.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        lblPlayer.setForeground(new Color(39, 174, 96));
        add(lblPlayer, gbc);

        // 难度与角色选择区
        JPanel settings = new JPanel(new java.awt.GridLayout(2, 2, 10, 8));
        settings.setOpaque(false);
        JLabel lblD = new JLabel("难度：", SwingConstants.RIGHT);
        JLabel lblC = new JLabel("角色：", SwingConstants.RIGHT);
        lblD.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        lblC.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        settings.add(lblD);
        settings.add(comboDifficulty);
        settings.add(lblC);
        settings.add(comboCharacter);
        gbc.insets = new Insets(8, 70, 8, 70);
        add(settings, gbc);

        // 按钮区
        gbc.insets = new Insets(7, 70, 7, 70);
        JButton btnStart = createButton("开始游戏");
        JButton btnRules = createButton("查看规则");
        JButton btnRank = createButton("排行榜");
        btnSound.setFont(new Font("微软雅黑", Font.BOLD, 14));
        JButton btnLogout = createButton("退出登录");
        JButton btnExit = createButton("退出游戏");

        btnStart.addActionListener(e -> mainFrame.showGame(
                comboDifficulty.getSelectedIndex(), comboCharacter.getSelectedIndex()));
        btnRules.addActionListener(e -> showRules());
        btnRank.addActionListener(e -> JOptionPane.showMessageDialog(this,
                Leaderboard.format(), "排行榜（前 10 名）", JOptionPane.INFORMATION_MESSAGE));
        btnSound.addActionListener(e -> {
            SoundUtil.setEnabled(!SoundUtil.isEnabled());
            refreshSoundButton();
            if (SoundUtil.isEnabled()) {
                SoundUtil.playTest(); // 打开时试听一声，方便确认设备能否出声
            }
        });
        btnLogout.addActionListener(e -> mainFrame.logout());
        btnExit.addActionListener(e -> System.exit(0));

        add(btnStart, gbc);
        add(btnRules, gbc);
        add(btnRank, gbc);
        refreshSoundButton();
        add(btnSound, gbc);
        add(btnLogout, gbc);
        add(btnExit, gbc);
    }

    /** 登录玩家变化 / 返回主菜单时刷新显示 */
    public void refreshInfo() {
        String player = mainFrame.getCurrentPlayer();
        lblPlayer.setText(player == null ? "" : "当前玩家：" + player);
        refreshSoundButton();
    }

    private void refreshSoundButton() {
        btnSound.setText(SoundUtil.isEnabled() ? "音效：开" : "音效：关");
    }

    private JButton createButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("微软雅黑", Font.BOLD, 15));
        btn.setFocusPainted(false);
        btn.setBackground(new Color(39, 174, 96));
        btn.setForeground(Color.WHITE);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        btn.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        return btn;
    }

    /** 弹出游戏规则与操作说明（含拓展功能） */
    private void showRules() {
        String rules =
                "【操作方式】\n"
                + "方向键 或 W / A / S / D 控制蛇移动，空格键暂停 / 继续。\n\n"
                + "【玩法目标】\n"
                + "1. 每吃到一个红色食物得 10 分（角色特长可额外加分）；\n"
                + "2. 达到本关目标分数即进入下一关，共 3 关；\n"
                + "3. 每关 3 条生命，撞墙、撞障碍物、咬到自己扣 1 条生命；\n"
                + "4. 生命用完游戏结束，三关全部通关获胜；\n"
                + "5. 游戏成绩会自动提交排行榜（前 10 名）。\n\n"
                + "【道具说明】吃食物后概率出现，限时 8 秒内拾取\n"
                + "橙色菱形 · 双倍得分：10 秒内食物得分翻倍\n"
                + "青色圆环 · 护盾：抵挡一次碰撞（蛇头有光环提示）\n"
                + "紫色方块 · 时间减速：10 秒内移动速度变慢\n\n"
                + "【难度区别】\n"
                + "普通：标准速度；中等：提速 20%；困难：提速 50%。\n\n"
                + "【关卡区别】\n"
                + "第 1 关：无障碍物（220 毫秒/步）；\n"
                + "第 2 关：2 条障碍带（185 毫秒/步）；\n"
                + "第 3 关：4 条障碍带，速度最快（150 毫秒/步）。\n\n"
                + "【音效】\n"
                + "音效可开关，打开时会试听两声；\n"
                + "如果听不到，请检查系统音量与输出设备。";
        JOptionPane.showMessageDialog(this, rules, "游戏规则", JOptionPane.INFORMATION_MESSAGE);
    }
}
