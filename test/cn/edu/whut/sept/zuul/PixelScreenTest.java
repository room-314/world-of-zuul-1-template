package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.Test;

class PixelScreenTest
{
    private final AdventureMenu menu = new AdventureMenu(true);
    private final PixelScreen screen = new PixelScreen();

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

    @Test
    void takingAndDroppingChangesTheDeskAndItsHitAreaTogether()
    {
        BufferedImage original = draw();
        assertEquals(0, PixelScreen.hit(menu, 230, 166));
        assertEquals(2, PixelScreen.hit(menu, 315, 78));
        menu.select(PixelScreen.hit(menu, 402, 80));
        menu.confirm();
        BufferedImage empty = draw();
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
