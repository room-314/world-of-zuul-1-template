package cn.edu.whut.sept.zuul;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import javax.imageio.ImageIO;

import cn.edu.whut.sept.zuul.AdventureMenu.Picture;
import cn.edu.whut.sept.zuul.AdventureMenu.Place;
import cn.edu.whut.sept.zuul.AdventureMenu.View;

/** 在固定分辨率下排版。插图、文字、菜单和鼠标命中区域共用一套逻辑坐标。 */
final class PixelScreen
{
    /** 逻辑宽度。 */
    static final int WIDTH = 480;
    /** 逻辑高度。 */
    static final int HEIGHT = 304;
    /** 插图左上角到画布边缘的距离。 */
    private static final int INSET = 12;
    /** 菜单边框。 */
    private static final Rectangle MENU = new Rectangle(374, 11, 94, 210);
    /** 标题和线索的颜色。 */
    private static final Color GOLD = new Color(0xffc678);
    /** 普通文字和边线的颜色。 */
    private static final Color IVORY = new Color(0xfff4de);
    /** 按原始尺寸读取，每次打开窗口只解码一次。 */
    private final Map<Picture, BufferedImage> pictures = new EnumMap<>(Picture.class);
    /** 透明底的像素手形光标。 */
    private final BufferedImage pointer = load("pointer");
    /** 菜单与正文用字。 */
    private final Font body;
    /** 地点和背包标题用字。 */
    private final Font heading;

    /** 优先使用宋体点阵字形，其他平台交由 Java 逻辑字体选择字形。 */
    PixelScreen()
    {
        Font song = new Font("SimSun", Font.PLAIN, 16);
        body = song.canDisplay('调') ? song : new Font(Font.DIALOG, Font.PLAIN, 16);
        heading = body.deriveFont(14f);
        for (Picture picture : Picture.values()) {
            pictures.put(picture, load(picture.name().toLowerCase(Locale.ROOT)));
        }
    }

    /**
     * 从类路径加载插图，使打包运行不依赖当前工作目录。
     * @param name 不含扩展名的文件名
     * @return 解码后的像素图
     */
    private static BufferedImage load(String name)
    {
        String path = "/zuul/" + name + ".png";
        try (InputStream input = PixelScreen.class.getResourceAsStream(path)) {
            if (input == null) {
                throw new IOException("Missing picture: " + path);
            }
            BufferedImage image = ImageIO.read(input);
            if (image == null) {
                throw new IOException("Invalid picture: " + path);
            }
            return image;
        }
        catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    /**
     * 绘制和点击检测共用的菜单行。
     * @param menu 当前菜单
     * @param index 选项编号
     * @return 该项的可点击区域
     */
    private static Rectangle row(AdventureMenu menu, int index)
    {
        int step = Math.min(36, 192 / menu.size());
        return new Rectangle(MENU.x, 25 + index * step, MENU.width, step);
    }

    /**
     * 解析菜单行、相邻建筑及实验室内的物品或门。非相邻地点不能穿越。
     * @param menu 当前菜单
     * @param x 逻辑横坐标
     * @param y 逻辑纵坐标
     * @return 命中选项的编号，空白处为 -1
     */
    static int hit(AdventureMenu menu, int x, int y)
    {
        for (int i = 0; i < menu.size(); i++) {
            if (row(menu, i).contains(x, y)) {
                return i;
            }
            Place place = menu.view(i).destination();
            if (place != null && Math.abs(x - INSET - place.x()) <= 36
                    && Math.abs(y - INSET - place.y()) <= 27) {
                return i;
            }
        }
        Picture picture = menu.view(menu.selected()).picture();
        if (menu.exploring() && picture != Picture.MAP) {
            if (new Rectangle(278, 18, 58, 99).contains(x - INSET, y - INSET)) {
                return 2; // 门：打开移动菜单，仍需确认方向。
            }
            if (picture == Picture.LAB && new Rectangle(142, 138, 135, 65).contains(x - INSET, y - INSET)) {
                return 0; // 桌上的笔记本：调查而非直接拿走。
            }
        }
        return -1;
    }

    /**
     * 只读绘制一帧，不改变选择或游戏状态。
     * @param g 未缩放的逻辑画布
     * @param menu 当前界面状态
     */
    void draw(Graphics2D g, AdventureMenu menu)
    {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.setColor(new Color(0x070611));
        g.fillRect(0, 0, WIDTH, HEIGHT);
        View view = menu.view(menu.selected());
        g.drawImage(pictures.get(view.picture()), INSET, INSET, null);
        if (view.picture() == Picture.MAP) {
            Place here = menu.here();
            g.setColor(new Color(0x442334));
            g.fillOval(INSET + here.x() - 36, INSET + here.y() - 5, 9, 9);
            g.setColor(GOLD);
            g.fillOval(INSET + here.x() - 34, INSET + here.y() - 3, 5, 5);
        }
        if (view.destination() != null) {
            int x = INSET + view.destination().x();
            int y = INSET + view.destination().y() - 31;
            g.setColor(new Color(0x393385));
            g.fillPolygon(new int[] {x - 7, x + 7, x}, new int[] {y - 7, y - 7, y + 1}, 3);
        }
        drawMenu(g, menu);
        g.setFont(heading);
        g.setColor(GOLD);
        g.drawString(view.heading(), 24, 244);
        g.setFont(body);
        line(g, view.first(), 267);
        line(g, view.second(), 291);
    }

    /**
     * 在正文中突出引号内的线索。
     * @param g 逻辑画布
     * @param text 单行正文
     * @param y 文字基线
     */
    private static void line(Graphics2D g, String text, int y)
    {
        int x = 36;
        g.setColor(IVORY);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '「') {
                g.setColor(GOLD);
            }
            g.drawString(String.valueOf(c), x, y);
            x += c < 128 ? 9 : 17;
            if (c == '」') {
                g.setColor(IVORY);
            }
        }
    }

    /**
     * 绘制细边框、指针和右侧选项。
     * @param g 逻辑画布
     * @param menu 当前菜单
     */
    private void drawMenu(Graphics2D g, AdventureMenu menu)
    {
        g.setFont(body);
        g.setColor(new Color(0x806781));
        g.drawRoundRect(MENU.x, MENU.y, MENU.width - 1, MENU.height - 1, 8, 8);
        g.setColor(IVORY);
        g.drawRoundRect(MENU.x + 1, MENU.y + 1, MENU.width - 3, MENU.height - 3, 7, 7);
        for (int i = 0; i < menu.size(); i++) {
            Rectangle box = row(menu, i);
            int y = (int) box.getCenterY();
            if (i == menu.selected()) {
                g.setColor(new Color(0x393385));
                int height = Math.min(26, box.height - 2);
                g.fillRect(MENU.x + 6, y - height / 2, MENU.width - 12, height);
                g.drawImage(pointer, 381, y - 6, null);
            }
            String label = menu.label(i);
            g.setColor(IVORY);
            if (label.length() == 2) {
                g.drawString(label.substring(0, 1), 404, y + 6);
                g.drawString(label.substring(1), 432, y + 6);
            }
            else {
                g.drawString(label, 429 - label.length() * 8, y + 6);
            }
        }
    }

}
