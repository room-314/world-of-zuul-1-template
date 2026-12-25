package cn.edu.whut.sept.zuul;

/**
 * 一行输入的解析结果，包含命令词和一个可选参数。
 * 例如，输入 {@code go south} 时，命令词是 {@code go}，参数是 {@code south}。
 * 命令能否识别与参数是否存在是两个独立的判断。
 */
public class Command
{
    /** 已识别的命令词；空输入或未知命令用 {@code null} 表示。 */
    private String commandWord;
    /** 输入中的第二个单词，缺省时为 {@code null}。 */
    private String secondWord;

    /**
     * 保存解析器给出的命令词和参数，不再校验命令词是否合法。
     *
     * @param firstWord 已识别的命令词，未识别时为 {@code null}
     * @param secondWord 命令参数，没有参数时为 {@code null}
     */
    public Command(String firstWord, String secondWord)
    {
        commandWord = firstWord;
        this.secondWord = secondWord;
    }

    /**
     * 获取用于分派命令的命令词。
     *
     * @return 命令词，未识别时为 {@code null}
     */
    public String getCommandWord()
    {
        return commandWord;
    }

    /**
     * 获取命令参数，例如移动方向。
     *
     * @return 输入中的第二个单词，不存在时为 {@code null}
     */
    public String getSecondWord()
    {
        return secondWord;
    }

    /**
     * 判断解析器是否未能识别命令。
     *
     * @return 命令词为 {@code null} 时返回 {@code true}
     */
    public boolean isUnknown()
    {
        return (commandWord == null);
    }

    /**
     * 判断输入是否带有参数，不检查参数对当前命令是否有效。
     *
     * @return 存在第二个单词时返回 {@code true}
     */
    public boolean hasSecondWord()
    {
        return (secondWord != null);
    }
}
