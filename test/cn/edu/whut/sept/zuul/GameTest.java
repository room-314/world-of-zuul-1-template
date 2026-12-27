package cn.edu.whut.sept.zuul;

import static cn.edu.whut.sept.zuul.ConsoleSession.play;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 通过独立的命令输入与控制台输出验证完整游戏会话。 */
class GameTest
{
    @Test
    void helpListsRegisteredCommands()
    {
        String output = play("help", "quit");

        assertTrue(output.contains("Your command words are:"));
        assertTrue(output.contains("go  quit  help  look  back  take  drop  items  eat"));
    }

    @Test
    void consecutiveSessionsKeepPlayerNamesAndInventoriesSeparate()
    {
        String first = ConsoleSession.playWithArgs(new String[] {"小林"}, "take map", "items", "quit");
        String second = play("items", "quit");

        assertTrue(first.contains("Backpack (小林):"));
        assertTrue(first.contains("Carried: 20 / 5000 g"));
        assertTrue(second.contains("Backpack (Explorer): none"));
        assertTrue(second.contains("Room weight: 20 g"));
        assertFalse(second.contains("小林"));
    }

    @Test
    void consecutiveBackCommandsPrintEachPreviousRoomInOrder()
    {
        String output = play("go south", "go east", "back", "back", "back", "quit");

        String lab = "> You are in a computing lab.";
        String office = "> You are in the computing admin office.";
        String entrance = "> You are outside the main entrance of the university.";
        assertEquals(List.of(lab, office, lab, entrance),
                output.lines().filter(line -> line.startsWith("> You are ")).toList());
        assertEquals(1, output.lines().filter("> There is no previous room."::equals).count());
    }

    @Test
    void backAtStartLeavesPlayerAbleToMove()
    {
        String output = play("back", "go east", "quit");

        assertTrue(output.contains("There is no previous room."));
        assertTrue(output.contains("You are in a lecture theater."));
    }

    @Test
    void backWithArgumentDoesNotConsumeHistory()
    {
        String output = play("go south", "back north", "look", "back", "look", "quit");

        assertTrue(output.contains("Usage: back"));
        assertTrue(output.contains("key (30 g)"));
        assertTrue(output.contains("map (20 g)"));
        assertFalse(output.contains("There is no previous room."));
    }

    @ParameterizedTest
    @ValueSource(strings = {"go", "go south", "look", "help", "quit now", "unknown"})
    void commandsWithoutMovementLeaveBackHistoryIntact(String input)
    {
        // 如果未移动的命令也入栈，回退后向东会进入办公室，而不是演讲厅。
        String output = play("go south", input, "back", "go east", "quit");

        assertTrue(output.contains("You are in a lecture theater."));
        assertFalse(output.contains("You are in the computing admin office."));
    }

    @Test
    void lookAtEntranceRepeatsLocationAndExitsWithoutMoving()
    {
        String output = play("look", "go south", "quit");

        assertTrue(output.contains("> You are outside the main entrance of the university.\nExits:"));
        assertTrue(output.contains("map (20 g): a campus map with the lab circled"));
        assertTrue(output.contains("You are in a computing lab."));
    }

    @Test
    void repeatedLookShowsAllItemsInTheDestinationRoomOnly()
    {
        String output = play("go south", "look", "look", "quit");
        List<String> items = output.lines().map(String::strip).filter(line -> line.startsWith("- ")).toList();

        String key = "- key (30 g): a brass key marked Office";
        String notebook = "- notebook (300 g): a notebook full of circuit diagrams";
        assertEquals(List.of(key, notebook, key, notebook), items);
    }

    @Test
    void lookingTwiceInAnEmptyRoomReportsNoItemsBothTimes()
    {
        String output = play("go east", "look", "look", "quit");

        assertEquals(2, output.lines().filter("Items: none"::equals).count());
        assertFalse(output.contains("map (20 g)"));
    }

    @Test
    void lookRejectsAnArgumentAndLeavesTheNextCommandUsable()
    {
        String output = play("look map", "look", "quit");

        assertTrue(output.contains("Usage: look"));
        assertEquals(1, output.lines().filter(line -> line.contains("map (20 g)")).count());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "dance south", "GO south"})
    void unrecognizedInputDoesNotEndTheGame(String input)
    {
        String output = play(input, "go east", "quit");

        assertTrue(output.contains("I don't know what you mean..."));
        assertTrue(output.contains("You are in a lecture theater."));
    }

    @Test
    void onlyFirstTwoWordsOfEachLineAreUsed()
    {
        String output = play("  go\t south   quit", "go east", "quit");

        assertTrue(output.contains("You are in a computing lab."));
        assertTrue(output.contains("You are in the computing admin office."));
        assertFalse(output.contains("I don't know what you mean..."));
    }

    @Test
    void missingDirectionKeepsPlayerAtEntrance()
    {
        String output = play("go", "go east", "quit");

        assertTrue(output.contains("Go where?"));
        assertTrue(output.contains("You are in a lecture theater."));
    }

    @Test
    void nonexistentExitKeepsPlayerInLab()
    {
        // 从实验室向东是办公室，从起点向东则是演讲厅。
        String output = play("go south", "go south", "go east", "quit");

        assertTrue(output.contains("There is no door!"));
        assertTrue(output.contains("You are in the computing admin office."));
    }

    @Test
    void onlyQuitWithoutArgumentsStopsTheSession()
    {
        String output = play("quit now", "go south", "quit", "go east");

        assertTrue(output.contains("Quit what?"));
        assertTrue(output.contains("You are in a computing lab."));
        assertTrue(output.contains("Thank you for playing.  Good bye."));
        assertFalse(output.contains("You are in the computing admin office."));
    }

    @Test
    void emptyInputStreamEndsTheSessionWithoutAnUnknownCommand()
    {
        String output = ConsoleSession.playRaw(new String[0], "");

        assertTrue(output.contains("Thank you for playing.  Good bye."));
        assertFalse(output.contains("I don't know what you mean..."));
    }

    @ParameterizedTest
    @ValueSource(strings = {"help", "help\n", "help\r\n"})
    void lastCommandRunsOnceBeforeEndOfInput(String input)
    {
        String output = ConsoleSession.playRaw(new String[0], input);

        assertEquals(1, output.lines().filter("Your command words are:"::equals).count());
        assertEquals(1, output.lines().filter(line -> line.contains("Good bye.")).count());
        assertFalse(output.contains("I don't know what you mean..."));
    }

    @Test
    void blankLineIsStillACommandBeforeEndOfInput()
    {
        String output = ConsoleSession.playRaw(new String[0], "\n");

        assertEquals(1, output.lines().filter(line -> line.contains("I don't know what you mean...")).count());
        assertTrue(output.contains("Thank you for playing.  Good bye."));
    }
}
