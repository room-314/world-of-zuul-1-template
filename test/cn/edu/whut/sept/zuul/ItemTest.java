package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** 验证物品名称、描述和重量的输入约束。 */
class ItemTest
{
    /** 每组参数在断言中单独构造物品，以捕获构造时的校验异常。 */
    ItemTest()
    {
    }

    /**
     * 拾取和放下命令只接收一个参数，物品名不能缺失或包含分隔符。
     *
     * @param name 空值、空串或含空格、制表符的名称
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"brass key", "key\t"})
    void rejectsNamesThatCannotFitInOneArgument(String name)
    {
        assertThrows(IllegalArgumentException.class, () -> new Item(name, "a brass key", 30));
    }

    /**
     * 即使名称和重量有效，也不能创建没有可读描述的物品。
     *
     * @param description 空值、空串或只含空格的描述
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingDescriptions(String description)
    {
        assertThrows(IllegalArgumentException.class, () -> new Item("key", description, 30));
    }

    /**
     * 物品重量必须为正，不能让零或负值参与背包负重计算。
     *
     * @param grams 零克或负一克
     */
    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsNonPositiveWeight(int grams)
    {
        assertThrows(IllegalArgumentException.class, () -> new Item("key", "a brass key", grams));
    }
}
