package cn.edu.whut.sept.zuul;

import java.util.Scanner;

/** 从标准输入逐行读取并拆分命令，不依赖游戏当前支持的命令词表。 */
public class Parser
{
    /** 在一局游戏中持续读取标准输入。 */
    private final Scanner reader;

    /** 连接到标准输入。 */
    public Parser()
    {
        reader = new Scanner(System.in);
    }

    /**
     * 打印提示符并读取一行输入。
     *
     * @return 尚未经注册表查找的命令
     * @throws java.util.NoSuchElementException 标准输入中已没有下一行时抛出
     */
    public Command getCommand()
    {
        System.out.print("> ");
        return parse(reader.nextLine());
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
