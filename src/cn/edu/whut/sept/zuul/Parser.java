package cn.edu.whut.sept.zuul;

import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/** 从标准输入逐行读取并拆分命令，不依赖游戏当前支持的命令词表。 */
public class Parser
{
    /** 在一局游戏中持续读取标准输入。 */
    private final Scanner reader;

    /** 按 UTF-8 读取标准输入。 */
    public Parser()
    {
        reader = new Scanner(System.in, StandardCharsets.UTF_8);
    }

    /**
     * 打印提示符并读取一行输入。
     *
     * @return 已解析的命令；仅在输入流结束时返回 {@code null}，空白行仍生成命令
     * @throws UncheckedIOException 底层输入流读取失败
     */
    public Command getCommand()
    {
        System.out.print("> ");
        System.out.flush();
        if (reader.hasNextLine()) {
            return parse(reader.nextLine());
        }
        // Scanner 遇到读取错误也会报告没有下一行，不能把它当作正常结束。
        if (reader.ioException() != null) {
            throw new UncheckedIOException(reader.ioException());
        }
        return null;
    }

    /**
     * 按空白字符拆分输入，沿用原版规则，只取前两个单词。
     *
     * @param inputLine 一行原始输入
     * @return 保留原始大小写的命令，缺少的单词用 {@code null} 表示
     */
    static Command parse(String inputLine)
    {
        try (Scanner tokens = new Scanner(inputLine)) {
            String word = tokens.hasNext() ? tokens.next() : null;
            String argument = tokens.hasNext() ? tokens.next() : null;
            return new Command(word, argument);
        }
    }
}
