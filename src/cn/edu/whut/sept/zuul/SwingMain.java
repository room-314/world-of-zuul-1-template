package cn.edu.whut.sept.zuul;

import java.awt.Dimension;
import java.awt.GraphicsEnvironment;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/** 图形入口，与接受玩家姓名的命令行入口 {@link Main} 相互独立。 */
public final class SwingMain
{
    /** 不需要创建入口类实例。 */
    private SwingMain()
    {
    }

    /**
     * 在事件线程上创建和显示游戏窗口。
     * @param args 默认打开实验室演示，传入 {@code --campus} 则从校门开始
     */
    public static void main(String[] args)
    {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("No display available. Run cn.edu.whut.sept.zuul.Main for the console game.");
            return;
        }
        boolean demo = args.length == 0;
        if (!demo && (args.length != 1 || !args[0].equals("--campus"))) {
            System.err.println("Usage: SwingMain [--campus]");
            return;
        }
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("World of Zuul　｜　↑↓ 选择　Enter 确认　Esc 返回");
            window.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            window.setContentPane(new AdventurePanel(new AdventureMenu(demo)));
            window.setMinimumSize(new Dimension(500, 350));
            window.pack();
            window.setLocationRelativeTo(null);
            window.setVisible(true);
        });
    }
}
