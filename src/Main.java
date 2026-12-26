import javax.swing.SwingUtilities;
import view.MainFrame;

/**
 * 程序入口：在事件分发线程（EDT）上创建并显示主窗口。
 * Swing 界面的创建和更新都应放在 EDT 中执行，保证线程安全。
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new MainFrame().setVisible(true);
            }
        });
    }
}
