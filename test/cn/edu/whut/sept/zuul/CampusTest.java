package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;

import org.junit.jupiter.api.Test;

class CampusTest
{
    @Test
    void exitsLeadToTheNamedRoomsInThisSession()
    {
        Campus campus = new Campus();
        assertSame(campus.lab, campus.gate.getExit("south"));
        assertSame(campus.office, campus.lab.getExit("east"));
        assertSame(campus.lab, campus.office.getExit("west"));
        assertSame(campus.gate, campus.lab.getExit("north"));
        assertSame(campus.pub, campus.gate.getExit("west"));
        assertSame(campus.theater, campus.gate.getExit("east"));
    }

    @Test
    void pickingUpAnItemDoesNotAffectAnotherSession()
    {
        Campus first = new Campus();
        Campus second = new Campus();
        new Player(first.lab).take("notebook");
        assertEquals(List.of("key"), first.lab.getItems().stream().map(Item::name).toList());
        assertEquals(List.of("key", "notebook"), second.lab.getItems().stream().map(Item::name).toList());
    }
}
