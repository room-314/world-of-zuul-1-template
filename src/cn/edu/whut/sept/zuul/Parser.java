package cn.edu.whut.sept.zuul;

import java.util.Scanner;

/** 从标准输入逐行读取命令，校验命令词，参数的含义由游戏解释。 */
public class Parser
{
    /** 校验输入和显示帮助共用的命令词表。 */
    private CommandWords commands;
    /** 在一局游戏中持续读取标准输入。 */
    private Scanner reader;

    /** 初始化命令词表并连接到标准输入。 */
    public Parser()
    {
        commands = new CommandWords();
        reader = new Scanner(System.in);
    }

    /**
     * 打印提示符并读取一行，以空白字符分隔命令词和参数。
     * 空白行和无法识别的命令词都会产生未知命令。
     *
     * @return 解析后的命令，可通过 {@link Command#isUnknown()} 判断是否识别成功
     * @throws java.util.NoSuchElementException 标准输入中已没有下一行时抛出
     */
    public Command getCommand()
    {
        String inputLine;
        String word1 = null;
        String word2 = null;

        System.out.print("> ");

        inputLine = reader.nextLine();

        // 只取前两个单词，同一行的其余内容不会成为下一条命令。
        Scanner tokenizer = new Scanner(inputLine);
        if (tokenizer.hasNext()) {
            word1 = tokenizer.next();
            if (tokenizer.hasNext()) {
                word2 = tokenizer.next();
            }
        }

        if (commands.isCommand(word1)) {
            return new Command(word1, word2);
        }
        else {
            return new Command(null, word2);
        }
    }

    /** 列出解析器能够识别的命令词。 */
    public void showCommands()
    {
        commands.showAll();
    }
}
