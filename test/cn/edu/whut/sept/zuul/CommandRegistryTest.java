package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import cn.edu.whut.sept.zuul.CommandRegistry.Result;

/** 用测试专用的命令验证分派规则，无需启动游戏或读取终端。 */
class CommandRegistryTest
{
    /** 各用例自行选择默认处理方法，不共享已注册的命令。 */
    CommandRegistryTest()
    {
    }

    /** 新命令按注册顺序出现在帮助列表中，执行时把原命令交给处理方法并传回退出信号。 */
    @Test
    void registeringACommandMakesItExecutableAndVisibleInHelp()
    {
        CommandRegistry registry = new CommandRegistry(command -> fail("未命中已注册的命令"));
        // 在注册前解析新命令，证明解析器不需要预先知道命令词。
        Command input = Parser.parse("  inspect\tkey  extra");
        registry.register("wait", command -> Result.CONTINUE);
        registry.register("inspect", command -> {
            assertSame(input, command);
            assertEquals("key", command.getSecondWord());
            return Result.QUIT;
        });

        assertEquals(List.of("wait", "inspect"), registry.words());
        assertEquals(Result.QUIT, registry.execute(input));
    }

    /**
     * 未匹配的输入由默认方法处理，不能因此在帮助列表中多出一条命令。
     *
     * @param word 缺失、大小写不符或未注册的命令词
     */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"GO", "missing"})
    void unmatchedInputUsesFallbackWithoutAddingACommand(String word)
    {
        CommandRegistry registry = new CommandRegistry(command -> Result.CONTINUE);
        registry.register("go", command -> fail("不应调用 go"));

        assertEquals(Result.CONTINUE, registry.execute(new Command(word, null)));
        assertEquals(List.of("go"), registry.words());
    }

    /** 重复注册被拒绝后，原来的退出命令仍须生效。 */
    @Test
    void duplicateRegistrationKeepsOriginalHandler()
    {
        CommandRegistry registry = new CommandRegistry(command -> Result.CONTINUE);
        registry.register("exit", command -> Result.QUIT);

        assertThrows(IllegalArgumentException.class,
                () -> registry.register("exit", command -> Result.CONTINUE));
        assertEquals(Result.QUIT, registry.execute(new Command("exit", null)));
    }

    /**
     * 拒绝注册无法从输入中解析为单个命令词的名称。
     *
     * @param word 空值、空串或含空白字符的候选名称
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "go south", "go\t"})
    void rejectsWordsTheParserCannotProduce(String word)
    {
        CommandRegistry registry = new CommandRegistry(command -> Result.CONTINUE);

        assertThrows(IllegalArgumentException.class,
                () -> registry.register(word, command -> Result.CONTINUE));
    }
}
