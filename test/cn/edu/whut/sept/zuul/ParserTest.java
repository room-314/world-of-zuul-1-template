package cn.edu.whut.sept.zuul;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

import org.junit.jupiter.api.Test;

/** 直接验证输入流边界，避免把解析错误与命令分派错误混在一起。 */
class ParserTest
{
    /** 各用例提供自己的输入流，不读取终端。 */
    ParserTest()
    {
    }

    /** 即使末行没有换行符，也要先读出完整的中文参数，下次读取才报告输入结束。 */
    @Test
    void readsUtf8ArgumentBeforeEndOfInput()
    {
        Parser parser = new Parser(new ByteArrayInputStream("take 钥匙".getBytes(UTF_8)));

        Command command = parser.getCommand();
        assertEquals("take", command.getCommandWord());
        assertEquals("钥匙", command.getSecondWord());
        assertNull(parser.getCommand());
    }

    /** 读取失败应保留原始异常，不能像正常读到流末尾一样返回 {@code null}。 */
    @Test
    void readErrorIsNotReportedAsNormalEndOfInput()
    {
        IOException failure = new IOException("Input unavailable");
        InputStream brokenInput = new InputStream() {
            @Override
            public int read() throws IOException
            {
                throw failure;
            }
        };

        Parser parser = new Parser(brokenInput);
        UncheckedIOException error = assertThrows(UncheckedIOException.class, parser::getCommand);
        assertSame(failure, error.getCause());
    }
}
