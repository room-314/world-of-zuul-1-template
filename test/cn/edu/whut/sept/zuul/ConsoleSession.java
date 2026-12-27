package cn.edu.whut.sept.zuul;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

/** 每次使用单独的输入和输出，不改动测试进程的标准流。 */
final class ConsoleSession
{
    /** 会话的输入输出只在一次调用中有效，不需要保存工具类实例。 */
    private ConsoleSession()
    {
    }

    /**
     * 使用默认玩家从命令行入口运行游戏。
     *
     * @param commands 每个字符串代表一行输入
     * @return 本局的完整控制台输出
     */
    static String play(String... commands)
    {
        return playWithArgs(new String[0], commands);
    }

    /**
     * 用指定启动参数运行一局游戏，给最后一条命令也补上换行符。
     * 要区分空输入、空行和未换行的末行，请用 {@link #playRaw(String[], String)}。
     *
     * @param args 传给游戏入口的启动参数
     * @param commands 逐行输入的命令
     * @return 本局的完整控制台输出
     */
    static String playWithArgs(String[] args, String... commands)
    {
        return playRaw(args, String.join("\n", commands) + "\n");
    }

    /**
     * 原样传入输入内容，不自动补换行符或退出命令。
     *
     * @param args 传给游戏入口的启动参数
     * @param input 游戏将读取的完整文本，可以为空
     * @return 本局的完整控制台输出
     */
    static String playRaw(String[] args, String input)
    {
        ByteArrayInputStream commands = new ByteArrayInputStream(input.getBytes(UTF_8));
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (PrintStream console = new PrintStream(output, true, UTF_8)) {
            Main.run(args, commands, console);
        }
        return output.toString(UTF_8);
    }
}
