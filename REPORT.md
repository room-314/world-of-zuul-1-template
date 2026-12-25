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
