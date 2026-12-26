package view;

import util.UserStore;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * 登录界面：账号登录 / 新玩家注册（账号由 UserStore 保存到本地文件）。
 * 拓展功能"登录"的入口，登录后的玩家名会用于排行榜记录。
 */
public class LoginPanel extends JPanel {

    private final MainFrame mainFrame;
    private final JTextField txtName = new JTextField(14);
    private final JPasswordField txtPwd = new JPasswordField(14);

    public LoginPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        setLayout(new GridBagLayout());
        setBackground(new Color(245, 247, 250));
        setPreferredSize(new java.awt.Dimension(600, 480));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 40, 8, 40);

        JLabel lblTitle = new JLabel("贪吃蛇大冒险", SwingConstants.CENTER);
        lblTitle.setFont(new Font("微软雅黑", Font.BOLD, 36));
        lblTitle.setForeground(new Color(44, 62, 80));
        add(lblTitle, gbc);

        JLabel lblSub = new JLabel("—— 请登录玩家账号 ——", SwingConstants.CENTER);
        lblSub.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        lblSub.setForeground(new Color(120, 130, 140));
        gbc.insets = new Insets(4, 40, 16, 40);
        add(lblSub, gbc);

        gbc.insets = new Insets(6, 60, 6, 60);
        JLabel lblName = new JLabel("用户名：", SwingConstants.RIGHT);
        JLabel lblPwd = new JLabel("密码：", SwingConstants.RIGHT);
        lblName.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        lblPwd.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        add(lblName, gbc);
        add(txtName, gbc);
        add(lblPwd, gbc);
        add(txtPwd, gbc);

        JButton btnLogin = new JButton("登  录");
        JButton btnRegister = new JButton("注册新账号");
        btnLogin.setFont(new Font("微软雅黑", Font.BOLD, 14));
        btnRegister.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        btnLogin.addActionListener(e -> doLogin());
        btnRegister.addActionListener(e -> doRegister());
        add(btnLogin, gbc);
        add(btnRegister, gbc);

        JLabel lblHint = new JLabel("用户名 2~16 个字符，密码至少 4 位；账号保存在本机", SwingConstants.CENTER);
        lblHint.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        lblHint.setForeground(new Color(150, 158, 166));
        gbc.insets = new Insets(16, 40, 8, 40);
        add(lblHint, gbc);

        txtPwd.addActionListener(e -> doLogin()); // 密码框内回车 = 登录
    }

    /** 校验用户名格式（不能包含 | = 两个分隔符字符） */
    private boolean nameInvalid(String name) {
        return name.length() < 2 || name.length() > 16
                || name.contains("|") || name.contains("=");
    }

    /** 登录 */
    private void doLogin() {
        String name = txtName.getText().trim();
        String pwd = new String(txtPwd.getPassword());
        if (name.isEmpty() || pwd.isEmpty()) {
            JOptionPane.showMessageDialog(this, "用户名和密码不能为空", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (UserStore.login(name, pwd)) {
            mainFrame.onLoginSuccess(name);
        } else {
            JOptionPane.showMessageDialog(this, "用户名或密码错误（还没账号就点下面的注册）",
                    "登录失败", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** 注册并自动登录 */
    private void doRegister() {
        String name = txtName.getText().trim();
        String pwd = new String(txtPwd.getPassword());
        if (nameInvalid(name)) {
            JOptionPane.showMessageDialog(this, "用户名需 2~16 个字符，且不能包含 | 或 =",
                    "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (pwd.length() < 4) {
            JOptionPane.showMessageDialog(this, "密码至少需要 4 位", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (UserStore.register(name, pwd)) {
            JOptionPane.showMessageDialog(this, "注册成功，已自动登录！", "注册", JOptionPane.INFORMATION_MESSAGE);
            mainFrame.onLoginSuccess(name);
        } else {
            JOptionPane.showMessageDialog(this, "该用户名已被注册", "注册失败", JOptionPane.ERROR_MESSAGE);
        }
    }
}
