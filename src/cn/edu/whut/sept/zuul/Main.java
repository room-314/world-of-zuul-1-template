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
     * @param args 命令行参数，当前版本不使用
     */
    public static void main(String[] args)
    {
        Game game = new Game();
        game.play();
    }
}
