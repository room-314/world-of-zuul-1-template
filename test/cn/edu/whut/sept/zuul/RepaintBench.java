package cn.edu.whut.sept.zuul;

import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Locale;

import javax.swing.Action;
import javax.swing.SwingUtilities;

/**
 * 手动比较两种面板尺寸下的离屏绘制耗时，不作为 JUnit 的通过条件。
 * 每种尺寸复用一张缓冲图，不计入窗口合成和显示器刷新时间，结果不能换算为实际帧率。
 */
public final class RepaintBench
{
    /** 每组正式计时前执行的次数，预热耗时不进入统计。 */
    private static final int WARMUP = 200;
    /** 每组用于计算中位数和第 95 百分位数的样本数。 */
    private static final int SAMPLES = 1000;

    /** 采样由命令行入口启动，无需创建基准实例。 */
    private RepaintBench()
    {
    }

    /**
     * 在 Swing 事件派发线程上分别以两倍和三倍尺寸绘制面板。
     * 第一组只绘制缓存帧，第二组还包括切换菜单选项和更新逻辑画布的耗时。
     *
     * @param args 不使用命令行参数
     * @throws Exception 等待事件线程时被中断，或事件线程中的采样任务失败
     */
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

    /**
     * 预热后对每次操作单独计时，将耗时排序后以毫秒输出 P50 和 P95。
     *
     * @param label 包含面板尺寸和操作类型的组名
     * @param draw 每次采样同步执行的绘制操作
     */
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
