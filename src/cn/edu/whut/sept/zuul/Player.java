package cn.edu.whut.sept.zuul;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * 管理一名玩家的姓名、移动路径和随身物品。
 * 同一个房间可以被多次访问，每次成功移动都对应一个独立的回退步骤。
 */
public final class Player
{
    /** 未指定姓名时使用的玩家名。 */
    public static final String DEFAULT_NAME = "Explorer";
    /** 每吃一块魔法饼干可增加的负重上限（克）。 */
    private static final int COOKIE_BONUS_GRAMS = 2000;

    /** 拾取结果，用于区分找不到物品和负重不足。 */
    public enum TakeResult
    {
        /** 物品已从房间转入背包。 */
        TAKEN,
        /** 当前房间内没有指定的物品。 */
        NOT_FOUND,
        /** 拾取后会超出负重上限，物品仍留在房间中。 */
        TOO_HEAVY
    }

    /** 在背包清单中显示的玩家名。 */
    private final String name;
    /** 栈顶是当前位置，栈底是始终保留的起点。 */
    private final Deque<Room> path = new ArrayDeque<>();
    /** 按拾取顺序存放随身物品，件数不限。 */
    private final List<Item> backpack = new ArrayList<>();
    /** 背包能承受的最大总重量（克）。 */
    private long capacityGrams = 5000;

    /**
     * 将玩家放在起点，此时还没有可以撤销的移动。
     *
     * @param start 起始房间
     * @throws NullPointerException 起始房间为 {@code null}
     */
    public Player(Room start)
    {
        this(DEFAULT_NAME, start);
    }

    /**
     * 在指定房间创建一名背包为空的玩家。
     *
     * @param name 非空的玩家姓名
     * @param start 起始房间
     * @throws IllegalArgumentException 姓名为空或只含空白字符
     * @throws NullPointerException 起始房间为 {@code null}
     */
    public Player(String name, Room start)
    {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A player needs a name");
        }
        this.name = name.strip();
        path.push(Objects.requireNonNull(start));
    }

    /**
     * 获取玩家的显示名称。
     *
     * @return 去除首尾空白的姓名
     */
    public String getName()
    {
        return name;
    }

    /**
     * 查询当前位置，不消耗回退记录。
     *
     * @return 路径栈顶的房间
     */
    public Room getCurrentRoom()
    {
        return path.getFirst();
    }

    /**
     * 尝试沿指定方向移动。只有找到出口时才将目的地压栈。
     *
     * @param direction 当前房间的出口方向
     * @return 成功到达目的地时返回 {@code true}，没有对应出口时返回 {@code false}
     */
    public boolean go(String direction)
    {
        Room destination = getCurrentRoom().getExit(direction);
        if (destination == null) {
            return false;
        }
        path.push(destination);
        return true;
    }

    /**
     * 撤销最近一次成功移动，不要求当前房间存在通往上一房间的反向出口。
     *
     * @return 成功回退时返回 {@code true}，只剩起点时返回 {@code false}
     */
    public boolean back()
    {
        // 主动走回起点也算一次移动，不能用房间是否等于起点来判断。
        if (path.size() == 1) {
            return false;
        }
        path.pop();
        return true;
    }

    /**
     * 查看玩家携带的物品。
     *
     * @return 按拾取顺序排列的只读快照
     */
    public List<Item> getItems()
    {
        return List.copyOf(backpack);
    }

    /**
     * 按当前背包内容计算负重，不另行维护容易失去同步的计数器。
     *
     * @return 随身物品总重量（克）
     */
    public long getCarriedWeightGrams()
    {
        return Item.totalWeightGrams(backpack);
    }

    /**
     * 查询当前负重上限。
     *
     * @return 可携带的最大总重量（克）
     */
    public long getCapacityGrams()
    {
        return capacityGrams;
    }

    /**
     * 尝试拾取房间中第一件同名物品。先核对负重，失败时不改变物品顺序。
     *
     * @param itemName 物品名称，区分大小写
     * @return 拾取成功或未能拾取的原因
     */
    public TakeResult take(String itemName)
    {
        Room room = getCurrentRoom();
        Item item = firstNamed(room.getItems(), itemName);
        if (item == null) {
            return TakeResult.NOT_FOUND;
        }
        if (getCarriedWeightGrams() + item.weightGrams() > capacityGrams) {
            return TakeResult.TOO_HEAVY;
        }
        if (!room.removeItem(item)) {
            return TakeResult.NOT_FOUND;
        }
        backpack.add(item);
        return TakeResult.TAKEN;
    }

    /**
     * 将最早拾取的一件同名物品放在当前房间，而非原来拾取它的房间。
     *
     * @param itemName 要放下的物品名
     * @return 成功放下物品时返回 {@code true}
     */
    public boolean drop(String itemName)
    {
        Item item = firstNamed(backpack, itemName);
        if (item == null) {
            return false;
        }
        backpack.remove(item);
        getCurrentRoom().addItem(item);
        return true;
    }

    /**
     * 按拾取顺序将背包内的全部物品放到当前房间。
     *
     * @return 本次放下的物品数量
     */
    public int dropAll()
    {
        int count = backpack.size();
        Room room = getCurrentRoom();
        backpack.forEach(room::addItem);
        backpack.clear();
        return count;
    }

    /**
     * 消耗背包中的一块魔法饼干并提高本局的负重上限。
     * 不消耗房间里的饼干或仅仅名称相同的普通物品。
     *
     * @return 成功消耗魔法饼干时返回 {@code true}
     */
    public boolean eatCookie()
    {
        if (!backpack.remove(Item.MAGIC_COOKIE)) {
            return false;
        }
        capacityGrams += COOKIE_BONUS_GRAMS;
        return true;
    }

    /**
     * 按列表顺序查找第一件名称匹配的物品。
     *
     * @param items 房间或背包中的物品
     * @param itemName 要查找的物品名
     * @return 匹配的物品，没有时返回 {@code null}
     */
    private static Item firstNamed(List<Item> items, String itemName)
    {
        for (Item item : items) {
            if (item.name().equals(itemName)) {
                return item;
            }
        }
        return null;
    }
}
