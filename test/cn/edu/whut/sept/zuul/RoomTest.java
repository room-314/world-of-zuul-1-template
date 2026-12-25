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
    @Test
    void newRoomHasDescriptionButNoExits()
    {
        Room room = new Room("in a lab");

        assertEquals("in a lab", room.getShortDescription());
        assertEquals("You are in a lab.\nExits:", room.getLongDescription());
        assertNull(room.getExit("east"));
    }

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

    @Test
    void nullCannotBeAddedAsAnItem()
    {
        Room room = new Room("in a lab");

        assertThrows(NullPointerException.class, () -> room.addItem(null));
        assertTrue(room.getItems().isEmpty());
    }

    @Test
    void exitDoesNotCreateAReturnPath()
    {
        Room lab = new Room("in a lab");
        Room office = new Room("in an office");
        lab.setExit("east", office);

        assertSame(office, lab.getExit("east"));
        assertNull(office.getExit("west"));
    }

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
