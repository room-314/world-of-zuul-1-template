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
    private final Room lab = new Room("in the lab");
    private final Player player = new Player("Ada", lab);
    private final Item key = new Item("key", "a brass key", 30);
    private final Item book = new Item("book", "a field guide", 470);

    @Test
    void newPlayerHasAnEmptyBackpack()
    {
        assertEquals("Ada", player.getName());
        assertTrue(player.getItems().isEmpty());
        assertEquals(0, player.getCarriedWeightGrams());
        assertEquals(5000, player.getCapacityGrams());
        assertEquals(0, player.dropAll());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void rejectsMissingPlayerName(String name)
    {
        assertThrows(IllegalArgumentException.class, () -> new Player(name, lab));
    }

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
