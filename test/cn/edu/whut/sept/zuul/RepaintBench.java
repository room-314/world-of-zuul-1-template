package cn.edu.whut.sept.zuul;

import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Locale;

import javax.swing.Action;
import javax.swing.SwingUtilities;

/** 手动运行的离屏重绘采样，不作为 JUnit 的性能门槛。 */
public final class RepaintBench
{
    private static final int WARMUP = 200;
    private static final int SAMPLES = 1000;

    private RepaintBench()
    {
    }

    /** 在同一事件线程比较缓存重绘和切换选项后重绘，不包含窗口系统和显示器延迟。 */
    public static void main(String[] args) throws Exception
    {
        SwingUtilities.invokeAndWait(() -> {
            AdventurePanel panel = new AdventurePanel(new AdventureMenu(true));
            Action next = panel.getActionMap().get("DOWN");
            ActionEvent event = new ActionEvent(panel, ActionEvent.ACTION_PERFORMED, "DOWN");
            for (int scale : new int[] {2, 3}) {
                int width = PixelScreen.WIDTH * scale;
                int height = PixelScreen.HEIGHT * scale;
                panel.setSize(width, height);
                BufferedImage buffer = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
                Graphics2D graphics = buffer.createGraphics();
                try {
                    String size = width + "x" + height;
                    measure(size + " cached", () -> panel.paint(graphics));
                    measure(size + " select+paint", () -> {
                        next.actionPerformed(event);
                        panel.paint(graphics);
                    });
                }
                finally {
                    graphics.dispose();
                }
            }
        });
    }

    private static void measure(String label, Runnable draw)
    {
        for (int i = 0; i < WARMUP; i++) {
            draw.run();
        }
        long[] times = new long[SAMPLES];
        for (int i = 0; i < times.length; i++) {
            long start = System.nanoTime();
            draw.run();
            times[i] = System.nanoTime() - start;
        }
        Arrays.sort(times);
        System.out.printf(Locale.ROOT, "%s: p50=%.3f ms, p95=%.3f ms%n", label,
                times[SAMPLES / 2 - 1] / 1_000_000.0, times[SAMPLES * 95 / 100 - 1] / 1_000_000.0);
    }
}
