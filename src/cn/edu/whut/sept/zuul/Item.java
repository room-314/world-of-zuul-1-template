package cn.edu.whut.sept.zuul;

import java.util.List;

/**
 * 校园中可以放入房间的物品。名称用于命令输入，描述用于说明外观或用途。
 * 重量统一用整数克表示，便于精确累加。
 *
 * @param name 不含空白字符的物品名，例如 {@code key}
 * @param description 供玩家阅读的非空描述
 * @param weightGrams 以克为单位的正整数重量
 */
public record Item(String name, String description, int weightGrams)
{
    /** 每局投放一块的魔法饼干，需先拾取才能食用。 */
    public static final Item MAGIC_COOKIE = new Item("cookie", "a magic cookie that increases carrying capacity", 50);

    /**
     * 创建物品并检查其属性。
     *
     * @param name 拾取和放下物品时使用的单个命令参数
     * @param description 查看物品时显示的描述，不能只含空白字符
     * @param weightGrams 计入玩家负重的克数，必须大于零
     * @throws IllegalArgumentException 名称不是单个单词、描述为空或重量不为正数
     */
    public Item
    {
        // 解析器只保留一个参数，因此物品名也必须能用一个单词表示。
        if (name == null || name.isEmpty() || name.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("An item name must be a single word");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("An item needs a description");
        }
        if (weightGrams <= 0) {
            throw new IllegalArgumentException("Item weight must be positive");
        }
    }

    /**
     * 累加房间或背包内的物品重量，使用长整数避免多件重物的总和溢出。
     *
     * @param items 需要称重的物品列表
     * @return 总重量（克），空列表返回零
     */
    public static long totalWeightGrams(List<Item> items)
    {
        return items.stream().mapToLong(Item::weightGrams).sum();
    }
}
