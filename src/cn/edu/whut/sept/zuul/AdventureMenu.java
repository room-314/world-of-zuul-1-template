package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 图形界面的指令菜单。每次操作后从玩家和房间重建选项，不保存第二份背包或路径。 */
final class AdventureMenu
{
    /** 画面使用的原尺寸插图。 */
    enum Picture {
        /** 桌上摊着笔记本的实验室。 */
        LAB,
        /** 笔记本被拿走后的实验室。 */
        DESK,
        /** 校园地图。 */
        MAP,
        /** 黄铜钥匙特写。 */
        KEY,
        /** 笔记本特写。 */
        NOTEBOOK
    }

    /**
     * 纸质地图上的建筑中心，相对于插图左上角。
     * @param name 中文地名
     * @param x 横坐标
     * @param y 纵坐标
     */
    record Place(String name, int x, int y) { }

    /**
     * 菜单项被选中时的预览。
     * @param picture 插图
     * @param heading 地名或栏目标题
     * @param first 叙述第一行
     * @param second 叙述第二行，可为空字符串
     * @param destination 移动目的地，非移动选项为 {@code null}
     */
    record View(Picture picture, String heading, String first, String second, Place destination) { }

    /**
     * 选择只改变预览，确认才执行动作。
     * @param label 菜单文字
     * @param view 预览画面
     * @param action 确认后的动作
     */
    private record Choice(String label, View view, Runnable action) { }

    /**
     * 名称、外观和特写属于中文界面；重量以实际物品为准。
     * @param label 中文名称
     * @param description 外观或用途
     * @param picture 查看物品时的插图
     */
    private record Detail(String label, String description, Picture picture) { }

    /** 界面用物品的命令名关联中文说明，不解析控制台文本。 */
    private static final Map<String, Detail> DETAILS = Map.of(
            "map", new Detail("地图", "有人用红笔圈出了计算机实验室。", Picture.MAP),
            "key", new Detail("钥匙", "黄铜钥匙背面刻着「Office」。", Picture.KEY),
            "notebook", new Detail("笔记本", "翻了几页，满纸都是电路图。", Picture.NOTEBOOK),
            "printer", new Detail("打印机", "一张纸卡在了出纸口。", Picture.MAP),
            "mug", new Detail("马克杯", "印着校徽的杯子，边沿缺了一角。", Picture.MAP),
            "cookie", new Detail("魔法饼干", "吃下后可以提高负重上限。", Picture.MAP));

    /** 方向只控制菜单顺序和文字，实际出口取自房间。 */
    private static final List<Map.Entry<String, String>> DIRECTIONS = List.of(
            Map.entry("east", "向东"), Map.entry("north", "向北"),
            Map.entry("south", "向南"), Map.entry("west", "向西"));
    /** 操作对象，也是所有游戏规则的执行者。 */
    private final Player player;
    /** 只有这个房间有独立的室内插图。 */
    private final Room lab;
    /** 按本局的房间对象查找中文名和地图位置。 */
    private final Map<Room, Place> places;
    /** 当前一级菜单，至少包含一项。 */
    private final List<Choice> choices = new ArrayList<>();
    /** 取消当前菜单的动作，与游戏中的折返分开。 */
    private Runnable cancel;
    /** 当前选中的菜单项。 */
    private int selected;

    /**
     * 创建独立游戏，实验室演示也通过真实操作建立初始背包和路径。
     * @param demo 是否复现拿到钥匙后的实验室场景
     */
    AdventureMenu(boolean demo)
    {
        Campus campus = new Campus();
        lab = campus.lab;
        places = Map.of(campus.gate, new Place("校门口", 169, 56),
                campus.theater, new Place("阶梯教室", 283, 56),
                campus.pub, new Place("校园酒吧", 56, 56),
                lab, new Place("计算机实验室", 169, 142),
                campus.office, new Place("管理办公室", 283, 142));
        player = new Player(campus.gate);
        if (demo) {
            player.take("map");
            player.go("south");
            player.take("key");
            home("我把刚捡到的黄铜钥匙翻了个面。", "背面刻着「Office」。");
        }
        else {
            look();
        }
    }

    /** {@return 当前可选的条目数} */
    int size()
    {
        return choices.size();
    }

    /** {@return 当前选中的条目编号} */
    int selected()
    {
        return selected;
    }

    /** {@return 玩家的实际位置，不随移动预览改变} */
    Place here()
    {
        return places.get(player.getCurrentRoom());
    }

    /** {@return 是否正在显示可以直接调查场景的主菜单} */
    boolean exploring()
    {
        return cancel == null;
    }

    /**
     * 查询一项菜单文字。
     * @param index 条目编号
     * @return 菜单文字
     */
    String label(int index)
    {
        return choices.get(index).label();
    }

    /**
     * 读取选项对应的预览，不触发该动作。
     * @param index 条目编号
     * @return 该条目的插图和说明
     */
    View view(int index)
    {
        return choices.get(index).view();
    }

    /**
     * 循环选择菜单项，不执行操作。
     * @param index 目标编号，可越过首尾
     */
    void select(int index)
    {
        selected = Math.floorMod(index, size());
    }

    /** 执行当前选项。 */
    void confirm()
    {
        choices.get(selected).action().run();
    }

    /** 退出当前子菜单，不消耗玩家的回退记录。 */
    void cancel()
    {
        if (!exploring()) {
            cancel.run();
        }
    }

    /**
     * 清空上一页的选项。
     * @param onCancel 按取消键时执行的动作；主菜单没有上级，传入 {@code null}
     */
    private void reset(Runnable onCancel)
    {
        choices.clear();
        selected = 0;
        cancel = onCancel;
    }

    /** {@return 当前地点应显示的插图} */
    private Picture scene()
    {
        if (player.getCurrentRoom() != lab) {
            return Picture.MAP;
        }
        return lab.getItems().stream().anyMatch(item -> item.name().equals("notebook"))
                ? Picture.LAB : Picture.DESK;
    }

    /**
     * 展示动作反馈，恢复五项主菜单。
     * @param first 第一行文字
     * @param second 第二行文字
     */
    private void home(String first, String second)
    {
        reset(null);
        View view = new View(scene(), here().name(), first, second, null);
        choices.add(new Choice("调查", view, this::look));
        choices.add(new Choice("拾取", view, this::pick));
        choices.add(new Choice("移动", view, this::move));
        choices.add(new Choice("背包", view, this::bag));
        choices.add(new Choice("折返", view, this::back));
    }

    /** 调查以当前房间为准，包括玩家后来放下的物品。 */
    private void look()
    {
        List<Item> items = player.getCurrentRoom().getItems();
        String names = items.stream().map(item -> DETAILS.get(item.name()).label())
                .collect(Collectors.joining("、"));
        home(player.getCurrentRoom() == lab ? "靠窗那台电脑还开着。" : "我环顾四周。",
                items.isEmpty() ? "这里没有可以拿的东西。" : "发现了" + names + "。");
    }

    /** 只列出当前位置真实存在的出口。 */
    private void move()
    {
        reset(this::look);
        Room room = player.getCurrentRoom();
        String heading = places.get(room).name();
        for (var entry : DIRECTIONS) {
            String direction = entry.getKey();
            Room exit = room.getExit(direction);
            if (exit != null) {
                Place target = places.get(exit);
                String label = entry.getValue();
                View view = new View(Picture.MAP, heading, label + "是" + target.name() + "。", "", target);
                choices.add(new Choice(label, view, () -> {
                    player.go(direction);
                    look();
                }));
            }
        }
        choices.add(new Choice("取消", new View(Picture.MAP, heading, "先留在这里。", "", null), cancel));
    }

    /** 沿实际移动路径折返，而非简单地走反方向。 */
    private void back()
    {
        if (player.back()) {
            look();
        }
        else {
            home("已经回到了起点。", "");
        }
    }

    /** 只有一件可拾取物品时直接拿起，多件时先预览再确认。 */
    private void pick()
    {
        List<Item> items = player.getCurrentRoom().getItems();
        switch (items.size()) {
            case 0 -> home("这里没有可以拿的东西。", "");
            case 1 -> take(items.get(0));
            default -> {
                reset(this::look);
                for (Item item : items) {
                    choices.add(itemChoice(item, "拾取", () -> take(item)));
                }
                choices.add(new Choice("返回", new View(scene(), "拾取", "先不拿了。", "", null), cancel));
            }
        }
    }

    /**
     * 创建物品预览，使用背包和房间共有的数据。
     * @param item 对应物品
     * @param heading 栏目标题
     * @param action 确认时执行的动作
     * @return 物品菜单项
     */
    private Choice itemChoice(Item item, String heading, Runnable action)
    {
        Detail detail = DETAILS.get(item.name());
        String line = detail.label() + "　" + item.weightGrams() + " g";
        return new Choice(detail.label(), new View(detail.picture(), heading, line, detail.description(), null), action);
    }

    /**
     * 根据实际拾取结果显示反馈。
     * @param item 从当前房间选中的物品
     */
    private void take(Item item)
    {
        Detail detail = DETAILS.get(item.name());
        switch (player.take(item.name())) {
            case TAKEN -> home("我把" + detail.label() + "放进了背包。", detail.description());
            case TOO_HEAVY -> home("太重了，拿不动。", "背包还能装 "
                    + (player.getCapacityGrams() - player.getCarriedWeightGrams()) + " g。");
            case NOT_FOUND -> look();
        }
    }

    /** 查看随身物品。清空背包必须另行确认。 */
    private void bag()
    {
        reset(this::look);
        String heading = "背包　" + player.getCarriedWeightGrams() + " / " + player.getCapacityGrams() + " g";
        for (Item item : player.getItems()) {
            choices.add(itemChoice(item, heading, () -> use(item)));
        }
        boolean empty = choices.isEmpty();
        if (!empty) {
            choices.add(new Choice("全部放下", new View(scene(), heading, "把所有物品留在这里？", "", null),
                    this::confirmDropAll));
        }
        String message = empty ? "背包里空空的。" : "合上背包。";
        choices.add(new Choice("返回", new View(scene(), heading, message, "", null), cancel));
    }

    /**
     * 查看单件物品可执行的操作。
     * @param item 选中的随身物品
     */
    private void use(Item item)
    {
        View view = view(selected);
        reset(this::bag);
        if (item.equals(Item.MAGIC_COOKIE)) {
            choices.add(new Choice("吃掉", view, () -> {
                player.eatCookie();
                home("我吃掉了魔法饼干。", "现在能携带 " + player.getCapacityGrams() + " g 了。");
            }));
        }
        choices.add(new Choice("放下", view, () -> {
            player.drop(item.name());
            home("我放下了" + DETAILS.get(item.name()).label() + "。", "");
        }));
        choices.add(new Choice("返回", view, cancel));
    }

    /** 确认时默认选择取消，避免连续按回车误放物品。 */
    private void confirmDropAll()
    {
        View view = view(selected);
        reset(this::bag);
        choices.add(new Choice("取消", view, cancel));
        choices.add(new Choice("确定", view, () -> {
            player.dropAll();
            home("我把背包里的东西都放在了这里。", "");
        }));
    }
}
