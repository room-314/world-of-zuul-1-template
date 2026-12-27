package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import cn.edu.whut.sept.zuul.Player.TakeResult;

/** 验证房间与背包之间转移物品时的重量、数量和归属。 */
class BackpackTest
{
    /** 起始房间，物品由各用例按测试所需的顺序放入。 */
    private final Room lab = new Room("in the lab");
    /** 从实验室空背包开局的玩家。 */
    private final Player player = new Player("Ada", lab);
    /** 重 30 克，配合工具箱恰好达到初始负重上限。 */
    private final Item key = new Item("key", "a brass key", 30);
    /** 和钥匙合计 500 克，方便核对批量转移后的总重。 */
    private final Item book = new Item("book", "a field guide", 470);

    /** 每个用例使用独立的房间和背包，吃饼干带来的容量变化不跨用例。 */
    BackpackTest()
    {
    }

    /** 新玩家的背包容量为 5000 克，未拾取物品时调用 {@code dropAll()} 应返回 0。 */
    @Test
    void newPlayerHasAnEmptyBackpack()
    {
        assertEquals("Ada", player.getName());
        assertTrue(player.getItems().isEmpty());
        assertEquals(0, player.getCarriedWeightGrams());
        assertEquals(5000, player.getCapacityGrams());
        assertEquals(0, player.dropAll());
    }

    /**
     * 显式指定姓名时，玩家不能使用缺失或不可见的名字。
     *
     * @param name 空值、空串或只含空格的姓名
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void rejectsMissingPlayerName(String name)
    {
        assertThrows(IllegalArgumentException.class, () -> new Player(name, lab));
    }

    /** 恰好满载时多一克也应拒绝，且两份清单顺序不变；放下重物后能再拾取同一枚图钉。 */
    @Test
    void exactLimitIsAllowedButOneGramOverLeavesBothListsUnchanged()
    {
        Item box = new Item("box", "a box of tools", 4970);
        Item pin = new Item("pin", "a drawing pin", 1);
        lab.addItem(key);
        lab.addItem(box);
        lab.addItem(pin);
        lab.addItem(book);

        assertEquals(TakeResult.TAKEN, player.take("key"));
        assertEquals(TakeResult.TAKEN, player.take("box"));
        assertEquals(5000, player.getCarriedWeightGrams());
        assertEquals(TakeResult.TOO_HEAVY, player.take("pin"));
        assertEquals(List.of(pin, book), lab.getItems());
        assertEquals(List.of(key, box), player.getItems());

        assertTrue(player.drop("box"));
        assertEquals(TakeResult.TAKEN, player.take("pin"));
        assertEquals(31, player.getCarriedWeightGrams());
    }

    /** 重复拾取、放下未携带的物品或尝试清空只读清单，都不能改变物品归属。 */
    @Test
    void missingItemsDoNotChangeEitherList()
    {
        lab.addItem(key);
        lab.addItem(book);
        player.take("key");

        assertEquals(TakeResult.NOT_FOUND, player.take("key"));
        assertFalse(player.drop("book"));
        assertThrows(UnsupportedOperationException.class, () -> player.getItems().clear());
        assertEquals(List.of(key), player.getItems());
        assertEquals(List.of(book), lab.getItems());
    }

    /** 用铜钥匙和铁钥匙区分同名物品，拾取和放下都只转移最先放入的那一件。 */
    @Test
    void sameNamedItemsMoveOneAtATimeInInsertionOrder()
    {
        Item spare = new Item("key", "an iron key", 45);
        lab.addItem(key);
        lab.addItem(spare);

        assertEquals(TakeResult.TAKEN, player.take("key"));
        assertSame(key, player.getItems().get(0));
        assertEquals(List.of(spare), lab.getItems());
        assertEquals(TakeResult.TAKEN, player.take("key"));
        assertTrue(player.drop("key"));
        assertEquals(List.of(key), lab.getItems());
        assertEquals(List.of(spare), player.getItems());
    }

    /** 在大厅清空背包后折返实验室，只回退玩家位置，物品应全部留在大厅。 */
    @Test
    void droppingAllAfterMovingDoesNotUndoTheTransferOnBack()
    {
        Room hall = new Room("in a hall");
        lab.setExit("east", hall);
        lab.addItem(key);
        lab.addItem(book);
        player.take("key");
        player.take("book");
        player.go("east");

        assertEquals(2, player.dropAll());
        assertEquals(0, player.dropAll());
        assertTrue(player.back());
        assertSame(lab, player.getCurrentRoom());
        assertTrue(lab.getItems().isEmpty());
        assertTrue(player.getItems().isEmpty());
        assertEquals(List.of(key, book), hall.getItems());
        assertEquals(500, Item.totalWeightGrams(hall.getItems()));
    }

    /** 箱子和钥匙的总重超过 {@code int} 上限，求和不能溢出为负值而绕过限重。 */
    @Test
    void largeWeightsDoNotWrapToNegativeNumbers()
    {
        Item crate = new Item("crate", "a shipping crate", Integer.MAX_VALUE);
        lab.addItem(key);
        lab.addItem(crate);

        assertEquals(2147483677L, Item.totalWeightGrams(lab.getItems()));
        player.take("key");
        assertEquals(TakeResult.TOO_HEAVY, player.take("crate"));
        assertEquals(List.of(crate), lab.getItems());
    }

    /** 魔法饼干必须先拾取；吃掉后扣除自重，重复食用不能再次增加容量。 */
    @Test
    void cookieMustBeCarriedAndCanOnlyBeConsumedOnce()
    {
        lab.addItem(Item.MAGIC_COOKIE);
        assertFalse(player.eatCookie());
        assertEquals(5000, player.getCapacityGrams());
        assertEquals(TakeResult.TAKEN, player.take("cookie"));
        assertEquals(50, player.getCarriedWeightGrams());

        assertTrue(player.eatCookie());
        assertEquals(0, player.getCarriedWeightGrams());
        assertFalse(player.eatCookie());
        assertEquals(7000, player.getCapacityGrams());
        assertTrue(lab.getItems().isEmpty());
    }

    /** 同名的普通饼干既不能提高容量，也不应被误消耗。 */
    @Test
    void anOrdinaryCookieDoesNotGrantExtraCapacity()
    {
        Item ordinary = new Item("cookie", "an oatmeal cookie", 40);
        lab.addItem(ordinary);
        player.take("cookie");

        assertFalse(player.eatCookie());
        assertEquals(5000, player.getCapacityGrams());
        assertEquals(List.of(ordinary), player.getItems());
    }

    /** 转交饼干后，只有最终拾取并吃掉它的玩家能提高负重上限。 */
    @Test
    void droppedCookieOnlyBenefitsThePlayerWhoEatsIt()
    {
        Player other = new Player("Lee", lab);
        lab.addItem(Item.MAGIC_COOKIE);
        player.take("cookie");
        player.drop("cookie");

        assertFalse(player.eatCookie());
        assertEquals(TakeResult.TAKEN, other.take("cookie"));
        assertTrue(other.eatCookie());
        assertEquals(5000, player.getCapacityGrams());
        assertEquals(7000, other.getCapacityGrams());
    }
}
