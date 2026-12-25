package cn.edu.whut.sept.zuul;

/** World of Zuul 的命令行入口。 */
public class Main
{
    /** 创建入口类实例；游戏只在调用 {@link #main(String[])} 时启动。 */
    public Main()
    {
    }

    /**
     * 启动一局游戏，从标准输入读取命令，直到玩家退出。
     *
     * @param args 可选的玩家姓名，未提供时使用默认名称
     */
    public static void main(String[] args)
    {
        String name = String.join(" ", args).strip();
        Game game = name.isEmpty() ? new Game() : new Game(name);
        game.play();
    }
}
