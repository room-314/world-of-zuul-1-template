package cn.edu.whut.sept.zuul;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;

/** 控制台会话测试工具。替换标准流时，调用方应使用 JUnit 的 {@code @Isolated}。 */
final class ConsoleSession
{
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
     * 用指定启动参数和预设输入运行一局游戏。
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
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (PrintStream console = new PrintStream(output, true, UTF_8)) {
            System.setIn(new ByteArrayInputStream(input.getBytes(UTF_8)));
            System.setOut(console);
            Main.main(args);
        }
        finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
        return output.toString(UTF_8);
    }
}
