package cn.edu.whut.sept.zuul;

import java.io.InputStream;
import java.io.PrintStream;

/** World of Zuul 的命令行入口。 */
public final class Main
{
    /** 入口类只提供静态方法，无需创建实例。 */
    private Main()
    {
    }

    /**
     * 启动一局游戏，从标准输入读取命令，直到玩家退出。
     *
     * @param args 可选的玩家姓名，未提供时使用默认名称
     */
    public static void main(String[] args)
    {
        run(args, System.in, System.out);
    }

    /**
     * 使用指定的输入输出运行独立会话，不替换或关闭调用方的流。
     *
     * @param args 可选的玩家姓名
     * @param input UTF-8 编码的游戏命令
     * @param output 游戏输出目的地
     */
    static void run(String[] args, InputStream input, PrintStream output)
    {
        String name = String.join(" ", args).strip();
        Game game = new Game(name.isEmpty() ? Player.DEFAULT_NAME : name, input, output);
        game.play();
    }
}
