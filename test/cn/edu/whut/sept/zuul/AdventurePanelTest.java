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

class AdventurePanelTest
{
    private static void key(AdventurePanel panel, String name)
    {
        Object binding = panel.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke(name));
        panel.getActionMap().get(binding).actionPerformed(null);
    }

    private static void mouse(AdventurePanel panel, int x, int y, int button)
    {
        int type = button == 0 ? MouseEvent.MOUSE_MOVED : MouseEvent.MOUSE_PRESSED;
        panel.dispatchEvent(new MouseEvent(panel, type, 0, 0, x, y, 1, false, button));
    }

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
