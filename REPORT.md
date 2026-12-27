# World of Zuul 实训报告

本项目保留了样例的文字命令入口，重构了命令分派，完成了课程建议中的第 1、3、5、7 项扩充。多级回退已经覆盖单步回退，不重复计为两项。

| 课程内容 | 报告位置 | 复查方法 |
| --- | --- | --- |
| 样例结构、UML 与源码标注 | 第 1～3 节 | 对照原版六个类和一次 `go south` 的调用过程 |
| 命令分派重构 | 第 4 节 | `CommandRegistryTest` 验证新增命令不必修改解析器 |
| 房间物品（1）、多级回退（3） | 第 5、6 节 | 从校门口执行 `go south`、`look`、`go east`、`back`、`back` |
| 玩家、背包和魔法饼干（5） | 第 7 节 | 按第 7.3 节在同一局里验证吃饼干前后能否拾取打印机 |
| 单元测试与质量改进 | 第 8 节、第 9.3 节 | 在项目根目录执行 `mvn clean verify` |
| 单机图形界面（7） | 第 9 节 | 按 [README](README.md) 启动，比较拾取前后的画面与负重 |
| 个人软件工程实践与项目管理 | 第 10 节 | 对照各次 PR、关联的 Issue 和 GitHub Actions 运行记录 |

下文按开发顺序记录各阶段的类图和测试结果。**当前版本的整体类图见第 9.2 节，最终测试结果见第 9.3 节。**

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

### 4.2 命令分派重构时的类图（引入 Player 前）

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

进入房间时仍然只显示位置和出口。输入 `look` 才会额外列出物品。最初在 `Game` 中实现 `look`，增加背包后将它移到 `ItemCommands`，注册方式改为 `commands.register("look", itemCommands::look)`，无需修改 `Parser` 或手动更新帮助列表。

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

## 7. 功能扩充三：玩家、背包与魔法饼干

### 7.1 姓名与负重

启动游戏时可以指定姓名，例如 `java -cp target/classes cn.edu.whut.sept.zuul.Main Ada Lee`。不传参数时，玩家名为 `Explorer`。输入 `items` 可以看到玩家姓名、当前房间和背包各自的物品清单、总重量及负重上限。

`Player` 保存背包及其负重上限，初始上限为 5000 克，不限制物品件数。`ItemCommands` 检查参数和打印提示，不直接增删物品。`look`、`items` 共用清单显示方法，房间和背包都通过 `Item.totalWeightGrams()` 按实际内容累加重量，不需要在每次拾取、丢弃、食用时另外更新计数器。

| 命令 | 行为 |
| --- | --- |
| `take key` | 尝试拾取房间中第一件名为 `key` 的物品。未找到和超重分别提示 |
| `drop key` | 放下背包中最早拾取的同名物品，物品留在当前房间 |
| `drop all` | 将背包里的全部物品放在当前房间，保留原有房间物品 |
| `items` | 分别查看两份清单及重量，空清单也显示总重量 |
| `eat cookie` | 消耗已经拾取的魔法饼干，负重上限增加 2000 克 |

拾取时先判断物品是否存在，再判断拾取后的总重量是否超过上限，最后才执行转移。例如背包已有 30 克的钥匙时，可以再放入 4970 克的箱子。此时再拾取 1 克的物品会失败，房间和背包中的物品及排列顺序都不改变。`back` 只撤销移动，不会撤销物品转移。

### 7.2 背包与命令处理的关系

```mermaid
classDiagram
    Game *-- Player : 创建玩家
    Game ..> ItemCommands : 创建并注册处理方法
    ItemCommands --> Player : 调用物品操作
    Player --> Room : 访问当前房间
    Room o-- "0..*" Item : 房间物品
    Player o-- "0..*" Item : 随身物品
    class Player {
        -String name
        -List~Item~ backpack
        -long capacityGrams
        +take(String itemName) TakeResult
        +drop(String itemName) boolean
        +dropAll() int
        +eatCookie() boolean
    }
```

### 7.3 验证魔法饼干的效果

每局建图时随机选择酒吧或办公室，在其中一处放置一块 50 克的魔法饼干。之后再次进入房间不会重新生成饼干。要验证效果，可以从校门外开始，按以下顺序操作，不必预先知道饼干的位置：

1. 输入 `go west`、`take cookie`，在酒吧尝试拾取饼干。
2. 输入 `back`、`go south`、`go east`、`take cookie`，在办公室再次尝试。两次拾取中恰好有一次成功。
3. 输入 `items`，可见背包负重为 `50 / 5000 g`。输入 `take printer`，6500 克的打印机超过剩余容量，仍留在办公室。
4. 输入 `eat cookie`，上限变为 7000 克。再输入 `take printer`、`items`，负重变为 `6500 / 7000 g`。重复执行 `eat cookie` 不会再次提高上限。

本阶段新增 `BackpackTest` 的 12 个用例和 `ItemCommandsTest` 的 7 个用例。执行 `mvn clean verify`，共 71 个测试全部通过。另用脚本独立启动了 12 局，饼干在酒吧出现 9 次、办公室出现 3 次；每局上述拾取流程均成功。自动化测试检查每局物品的数量及效果，不要求多局的随机分布符合固定比例。

## 8. 质量检查与缺陷修复

### 8.1 复现：没有输入 `quit` 时程序异常退出

原有的控制台用例都以 `quit` 结束，未覆盖命令文件读完或用户关闭输入流的情况。编译后，在 Git Bash 中可以用一条没有末尾换行符的命令复现：

```sh
printf 'help' | java -cp target/classes cn.edu.whut.sept.zuul.Main
echo $?
```

修复前，程序打印帮助信息后再次调用 `Scanner.nextLine()`，抛出 `NoSuchElementException`，退出码为 1。先加入 5 个回归用例：空输入、单个空行、最后一条 `help` 命令分别以无换行、LF 和 CRLF 结束。它们在修复前均复现了异常。

修复后，`Parser.getCommand()` 先检查是否有下一行。**空白行**仍产生一条未知命令；**正常到达输入末尾**时返回 `null`，由 `Game.play()` 结束循环并告别；**底层读取出错**时保留原始异常原因，避免误报为正常结束。再次执行上述命令，帮助只显示一次，退出码为 0。

### 8.2 静态分析与测试隔离

SpotBugs 报告的两项提示与上述运行时异常不同，分别是：

| 位置 | 提示 | 处理方式 |
| --- | --- | --- |
| `Parser` | `DM_DEFAULT_ENCODING` | 读取命令时显式使用 UTF-8，增加中文参数测试 |
| `Room.getExitString()` | `SBSC_USE_STRINGBUFFER_CONCATENATION` | 用 `StringBuilder` 追加各方向，测试出口集合而不假设遍历顺序 |

原先测试通过 `System.setIn()` 和 `System.setOut()` 替换整个进程的标准流。现在 `Main.run()` 接收一局游戏专用的输入和输出，测试无需修改标准流。加入 UTF-8 输入、读取故障和两局之间姓名及背包隔离的测试后，分别按 JUnit 5 默认方式和 4 线程并行方式执行，均通过全部 79 个用例。另通过 `Main.main()` 入口回放同一组 12 行输入，改动前后输出逐字节相同。

### 8.3 同一配置下的测量结果

环境为 JDK 25、Maven 3.10.3，编译目标 Java 17。使用 JaCoCo 0.8.14 统计全部生产代码，使用 SpotBugs Maven 插件 4.9.8.2（`Max` 分析力度、`Medium` 报告阈值）检查编译产物。以下为本阶段测量值。

| 指标 | 修复前 | 修复后 |
| --- | ---: | ---: |
| 通过的测试用例 | 71 / 71 | 79 / 79 |
| 行覆盖率 | 258 / 261（98.85%） | 264 / 273（96.70%） |
| 分支覆盖率 | 92 / 94（97.87%） | 98 / 100（98.00%） |
| SpotBugs 报告项 | 2 | 0 |
| 输入结束时的进程退出码 | 1 | 0 |

行覆盖率下降的原因是测试改为直接调用 `Main.run()`，不再执行 `main()` 中连接标准流的代码，以及 `Game` 和 `Parser` 的标准流便捷构造器。这些代码占未覆盖的 9 行中的 8 行。另一行是 `Player.take()` 在已找到物品却未能移出房间时的防御性返回。没有排除这些代码。原本接近 99% 的行覆盖率也没有发现输入结束问题，因此需要同时检查真实的使用场景。

### 8.4 如何复查

在项目根目录执行 `mvn clean verify`。项目自行设定整包行覆盖率最低 90%、分支覆盖率最低 85%，并检查 SpotBugs 提示和 Javadoc 警告。只运行 `RoomTest` 的 6 个用例时，测试本身全部通过，但整包覆盖率不足，`verify` 按预期失败。日常只调试某个测试时可改用 `mvn -Dtest=RoomTest test`。

| 内容 | 构建后的位置 |
| --- | --- |
| 测试明细 | `target/surefire-reports/` |
| 覆盖率报告 | `target/site/jacoco/index.html` |
| 静态检查结果 | `target/spotbugsXml.xml` |
| 包、类和方法文档（含私有成员） | `target/site/apidocs/index.html` |

## 9. Swing 实验室场景（选做项 7）

### 9.1 复现与对照

按 [README](README.md) 构建。默认图形入口会先从校门口依次拾取地图、向南移动、拾取钥匙。这样可以直接演示实验室，同时保留真实的背包和回退路径。传入 `--campus` 时不执行这三步。

| 图形操作 | 命令行对应操作 | 可观察结果 |
| --- | --- | --- |
| 打开实验室演示，查看背包 | `take map`、`go south`、`take key`、`items` | 地图 20 g、钥匙 30 g；桌上还有一本笔记本 |
| 退出背包，拾取后再查看 | `take notebook`、`items` | 桌上不再显示笔记本，负重从 50 g 变成 350 g |
| 选中笔记本并放下 | `drop notebook` | 原处重新显示笔记本，负重回到 50 g |
| 预览向东，取消，再选折返 | 只执行 `back` | 预览不改变路径，直接回到校门口 |

其余四处地点以地图和文字呈现。实验室里的钥匙和门牌线索没有改变原有通行规则；进入办公室不要求持有钥匙。控制台依旧可以直接输入英文命令，图形界面不需要解析这些命令的输出。

### 9.2 当前版本整体类图

```mermaid
classDiagram
    Main ..> Game : 创建并启动
    Game *-- Parser : 读取命令
    Parser ..> Command : 创建
    Game *-- CommandRegistry : 注册和分派
    CommandRegistry ..> Command : 查找处理方法
    Game ..> ItemCommands : 注册物品操作
    Game ..> Campus : 创建校园
    Game *-- Player : 命令行会话
    ItemCommands --> Player : 转移物品
    SwingMain ..> AdventurePanel : 创建面板
    SwingMain ..> AdventureMenu : 创建菜单
    AdventurePanel --> AdventureMenu : 选择和确认
    AdventurePanel *-- PixelScreen : 绘制和命中检测
    PixelScreen ..> AdventureMenu : 读取预览
    AdventureMenu ..> Campus : 创建校园
    AdventureMenu *-- Player : 图形会话
    Campus --> Room : 连接出口
    Player --> "1..*" Room : 当前位置和路径
    Room --> "0..*" Room : 方向出口
    Room o-- "0..*" Item : 房间物品
    Player o-- "0..*" Item : 随身物品
```

原先 `Game.createRooms()` 是私有方法。如果在 Swing 入口再写一次，很容易让地图连线、物品重量和随机饼干的位置发生偏差。现在用 `Campus` 建立一局独立的校园，`Player` 继续管理移动、回退、负重检查和物品转移。图形菜单只从当前房间查询出口，不能靠点击地图跨越房间。

`AdventureMenu` 把预览和执行分开。鼠标悬停只改变选中的条目；确认后才调用相应动作。例如桌面是否显示笔记本取决于实验室内是否还有该物品，而不是背包里有没有。把笔记本带到校门口放下再折返，实验室的桌面仍然是空的。

插图和光标位于 `resources/zuul/`，由本项目的像素原稿导出。`PixelScreen` 在 480 × 304 的逻辑画布上排版；`AdventurePanel` 按相同比例绘制和逆向换算鼠标坐标。窗口缩放只需缩放缓存帧，选择变化才重新绘制逻辑画布。没有定时刷新线程。

### 9.3 测试与离屏重绘采样

在 Windows 11、Corretto 25、Maven 3.10.3 下执行 `mvn clean verify`，90 个测试全部通过。新增 11 个测试分别覆盖建图和会话隔离、菜单与控制台对照、插图及热点、Swing 键鼠输入和缩放。整包行覆盖率 549 / 580（94.66%），分支覆盖率 187 / 207（90.34%），SpotBugs 报告 0 项，严格 Javadoc 检查通过。离屏测试不创建顶层窗口，因此另用打包后的 JAR 在桌面环境检查了两个启动位置。

执行以下命令可单独复测；Linux 和 macOS 下将类路径中的 `;` 换成 `:`。

```sh
java -Djava.awt.headless=true -cp "target/classes;target/test-classes" cn.edu.whut.sept.zuul.RepaintBench
```

在 Swing 事件线程上，每组先预热 200 次，再采样 1000 次。目标为复用的 RGB 缓冲图。下表是本机一次运行的耗时，单位为毫秒。

| 尺寸 | 仅绘制缓存 P50 / P95 | 切换选项并重绘 P50 / P95 |
| --- | ---: | ---: |
| 960 × 608 | 0.527 / 0.759 | 0.684 / 1.123 |
| 1440 × 912 | 1.168 / 1.492 | 1.332 / 1.958 |

这里只测量离屏绘制调用，不包含启动、事件排队、窗口合成和显示器刷新，不能据此推算实际帧率。结果随运行环境变化，不作为 Maven 构建的通过条件。

## 10. 个人软件工程实践与项目管理

### 10.1 需求取舍与开发顺序

我把保留原版命令的行为作为重构的验收条件。比如 `quit now` 和 `quit` 只有一个参数的差别，前者应继续等下一条命令，后者才结束游戏。我先用 12 个用例记录这类行为（第 3.2 节），再替换命令分派逻辑。等原有用例和新增的 10 个注册表用例都通过后，才接入第一条新命令 `look`。分开做的好处是，检查重构是否影响原有玩法时，还不需要排查新增的物品逻辑。

我选的前三项扩充能用同一条路线串起来：在实验室拾取笔记本，向北走到校门口（`go north`），放下全部物品（`drop all`），再折返（`back`）。玩家回到了实验室，笔记本却应该留在校门口。做 Swing 时，我先提取两个入口共用的 `Campus`，沿用 `Player` 的移动和物品规则，再做菜单和绘制。这条路线也写进了 [AdventureMenuTest](test/cn/edu/whut/sept/zuul/AdventureMenuTest.java)，用空桌面验证折返只撤销移动。

我也考虑过增加剧情和多种结局，但试玩时遇到的实际问题更具体：钥匙和门牌都写着 `Office`，向东进门后画面又切换成地图，很容易误以为还要用钥匙开门。既然问题出在辨认当前位置，我就保留了原版的通行规则，在 [README](README.md) 中说明如何根据地名确认已经到达。完成实验室场景后，我停止扩展玩法，把剩下的工作放在构建和验收上。

### 10.2 迭代记录与版本管理

前两阶段的代码先在本地分步提交，之后将历史迁入课程 Fork，分两次向本仓库的 `master` 提交 Pull Request（PR）。持续集成和测试源码标注两项任务则先在 GitHub Issue 中写明验收条件，再从更新后的 `master` 建分支。下表只统计各 PR 引入的开发提交，不含合并提交。

| 阶段 | 分支 | 提交数 | 交付与复查记录 |
| --- | --- | ---: | --- |
| 样例分析与核心功能 | `feat/core` | 28 | [PR #1](https://github.com/room-314/world-of-zuul-1-template/pull/1)：完成命令重构和三项文字版扩充，79 个用例通过 |
| 图形交互 | `feat/swing-lab` | 8 | [PR #2](https://github.com/room-314/world-of-zuul-1-template/pull/2)：增加 Swing 入口、可执行 JAR 和 11 个用例 |
| 持续集成 | `ci/maven-verify` | 2 | [Issue #3](https://github.com/room-314/world-of-zuul-1-template/issues/3) → [PR #4](https://github.com/room-314/world-of-zuul-1-template/pull/4)：修复 JDK 17 文档检查问题，接入 Maven 验证 |
| 测试源码标注 | `docs/test-javadoc` | 3 | [Issue #5](https://github.com/room-314/world-of-zuul-1-template/issues/5) → [PR #6](https://github.com/room-314/world-of-zuul-1-template/pull/6)：补齐 14 个测试源文件的说明，核对测试行为未变 |

这是个人项目，我用 PR 做合并前的自查。以测试标注为例，先核对变更是否都在 `test/` 下，再检查断言和测试数据有没有改动。提交说明中的 `Refs: #5` 把三次修改关联到任务，PR 正文中的 `Closes #5` 让 GitHub 在合并后关闭任务。合并时保留分支上的提交，运行 `git log --first-parent --merges --oneline master` 可以先看交付顺序，再到对应 PR 查看逐次修改。

### 10.3 缺陷处理与持续集成

**为什么行覆盖率达到 98.85%，程序还会在读完文件时崩溃？** 当时的会话测试都输入了 `quit`。读取下一行的代码执行过很多次，却没有一次是在输入已经耗尽时执行的。整理本报告时，我取出[修复提交](https://github.com/room-314/world-of-zuul-1-template/commit/e0135cf16069c2305c1dd9f2d0afabb0a3b4811a)及其父提交，用第 8.1 节的 5 组输入逐一回放。修复前全部以退出码 1 结束，修复后全部正常退出，末行的 `help` 也只执行一次。这次排查让我意识到，设计输入测试时还得考虑命令序列怎么结束。

**编译目标和实际构建环境有区别。** 本机用 JDK 25 构建、将编译目标设为 Java 17 时验证通过。准备持续集成（CI）时换用 JDK 17，90 个用例仍然全部通过，构建却在 Javadoc 阶段失败。记录类 `Item` 已有参数说明，JDK 17 还要求为紧凑构造器单独标注。我在[提交 `c668351`](https://github.com/room-314/world-of-zuul-1-template/commit/c668351c4fb5249857227cdbf714970b1eba10fe)中补了三个 `@param`，保留了遇到警告即失败的设置。

[Maven Verify 工作流](.github/workflows/maven-verify.yml) 在 Ubuntu、JDK 17 下以无窗口模式执行 `mvn clean verify`。测试、JaCoCo 覆盖率门槛、SpotBugs 和生产源码 Javadoc 都由 [pom.xml](pom.xml) 配置。以 PR #6 为例，[合并前的检查](https://github.com/room-314/world-of-zuul-1-template/actions/runs/52078128414)和[合并后对主分支的检查](https://github.com/room-314/world-of-zuul-1-template/actions/runs/52078200153)都已通过。

测试源码的 Javadoc 是在本地另外检查的。补充注释并显式声明 12 个测试类原有的无参构造器后，JDK 25 的严格检查从 107 条警告降到 0。为排除注释改变行号的影响，我分别在 JDK 17 和 25 下用 `javac --release 17 -g:none` 编译修改前后的测试源码。同一 JDK 下，15 个 `.class` 文件（含一个匿名内部类）逐一比较均相同，90 个用例也全部通过。

### 10.4 回顾与不足

回看提交记录，我最想调整的是第一次推送的时机。PR #1 虽然保留了 28 笔提交，但把原版标注、重构、功能扩充和质量修复放在了一起，线上很难单独看到每一步当时的验收结果。如果重新安排，我会在原版的 12 个回归用例通过时就提交第一个 PR，随后单独提交分派重构，再逐项扩充功能。

离屏测试能验证缩放后的点击坐标，却发现不了 Windows 上没有关联 `.jar` 文件时双击无法启动的问题。为此我补了 [Play.cmd](Play.cmd)。今后验收桌面程序时，除了检查自动化测试结果，我还会从干净副本重新构建，按使用说明启动窗口，走完一条实际操作路线。
