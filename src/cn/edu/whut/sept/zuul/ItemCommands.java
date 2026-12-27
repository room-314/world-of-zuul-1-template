package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.List;

import cn.edu.whut.sept.zuul.CommandRegistry.Result;

/** 处理物品相关的命令和控制台输出，物品转移与负重检查由 {@link Player} 负责。 */
final class ItemCommands
{
    /** 与移动命令共用的玩家，每次操作都以当前所在的房间为准。 */
    private final Player player;
    /** 输出到当前游戏会话，不影响其他会话。 */
    private final PrintStream out;

    /**
     * 为一名玩家创建物品命令处理器。
     *
     * @param player 当前游戏的玩家
     * @param out 游戏会话的输出流
     */
    ItemCommands(Player player, PrintStream out)
    {
        this.player = player;
        this.out = out;
    }

    /**
     * 查看玩家位置、出口和房间内的物品。
     *
     * @param command 不带参数的 {@code look} 命令
     * @return 继续读取命令
     */
    Result look(Command command)
    {
        if (command.hasSecondWord()) {
            out.println("Usage: look");
            return Result.CONTINUE;
        }
        Room room = player.getCurrentRoom();
        out.println(room.getLongDescription());
        printItems("Items", room.getItems());
        return Result.CONTINUE;
    }

    /**
     * 拾取一件指定物品，区分物品不存在和负重不足两种失败原因。
     *
     * @param command 第二个单词为物品名的 {@code take} 命令
     * @return 继续读取命令
     */
    Result take(Command command)
    {
        if (!command.hasSecondWord()) {
            out.println("Usage: take <item>");
            return Result.CONTINUE;
        }
        String name = command.getSecondWord();
        switch (player.take(name)) {
            case TAKEN -> out.println("Taken: " + name);
            case NOT_FOUND -> out.println("There is no " + name + " here.");
            case TOO_HEAVY -> out.printf("Too heavy! Remaining capacity: %d g.%n",
                    player.getCapacityGrams() - player.getCarriedWeightGrams());
        }
        return Result.CONTINUE;
    }

    /**
     * 将一件或全部随身物品放入当前房间。
     *
     * @param command 第二个单词为物品名或 {@code all} 的 {@code drop} 命令
     * @return 继续读取命令
     */
    Result drop(Command command)
    {
        String name = command.getSecondWord();
        if (!command.hasSecondWord()) {
            out.println("Usage: drop <item> or drop all");
        }
        else if (name.equals("all")) {
            out.println(player.dropAll() == 0 ? "Your backpack is empty." : "Dropped all items.");
        }
        else if (player.drop(name)) {
            out.println("Dropped: " + name);
        }
        else {
            out.println("You are not carrying " + name + ".");
        }
        return Result.CONTINUE;
    }

    /**
     * 分别列出房间物品和随身物品，并显示两处的总重量及玩家负重上限。
     *
     * @param command 不带参数的 {@code items} 命令
     * @return 继续读取命令
     */
    Result items(Command command)
    {
        if (command.hasSecondWord()) {
            out.println("Usage: items");
            return Result.CONTINUE;
        }
        List<Item> roomItems = player.getCurrentRoom().getItems();
        printItems("Room items", roomItems);
        out.printf("Room weight: %d g%n", Item.totalWeightGrams(roomItems));
        printItems("Backpack (" + player.getName() + ")", player.getItems());
        out.printf("Carried: %d / %d g%n", player.getCarriedWeightGrams(), player.getCapacityGrams());
        return Result.CONTINUE;
    }

    /**
     * 尝试吃掉随身携带的魔法饼干，成功时显示新的负重上限。
     *
     * @param command 参数必须为 {@code cookie} 的 {@code eat} 命令
     * @return 继续读取命令
     */
    Result eat(Command command)
    {
        if (!Item.MAGIC_COOKIE.name().equals(command.getSecondWord())) {
            out.println("Usage: eat cookie");
        }
        else if (player.eatCookie()) {
            out.printf("You ate the magic cookie. New capacity: %d g.%n", player.getCapacityGrams());
        }
        else {
            out.println("You are not carrying a magic cookie.");
        }
        return Result.CONTINUE;
    }

    /**
     * 按存放顺序打印清单，空列表也显示明确提示。
     *
     * @param heading 清单标题
     * @param items 需要展示的物品
     */
    private void printItems(String heading, List<Item> items)
    {
        if (items.isEmpty()) {
            out.println(heading + ": none");
            return;
        }
        out.println(heading + ":");
        for (Item item : items) {
            out.printf("  - %s (%d g): %s%n", item.name(), item.weightGrams(), item.description());
        }
    }
}
