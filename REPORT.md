# World of Zuul 实训报告

## 1. 样例工程结构

游戏从 `Main.main()` 启动。`Game` 创建校园地图，把当前位置设为校门外，然后在 `play()` 中反复读取并执行命令。原版支持 `go`、`help` 和 `quit`。

### 1.1 类图

```mermaid
classDiagram
    Main ..> Game : 创建并启动
    Game *-- Parser : 读取命令
    Game --> Room : 当前位置
    Game ..> Command : 执行
    Parser *-- CommandWords : 校验命令词
    Parser ..> Command : 创建
    Room --> "0..*" Room : 按方向查找相邻房间

    class Main {
        +main(String[] args) void
    }
    class Game {
        -Room currentRoom
        +play() void
        -createRooms() void
        -processCommand(Command command) boolean
        -goRoom(Command command) void
    }
    class Parser {
        +getCommand() Command
        +showCommands() void
    }
    class CommandWords {
        +isCommand(String word) boolean
        +showAll() void
    }
    class Command {
        -String commandWord
        -String secondWord
        +isUnknown() boolean
        +hasSecondWord() boolean
    }
    class Room {
        -String description
        +setExit(String direction, Room neighbor) void
        +getExit(String direction) Room
        +getLongDescription() String
    }
```

### 1.2 一次移动如何执行

以在校门外输入 `go south` 为例：

1. `Parser.getCommand()` 读取一行，取前两个单词。`CommandWords` 确认 `go` 合法后，解析器返回 `Command("go", "south")`。
2. `Game.processCommand()` 根据 `go` 选择 `goRoom()`，后者取出方向 `south`。
3. `Room.getExit("south")` 从当前房间的 `HashMap<String, Room>` 中查到计算机实验室。`Game` 更新 `currentRoom`，再打印新房间的描述和出口。

每个出口只表示一个方向。玩家能从实验室向北返回校门外，是因为 `createRooms()` 另行设置了反向出口，并非 `setExit()` 自动建立了双向连接。

### 1.3 原版运行验证

使用 JDK 25 编译六个 Java 源文件，运行 `cn.edu.whut.sept.zuul.Main`，在同一次游戏中依次输入以下命令：

| 输入 | 实际结果 |
| --- | --- |
| `help` | 列出 `go`、`quit`、`help` |
| `go south` | 从校门外进入计算机实验室 |
| `go east` | 从实验室进入计算机管理办公室 |
| `go north` | 办公室没有北侧出口，提示 `There is no door!` |
| `quit` | 打印告别语并结束程序 |

## 2. 待改进的设计

命令的注册和执行分散在两处。例如，若只在 `Game.processCommand()` 中增加 `look` 分支，`Parser` 仍会把 `look` 当成未知命令；若只更新 `CommandWords`，帮助列表会显示 `look`，但输入后没有对应操作。

可以用一张表把命令词映射到处理方法，让命令校验、帮助列表和执行逻辑共用这一份定义。改动前应先用测试固定原有行为，尤其是无效方向不能改变当前位置、带参数的 `quit` 不能结束游戏。
