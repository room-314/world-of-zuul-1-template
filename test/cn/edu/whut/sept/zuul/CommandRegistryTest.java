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

    @Test
    void duplicateRegistrationKeepsOriginalHandler()
    {
        CommandRegistry registry = new CommandRegistry(command -> Result.CONTINUE);
        registry.register("exit", command -> Result.QUIT);

        assertThrows(IllegalArgumentException.class,
                () -> registry.register("exit", command -> Result.CONTINUE));
        assertEquals(Result.QUIT, registry.execute(new Command("exit", null)));
    }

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
