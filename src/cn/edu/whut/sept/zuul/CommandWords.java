package cn.edu.whut.sept.zuul;

/** 提供游戏支持的命令词，供解析器校验输入和显示帮助。 */
public class CommandWords
{
    /** 命令词在数组中的顺序也是帮助信息中的显示顺序。 */
    private static final String[] validCommands = {
        "go", "quit", "help"
    };

    /** 创建使用内置命令词表的查询对象。 */
    public CommandWords()
    {
    }

    /**
     * 按大小写精确匹配命令词。
     *
     * @param aString 待检查的单词，空白行对应 {@code null}
     * @return 单词在命令词表中时返回 {@code true}，否则返回 {@code false}
     */
    public boolean isCommand(String aString)
    {
        for (int i = 0; i < validCommands.length; i++) {
            // 用已知命令词调用 equals，空白行传入的 null 也能安全比较。
            if (validCommands[i].equals(aString)) {
                return true;
            }
        }
        return false;
    }

    /** 在标准输出的一行中列出所有可用命令词。 */
    public void showAll()
    {
        for (String command : validCommands) {
            System.out.print(command + "  ");
        }
        System.out.println();
    }
}
