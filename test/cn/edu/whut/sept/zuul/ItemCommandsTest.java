package cn.edu.whut.sept.zuul;

import static cn.edu.whut.sept.zuul.ConsoleSession.play;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;

/** 从玩家视角验证物品命令、地图和背包的协作。 */
@Isolated
class ItemCommandsTest
{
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

    @Test
    void heavyPrinterStaysInOffice()
    {
        String output = play("take map", "go south", "go east", "take printer", "look", "quit");

        assertTrue(output.contains("Too heavy! Remaining capacity: 4980 g."));
        assertTrue(output.contains("printer (6500 g)"));
        assertFalse(output.contains("Taken: printer"));
    }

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

    @Test
    void cookieDoesNotRespawnOnRevisitingEitherRoom()
    {
        String output = play("go west", "take cookie", "back", "go west", "look", "back",
                "go south", "go east", "take cookie", "back", "go east", "look", "quit");

        assertEquals(1, output.lines().filter("> Taken: cookie"::equals).count());
        assertFalse(output.contains("cookie (50 g)"));
    }

    @Test
    void eatRequiresCookieAsItsArgument()
    {
        String output = play("take map", "eat", "eat map", "eat cookie", "items", "quit");

        assertEquals(2, output.lines().filter("> Usage: eat cookie"::equals).count());
        assertTrue(output.contains("You are not carrying a magic cookie."));
        assertTrue(output.contains("Carried: 20 / 5000 g"));
    }
}
