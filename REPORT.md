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

## 3. 源码标注与重构前验证

### 3.1 源码标注

原版 `Game` 的类说明写在 `package` 声明前，Javadoc 没有把它识别为类注释。将这段说明移到 `Game` 类声明前，保留原作者信息，另用 `package-info.java` 说明包的职责。其余类和方法按实际行为补充注释，例如 `quit now` 只打印 `Quit what?` 并继续游戏，不会进入二次确认流程。

使用同一套 JDK 25 对标注前后的源码分别执行 `javac -g:none`，排除行号变化造成的差异。六个类的字节码逐一比较后完全一致。对两版程序输入同一组 10 行命令，控制台输出也一致。

### 3.2 自动化测试

保留模板的 `src/` 目录，测试放在同级 `test/` 目录。使用 Maven 3.10.3 和 JUnit 5.13.4，编译目标为 Java 17。在项目根目录执行：

```sh
mvn clean test
java -cp target/classes cn.edu.whut.sept.zuul.Main
```

重构前共执行 12 个测试，全部通过：

| 测试类 | 用例数 | 验证内容 |
| --- | ---: | --- |
| `RoomTest` | 3 | 初始描述、单向连接、替换同方向出口不影响其他出口 |
| `GameTest` | 9 | 帮助列表、空白行和未知命令、分词、无效移动、退出条件 |

移动失败后，仅检查错误提示不能证明玩家仍在原地。测试先执行 `go south` 进入实验室，再执行一次 `go south` 触发无效移动，最后执行 `go east`。若玩家仍在实验室，就会进入办公室；若程序误将位置重置到起点，就会进入演讲厅。这样可以通过后续行为验证玩家位置，无需访问 `Game` 的私有字段。

## 4. 命令分派重构

### 4.1 从两处维护到一次注册

原版把合法命令写在 `CommandWords` 数组中，把处理逻辑写在 `Game.processCommand()` 的条件分支中。重构后，`Parser` 只拆分输入，保留命令词和参数。`Game` 在创建一局游戏时，将命令词和对应的处理方法一起注册：

```java
commands = new CommandRegistry(this::unknownCommand);
commands.register("go", this::goRoom);
commands.register("quit", this::quit);
commands.register("help", this::printHelp);
```

`CommandRegistry` 用 `LinkedHashMap` 保存这些绑定。输入 `go south` 时，注册表按 `go` 查找并调用 `goRoom`，参数 `south` 由该方法解释。输入空白行或未注册的单词时，注册表调用 `unknownCommand`。`help` 直接读取注册表的键，按注册顺序列出命令。注册重名命令会立即报错，避免意外替换已有功能。

处理方法返回的 `CONTINUE` 和 `QUIT` 描述主循环接下来做什么，而非操作是否成功。例如，移动成功和方向无效都应继续游戏；只有不带参数的 `quit` 才结束游戏。

### 4.2 重构后的类图

```mermaid
classDiagram
    Main ..> Game : 创建并启动
    Game *-- Parser : 读取输入
    Game *-- CommandRegistry : 注册和分派
    Game --> Room : 当前位置
    Room --> "0..*" Room : 方向出口
    Parser ..> Command : 创建
    CommandRegistry ..> Command : 按命令词查找
    CommandRegistry --> Handler : 调用处理方法
    Handler ..> Result : 返回循环动作

    class CommandRegistry {
        register(String word, Handler handler) void
        execute(Command command) Result
        words() List~String~
    }
    class Handler {
        <<interface>>
        execute(Command command) Result
    }
    class Result {
        <<enumeration>>
        CONTINUE
        QUIT
    }
```

`Handler` 和 `Result` 是 `CommandRegistry` 的内部类型。当前每个命令只需一个处理方法，用方法引用实现 `Handler` 接口即可。如果某个功能日后需要独立维护复杂状态，也可以把处理方法移到单独的对象中，不必改动主循环。

### 4.3 如何验证可扩展性

`CommandRegistryTest` 在注册前先解析测试输入 `inspect key extra`，随后注册仅用于测试的 `inspect`，检查它是否出现在帮助列表中、处理方法是否收到参数 `key`、返回值是否传回调用方。整个过程没有增加解析分支，也没有修改游戏的内置命令。

执行 `mvn clean verify`，原有 12 个测试和新增的 10 个注册表测试全部通过。将相同的 10 行输入分别交给重构前后的程序，控制台输出逐字节一致。这里保留的是玩家使用的命令行行为；源码层面已移除 `CommandWords`、`Command.isUnknown()` 和 `Parser.showCommands()`。

## 5. 功能扩充一：房间物品与 `look`

### 5.1 物品如何存放

`Item` 是不可变的 Java 记录类。名称只占一个单词，便于在命令中指定物品；描述可以包含多个单词。重量用正整数克表示，累加时不需要处理小数舍入。

每个 `Room` 都有独立的 `ArrayList<Item>`。如果像保存出口一样用名称作键，两把名称都为 `key` 的钥匙可能相互覆盖。列表可以保留这两件物品，也能按放入顺序展示。`getItems()` 返回只读快照，查看物品的代码不能借此修改房间内容。

```mermaid
classDiagram
    Game --> Room : 查看当前位置
    Room o-- "0..*" Item : 存放
    class Room {
        +addItem(Item item) void
        +getItems() List~Item~
        +getLongDescription() String
    }
    class Item {
        +name() String
        +description() String
        +weightGrams() int
    }
```

### 5.2 使用与验证

进入房间时仍然只显示位置和出口。输入 `look` 才会额外列出物品。新增命令只需实现 `Game.look()` 并注册 `commands.register("look", this::look)`，无需修改 `Parser` 或手动更新帮助列表。

从校门外输入 `go south`，到达实验室后输入 `look`：

```text
> look
You are in a computing lab.
Exits: east north
Items:
  - key (30 g): a brass key marked Office
  - notebook (300 g): a notebook full of circuit diagrams
```

再次输入 `look`，两件物品仍然都在。接着依次执行 `go north`、`go east`、`look`，此时位于演讲厅，物品栏显示 `Items: none`。输入 `look map` 会提示 `Usage: look`，不改变当前位置。

本阶段新增 16 个测试用例：9 个物品属性校验、3 个房间物品管理测试、4 个命令行交互测试，另更新了原有的帮助列表断言。`mvn clean verify` 共执行 38 个测试，全部通过。对同一条经过五个地点的移动路线，添加物品前后的控制台输出逐字节一致。

## 6. 功能扩充二：多级回退 `back`

### 6.1 位置与路径

仅记录上一个房间无法连续回退，按相反方向移动又要求地图恰好有反向出口。因此，新增 `Player` 类，用 `ArrayDeque<Room>` 作为路径栈保存实际到过的房间。栈顶就是当前位置，`Game` 不再单独保存 `currentRoom`，移动、回退和查看都从同一处读取位置。

```mermaid
classDiagram
    Game *-- Player : 管理当前玩家
    Player --> "1..*" Room : 路径记录
    Room --> "0..*" Room : 方向出口
    class Player {
        -Deque~Room~ path
        +getCurrentRoom() Room
        +go(String direction) boolean
        +back() boolean
    }
```

`go` 找到出口后才将目的地压栈。`back` 弹出栈顶，露出上一次所在的房间，不会把刚离开的房间重新压栈。判断能否回退的依据是栈中是否还剩多于一个房间，而不是当前位置是否等于起点。例如，从校门外向南进入实验室，再向北走回校门外，此时仍能用 `back` 返回实验室。

### 6.2 一次连续回退

下表从左至右表示栈底到栈顶，最右侧为当前位置。

| 输入 | 执行后的路径 | 结果 |
| --- | --- | --- |
| `go south` | 校门外 → 实验室 | 进入实验室 |
| `go east` | 校门外 → 实验室 → 办公室 | 进入办公室 |
| `go north` | 校门外 → 实验室 → 办公室 | 没有出口，不记录移动 |
| `back north` | 校门外 → 实验室 → 办公室 | 提示 `Usage: back`，不消耗记录 |
| `back` | 校门外 → 实验室 | 回到实验室 |
| `back` | 校门外 | 回到起点 |
| `back` | 校门外 | 提示 `There is no previous room.` |

### 6.3 验证结果

`PlayerTest` 新增 5 个用例，覆盖单向出口、失败移动、重复到访起点、回退后改走其他路线和不同玩家的路径隔离。`GameTest` 新增 9 个用例，验证命令输出和其他操作对历史的影响。`mvn clean verify` 共执行 52 个测试，全部通过。

另用脚本在校门外和实验室之间往返 100 次，完成 200 次移动，再连续输入 201 次 `back`。前 200 次按原路返回，最后一次才提示没有历史。脚本逐行核对了移动和回退产生的 400 条位置输出，顺序全部正确。
