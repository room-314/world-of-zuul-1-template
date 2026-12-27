package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 使用独立的小地图验证玩家路径，不依赖预设出口或控制台文字。 */
class PlayerTest
{
    /** 路径的起点，也可作为绕行后再次到达的房间。 */
    private final Room entrance = new Room("at the entrance");
    /** 中途的分岔点，各用例分别设置需要的出口。 */
    private final Room lab = new Room("in the lab");
    /** 沿实验室东侧出口可到达的终点。 */
    private final Room office = new Room("in the office");
    /** 初始路径中只有入口的玩家。 */
    private final Player player = new Player(entrance);

    /** 每次测试都从未连通的房间和全新的路径开始。 */
    PlayerTest()
    {
    }

    /** 即使没有反向出口，也能沿来路逐步退回；到达起点后不能继续折返。 */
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

    /** 一次成功移动后再走向不存在的出口，应恰好保留一次回退机会。 */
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

    /** 主动走回入口也算新的一步，折返时应先回到实验室。 */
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

    /** 从办公室退回岔口再改走西侧，回退路径中不应再出现办公室。 */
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

    /** 两名玩家共用起点和出口，但一人的移动不能给另一人增加回退记录。 */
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
