package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** 验证房间的连接规则和物品存放，不依赖游戏预设的校园地图。 */
class RoomTest
{
    /** 每个用例按需建房间，不预设出口和物品。 */
    RoomTest()
    {
    }

    /** 无出口时长描述仍应保留出口标题，查询任一未设置的方向都应返回 {@code null}。 */
    @Test
    void newRoomHasDescriptionButNoExits()
    {
        Room room = new Room("in a lab");

        assertEquals("in a lab", room.getShortDescription());
        assertEquals("You are in a lab.\nExits:", room.getLongDescription());
        assertNull(room.getExit("east"));
    }

    /** 两把同名钥匙应按放入次序留在实验室，不能相互覆盖或出现在办公室。 */
    @Test
    void roomsKeepSeparateListsAndPreserveSameNamedItems()
    {
        Room lab = new Room("in a lab");
        Room office = new Room("in an office");
        Item brassKey = new Item("key", "a brass key", 30);
        Item ironKey = new Item("key", "an iron key", 45);

        lab.addItem(brassKey);
        lab.addItem(ironKey);

        assertEquals(List.of(brassKey, ironKey), lab.getItems());
        assertTrue(office.getItems().isEmpty());
    }

    /** 已取出的清单不能被调用方修改，也不应随房间后续增加物品而变化。 */
    @Test
    void itemsAreReturnedAsAnImmutableSnapshot()
    {
        Room lab = new Room("in a lab");
        Item key = new Item("key", "a brass key", 30);
        lab.addItem(key);
        List<Item> snapshot = lab.getItems();

        lab.addItem(new Item("map", "a campus map", 20));

        assertEquals(List.of(key), snapshot);
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
        assertEquals(2, lab.getItems().size());
    }

    /** 拒绝空引用后，房间中不应残留无效条目。 */
    @Test
    void nullCannotBeAddedAsAnItem()
    {
        Room room = new Room("in a lab");

        assertThrows(NullPointerException.class, () -> room.addItem(null));
        assertTrue(room.getItems().isEmpty());
    }

    /** 只设置向东的出口，不应在目标房间自动生成向西的返程出口。 */
    @Test
    void exitDoesNotCreateAReturnPath()
    {
        Room lab = new Room("in a lab");
        Room office = new Room("in an office");
        lab.setExit("east", office);

        assertSame(office, lab.getExit("east"));
        assertNull(office.getExit("west"));
    }

    /** 两个方向原本通往同一房间，改接东侧出口不应改变北侧出口或重复列出方向。 */
    @Test
    void replacingOneExitLeavesOtherDirectionsIntact()
    {
        Room lab = new Room("in a lab");
        Room office = new Room("in an office");
        Room hall = new Room("in a hall");
        lab.setExit("east", office);
        lab.setExit("north", office);
        lab.setExit("east", hall);

        assertSame(hall, lab.getExit("east"));
        assertSame(office, lab.getExit("north"));
        // 出口顺序由 HashMap 决定，验证方向而不是拼接顺序。
        String description = lab.getLongDescription();
        String prefix = "You are in a lab.\nExits: ";
        assertTrue(description.startsWith(prefix));
        assertEquals(Set.of("east", "north"), Set.of(description.substring(prefix.length()).split(" ")));
    }
}
