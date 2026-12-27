package cn.edu.whut.sept.zuul;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;

import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/** 将 Swing 输入转换为菜单操作，画面仅在操作后更新，窗口缩放复用上一帧。 */
final class AdventurePanel extends JPanel
{
    /** Swing 组件的序列版本，不用于保存游戏进度。 */
    private static final long serialVersionUID = 1L;
    /** 本窗口的交互状态。 */
    private final transient AdventureMenu menu;
    /** 与窗口大小无关的绘制器。 */
    private final transient PixelScreen screen = new PixelScreen();
    /** 复用逻辑画布，缩放时不解码插图、不重排文字。 */
    private final transient BufferedImage frame = new BufferedImage(
            PixelScreen.WIDTH, PixelScreen.HEIGHT, BufferedImage.TYPE_INT_RGB);

    /**
     * 绑定鼠标和键盘，所有交互都在 Swing 事件线程执行。
     * @param menu 由当前窗口独占的游戏菜单
     */
    AdventurePanel(AdventureMenu menu)
    {
        this.menu = menu;
        setPreferredSize(new Dimension(PixelScreen.WIDTH * 2, PixelScreen.HEIGHT * 2));
        setBackground(new Color(0x070611));
        bind("UP", () -> menu.select(menu.selected() - 1));
        bind("DOWN", () -> menu.select(menu.selected() + 1));
        bind("ENTER", menu::confirm);
        bind("SPACE", menu::confirm);
        bind("ESCAPE", menu::cancel);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent event)
            {
                int index = hit(event);
                setCursor(Cursor.getPredefinedCursor(index < 0 ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
                if (index >= 0 && index != menu.selected()) {
                    menu.select(index);
                    refresh();
                }
            }

            @Override
            public void mousePressed(MouseEvent event)
            {
                int index = hit(event);
                if (SwingUtilities.isRightMouseButton(event)) {
                    menu.cancel();
                }
                else if (SwingUtilities.isLeftMouseButton(event) && index >= 0) {
                    menu.select(index);
                    menu.confirm();
                }
                else {
                    return;
                }
                refresh();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        refresh();
    }

    /**
     * 使用窗口级绑定，点击场景后无需重新获取键盘焦点。
     * @param key 按键名称
     * @param action 要执行的菜单操作
     */
    private void bind(String key, Runnable action)
    {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event)
            {
                action.run();
                refresh();
            }
        });
    }

    /** 更新缓存，再由 Swing 合并重绘请求。 */
    private void refresh()
    {
        Graphics2D g = frame.createGraphics();
        try {
            screen.draw(g, menu);
        }
        finally {
            g.dispose();
        }
        repaint();
    }

    /** {@return 在当前窗口内等比居中放置逻辑画布的矩形} */
    private Rectangle viewport()
    {
        double scale = Math.min((double) getWidth() / frame.getWidth(), (double) getHeight() / frame.getHeight());
        int width = (int) Math.round(frame.getWidth() * scale);
        int height = (int) Math.round(frame.getHeight() * scale);
        return new Rectangle((getWidth() - width) / 2, (getHeight() - height) / 2, width, height);
    }

    /**
     * 逆向映射鼠标位置；留黑区域不接收点击。
     * @param event 鼠标事件
     * @return 选项编号，未命中返回 -1
     */
    private int hit(MouseEvent event)
    {
        Rectangle area = viewport();
        if (!area.contains(event.getPoint())) {
            return -1;
        }
        int x = (event.getX() - area.x) * frame.getWidth() / area.width;
        int y = (event.getY() - area.y) * frame.getHeight() / area.height;
        return PixelScreen.hit(menu, x, y);
    }

    /** {@inheritDoc} */
    @Override
    protected void paintComponent(Graphics graphics)
    {
        super.paintComponent(graphics);
        Rectangle area = viewport();
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(frame, area.x, area.y, area.width, area.height, null);
        }
        finally {
            g.dispose();
        }
    }
}
