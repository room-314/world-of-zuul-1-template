package cn.edu.whut.sept.zuul;

/**
 * 管理一局 World of Zuul 游戏的校园地图、当前位置和命令循环。
 * 创建实例时初始化地图，调用 {@link #play()} 后才开始读取玩家输入。
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class Game
{
    /** 将玩家输入转换为命令的解析器。 */
    private Parser parser;
    /** 玩家所在的房间，也是下一次移动的出发点。 */
    private Room currentRoom;

    /** 创建校园地图和解析器，将玩家置于校门外。 */
    public Game()
    {
        createRooms();
        parser = new Parser();
    }

    /** 创建校园的五个地点，连接各处出口并设置起点。 */
    private void createRooms()
    {
        Room outside, theater, pub, lab, office;

        // 先创建所有房间，再用同一批对象建立往返路径。
        outside = new Room("outside the main entrance of the university");
        theater = new Room("in a lecture theater");
        pub = new Room("in the campus pub");
        lab = new Room("in a computing lab");
        office = new Room("in the computing admin office");

        // setExit 只设置单向出口，返程方向需要在相邻房间中另行设置。
        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);

        theater.setExit("west", outside);

        pub.setExit("east", outside);

        lab.setExit("north", outside);
        lab.setExit("east", office);

        office.setExit("west", lab);

        currentRoom = outside;
    }

    /** 显示起点信息，逐条执行命令，收到不带参数的 {@code quit} 后结束本局。 */
    public void play()
    {
        printWelcome();

        boolean finished = false;
        while (!finished) {
            Command command = parser.getCommand();
            finished = processCommand(command);
        }
        System.out.println("Thank you for playing.  Good bye.");
    }

    /** 显示欢迎语、帮助提示和当前房间的描述。 */
    private void printWelcome()
    {
        System.out.println();
        System.out.println("Welcome to the World of Zuul!");
        System.out.println("World of Zuul is a new, incredibly boring adventure game.");
        System.out.println("Type 'help' if you need help.");
        System.out.println();
        System.out.println(currentRoom.getLongDescription());
    }

    /**
     * 根据命令词执行操作。无法识别命令时提示玩家并继续读取输入。
     *
     * @param command 解析器从一行输入生成的命令
     * @return 应结束游戏时返回 {@code true}，否则返回 {@code false}
     */
    private boolean processCommand(Command command)
    {
        boolean wantToQuit = false;

        // 未知命令的命令词为 null，必须在比较命令词之前处理。
        if (command.isUnknown()) {
            System.out.println("I don't know what you mean...");
            return false;
        }

        String commandWord = command.getCommandWord();
        if (commandWord.equals("help")) {
            printHelp();
        }
        else if (commandWord.equals("go")) {
            goRoom(command);
        }
        else if (commandWord.equals("quit")) {
            wantToQuit = quit(command);
        }
        return wantToQuit;
    }

    /** 执行 {@code help}，列出解析器能够识别的命令词。 */
    private void printHelp()
    {
        System.out.println("You are lost. You are alone. You wander");
        System.out.println("around at the university.");
        System.out.println();
        System.out.println("Your command words are:");
        parser.showCommands();
    }

    /**
     * 沿指定方向移动并显示目的地。缺少方向或找不到出口时，玩家留在原地。
     *
     * @param command 移动命令，第二个单词指定方向
     */
    private void goRoom(Command command)
    {
        if (!command.hasSecondWord()) {
            System.out.println("Go where?");
            return;
        }

        String direction = command.getSecondWord();

        // 先确认出口存在，避免无效方向将当前位置覆盖为 null。
        Room nextRoom = currentRoom.getExit(direction);

        if (nextRoom == null) {
            System.out.println("There is no door!");
        }
        else {
            currentRoom = nextRoom;
            System.out.println(currentRoom.getLongDescription());
        }
    }

    /**
     * 判断是否接受退出请求。带参数的 {@code quit} 只显示提示，不结束游戏。
     *
     * @param command 玩家输入的退出命令
     * @return 命令不带参数时返回 {@code true}
     */
    private boolean quit(Command command)
    {
        if (command.hasSecondWord()) {
            System.out.println("Quit what?");
            return false;
        }
        else {
            return true;
        }
    }
}
