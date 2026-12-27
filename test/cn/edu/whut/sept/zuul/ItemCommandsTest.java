package cn.edu.whut.sept.zuul;

import static cn.edu.whut.sept.zuul.ConsoleSession.play;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** 从玩家视角验证物品命令、地图和背包的协作。 */
class ItemCommandsTest
{
    /** 每条命令序列从一局新游戏开始，避免继承上次拾取的物品。 */
    ItemCommandsTest()
    {
    }

    /** 清单应显示由两个启动参数组成的全名，并分别统计房间和背包的重量。 */
    @Test
    void itemsShowsPlayerNameAndBothWeights()
    {
        String output = ConsoleSession.playWithArgs(new String[] {"Ada", "Lee"},
                "take map", "go south", "take key", "items", "quit");

        assertTrue(output.contains("Room items:"));
        assertTrue(output.contains("notebook (300 g)"));
        assertTrue(output.contains("Room weight: 300 g"));
        assertTrue(output.contains("Backpack (Ada Lee):"));
        assertTrue(output.contains("map (20 g)"));
        assertTrue(output.contains("key (30 g)"));
        assertTrue(output.contains("Carried: 50 / 5000 g"));
    }

    /** 先放下钥匙再清空背包，两处重量之和应保持 350 克；再次清空只提示背包为空。 */
    @Test
    void droppingOneThenAllUpdatesBothTotals()
    {
        String output = play("take map", "go south", "take key", "take notebook", "back",
                "drop key", "items", "drop all", "items", "drop all", "quit");

        List<String> weights = output.lines()
                .filter(line -> line.startsWith("Room weight:") || line.startsWith("Carried:"))
                .toList();
        assertEquals(List.of("Room weight: 30 g", "Carried: 320 / 5000 g",
                "Room weight: 350 g", "Carried: 0 / 5000 g"), weights);
        assertTrue(output.contains("Dropped: key"));
        assertTrue(output.contains("Dropped all items."));
        assertTrue(output.contains("Backpack (Explorer): none"));
        assertTrue(output.contains("Your backpack is empty."));
    }

    /** 超重提示应扣除已携带地图的重量，拾取失败后仍能在办公室看到打印机。 */
    @Test
    void heavyPrinterStaysInOffice()
    {
        String output = play("take map", "go south", "go east", "take printer", "look", "quit");

        assertTrue(output.contains("Too heavy! Remaining capacity: 4980 g."));
        assertTrue(output.contains("printer (6500 g)"));
        assertFalse(output.contains("Taken: printer"));
    }

    /** 参数错误和物品不在指定位置时应分别提示原因，地图始终留在校门口。 */
    @Test
    void invalidCommandsAndMissingItemsLeaveTheRoomUnchanged()
    {
        String output = play("take", "drop", "items map", "take key", "drop map", "items", "quit");

        assertTrue(output.contains("Usage: take <item>"));
        assertTrue(output.contains("Usage: drop <item> or drop all"));
        assertTrue(output.contains("Usage: items"));
        assertTrue(output.contains("There is no key here."));
        assertTrue(output.contains("You are not carrying map."));
        assertTrue(output.contains("Room weight: 20 g"));
        assertTrue(output.contains("Carried: 0 / 5000 g"));
    }

    /** 同一局只能找到一块魔法饼干；仅持有它时仍搬不动打印机，吃掉后才可以。 */
    @Test
    void oneCookieInEitherHidingPlaceAllowsPickingUpThePrinter()
    {
        // 在同一局中搜索两个候选地点，不假设随机数会给出特定结果。
        String output = play("go west", "take cookie", "back", "go south", "go east", "take cookie",
                "items", "take printer", "eat cookie", "take printer", "eat cookie", "items", "quit");

        assertEquals(1, output.lines().filter("> Taken: cookie"::equals).count());
        assertEquals(1, output.lines().filter("> There is no cookie here."::equals).count());
        assertTrue(output.contains("Too heavy! Remaining capacity: 4950 g."));
        assertTrue(output.contains("New capacity: 7000 g."));
        assertTrue(output.contains("Taken: printer"));
        assertTrue(output.contains("You are not carrying a magic cookie."));
        assertTrue(output.contains("Room items: none"));
        assertEquals(List.of("Carried: 50 / 5000 g", "Carried: 6500 / 7000 g"),
                output.lines().filter(line -> line.startsWith("Carried:")).toList());
    }

    /** 分别重访酒吧和办公室，确认已拾取的饼干不会随重新进入房间而出现。 */
    @Test
    void cookieDoesNotRespawnOnRevisitingEitherRoom()
    {
        String output = play("go west", "take cookie", "back", "go west", "look", "back",
                "go south", "go east", "take cookie", "back", "go east", "look", "quit");

        assertEquals(1, output.lines().filter("> Taken: cookie"::equals).count());
        assertFalse(output.contains("cookie (50 g)"));
    }

    /** 缺少或用错参数时提示用法，参数正确但没有饼干时提示缺少物品。 */
    @Test
    void eatRequiresCookieAsItsArgument()
    {
        String output = play("take map", "eat", "eat map", "eat cookie", "items", "quit");

        assertEquals(2, output.lines().filter("> Usage: eat cookie"::equals).count());
        assertTrue(output.contains("You are not carrying a magic cookie."));
        assertTrue(output.contains("Carried: 20 / 5000 g"));
    }
}
