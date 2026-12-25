package cn.edu.whut.sept.zuul;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/**
 * 记录一名玩家从起点到当前位置的移动路径。
 * 同一个房间可以被多次访问，每次成功移动都对应一个独立的回退步骤。
 */
public final class Player
{
    /** 栈顶是当前位置，栈底是始终保留的起点。 */
    private final Deque<Room> path = new ArrayDeque<>();

    /**
     * 将玩家放在起点，此时还没有可以撤销的移动。
     *
     * @param start 起始房间
     * @throws NullPointerException 起始房间为 {@code null}
     */
    public Player(Room start)
    {
        path.push(Objects.requireNonNull(start));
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
}
