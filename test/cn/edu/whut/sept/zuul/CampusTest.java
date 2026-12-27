package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;

import org.junit.jupiter.api.Test;

/** 检查两个游戏入口共用的校园布局，以及不同会话之间的物品隔离。 */
class CampusTest
{
    /** 校园由用例单独创建，以便在同一测试中对照两局游戏。 */
    CampusTest()
    {
    }

    /** 出口必须指向本局已创建的房间对象，而非描述相同的另一间房。 */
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

    /** 第一局拿走笔记本后，第二局的实验室仍应同时保有钥匙和笔记本。 */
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
