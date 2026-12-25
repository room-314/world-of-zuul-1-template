package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 验证房间之间的连接规则，不依赖游戏预设的校园地图。 */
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
        assertTrue(description.contains("east"));
        assertTrue(description.contains("north"));
    }
}
