package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** 验证物品名称、描述和重量的输入约束。 */
class ItemTest
{
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"brass key", "key\t"})
    void rejectsNamesThatCannotFitInOneArgument(String name)
    {
        assertThrows(IllegalArgumentException.class, () -> new Item(name, "a brass key", 30));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingDescriptions(String description)
    {
        assertThrows(IllegalArgumentException.class, () -> new Item("key", description, 30));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsNonPositiveWeight(int grams)
    {
        assertThrows(IllegalArgumentException.class, () -> new Item("key", "a brass key", grams));
    }
}
