package cn.edu.whut.sept.zuul;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 一局游戏的命令注册表。分派命令和生成帮助列表都使用同一组注册记录。
 * 注册表只负责选择处理方法，不直接读写控制台或修改游戏状态。
 */
final class CommandRegistry
{
    /** 命令执行后，主循环应采取的动作。 */
    enum Result
    {
        /** 继续读取下一条命令，包括本次操作失败的情况。 */
        CONTINUE,
        /** 结束本局游戏。 */
        QUIT
    }

    /** 由具体命令实现的操作，可直接传入签名相符的方法引用。 */
    @FunctionalInterface
    interface Handler
    {
        /**
         * 处理一条命令，包括对其参数的检查。
         *
         * @param command 玩家输入的命令
         * @return 主循环要采取的动作，而非操作是否成功
         */
        Result execute(Command command);
    }

    /** 按注册顺序保留命令词，使帮助列表的顺序稳定。 */
    private final Map<String, Handler> handlers = new LinkedHashMap<>();
    /** 空白行和未注册的命令共用的处理方法。 */
    private final Handler unknown;

    /**
     * 创建空注册表。
     *
     * @param unknown 未找到命令词时调用的处理方法，不会出现在帮助列表中
     */
    CommandRegistry(Handler unknown)
    {
        this.unknown = Objects.requireNonNull(unknown);
    }

    /**
     * 将一个命令词绑定到处理方法，防止同名命令被意外覆盖。
     *
     * @param word 玩家输入的第一个单词，区分大小写
     * @param handler 该命令的处理方法
     * @throws IllegalArgumentException 命令词为空、含空白字符或已被注册
     */
    void register(String word, Handler handler)
    {
        if (word == null || word.isEmpty() || word.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("Expected a single command word");
        }
        if (handlers.putIfAbsent(word, Objects.requireNonNull(handler)) != null) {
            throw new IllegalArgumentException("Duplicate command: " + word);
        }
    }

    /**
     * 查找并执行命令，命令词缺失或未注册时交给默认处理方法。
     *
     * @param command 解析器生成的命令
     * @return 处理方法返回的主循环动作
     */
    Result execute(Command command)
    {
        Handler handler = handlers.getOrDefault(command.getCommandWord(), unknown);
        return handler.execute(command);
    }

    /**
     * 生成帮助列表使用的命令词快照。
     *
     * @return 按注册顺序排列的只读命令词列表
     */
    List<String> words()
    {
        return List.copyOf(handlers.keySet());
    }
}
