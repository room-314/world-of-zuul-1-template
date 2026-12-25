package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 使用独立的小地图验证玩家路径，不依赖预设出口或控制台文字。 */
class PlayerTest
{
    private final Room entrance = new Room("at the entrance");
    private final Room lab = new Room("in the lab");
    private final Room office = new Room("in the office");
    private final Player player = new Player(entrance);

    @Test
    void backRetracesOneWayExitsAndStopsAtStart()
    {
        entrance.setExit("south", lab);
        lab.setExit("east", office);
        assertTrue(player.go("south"));
        assertTrue(player.go("east"));
        assertSame(office, player.getCurrentRoom());

        assertTrue(player.back());
        assertSame(lab, player.getCurrentRoom());
        assertTrue(player.back());
        assertSame(entrance, player.getCurrentRoom());
        assertFalse(player.back());
        assertSame(entrance, player.getCurrentRoom());
    }

    @Test
    void failedMoveDoesNotCreateOrEraseHistory()
    {
        entrance.setExit("south", lab);
        player.go("south");

        assertFalse(player.go("east"));
        assertSame(lab, player.getCurrentRoom());
        assertTrue(player.back());
        assertSame(entrance, player.getCurrentRoom());
        assertFalse(player.back());
    }

    @Test
    void walkingToTheStartingRoomDoesNotResetHistory()
    {
        entrance.setExit("south", lab);
        lab.setExit("north", entrance);
        player.go("south");
        player.go("north");

        assertSame(entrance, player.getCurrentRoom());
        assertTrue(player.back());
        assertSame(lab, player.getCurrentRoom());
        assertTrue(player.back());
        assertSame(entrance, player.getCurrentRoom());
    }

    @Test
    void takingANewBranchAfterBackDoesNotRestoreTheOldBranch()
    {
        Room hallway = new Room("in the hallway");
        entrance.setExit("south", lab);
        lab.setExit("east", office);
        lab.setExit("west", hallway);
        player.go("south");
        player.go("east");
        player.back();

        assertTrue(player.go("west"));
        assertSame(hallway, player.getCurrentRoom());
        assertTrue(player.back());
        assertSame(lab, player.getCurrentRoom());
        assertTrue(player.back());
        assertSame(entrance, player.getCurrentRoom());
        assertFalse(player.back());
    }

    @Test
    void playersOnTheSameMapHaveIndependentPaths()
    {
        Player other = new Player(entrance);
        entrance.setExit("south", lab);
        player.go("south");

        assertFalse(other.back());
        assertSame(entrance, other.getCurrentRoom());
        assertSame(lab, player.getCurrentRoom());
    }
}
