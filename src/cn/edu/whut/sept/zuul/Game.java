package cn.edu.whut.sept.zuul;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.concurrent.ThreadLocalRandom;

import cn.edu.whut.sept.zuul.CommandRegistry.Result;

/**
 * 管理一局 World of Zuul 游戏的校园地图、玩家和命令循环。
 * 创建实例时初始化地图，调用 {@link #play()} 后才开始读取玩家输入。
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class Game
{
    /** 将玩家输入转换为命令的解析器。 */
    private final Parser parser;
    /** 本局游戏的输出流，和物品命令处理器共用。 */
    private final PrintStream out;
    /** 当前游戏的命令与处理方法，注册顺序即帮助中的显示顺序。 */
    private final CommandRegistry commands;
    /** 当前玩家，负责保存所在房间和可回退的路径。 */
    private final Player player;

    /** 使用默认玩家姓名开始一局游戏。 */
    public Game()
    {
        this(Player.DEFAULT_NAME);
    }

    /**
     * 创建校园地图和解析器，将玩家置于校门外并注册可用命令。
     *
     * @param playerName 在背包清单中显示的玩家姓名
     */
    public Game(String playerName)
    {
        this(playerName, System.in, System.out);
    }

    /**
     * 创建拥有独立输入与输出的游戏会话。
     *
     * @param playerName 在背包清单中显示的玩家姓名
     * @param input 本局命令的来源
     * @param output 本局提示符、描述和命令结果的输出目的地
     */
    Game(String playerName, InputStream input, PrintStream output)
    {
        player = new Player(playerName, createRooms());
        parser = new Parser(input);
        out = output;
        ItemCommands itemCommands = new ItemCommands(player, out);
        commands = new CommandRegistry(this::unknownCommand);
        commands.register("go", this::goRoom);
        commands.register("quit", this::quit);
        commands.register("help", this::printHelp);
        commands.register("look", itemCommands::look);
        commands.register("back", this::back);
        commands.register("take", itemCommands::take);
        commands.register("drop", itemCommands::drop);
        commands.register("items", itemCommands::items);
        commands.register("eat", itemCommands::eat);
    }

    /**
     * 创建校园的五个地点，布置物品并连接各处出口。
     *
     * @return 玩家开始游戏时所在的校门外区域
     */
    private Room createRooms()
    {
        Room outside, theater, pub, lab, office;

        // 先创建所有房间，再用同一批对象建立往返路径。
        outside = new Room("outside the main entrance of the university");
        theater = new Room("in a lecture theater");
        pub = new Room("in the campus pub");
        lab = new Room("in a computing lab");
        office = new Room("in the computing admin office");

        outside.addItem(new Item("map", "a campus map with the lab circled", 20));
        lab.addItem(new Item("key", "a brass key marked Office", 30));
        lab.addItem(new Item("notebook", "a notebook full of circuit diagrams", 300));
        office.addItem(new Item("printer", "a printer with a paper jam", 6500));
        pub.addItem(new Item("mug", "a chipped university mug", 350));

        // 只在建图时随机选择一次，玩家离开再返回时不会重新生成饼干。
        Room hidingPlace = ThreadLocalRandom.current().nextBoolean() ? pub : office;
        hidingPlace.addItem(Item.MAGIC_COOKIE);

        // setExit 只设置单向出口，返程方向需要在相邻房间中另行设置。
        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);

        theater.setExit("west", outside);

        pub.setExit("east", outside);

        lab.setExit("north", outside);
        lab.setExit("east", office);

        office.setExit("west", lab);

        return outside;
    }

    /** 显示起点信息，逐条执行命令，收到有效的 {@code quit} 或输入流结束时告别。 */
    public void play()
    {
        printWelcome();

        while (true) {
            out.print("> ");
            out.flush();
            Command command = parser.getCommand();
            if (command == null || commands.execute(command) == Result.QUIT) {
                break;
            }
        }
        out.println("Thank you for playing.  Good bye.");
    }

    /** 显示欢迎语、帮助提示和当前房间的描述。 */
    private void printWelcome()
    {
        out.println();
        out.println("Welcome to the World of Zuul!");
        out.println("World of Zuul is a new, incredibly boring adventure game.");
        out.println("Type 'help' if you need help.");
        out.println();
        printLocation();
    }

    /** 显示玩家当前所在的位置及其可用出口。 */
    private void printLocation()
    {
        out.println(player.getCurrentRoom().getLongDescription());
    }

    /**
     * 提示玩家当前输入无法识别，不改变游戏状态。
     *
     * @param command 命令词缺失或未注册的输入
     * @return 继续读取命令
     */
    private Result unknownCommand(Command command)
    {
        out.println("I don't know what you mean...");
        return Result.CONTINUE;
    }

    /**
     * 执行 {@code help}，按注册顺序列出可执行的命令词。
     *
     * @param command 帮助命令，忽略附加参数
     * @return 继续读取命令
     */
    private Result printHelp(Command command)
    {
        out.println("You are lost. You are alone. You wander");
        out.println("around at the university.");
        out.println("A magic cookie is hidden in the pub or the office.");
        out.println("Use 'take cookie' before 'eat cookie'. Use 'drop all' to empty your backpack.");
        out.println();
        out.println("Your command words are:");
        for (String word : commands.words()) {
            out.print(word + "  ");
        }
        out.println();
        return Result.CONTINUE;
    }

    /**
     * 沿指定方向移动并显示目的地。缺少方向或找不到出口时，玩家留在原地。
     *
     * @param command 移动命令，第二个单词指定方向
     * @return 无论移动是否成功，都继续读取命令
     */
    private Result goRoom(Command command)
    {
        if (!command.hasSecondWord()) {
            out.println("Go where?");
            return Result.CONTINUE;
        }

        if (player.go(command.getSecondWord())) {
            printLocation();
        }
        else {
            out.println("There is no door!");
        }
        return Result.CONTINUE;
    }

    /**
     * 撤销一次成功移动并显示回到的房间。参数错误或没有历史时不改变位置。
     *
     * @param command 不带参数的 {@code back} 命令
     * @return 继续读取命令
     */
    private Result back(Command command)
    {
        if (command.hasSecondWord()) {
            out.println("Usage: back");
        }
        else if (player.back()) {
            printLocation();
        }
        else {
            out.println("There is no previous room.");
        }
        return Result.CONTINUE;
    }

    /**
     * 判断是否接受退出请求。带参数的 {@code quit} 只显示提示，不结束游戏。
     *
     * @param command 玩家输入的退出命令
     * @return 不带参数时结束游戏，否则继续读取命令
     */
    private Result quit(Command command)
    {
        if (command.hasSecondWord()) {
            out.println("Quit what?");
            return Result.CONTINUE;
        }
        return Result.QUIT;
    }
}
