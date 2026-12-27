package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

/**
 * 在 Swing 事件派发线程上驱动面板，直接向缓冲图绘制，不创建顶层窗口。
 * 测试覆盖面板的按键绑定和鼠标坐标转换，不依赖桌面焦点或系统光标位置。
 */
class AdventurePanelTest
{
    /** 面板在各用例的事件线程任务中创建，不在测试线程上初始化 Swing 组件。 */
    AdventurePanelTest()
    {
    }

    /**
     * 经由面板的输入映射和动作映射触发按键，避免直接调用菜单而漏测绑定。
     *
     * @param panel 已注册窗口级键盘动作的面板
     * @param name 能被 {@link KeyStroke#getKeyStroke(String)} 识别的按键名
     */
    private static void key(AdventurePanel panel, String name)
    {
        Object binding = panel.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke(name));
        panel.getActionMap().get(binding).actionPerformed(null);
    }

    /**
     * 向面板派发鼠标事件，保留缩放和留黑产生的偏移，让面板自行换算逻辑坐标。
     *
     * @param panel 已设置实际宽高的面板
     * @param x 相对面板左上角的横坐标
     * @param y 相对面板左上角的纵坐标
     * @param button 0 表示悬停，1 和 3 分别表示按下左键和右键
     */
    private static void mouse(AdventurePanel panel, int x, int y, int button)
    {
        int type = button == 0 ? MouseEvent.MOUSE_MOVED : MouseEvent.MOUSE_PRESSED;
        panel.dispatchEvent(new MouseEvent(panel, type, 0, 0, x, y, 1, false, button));
    }

    /**
     * 同步绘制当前面板，不等待系统安排下一次重绘。
     *
     * @param panel 宽高均为正的待测面板
     * @return 与面板同尺寸的独立图像，后续操作不会覆盖这一帧
     */
    private static BufferedImage paint(AdventurePanel panel)
    {
        BufferedImage result = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = result.createGraphics();
        try {
            panel.paint(g);
        }
        finally {
            g.dispose();
        }
        return result;
    }

    /**
     * 用键盘拾取笔记本，核对桌面像素与背包重量，再用取消键返回实验室。
     *
     * @throws Exception 等待事件线程时被中断，或事件线程中的测试失败
     */
    @Test
    void keyboardChangesTheRenderedFrameWithoutAnOpenWindow() throws Exception
    {
        SwingUtilities.invokeAndWait(() -> {
            AdventureMenu menu = new AdventureMenu(true);
            AdventurePanel panel = new AdventurePanel(menu);
            panel.setSize(panel.getPreferredSize());
            BufferedImage before = paint(panel);
            key(panel, "DOWN");
            key(panel, "ENTER");
            BufferedImage after = paint(panel);
            // 默认放大两倍，逻辑点 (230, 166) 对应的像素块内应保持同色。
            assertNotEquals(before.getRGB(460, 332), after.getRGB(460, 332));
            assertEquals(after.getRGB(460, 332), after.getRGB(461, 333));
            key(panel, "UP");
            key(panel, "UP");
            key(panel, "SPACE");
            assertEquals("背包　350 / 5000 g", menu.view(0).heading());
            key(panel, "ESCAPE");
            assertEquals("计算机实验室", menu.view(0).heading());
        });
    }

    /**
     * 先验证左右黑边不响应鼠标，再改为上下留黑的非整数缩放，检查地图只允许前往相邻地点。
     *
     * @throws Exception 等待事件线程时被中断，或事件线程中的测试失败
     */
    @Test
    void resizeAndLetterboxingDoNotDisplaceTargets() throws Exception
    {
        SwingUtilities.invokeAndWait(() -> {
            AdventureMenu menu = new AdventureMenu(true);
            AdventurePanel panel = new AdventurePanel(menu);
            panel.setSize(1200, 608); // 两边各留 120 像素。
            mouse(panel, 20, 158, 1);
            mouse(panel, 1199, 158, 0);
            assertEquals(0, menu.selected());
            mouse(panel, 960, 230, 0);
            assertEquals(2, menu.selected());
            assertEquals("移动", menu.label(2));
            mouse(panel, 750, 156, 1);
            assertEquals("向东", menu.label(0));
            mouse(panel, 750, 156, 3);
            assertEquals("调查", menu.label(0));
            panel.setSize(720, 556); // 上下各留 50 像素，放大 1.5 倍。
            mouse(panel, 630, 222, 1);
            mouse(panel, 442, 152, 1); // 阶梯教室不相邻。
            assertEquals("计算机实验室", menu.here().name());
            mouse(panel, 442, 281, 1);
            assertEquals("管理办公室", menu.here().name());
        });
    }
}
