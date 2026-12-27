package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.Test;

/** 在未缩放的逻辑画布上对照场景像素与可点击区域，避开不同平台的字体渲染差异。 */
class PixelScreenTest
{
    /** 从笔记本仍在桌上的实验室开始。 */
    private final AdventureMenu menu = new AdventureMenu(true);
    /** 同一用例的各帧共用绘制器，只改变菜单状态。 */
    private final PixelScreen screen = new PixelScreen();

    /** 每个场景测试从独立的菜单和绘制器开始。 */
    PixelScreenTest()
    {
    }

    /**
     * 将当前菜单预览绘制到新的离屏画布。
     *
     * @return 原始分辨率的画面快照，像素坐标可直接用于命中检测
     */
    private BufferedImage draw()
    {
        BufferedImage result = new BufferedImage(PixelScreen.WIDTH, PixelScreen.HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = result.createGraphics();
        try {
            screen.draw(g, menu);
        }
        finally {
            g.dispose();
        }
        return result;
    }

    /** 拿走笔记本后桌面图像和调查热点应一起变化；查看背包时不能点到场景里的门。 */
    @Test
    void takingAndDroppingChangesTheDeskAndItsHitAreaTogether()
    {
        BufferedImage original = draw();
        assertEquals(0, PixelScreen.hit(menu, 230, 166));
        assertEquals(2, PixelScreen.hit(menu, 315, 78));
        menu.select(PixelScreen.hit(menu, 402, 80));
        menu.confirm();
        BufferedImage empty = draw();
        // 对照桌面和远离桌面的背景，区分局部物品变化与整幅场景切换。
        assertNotEquals(original.getRGB(230, 166), empty.getRGB(230, 166));
        assertEquals(original.getRGB(55, 75), empty.getRGB(55, 75));
        assertEquals(-1, PixelScreen.hit(menu, 230, 166));
        menu.select(3);
        menu.confirm();
        for (int i = 0; i < menu.size(); i++) {
            menu.select(i);
            draw();
            assertEquals(-1, PixelScreen.hit(menu, 315, 78));
        }
        menu.select(2);
        menu.confirm();
        menu.confirm();
        assertEquals(original.getRGB(230, 166), draw().getRGB(230, 166));
    }

    /** 地图只接受相邻地点；切换预览只移动指示箭头，确认后才改变玩家位置。 */
    @Test
    void onlyExitsAreClickableAndHoverDoesNotMoveThePlayer()
    {
        menu.select(2);
        menu.confirm();
        assertEquals(0, PixelScreen.hit(menu, 295, 154));
        assertEquals(1, PixelScreen.hit(menu, 181, 68));
        assertEquals(-1, PixelScreen.hit(menu, 295, 68));
        assertEquals(-1, PixelScreen.hit(menu, 68, 68));
        assertEquals(-1, PixelScreen.hit(menu, 400, 220));
        BufferedImage east = draw();
        menu.select(1);
        assertNotEquals(east.getRGB(295, 119), draw().getRGB(295, 119));
        assertEquals("计算机实验室", menu.here().name());
        menu.confirm();
        assertEquals("校门口", menu.here().name());
        assertEquals(-1, PixelScreen.hit(menu, 315, 78));
    }
}
