package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import cn.edu.whut.sept.zuul.AdventureMenu.Picture;
import cn.edu.whut.sept.zuul.AdventureMenu.View;

/** 通过玩家可见的选项和预览检查菜单操作，不依赖窗口、点击坐标或菜单内部的玩家对象。 */
class AdventureMenuTest
{
    /** 默认从已拿到地图和钥匙的实验室开始；普通开局用例会换成校门口的新会话。 */
    private AdventureMenu menu = new AdventureMenu(true);

    /** 每个用例使用独立菜单，前一次操作不会改变下一局的物品或路径。 */
    AdventureMenuTest()
    {
    }

    /** {@return 当前菜单按显示顺序排列的选项文字} */
    private List<String> labels()
    {
        return IntStream.range(0, menu.size()).mapToObj(menu::label).toList();
    }

    /**
     * 按文字逐项选择并确认。每次确认都可能重建菜单，下一步要重新查找选项。
     *
     * @param path 按操作顺序给出的选项文字，可跨越多级菜单
     * @throws AssertionError 当前菜单中没有指定选项，错误信息会列出实际可选项
     */
    private void choose(String... path)
    {
        for (String label : path) {
            List<String> available = labels();
            assertTrue(available.contains(label), label + " 不在 " + available);
            menu.select(available.indexOf(label));
            menu.confirm();
        }
    }

    /** {@return 当前选项的预览，不执行确认动作} */
    private View current()
    {
        return menu.view(menu.selected());
    }

    /** 用命令行重走演示路线，核对拾取笔记本后实验室已空、负重为 350 克；放下后桌面应恢复。 */
    @Test
    void demoAndConsoleReachTheSameBackpackAndRoom()
    {
        assertEquals(Picture.LAB, current().picture());
        assertTrue(current().second().contains("Office"));
        choose("背包");
        assertEquals("背包　50 / 5000 g", current().heading());
        assertEquals(Picture.MAP, current().picture());
        assertEquals(Picture.KEY, menu.view(1).picture());
        choose("返回", "拾取");
        assertEquals(Picture.DESK, current().picture());
        choose("拾取");
        assertTrue(current().first().contains("没有"));
        choose("背包");
        assertEquals("背包　350 / 5000 g", current().heading());
        assertEquals(List.of("地图", "钥匙", "笔记本", "全部放下", "返回"), labels());
        String transcript = ConsoleSession.play("take map", "go south", "take key", "take notebook", "items");
        assertTrue(transcript.contains("Room items: none"));
        assertTrue(transcript.contains("Carried: 350 / 5000 g"));
        choose("笔记本");
        assertEquals(Picture.NOTEBOOK, current().picture());
        choose("放下");
        assertEquals(Picture.LAB, current().picture());
    }

    /** 切换目的地预览或取消移动都不应入栈，折返时只经过实际到访的房间。 */
    @Test
    void cancellationAndHoverNeverConsumeMovementHistory()
    {
        menu.cancel();
        menu.select(-1);
        assertEquals("折返", menu.label(menu.selected()));
        menu.select(menu.size());
        assertEquals(0, menu.selected());
        choose("移动");
        assertEquals(List.of("向东", "向北", "取消"), labels());
        assertEquals("管理办公室", current().destination().name());
        menu.select(1);
        assertEquals("校门口", current().destination().name());
        menu.cancel();
        assertEquals("计算机实验室", current().heading());
        choose("移动", "向东", "移动");
        assertEquals(List.of("向西", "取消"), labels());
        choose("取消", "折返");
        assertEquals("计算机实验室", current().heading());
        choose("折返", "折返");
        assertTrue(current().first().contains("起点"));
    }

    /** 从校门口正常开局时背包为空，到实验室后仍能在钥匙和笔记本之间选择。 */
    @Test
    void normalStartOffersAllRoomItemsWithoutGrantingTheDemoInventory()
    {
        menu = new AdventureMenu(false);
        assertEquals("校门口", current().heading());
        choose("背包");
        assertEquals(List.of("返回"), labels());
        choose("返回", "移动", "向东", "调查");
        assertTrue(current().second().contains("没有"));
        choose("折返", "移动", "向南", "拾取");
        assertEquals(List.of("钥匙", "笔记本", "返回"), labels());
        choose("返回", "拾取", "钥匙", "背包");
        assertEquals("背包　30 / 5000 g", current().heading());
    }

    /** “全部放下”默认选择取消；在校门口选择确定后，折返实验室应看到空桌面。 */
    @Test
    void droppingElsewhereDoesNotPutTheNotebookBackOnTheDesk()
    {
        choose("拾取", "移动", "向北", "背包", "全部放下");
        menu.confirm();
        assertTrue(labels().contains("笔记本"));
        choose("全部放下", "确定", "调查");
        assertTrue(current().second().contains("地图、钥匙、笔记本"));
        choose("折返");
        assertEquals(Picture.DESK, current().picture());
    }

    /** 根据本局的饼干位置选择路线，验证同一台打印机在吃饼干前超重、吃掉后可以拾取。 */
    @Test
    void theSingleCookieMakesTheHeavyPrinterPortable()
    {
        choose("移动", "向东");
        boolean inOffice = current().second().contains("魔法饼干");
        choose("拾取");
        if (inOffice) {
            choose("打印机");
        }
        assertTrue(current().second().contains("4950 g"));
        if (!inOffice) {
            choose("折返", "折返", "移动", "向西");
        }
        choose("拾取", "魔法饼干", "背包", "魔法饼干", "吃掉");
        assertTrue(current().second().contains("7000 g"));
        if (!inOffice) {
            choose("折返", "移动", "向南", "移动", "向东");
        }
        choose("拾取", "背包");
        assertEquals("背包　6550 / 7000 g", current().heading());
        assertEquals(List.of("地图", "钥匙", "打印机", "全部放下", "返回"), labels());
    }
}
