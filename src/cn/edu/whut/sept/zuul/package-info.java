/**
 * World of Zuul 校园文字探险游戏。
 *
 * <p>{@link Main} 启动游戏后，{@link Parser} 将每行输入解析为一条命令。
 * {@link CommandRegistry} 选择 {@link Game} 注册的处理方法执行该命令。
 * {@link Player} 记录移动路径、随身物品和负重上限，支持沿原路逐步回退。
 * {@link ItemCommands} 负责物品相关命令的参数检查与显示。
 * {@link Room} 之间通过有方向的出口相连，每个房间都可以存放多件 {@link Item}。
 */
package cn.edu.whut.sept.zuul;
