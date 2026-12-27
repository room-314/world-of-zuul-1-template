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
    /** 由各用例通过 {@link ConsoleSession} 启动所需的游戏会话。 */
    GameTest()
    {
    }

    /** 帮助列表要按注册顺序列出原版命令和后续扩充的命令。 */
    @Test
    void helpListsRegisteredCommands()
    {
        String output = play("help", "quit");

        assertTrue(output.contains("Your command words are:"));
        assertTrue(output.contains("go  quit  help  look  back  take  drop  items  eat"));
    }

    /** 第二局应恢复默认姓名和空背包，上一局拿走的地图也应重新出现在校门口。 */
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

    /** 从办公室逐步退回实验室、校门口，只有第三次折返才提示没有上一站。 */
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

    /** 在起点折返失败后，仍能沿校门口的东侧出口进入阶梯教室。 */
    @Test
    void backAtStartLeavesPlayerAbleToMove()
    {
        String output = play("back", "go east", "quit");

        assertTrue(output.contains("There is no previous room."));
        assertTrue(output.contains("You are in a lecture theater."));
    }

    /** 用钥匙和地图区分两个房间，确认带参数的 {@code back} 不会提前消耗回退记录。 */
    @Test
    void backWithArgumentDoesNotConsumeHistory()
    {
        String output = play("go south", "back north", "look", "back", "look", "quit");

        assertTrue(output.contains("Usage: back"));
        assertTrue(output.contains("key (30 g)"));
        assertTrue(output.contains("map (20 g)"));
        assertFalse(output.contains("There is no previous room."));
    }

    /**
     * 到达实验室后插入一条不改变位置的命令，仍应只需一次折返就能到校门口。
     *
     * @param input 查看信息的命令、失败的移动或其他无效输入
     */
    @ParameterizedTest
    @ValueSource(strings = {"go", "go south", "look", "help", "quit now", "unknown"})
    void commandsWithoutMovementLeaveBackHistoryIntact(String input)
    {
        // 如果未移动的命令也入栈，回退后向东会进入办公室，而不是演讲厅。
        String output = play("go south", input, "back", "go east", "quit");

        assertTrue(output.contains("You are in a lecture theater."));
        assertFalse(output.contains("You are in the computing admin office."));
    }

    /** 调查校门口应显示位置、出口和地图，随后向南仍能走进实验室。 */
    @Test
    void lookAtEntranceRepeatsLocationAndExitsWithoutMoving()
    {
        String output = play("look", "go south", "quit");

        assertTrue(output.contains("> You are outside the main entrance of the university.\nExits:"));
        assertTrue(output.contains("map (20 g): a campus map with the lab circled"));
        assertTrue(output.contains("You are in a computing lab."));
    }

    /** 连续两次调查实验室都应只列出钥匙和笔记本，不混入起点的地图。 */
    @Test
    void repeatedLookShowsAllItemsInTheDestinationRoomOnly()
    {
        String output = play("go south", "look", "look", "quit");
        List<String> items = output.lines().map(String::strip).filter(line -> line.startsWith("- ")).toList();

        String key = "- key (30 g): a brass key marked Office";
        String notebook = "- notebook (300 g): a notebook full of circuit diagrams";
        assertEquals(List.of(key, notebook, key, notebook), items);
    }

    /** 阶梯教室里没有物品，每次调查都应给出明确的空清单。 */
    @Test
    void lookingTwiceInAnEmptyRoomReportsNoItemsBothTimes()
    {
        String output = play("go east", "look", "look", "quit");

        assertEquals(2, output.lines().filter("Items: none"::equals).count());
        assertFalse(output.contains("map (20 g)"));
    }

    /** {@code look map} 只提示用法，随后合法的 {@code look} 才列出地图。 */
    @Test
    void lookRejectsAnArgumentAndLeavesTheNextCommandUsable()
    {
        String output = play("look map", "look", "quit");

        assertTrue(output.contains("Usage: look"));
        assertEquals(1, output.lines().filter(line -> line.contains("map (20 g)")).count());
    }

    /**
     * 遇到无法识别的输入时应提示错误，并继续读取下一条移动命令。
     *
     * @param input 空行、纯空白、未知命令或大小写不符的命令
     */
    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "dance south", "GO south"})
    void unrecognizedInputDoesNotEndTheGame(String input)
    {
        String output = play(input, "go east", "quit");

        assertTrue(output.contains("I don't know what you mean..."));
        assertTrue(output.contains("You are in a lecture theater."));
    }

    /** 混用空格和制表符时仍只取前两个词，行尾多出的 {@code quit} 不会结束会话。 */
    @Test
    void onlyFirstTwoWordsOfEachLineAreUsed()
    {
        String output = play("  go\t south   quit", "go east", "quit");

        assertTrue(output.contains("You are in a computing lab."));
        assertTrue(output.contains("You are in the computing admin office."));
        assertFalse(output.contains("I don't know what you mean..."));
    }

    /** 单独输入 {@code go} 应询问方向，而不是把下一行当作方向参数。 */
    @Test
    void missingDirectionKeepsPlayerAtEntrance()
    {
        String output = play("go", "go east", "quit");

        assertTrue(output.contains("Go where?"));
        assertTrue(output.contains("You are in a lecture theater."));
    }

    /** 从实验室向南遇到死路后，下一步仍从实验室出发。 */
    @Test
    void nonexistentExitKeepsPlayerInLab()
    {
        // 从实验室向东是办公室，从起点向东则是演讲厅。
        String output = play("go south", "go south", "go east", "quit");

        assertTrue(output.contains("There is no door!"));
        assertTrue(output.contains("You are in the computing admin office."));
    }

    /** {@code quit now} 后的移动仍会执行，而单独的 {@code quit} 之后不再处理输入。 */
    @Test
    void onlyQuitWithoutArgumentsStopsTheSession()
    {
        String output = play("quit now", "go south", "quit", "go east");

        assertTrue(output.contains("Quit what?"));
        assertTrue(output.contains("You are in a computing lab."));
        assertTrue(output.contains("Thank you for playing.  Good bye."));
        assertFalse(output.contains("You are in the computing admin office."));
    }

    /** 输入流中没有任何字节时直接告别，不应凭空产生一条未知命令。 */
    @Test
    void emptyInputStreamEndsTheSessionWithoutAnUnknownCommand()
    {
        String output = ConsoleSession.playRaw(new String[0], "");

        assertTrue(output.contains("Thank you for playing.  Good bye."));
        assertFalse(output.contains("I don't know what you mean..."));
    }

    /**
     * 不显式输入 {@code quit} 时，最后一条命令和告别语都应只出现一次。
     *
     * @param input 末尾无换行、带 LF 或带 CRLF 的 {@code help} 命令
     */
    @ParameterizedTest
    @ValueSource(strings = {"help", "help\n", "help\r\n"})
    void lastCommandRunsOnceBeforeEndOfInput(String input)
    {
        String output = ConsoleSession.playRaw(new String[0], input);

        assertEquals(1, output.lines().filter("Your command words are:"::equals).count());
        assertEquals(1, output.lines().filter(line -> line.contains("Good bye.")).count());
        assertFalse(output.contains("I don't know what you mean..."));
    }

    /** 与零字节输入不同，单个换行符代表一条空命令，应先报错再告别。 */
    @Test
    void blankLineIsStillACommandBeforeEndOfInput()
    {
        String output = ConsoleSession.playRaw(new String[0], "\n");

        assertEquals(1, output.lines().filter(line -> line.contains("I don't know what you mean...")).count());
        assertTrue(output.contains("Thank you for playing.  Good bye."));
    }
}
