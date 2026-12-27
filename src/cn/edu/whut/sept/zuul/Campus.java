package cn.edu.whut.sept.zuul;

import java.util.concurrent.ThreadLocalRandom;

/** 每局独立的校园。两个入口共用建图规则，但不共享可变的房间或物品列表。 */
final class Campus
{
    /** 校门外，游戏的起点。 */
    final Room gate = new Room("outside the main entrance of the university");
    /** 阶梯教室。 */
    final Room theater = new Room("in a lecture theater");
    /** 校园酒吧。 */
    final Room pub = new Room("in the campus pub");
    /** 计算机实验室。 */
    final Room lab = new Room("in a computing lab");
    /** 管理办公室。 */
    final Room office = new Room("in the computing admin office");

    /** 布置房间物品并分别连接去程和返程出口。 */
    Campus()
    {
        gate.addItem(new Item("map", "a campus map with the lab circled", 20));
        lab.addItem(new Item("key", "a brass key marked Office", 30));
        lab.addItem(new Item("notebook", "a notebook full of circuit diagrams", 300));
        office.addItem(new Item("printer", "a printer with a paper jam", 6500));
        pub.addItem(new Item("mug", "a chipped university mug", 350));

        // 每局只选择一次，切换画面或重访房间时不会重新生成饼干。
        Room hidingPlace = ThreadLocalRandom.current().nextBoolean() ? pub : office;
        hidingPlace.addItem(Item.MAGIC_COOKIE);

        gate.setExit("east", theater);
        gate.setExit("south", lab);
        gate.setExit("west", pub);
        theater.setExit("west", gate);
        pub.setExit("east", gate);
        lab.setExit("north", gate);
        lab.setExit("east", office);
        office.setExit("west", lab);
    }
}
