package cn.edu.whut.sept.zuul;

import java.util.HashMap;
import java.util.Set;

/**
 * 校园地图上的一个地点。每个方向最多有一个出口，不同方向可以通往同一房间。
 */
public class Room
{
    /** 描述位置的短语，例如 {@code in a computing lab}。 */
    private String description;
    /** 从方向名到相邻房间的单向映射。 */
    private HashMap<String, Room> exits;

    /**
     * 创建一个尚未连接任何出口的房间。
     *
     * @param description 房间的位置描述，不包含出口信息
     */
    public Room(String description)
    {
        this.description = description;
        exits = new HashMap<>();
    }

    /**
     * 设置或替换指定方向的出口。若要允许原路返回，还需在目标房间设置反向出口。
     *
     * @param direction 移动命令使用的方向名，例如 {@code east}
     * @param neighbor 沿该方向到达的房间
     */
    public void setExit(String direction, Room neighbor)
    {
        exits.put(direction, neighbor);
    }

    /**
     * 获取不含出口信息的位置描述。
     *
     * @return 创建房间时给定的描述
     */
    public String getShortDescription()
    {
        return description;
    }

    /**
     * 生成玩家进入房间时看到的文字。
     *
     * @return 第一行为当前位置，第二行为可用的出口方向
     */
    public String getLongDescription()
    {
        return "You are " + description + ".\n" + getExitString();
    }

    /**
     * 列出所有出口方向。由于出口保存在 {@link HashMap} 中，不保证显示顺序。
     *
     * @return 以 {@code Exits:} 开头的方向列表；没有出口时只有此前缀
     */
    private String getExitString()
    {
        String returnString = "Exits:";
        Set<String> keys = exits.keySet();
        for (String exit : keys) {
            returnString += " " + exit;
        }
        return returnString;
    }

    /**
     * 查询沿指定方向可以到达的房间，不改变玩家的位置。
     *
     * @param direction 要查询的方向名，区分大小写
     * @return 目标房间，没有该方向的出口时返回 {@code null}
     */
    public Room getExit(String direction)
    {
        return exits.get(direction);
    }
}

