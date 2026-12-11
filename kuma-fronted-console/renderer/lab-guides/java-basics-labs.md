# Java 语法与对象基础实验

在 Console → Lab 中搜索「Java 语法从零开始」，可以查看下面的路线和单课实验卡片。项目的 Gradle toolchain 和本实验都使用 JDK 25。从仓库根目录运行，无需启动 LabApplication、Nacos 或数据库。

```powershell
.\gradlew.bat :kuma-project:kuma-project-lab:classes
.\gradlew.bat :kuma-project:kuma-project-lab:javaBasicsLab -PjavaBasicsLesson=syntax-zero
```

`syntax-zero` 按表中顺序运行 24 节基础课。把参数换成表中的课名可单独运行，省略参数则使用 `all`，在基础课后运行对象和 JVM 等专题。正常实验的检查独立于 `-ea`，失败时进程以非零状态退出。

## 原有覆盖情况

| 阶段 | 检查工作区时已有的示例 | 本次完善 |
| --- | --- | --- |
| 1 | 变量、八种基本类型、运算符、控制流和方法集中在 `JavaSyntaxBasicsLessons`，值传递在 `ObjectSemanticsLessons` | 将值传递紧接在方法之后 |
| 2 | 已有数组与字符串，并有独立的类型转换和包装类源码 | 增加数组越界与字符串引用比较 |
| 3 | 已有类、构造器、继承、接口、枚举和 record | 用计数器演示封装如何保护状态，将继承和枚举纳入顺序路线 |
| 4 | 已有异常、泛型、基础集合和 `Map.entrySet()` 遍历，数组和流已有排序 | 在集合课补充 `Iterator.remove()`、正反排序和整数列表的删除重载 |
| 5 | 已有 Lambda、方法引用和 Stream。JDK 8 专题中有 Optional 示例 | 增加基础 Optional 独立课，并验证流只能消费一次 |

## 按顺序阅读

源码在 `kuma-project/kuma-project-lab/src/main/java/com/kuma/cloud/lab/javacore/basics`。第三列是可直接运行的类，带课名时把它作为 `main` 的参数。Gradle 单课入口统一使用第二列的课名。

| 阶段 | 课名 | 独立 main | 运行时观察 |
| --- | --- | --- | --- |
| 1 · 基本语法 | `hello` | `HelloJavaLesson` | 输出 `Hello, Java!` |
| 1 | `source` | `SourceSyntaxLesson` | 包、导入、字面量与转义。四种进制写法都得到 10 |
| 1 | `variables` | `JavaSyntaxBasicsLessons variables` | 基本类型、`final`、`var` 与作用域。加分后为 80 |
| 1 | `operators` | `JavaSyntaxBasicsLessons operators` | 整数商、余数和浮点商分别是 3、1 和 3.5。短路避开空引用 |
| 1 | `control-flow` | `JavaSyntaxBasicsLessons control-flow` | `if`、两种 `switch` 和三种循环。跳过 2 且到 5 停止，累加为 8 |
| 1 | `methods` | `JavaSyntaxBasicsLessons methods` | 参数、返回值、`void` 和可变参数。分别得到 25 和 9 |
| 1 | `passing` | `ObjectSemanticsLessons passing` | 形参重赋值保留调用方变量。通过引用副本修改对象后，调用方看到 2 |
| 1 | `input` | `ConsoleInputLesson` | 输入 Ada 和 18 后输出问候语。Gradle 单课使用固定输入 |
| 2 · 数据与转换 | `arrays` | `JavaSyntaxBasicsLessons arrays` | 下标、遍历、复制和二维数组。下标等于 `length` 时越界 |
| 2 | `strings` | `JavaSyntaxBasicsLessons strings` | `substring(1, 3)` 取到 `av`。独立对象的文本可相等 |
| 2 | `conversions` | `TypeConversionLesson` | `-3.75` 转 `int` 得到 `-3`，`130` 转 `byte` 得到 `-126` |
| 2 | `wrappers` | `WrapperLesson` | 验证算术和条件表达式的拆箱，观察何时保留 `null` |
| 3 · 面向对象 | `classes` | `ClassLesson` | 构造器初始化独立实例，setter 拒绝负数后保留原值 |
| 3 | `inheritance` | `ObjectSemanticsLessons inheritance` | 父类引用调用子类重写方法。非法向下转型抛异常 |
| 3 | `interfaces` | `InterfaceLesson` | 一个对象可通过两个接口使用，接口提供默认方法和静态方法 |
| 3 | `enums` | `EnumLesson` | `values()` 列举状态，`switch` 对 `RUNNING` 选择「等待」 |
| 3 | `record` | `RecordLesson` | 组件值相等的对象相等，构造时检查标题并复制列表 |
| 4 · 异常与集合 | `exceptions` | `ExceptionLesson` | `throw`、`throws`、`catch` 和 `finally`。异常链保留原始原因 |
| 4 | `resources` | `ResourceLesson` | 对照代码块失败、资源打开失败和关闭失败，观察关闭顺序与主异常 |
| 4 | `generics` | `GenericsLesson` | 从 `Box<String>` 取出字符串，使用通配符向 `List<Object>` 追加数字 |
| 4 | `collections` | `CollectionLesson` | List 保留重复、Set 去重、Map 按键读写。迭代删除之后可以得到 `[70, 90, 90]` |
| 5 · 函数式写法 | `lambdas` | `LambdaLesson` | 函数式接口、变量捕获、方法和构造器引用。最终解析出 42 |
| 5 | `streams` | `StreamLesson` | 筛选、排序、转换和求和得到 260。重复消费同一流会失败 |
| 5 | `optional` | `OptionalLesson` | 有值时 `orElseGet` 不计算默认值，用 `flatMap` 把两次可缺失的查询接成一层 |

在 IDE 中可直接运行第三列对应的类。用 PowerShell 运行时，先执行本文开头的编译命令，再指定类和可选的课名。

```powershell
$classes = 'kuma-project/kuma-project-lab/build/classes/java/main'
java -cp $classes com.kuma.cloud.lab.javacore.basics.JavaSyntaxBasicsLessons variables
@('Ada', '18') | java -cp $classes com.kuma.cloud.lab.javacore.basics.ConsoleInputLesson
```

## 常用语法专题

这些课程沿用 `-PjavaBasicsLesson=课程名`。选择 `all` 时会在入门课后运行它们。

| 课程 | 学习内容 | 看什么结果 |
| --- | --- | --- |
| annotations | `@interface`、`@Target`、`@Retention`、反射查找和调用 | 读取注解默认顺序 1，调用方法取得问候语，失败时通过 `getCause()` 取出原始异常 |
| modifiers | `public`、`protected`、包内访问、`private`、`static` 和 `final` | 两个实例各持一个号码，共享类上的发号计数 |
| nested-types | 静态嵌套类、成员内部类、局部类和匿名类 | 用外部实例创建 Page，局部类读取方法参数 |

异常课还会打印断言状态。编译后加上 `-ea` 运行同一课，可以观察断言被启用后的行为。

`wrappers` 课中，两支都是 `Integer` 的条件表达式可以保留选中的 `null`。其中一支改为 `int` 后，即使最终赋值给 `Integer`，表达式也会先拆箱，选中 `null` 时抛出 `NullPointerException`。[Java 语言规范](https://docs.oracle.com/javase/specs/jls/se25/html/jls-15.html#jls-15.25.2)

`resources` 课中，第二个资源打开失败时，第一个资源仍会关闭，关闭异常可从打开异常的 `getSuppressed()` 读取。代码块正常结束但两个资源关闭都失败时，逆序关闭中先抛出的异常成为主异常。[Java 语言规范](https://docs.oracle.com/javase/specs/jls/se25/html/jls-14.html#jls-14.20.3)

```powershell
java -ea -cp "kuma-project/kuma-project-lab/build/classes/java/main" com.kuma.cloud.lab.javacore.basics.JavaBasicsLearningDemo exceptions
```

## 后续实验

| 单项 | 观察内容 | 预期证据 |
| --- | --- | --- |
| syntax | 自增、除法、窄化溢出、移位、短路、循环、switch、字符串、装箱、泛型、集合、Stream、资源异常 | 自增表达式12，变量7；byte转换为-126；集合快照不随原集合追加；资源按second、first关闭，主异常携带两个suppressed异常 |
| threads | 继承 Thread、传入 Runnable、用 FutureTask 包装 Callable | 直接调用 run 在调用方执行，start 后在新线程执行，Callable 返回 42 |
| threadpool | 创建线程池、execute(Runnable)、submit(Runnable)、submit(Callable) | 单工作线程依次执行任务，Runnable 对应的 Future 得到 null，Callable 返回 2 |
| future | Future.get、FutureTask、CompletableFuture.thenApply | 三种用法依次得到 21、42、42 |
| volatile | payload发布、复合更新、原子类对照 | payload=42；两个线程各更新100次，固定交错的volatile计数100，AtomicInteger计数200 |
| objects | 引用副本、字段隐藏、动态分派、record相等、HashSet、集合拷贝 | 调用方对象值为2；parent-field/child-method；HashSet大小1；共享集合2项，复制集合1项 |
| markword | 同一对象fresh/hash/held/released、字段布局 | 四次真实布局、持锁检查通过、解锁后identity hash不变 |
| classloading | 加载与初始化、常量、父子构造、委派、类型身份 | initialize=false不触发static；父类先初始化；static只一次、实例部分执行两次；同名类由不同加载器定义后不可赋值 |
| abstract | 抽象类构造器与状态、接口默认方法、final模板、具体/匿名子类 | Rectangle面积12，匿名子类面积7；模板组合name与area |
| initialization | static、字段、实例块、父子构造链、this构造链、构造期间动态分派 | 父类构造时子类字段为0，构造完成为20；第二次构造不重复static；this链只初始化一次 |

## 接着学习 Java 与 Spring

基础课后，可以先用 `objects`、`initialization`、`annotations` 复习对象相等、构造器顺序和运行时注解，再选一条路线练习。表中源码用包内相对路径表示。Console 课程卡片列出每项实验的完整源码路径和运行命令。

| 主题 | 按顺序运行 | 对照观察 |
| --- | --- | --- |
| Stream 汇总 | `javaStreamMapMultiLab` → `javaStreamReductionLab` → `javaCustomCollectorLab` | 从展开元素到并行合并，再观察完成器如何保留独立快照 |
| 反射与注解 | `javaTypeUseAnnotationLab` → `javaRepeatableAnnotationLab` → `springAnnotationSearchLab` → `springAliasForLab` | 从原生反射的查找范围，到 Spring 的类型层次搜索和组合注解 |
| 配置覆盖 | `javaPropertiesDefaultsLab` → `springBindingLab` → `springPropertyOriginLab` | 从默认值链到类型绑定，再定位生效或报错的属性 |
| JDBC 与提交后处理 | `springJdbcNullMappingLab` → `springJdbcStreamLab` → `springTransactionEventLab` → `springAfterCommitWriteLab` | 对照查询结果、连接生命周期、事务事件阶段和独立审计写入 |
| 分段读取与 HTTP 资源 | `javaBufferedLineBoundaryLab` → `springRestClientLineStreamLab` → `springResourceStreamLab` | 区分完整行、已交付记录和一次性流资源 |

### Java 常用 API

| Gradle 任务 | Java 入口 | 运行时观察 |
| --- | --- | --- |
| `javaDecimalLab` | `javacore/number/DecimalMoneyLesson` | 金额从十进制文本构造。1 元分成 0.33、0.33、0.34，比较 0.30 和 0.300 的数值与精度 |
| `javaDecimalRoundingBoundaryLab` | `javacore/number/DecimalRoundingBoundaryLesson` | 比较逐项舍入与汇总后舍入，验证中点舍入和精确转换为整数分 |
| `javaDoubleOrderingLab` | `javacore/number/DoubleOrderingLesson` | 对比原始比较、`Double.equals()` 和自然排序，观察 NaN 与带符号的零在集合中的行为 |
| `javaExactArithmeticLab` | `javacore/number/ExactArithmeticLesson` | 对比普通整数溢出与精确检查，观察先扩大类型和计算后才扩大类型的不同结果 |
| `javaSplittableRandomLab` | `javacore/number/SplittableRandomLesson` | 用固定种子按相同顺序分流，改变并行任务的提交顺序后仍可复现每个任务的采样 |
| `javaLocalizedNumberLab` | `javacore/number/LocalizedNumberLesson` | 同一金额显示为 `1.234,50` 或 `1,234.50`。完整解析拒绝多余的单位，严格模式拒绝错误分组 |
| `javaBigIntegerLab` | `javacore/number/BigIntegerLesson` | 相同字节按补码得到 -1，按无符号得到 2⁶⁴ − 1。加一产生第 65 位，精确转 `long` 时报告越界 |
| `javaTimeLab` | `javacore/time/JavaTimeLesson` | 跨夏令时加一天只过了 23 小时。春季跳时可顺延或拒绝，秋季同一钟点可能对应两个时刻 |
| `javaClockWindowLab` | `javacore/time/ClockWindowLesson` | 用固定和偏移时钟检查报名开放、截止边界，并验证同一瞬时换时区后的状态 |
| `javaLocalDateRangeLab` | `javacore/time/LocalDateRangeLesson` | 以 record 表示左闭右开日期区间，验证闰日、相邻区间、空区间和倒序边界 |
| `javaElapsedTimeLab` | `javacore/time/ElapsedTimeLesson` | 用同一个计时源的采样差值判断超时。模拟长整型回绕后，仍能算出经过的 5 纳秒 |
| `javaTemporalAdjustersLab` | `javacore/time/TemporalAdjustersLesson` | 比较是否包含当天、月内最后一个周一与可能跨月的第五个周一，再编写跳过周末的调整器 |
| `javaOptionalDateTimeFormatLab` | `javacore/time/OptionalDateTimeFormatLesson` | 用同一个严格解析器接受日期、到分钟和到秒的输入，缺省时分秒补零 |
| `javaHashKeyLab` | `javacore/collections/HashKeyLesson` | 等值键可以查到同一个值。更改示例中的可变键后，遍历仍看到条目，查找失败 |
| `javaEnumCollectionsLab` | `javacore/collections/EnumCollectionsLesson` | 用 `EnumSet` 求交集、补集，用 `EnumMap.merge` 按状态累加并按枚举顺序迭代 |
| `javaComparatorLab` | `javacore/collections/ComparatorLesson` | 比较列表稳定排序和 TreeSet 的判重、查找与删除，验证减法比较可能溢出 |
| `javaNavigableMapLab` | `javacore/collections/NavigableMapLesson` | 查询最邻近的课程，观察左闭右开区间。子视图修改会回写原课表，快照保留旧记录 |
| `javaLinkedHashMapLruLab` | `javacore/collections/LinkedHashMapLruLesson` | 比较插入顺序和访问顺序。读取使 Java 成为较新条目，超容量时淘汰 Spring |
| `javaSequencedMapLab` | `javacore/collections/SequencedMapLesson` | 修改反向视图会同步到原映射，首项条目快照保留旧值。TreeMap 拒绝手动指定首项 |
| `javaPriorityQueueLab` | `javacore/collections/PriorityQueueLesson` | 最急的任务先出队，显式比较序号保证同级按入队先后。空队列的 `peek` 返回 null，`element` 抛异常 |
| `javaDequeLab` | `javacore/collections/ArrayDequeLesson` | 从两端操作实现先进先出，从同一端操作实现后进先出。空时可返回 null，但元素本身不能是 null |
| `javaListViewsLab` | `javacore/collections/ListViewsLesson` | `Arrays.asList` 支持替换元素但长度固定。只读视图随源变化，`List.copyOf` 保留复制时的内容 |
| `javaListIteratorEditingLab` | `javacore/collections/ListIteratorEditingLesson` | 在游标处前进、后退和编辑列表，观察外部结构修改后旧迭代器的行为 |
| `javaCheckedListLab` | `javacore/collections/CheckedListLesson` | 通过检查视图写入错误类型时立即报错。直接写入底层列表时，错误会在按声明类型读取时出现 |
| `javaCopyOnWriteListLab` | `concurrent/CopyOnWriteListLesson` | 工作线程更新列表后，旧迭代器保留快照，新迭代器看到更新。迭代器拒绝修改 |
| `javaRecordArrayLab` | `javacore/collections/RecordArrayLesson` | 数组组件默认按引用比较。按内容实现相等契约并在构造、访问时复制，可保持哈希查找稳定 |
| `javaBitSetLab` | `javacore/collections/BitSetLesson` | 用位集合记录完成的课号。比较置位数量和最高位位置，并通过差集找出漏掉的课程 |
| `javaIdentityTraversalLab` | `javacore/collections/IdentityTraversalLesson` | 带环图的两个节点标题相同、对象不同。按对象身份标记访问可以走到同名节点后面的续篇 |
| `javaSpliteratorLab` | `javacore/collections/SpliteratorLesson` | 将数组分成前缀和后缀，用两种方式消费元素。长度未知的遍历器仍然可能有元素 |
| `javaStreamWindowLab` | `javacore/collections/StreamWindowLesson` | 对比滑动窗口和固定分组。每三节课的移动平均依次为 20、25、30 分钟，并观察短输入与空输入 |
| `javaStreamMapMultiLab` | `javacore/collections/StreamMapMultiLesson` | 将每个模块展开为零节或多节课，验证输出与 `flatMap` 一致，再汇总总时长 |
| `javaCollectorsLab` | `javacore/collections/StreamCollectorsLesson` | 比较分组计数与数量汇总，给重复 SKU 提供合并规则，观察组内过滤如何保留零计数类别 |
| `javaIntSummaryStatisticsLab` | `javacore/collections/IntSummaryStatisticsLesson` | 区分缺失分数和真实零分，合并样本数不同的批次，并观察空统计的边界值 |
| `javaOptionalLookupLab` | `javacore/collections/OptionalLookupLesson` | 依次查草稿、目录和归档，记录命中后跳过了哪些来源，并验证全量未命中时返回空结果 |
| `javaMapUpdatesLab` | `javacore/collections/MapUpdatesLesson` | 对照缺键与空值的默认读取，验证映射删除、增量合并与回调异常后的库存 |
| `javaArrayBinarySearchLab` | `javacore/collections/ArrayBinarySearchLesson` | 从负返回值恢复插入位置，检查区间边界，并用同一个比较器排序和查找对象数组 |
| `javaArrayRuntimeTypeLab` | `javacore/collections/ArrayRuntimeTypeLesson` | 观察数组的运行时组件类型，以及批量复制失败时目标数组的部分更新 |
| `javaStreamReductionLab` | `javacore/collections/StreamReductionLesson` | 用不可变累加结果比较顺序与并行归约。固定加 10 放在归约结束后，避免每个分区都加一次 |
| `javaCustomCollectorLab` | `javacore/collections/CustomCollectorLesson` | 用独立容器合并并行分区，按原顺序汇总标题和时长，并将可变累加结果转为快照 |
| `javaUtf8FileLab` | `javacore/io/Utf8FileLesson` | 正常读取两行 UTF-8 文本，改用 ASCII 读取会抛出解码异常，运行结束清理临时文件 |
| `javaFileLineStreamLab` | `javacore/io/FileLineStreamLesson` | 用 `findFirst` 找到首条匹配的行，观察终止操作和关闭的时机，并验证处理异常时也会关闭流 |
| `javaBufferedLineBoundaryLab` | `javacore/io/BufferedLineBoundaryLesson` | 用单字符缓冲区验证跨读取的 CRLF，并区分空行、末尾无换行的一行和文件结束 |
| `javaUtf8ChunkDecoderLab` | `javacore/io/Utf8ChunkDecoderLesson` | 保留首块末尾不完整的 UTF-8 字节，拼上末块恢复字符。若输入就此结束，解码器报告格式错误 |
| `javaPropertiesEncodingLab` | `javacore/io/PropertiesEncodingLesson` | 对比字节流、UTF-8 Reader 和 Unicode 转义，验证缺少本地键时如何查默认值 |
| `javaPropertiesDefaultsLab` | `javacore/io/PropertiesDefaultsLesson` | 比较默认值链、本地项和有效值快照，验证加载与保存保留占位符文本 |
| `javaByteBufferLab` | `javacore/io/ByteBufferLesson` | 写完先 `flip` 再读，`compact` 保留未读数据。比较字节序，并观察切片和只读视图共享底层字节 |
| `javaFileChannelLab` | `javacore/io/FileChannelLesson` | 将四字节长度头和 UTF-8 正文写入临时文件。循环读满，截断一字节时报告提前到达文件尾 |
| `javaStagedFileLab` | `javacore/io/StagedFileReplaceLesson` | 在同目录先暂存新内容，放弃草稿时旧文件仍可读。发布时观察原子移动或普通替换 |
| `javaFileMismatchLab` | `javacore/io/FileMismatchLesson` | 判断不同文件是否有相同内容，定位第一个不同的字节，验证较短文件是前缀时的偏移 |
| `javaPathOperationsLab` | `javacore/io/PathOperationsLesson` | 消去 `draft/..`，相对化得到 `java/notes.md`。路径组件比较可区分 `courses` 与同级的 `courses-archive` |
| `javaZipFileSystemLab` | `javacore/io/ZipFileSystemLesson` | 用 NIO 将两份讲义写入 ZIP。关闭后旧条目路径失效，重新打开归档后可以列出并读取条目 |
| `javaWatchServiceLab` | `javacore/io/WatchServiceLesson` | 在临时目录观察文件创建和删除，按相对路径定位条目，消费完一批事件后重置监听键 |
| `javaFileTreeVisitorLab` | `javacore/io/FileTreeVisitorLesson` | 观察同一目录的进入、文件访问和退出顺序。跳过草稿子目录后，其文件不进入访问结果 |
| `javaUnicodeLab` | `javacore/text/UnicodeTextLesson` | 比较代码单元、码点和 UTF-8 字节数，保留组合重音和表情，并观察区域设置对大小写转换的影响 |
| `javaBase64VariantsLab` | `javacore/text/Base64VariantsLesson` | 对照基础、URL 和 MIME 编码的字母表、填充和折行。基础解码器拒绝 URL 专用字母和 MIME 换行 |
| `javaUriResolutionLab` | `javacore/text/UriResolutionLesson` | 对比基址末尾有无斜杠的相对路径结果，验证根路径解析、百分号转义和字面加号 |
| `javaFormEncodingLab` | `javacore/text/FormEncodingLesson` | 同一个含中文和加号的课程名按表单值和 URI 路径编码，对照各自的解码结果 |
| `javaCollatorLab` | `javacore/text/CollatorLesson` | 比较英语与瑞典语的字母顺序，以及法语不同强度下的重音、大小写和排序键 |
| `javaRegexLab` | `javacore/text/RegexLesson` | 提取订单号、练习字面量转义，并观察搜索区域如何影响锚点、后向断言及匹配下标 |
| `javaGenericReflectionLab` | `javacore/reflect/GenericReflectionLesson` | 两种泛型实参的 ArrayList 具有相同运行时类，反射还能读到声明类型和生成的桥接方法 |
| `javaGenericTypeCaptureLab` | `javacore/reflect/GenericTypeCaptureLesson` | 从匿名子类和两级继承的签名中读取具体实参与类型变量 |
| `javaTypeUseAnnotationLab` | `javacore/reflect/TypeUseAnnotationLesson` | 区分字段声明、容器类型和泛型元素的注解，读取 `List<Integer>` 元素上的标签 |
| `javaRepeatableAnnotationLab` | `javacore/reflect/RepeatableAnnotationLesson` | 批量读取时展开注解容器，观察子类是否声明本地标签以及接口标签的查找范围 |
| `javaClassTypeCheckLab` | `javacore/reflect/ClassTypeCheckLesson` | 在实例化前校验动态加载的类，并对照 `isAssignableFrom` 的参数方向与 `Class.cast` 的对象检查 |
| `javaRuntimeVersionLab` | `javacore/jdk/RuntimeVersionLesson` | 解析 JDK 版本、预发行和构建标识，观察数字排序及忽略可选标识时的比较 |
| `javaMethodHandleLab` | `javacore/reflect/MethodHandleLesson` | 找到实例方法并绑定接收者，比较 `invokeExact` 的准确类型要求和 `invoke` 支持的适配 |
| `javaClassValueLab` | `javacore/reflect/ClassValueLesson` | 按 Class 缓存反射元数据，同类实例共用结果。移除一个类型的值仅让这个类型重新计算 |
| `javaStackWalkerLab` | `javacore/jvm/StackWalkerLesson` | 读取当前线程的调用类和前三层方法。帧流只能在 walk 回调中消费，调用信息可先收集后返回 |
| `javaFlightRecorderLab` | `javacore/jvm/FlightRecorderLesson` | 将自定义事件录到临时 .jfr 文件，读回课程名与索引条数。只标记时间的草稿没有被录入 |
| `javaChildProcessLab` | `javacore/jvm/ChildProcessLesson` | 用标准输入放行子进程，核对 PID、退出码，以及含空格和空字符串的参数 |
| `javaCleanerLab` | `javacore/jvm/CleanerLesson` | 显式关闭立即归还模拟槽位，重复关闭只清理一次。退出 try-with-resources 后槽位归零 |
| `javaReferenceQueueLab` | `javacore/jvm/ReferenceQueueLesson` | 显式清除弱引用后队列仍为空，显式入队后可以取回原引用对象 |
| `javaServiceLoaderLab` | `javacore/spi/ServiceLoaderLesson` | 从 `META-INF/services` 发现两种实现，再用 `Provider.get()` 只构造选中的实现 |
| `javaStructuredConcurrencyLab` | `concurrent/StructuredConcurrencyLesson` | 用 JDK 25 预览 API `fork/join` 合并子任务。一个子任务失败时，另一个任务收到中断 |
| `javaScopedValuePropagationLab` | `concurrent/ScopedValuePropagationLesson` | 结构化子任务继承绑定。普通线程池任务显式传值后可重新绑定，线程复用时不会残留 |
| `javaFutureCompositionLab` | `concurrent/FutureCompositionLesson` | 对照扁平化、聚合失败和异常恢复。验证回退到另一阶段时如何等待结果 |
| `javaFutureTimeoutLab` | `concurrent/FutureTimeoutLesson` | 对比限时 `get`、`orTimeout` 和副本上的 `completeOnTimeout`，验证共享阶段是否受影响 |
| `javaElapsedTimeBudgetLab` | `concurrent/ElapsedTimeBudgetLesson` | 给多步操作分配同一份超时预算，验证耗尽时归零和计时值跨 `long` 边界时的差值 |
| `javaCompletionServiceLab` | `concurrent/CompletionServiceLesson` | 按实际完成顺序取 Future，后提交的快任务可以先出队，异常任务也会进入完成队列 |
| `javaConcurrentCountersLab` | `concurrent/ConcurrentCountersLesson` | 两个工作线程用 `AtomicLong` 发出 1000 个唯一编号，用 `LongAdder` 汇总两类事件 |
| `javaLongAccumulatorLab` | `concurrent/LongAccumulatorLesson` | 汇总两个线程的负数最大值，对比单位元选错时的结果，并在工作结束后取值和重置 |
| `javaVarHandleArrayLab` | `concurrent/VarHandleArrayLesson` | 两个线程争用一个数组槽位，只有一个成功。对比 CAS 的布尔结果与比较交换返回的旧值 |
| `javaConcurrentMapLoadLab` | `concurrent/ConcurrentMapLoadLesson` | 对照分开读写和按键原子加载，验证返回空值或抛错后可重新加载 |
| `javaStampedLockConversionLab` | `concurrent/lock/StampedLockConversionLesson` | 另一名读者存在时升级返回 0，原读锁戳仍有效。升级或降级成功后改用新戳 |
| `javaFlowDemandLab` | `concurrent/FlowDemandLesson` | 每次 `request(1)` 获得一条记录。关闭发布器后，最后一条交付完才收到完成通知 |
| `javaExchangerLab` | `concurrent/ExchangerLesson` | 单方等待到期会超时，后续仍可配对。两个工作线程分别收到对方写入的批次 |
| `javaTransferQueueLab` | `concurrent/TransferQueueLesson` | 对比普通入队、只向等待者交付以及等待消费者取走后才返回的操作 |
| `javaPhaserTimeoutLab` | `concurrent/PhaserTimeoutLesson` | 阶段等待超时后保留已记录的到达，第二方随后到达时阶段仍会推进 |
| `javaInheritableThreadLocalLab` | `concurrent/InheritableThreadLocalLesson` | 子线程继承构造时的值，线程池复用时保留旧值。线程构建器可以禁用继承 |
| `javaFutureCancellationLab` | `concurrent/FutureCancellationLesson` | 启动前取消的任务体不会执行。运行中 `cancel(false)` 后，任务体可正常退出，Future 仍显示已取消 |
| `javaInterruptStatusLab` | `concurrent/InterruptStatusLesson` | 观察两种中断状态读取方法，以及可中断等待抛异常时如何恢复标志 |
| `javaDelayQueueLab` | `concurrent/DelayQueueLesson` | `peek` 能查看未到期队首，`poll` 和 `drainTo` 只会取出到期项 |

### Spring

| Gradle 任务 | Java 入口 | 运行时观察 |
| --- | --- | --- |
| `springContextLab` | `spring/ioc/SpringContextLesson` | 观察依赖注入、同步事件与 Bean 生命周期，验证销毁失败后容器继续清理依赖 |
| `springScopeLab` | `spring/ioc/SpringBeanScopeLesson` | 直接注入的 prototype 随单例长期复用，`ObjectProvider.getObject()` 每次取新实例。显式销毁才会触发该实例的销毁回调 |
| `springLookupMethodLab` | `spring/ioc/SpringLookupMethodLesson` | 容器创建的子类每次通过 `@Lookup` 取得新的原型实例。由 `@Bean` 工厂方法构造的实例仍执行原始方法体 |
| `springAnnotationSearchLab` | `spring/ioc/SpringAnnotationSearchLesson` | 用三种策略分别查找目标类、可继承的父类标签、整个类型层次，并识别接口元注解的来源 |
| `springBeanCandidateLab` | `spring/ioc/SpringBeanCandidateLesson` | 普通依赖注入选择默认候选。限定名能选非默认候选，禁用自动注入的 Bean 仍可按名称读取 |
| `springOrderedCandidatesLab` | `spring/ioc/SpringOrderedCandidatesLesson` | 验证 `@Order` 同优先级的候选都保留，观察 `@Primary` 如何选择单个 Bean |
| `springLazyBeanLab` | `spring/ioc/SpringLazyBeanLesson` | 直接构造依赖会迫使延迟 Bean 在启动时创建。使用 `ObjectProvider` 则可推迟到首次使用 |
| `springFallbackBeanLab` | `spring/ioc/SpringFallbackBeanLesson` | 唯一普通候选优先于备用 Bean，限定名和集合注入仍包含备用 Bean。两个备用候选都存在时，`getIfUnique()` 返回 null |
| `springGenericInjectionLab` | `spring/ioc/SpringGenericInjectionLesson` | 按工厂方法签名和实现类继承签名匹配 Bean，用 `ResolvableType` 解析基类字段 |
| `springFactoryBeanLab` | `spring/ioc/SpringFactoryBeanLesson` | 普通名称拿到产品，`&` 前缀拿到工厂。工厂本身是单例，产品可以共享，也可以每次新建 |
| `springCircularDependencyLab` | `spring/ioc/SpringCircularDependencyLesson` | 互相构造注入时容器启动失败。改成单向组合后，容器和展示服务均可运行 |
| `springHierarchyLab` | `spring/context/SpringContextHierarchyLesson` | 对照同名 Bean 的名称查找、按类型枚举和按类型单值查找。观察事件向父容器传播 |
| `springEventErrorLab` | `spring/context/SpringEventErrorLesson` | 默认同步监听异常会传给发布者并中止广播。配置记录后正常返回的错误处理器，后续监听器仍执行 |
| `springEventExecutorLab` | `spring/context/SpringEventExecutorLesson` | 为事件广播配置执行器，对照同步监听器读取绑定值和异步监听器读取事件数据 |
| `springGenericEventLab` | `spring/context/SpringGenericEventLesson` | 通过 `ResolvableTypeProvider` 补充泛型实参，课程和报名事件只进入各自的监听器 |
| `springConditionalEventLab` | `spring/context/SpringConditionalEventLesson` | 通用监听器记录每次变更。索引监听器按 SpEL 条件挑选已发布的 Java 课程，并返回后续事件 |
| `springMessageSourceLab` | `spring/context/SpringMessageSourceLesson` | 读取 UTF-8 资源并替换占位符，验证基础文件、显式默认语言和缺键三种回退场景 |
| `springResourceLab` | `spring/context/SpringResourceLesson` | 外层 JAR 是文件，条目通过 `jar:` URL 访问。对条目调用 `getFile()` 会失败，通过流仍能读取 UTF-8 |
| `springResourcePatternLab` | `spring/context/SpringResourcePatternLesson` | 比较首个匹配、精确枚举和通配扫描，验证 JAR 缺少目录条目时的结果 |
| `springBindingLab` | `spring/config/SpringConfigurationBindingLesson` | `750ms` 覆盖 `2s` 并转成 `Duration`，高优先级错误值触发绑定异常 |
| `springPropertyOriginLab` | `spring/config/SpringPropertyOriginLesson` | 追踪成功和失败时的属性来源，区分占位符声明和引用值的文件行号 |
| `springCollectionBindingLab` | `spring/config/SpringCollectionBindingLesson` | 验证列表整体覆盖、缺少索引时的失败、Map 合并与特殊键保留 |
| `springConditionalConverterLab` | `spring/validation/SpringConditionalConverterLesson` | 同类型字段中，仅有注解的字段启用转换器。`java-25` 转成结构化课程编号，`JAVA-XX` 产生类型错误 |
| `springCollectionConversionLab` | `spring/validation/SpringCollectionConversionLesson` | 对照 `List.class` 和携带元素类型的 `TypeDescriptor`，观察逐项转换以及具体元素转换失败 |
| `springValuePlaceholderLab` | `spring/config/SpringValuePlaceholderLesson` | 用 `@Value` 注入默认值与表达式结果。宽松解析保留未解析的占位符，严格解析会在启动时失败 |
| `springBootPropertiesLab` | `spring/config/SpringBootPropertiesLesson` | 注册构造器绑定的配置 Bean，观察默认值和局部覆盖。无效的嵌套重试次数导致启动失败 |
| `springBootArgumentsLab` | `spring/config/SpringBootArgumentsLesson` | 对照两个 Runner 接收到的参数和命令行配置覆盖，验证关闭属性源后的表现 |
| `springDynamicPropertyLab` | `spring/config/SpringDynamicPropertyLesson` | 用 TestContext 验证动态属性按需读取、覆盖静态测试属性，并在后续解析时反映新的供应值 |
| `springExpressionLab` | `spring/config/SpringExpressionLesson` | 用 SpEL 读取属性、筛选和投影，并对照空引用、空列表及越界索引 |
| `springConditionalLab` | `spring/config/SpringConditionalBeanLesson` | 缺失或 false 都不注册 Bean。布尔开关拼成 `treu` 时，未指定 `havingValue` 的条件照样匹配 |
| `springProfileLab` | `spring/config/SpringProfileLesson` | `dev & !readonly` 只在开发且非只读时匹配。只激活无关的 `metrics` 也会使 `default` 停用 |
| `springAutoConfigurationLab` | `spring/config/SpringAutoConfigurationLesson` | 用真实审计 Starter 验证属性开关、用户 Bean 让默认实现退让，以及缺少可选类时的行为 |
| `springBeanMethodsLab` | `spring/config/SpringBeanMethodsLesson` | 对照配置类开关。关闭方法代理后，直接调用 `@Bean` 方法会创建另一个对象，用方法参数注入仍得到容器单例 |
| `springPostProcessorLab` | `spring/lifecycle/SpringPostProcessorLesson` | 先修改 Bean 定义，然后构造对象、注入属性，并依次观察初始化前后的回调 |
| `springBeanRegistryLab` | `spring/lifecycle/SpringBeanRegistryLesson` | 先动态注册目录 Bean，再由工厂处理器修改构造参数，最后实例化并注入单例 |
| `springSmartLifecycleLab` | `spring/lifecycle/SpringSmartLifecycleLesson` | 按 phase 由小到大启动，关闭顺序相反。显式依赖优先于 phase，非自动组件可手动启动 |
| `springStartupTimelineLab` | `spring/lifecycle/SpringStartupTimelineLesson` | 比对 Bean 实例化和自定义启动步骤的父子 ID，观察快照与取出后清空缓冲的区别 |
| `springSmartSingletonLab` | `spring/lifecycle/SpringSmartSingletonLesson` | 常规单例全部初始化后执行容器启动回调。稍后创建的延迟单例只执行自身的初始化 |
| `springProxyLab` | `spring/aop/SpringProxyLesson` | 比较接口代理、类代理与自调用，验证引介可以为共享目标的两个代理分别增加接口状态 |
| `springAdviceOrderLab` | `spring/aop/SpringAdviceOrderLesson` | `@Order` 数字小的切面先进入、后退出。目标抛错时，内外两层仍按逆序执行清理 |
| `auditLogLab` | `spring/auditlog/AuditLogLearningDemo` | 对照项目的审计注解和代理行为，再进入[数据库与事务实验](database-transaction-labs.md) |
| `springCacheLab` | `spring/cache/SpringCacheLesson` | 对比缓存命中、键失效和 `@CachePut` 刷新，并观察方法抛异常时两种失效时机的差别 |
| `springCacheExpiryLab` | `spring/cache/SpringCacheExpiryLesson` | 用可控时钟验证读取会延长按访问计时的缓存有效期，按写入计时的缓存仍会在原时刻过期 |
| `springSynchronizedCacheLab` | `spring/cache/SpringSynchronizedCacheLesson` | 同键请求共享成功的同步加载。首次失败时，等待的请求重新加载 |
| `springTransactionAwareCacheLab` | `spring/cache/SpringTransactionAwareCacheLesson` | 对照提交后才执行的缓存写入、清除与立即生效的操作 |
| `springAsyncLab` | `spring/async/SpringAsyncLesson` | 对比代理调用、自调用和异步异常。线程池饱和时分别验证提交拒绝与提交线程执行 |
| `springAsyncCancellationLab` | `spring/async/SpringAsyncCancellationLesson` | 同样调用 `cancel(true)`，观察代理返回的 `Future` 和 `CompletableFuture` 是否中断工作线程 |
| `springTaskDecoratorLab` | `spring/async/SpringTaskDecoratorLesson` | 提交时捕获请求上下文，任务结束或失败时恢复工作线程原值 |
| `springCronLab` | `spring/async/SpringCronLesson` | 计算工作日计划和夏令时切换的触发时刻，比较慢任务后的跳过与补跑策略 |
| `springTaskSchedulerLab` | `spring/async/SpringTaskSchedulerLesson` | 到期任务由调度线程执行，另一个未到期任务取消后从队列中移除 |
| `springRetryLab` | `spring/resilience/SpringRetryLesson` | 对照每次失败的重试事件、耗尽时的异常，以及对包装异常原因的匹配 |
| `springRetryIdempotencyLab` | `spring/resilience/SpringRetryIdempotencyLesson` | 写入成功但回复丢失时，直接重试会产生重复记录。幂等键让重试复用旧回执，并拒绝同键的不同内容 |
| `springJdbcQueryLab` | `spring/jdbc/SpringJdbcQueryLesson` | 使用 RowMapper 映射结果，比较单行和批量查询。重复主键转换为 Spring 的 `DuplicateKeyException` |
| `springJdbcAggregateLab` | `spring/jdbc/SpringJdbcAggregateLesson` | 从一对多的三行结果组装两个订单。LEFT JOIN 中没有明细的订单保留空列表 |
| `springJdbcClientLab` | `spring/jdbc/SpringJdbcClientLesson` | 用命名参数插入课程并取得生成的 ID。按键查询返回 record 或空 Optional，多行则报错 |
| `springJdbcStreamLab` | `spring/jdbc/SpringJdbcStreamLesson` | 观察 `findFirst` 后流仍占用连接，验证事务内关闭流、提交和映射失败回滚的连接状态 |
| `springJdbcNullMappingLab` | `spring/jdbc/SpringJdbcNullMappingLesson` | 比较 SQL `NULL` 和零在 JDBC 读取、自动映射与聚合中的结果 |
| `springJdbcConcurrentInsertLab` | `spring/jdbc/SpringJdbcConcurrentInsertLesson` | 两个线程先查不到回执，再竞争同一唯一键，双方取得同一个持久化回执 |
| `springJdbcBatchLab` | `spring/jdbc/SpringJdbcBatchLesson` | 用更新计数定位批次中的失败项，对照事务回滚与自动提交的落库结果 |
| `springTransactionEventLab` | `spring/transaction/SpringTransactionEventLesson` | H2 只保留已提交的订单。监听器按提交或回滚触发，事务外发布需要显式启用 fallback |
| `springAfterCommitWriteLab` | `spring/transaction/SpringAfterCommitWriteLesson` | 提交后开启新事务写审计，对照事件监听器和直接注册回调的异常传播 |
| `springSavepointCallbacksLab` | `spring/transaction/SpringSavepointCallbacksLesson` | 观察 NESTED 回滚到保存点时的回调。外层仍可提交，整笔回滚时不会执行提交回调 |
| `springTransactionThreadLab` | `spring/transaction/SpringTransactionThreadLesson` | 对照两个线程对未提交草稿的可见性。调用线程回滚后，工作线程自动提交的记录仍在 |
| `springTransactionTimeoutLab` | `spring/transaction/SpringTransactionTimeoutLesson` | 等到事务截止时间后再执行 SQL，观察超时如何回滚先前的写入，并验证下一笔事务能提交 |
| `springTransactionFutureLab` | `spring/transaction/SpringTransactionFutureLesson` | 用同一个事务方法比较 `CompletableFuture` 返回时已失败和返回后才失败的数据库结果 |
| `springRetryTransactionLab` | `spring/transaction/SpringRetryTransactionLesson` | 让重试 Bean 调用事务 Bean。第一次写入后抛异常，第二次从空表开始并只提交一行 |
| `springMvcRequestLab` | `spring/mvc/SpringMvcRequestLesson` | 合法请求发布事件。校验失败和 JSON 解析失败各有不同的 400 异常，错误的 Content-Type 返回 415。用 Advice 输出带字段名的 `ProblemDetail` |
| `springMultipartRequestLab` | `spring/mvc/SpringMultipartRequestLesson` | 同一 multipart 请求分别绑定 JSON 元数据和文件。缺少文件返回 400，部件类型错误返回 415 |
| `springResponseBodyAdviceLab` | `spring/mvc/SpringResponseBodyAdviceLesson` | 在 Jackson 写出之前为标注的 JSON 加上 `data` 层，其他 JSON 和纯文本保持原结构 |
| `springMvcNegotiationLab` | `spring/mvc/SpringMvcNegotiationLesson` | 比较 `Accept` 的权重和通配类型，区分 POST 的 400、406 和 415 |
| `springLocaleNegotiationLab` | `spring/mvc/SpringLocaleNegotiationLesson` | 按 `Accept-Language` 权重选择语言，逐一验证地区匹配、通用语言和默认语言 |
| `springMvcFormatterLab` | `spring/mvc/SpringMvcFormatterLesson` | 按请求语言解析日期和默认值，区分参数缺省、空值和日期格式错误 |
| `springMvcApiVersionLab` | `spring/mvc/SpringMvcApiVersionLesson` | 用请求头选择 MVC 处理方法，验证默认版本、基线、固定版本和不支持的版本 |
| `springFlashAttributesLab` | `spring/mvc/SpringFlashAttributesLesson` | POST 返回 303，编号进入重定向 URL。提示只在同会话中首次匹配的 GET 上出现 |
| `springPathPatternLab` | `spring/mvc/SpringPathPatternLesson` | 固定路径优先于单段变量，单段变量优先于剩余路径捕获。剩余路径可以跨多段或为空 |
| `springMatrixVariableLab` | `spring/mvc/SpringMatrixVariableLesson` | 按路径段分别绑定同名版本参数，并区分查询参数、重复值和缺少必需参数 |
| `springArgumentResolverLab` | `spring/mvc/SpringArgumentResolverLesson` | 用请求头构造强类型版次参数，普通查询参数照常绑定。请求头缺失或格式非法时返回 400 |
| `springMvcRequestChainLab` | `spring/mvc/SpringMvcRequestChainLesson` | 观察 Filter、两个拦截器和 Controller 的顺序。后一个拦截器短路时，前一个仍执行完成回调 |
| `springExceptionResolutionLab` | `spring/mvc/SpringExceptionResolutionLesson` | 同一 Advice 内外层异常优先，返回 500。新增高优先级 Advice 后，它先匹配第二层原因并返回 404 |
| `springRequestScopeLab` | `spring/mvc/SpringRequestScopeLesson` | 两个请求复用同一控制器，各自创建并销毁请求对象。请求外调用作用域代理会失败 |
| `springInitBinderLab` | `spring/mvc/SpringInitBinderLesson` | 仅绑定指定的表单字段，按 `dd/MM/uuuu` 严格解析日期。2028 年的闰日通过，2027 年的同一天返回 400 |
| `springMvcConstructorBindingLab` | `spring/mvc/SpringMvcConstructorBindingLesson` | 用 `@BindParam` 绑定表单字段，用索引构造列表。类型转换和 Bean Validation 错误分别由 `BindingResult` 返回 |
| `springMvcDecimalValidationLab` | `spring/mvc/SpringMvcDecimalValidationLesson` | 金额表单分别报告类型错误、精度超限、低于最小值和缺失。合法金额精确转成分 |
| `springAliasForLab` | `spring/mvc/SpringAliasForLesson` | 验证别名的默认值与显式值如何覆盖元注解路径，以及别名冲突 |
| `springDeferredResultLab` | `spring/mvc/SpringDeferredResultLesson` | 初次请求进入异步状态，后台线程完成结果后再分派。成功返回 200，后台异常由 Advice 转成 503 |
| `springStreamingResponseLab` | `spring/mvc/SpringStreamingResponseLesson` | 检查后台线程刷新第一段正文，再放行第二段并完成异步分派 |
| `springConditionalGetLab` | `spring/mvc/SpringConditionalGetLesson` | ETag 匹配时返回无正文的 304，版本改变后携旧 ETag 请求会得到 200 和新版正文 |
| `springHttpRangeLab` | `spring/mvc/SpringHttpRangeLesson` | 完整资源返回 200，指定范围和后缀范围返回 206，超界请求返回 416 和资源总长度 |
| `springHttpMethodsLab` | `spring/mvc/SpringHttpMethodsLesson` | 在本地 Tomcat 验证 HEAD 复用 GET 元数据但无正文，OPTIONS 返回 `Allow`，未映射的 DELETE 返回 405 |
| `springJacksonJsonLab` | `spring/http/JacksonJsonLesson` | 使用 `TypeReference` 把数组转为有类型的集合。区分 JSON 缺字段和显式 null，比较未知字段的兼容与严格模式 |
| `springRestClientLab` | `spring/http/SpringRestClientLesson` | 用 URI 模板编码查询词、读取 JSON。404 可保留 HTTP 异常或转成领域异常，声明式接口可复用同一客户端 |
| `springRestClientGenericBodyLab` | `spring/http/SpringRestClientGenericBodyLesson` | 对照只传响应外层类与保留嵌套泛型时的映射结果，并验证非法数字字段 |
| `springRestClientLineStreamLab` | `spring/http/SpringRestClientLineStreamLesson` | 在 `exchange` 回调内逐行解析分段 JSON，区分已交付记录和截断行的错误 |
| `springResourceStreamLab` | `spring/http/SpringResourceStreamLesson` | 比较一次性流与字节数组资源的可读次数，观察 HTTP 转换器是否设置 `Content-Length` |
| `springUriTemplateEncodingLab` | `spring/http/SpringUriTemplateEncodingLesson` | 对照模板展开与编码顺序对斜杠和加号的影响。从已编码的 URI 更新页码时保留原转义 |
| `springDataBindingLab` | `spring/validation/SpringDataBindingLesson` | 表单状态字段被抑制。日期转型失败为 `typeMismatch`，空白姓名校验失败为 `NotBlank` |
| `springValidationMessageCodesLab` | `spring/validation/SpringValidationMessageCodesLesson` | 生成字段专用、类型通用和普通错误码，按当前语言及错误码顺序选择消息 |
| `springDataBinderGrowthLab` | `spring/validation/SpringDataBinderGrowthLesson` | 自动增长上限为 2 时可创建索引 1，拒绝创建索引 2。已有索引仍可更新 |
| `springMethodValidationLab` | `spring/validation/SpringMethodValidationLesson` | 草稿可以暂缺作者，发布要求标题和作者都存在。服务方法由代理校验，直接 new 得到的对象不执行校验 |
| `springCrossFieldValidationLab` | `spring/validation/SpringCrossFieldValidationLesson` | 类级约束比较开始和结束日期，将日期倒序错误关联到结束字段。缺值由 `@NotNull` 报告 |
| `springValidationSequenceLab` | `spring/validation/SpringValidationSequenceLesson` | 对比并列校验组和 `@GroupSequence`。必填检查失败时跳过容量检查 |

```powershell
.\gradlew.bat :kuma-project:kuma-project-lab:springContextLab
.\gradlew.bat :kuma-project:kuma-project-lab:javaSpringLabs
```

`javaSpringLabs` 批量运行两张进阶表中的实验，每课仍在独立 JVM 中执行。全部可以在本机运行，Spring JDBC 和事务课使用临时 H2 数据库。

以纽约 2026 年的夏令时切换为例，`javaTimeLab` 把春季不存在的 02:30 交给 `atZone` 时得到 03:30，交给 `ofStrict` 时得到异常。`springCronLab` 的每日 02:30 表达式跳过切换当天。秋季回拨时，每日 01:30 表达式依次匹配 05:30 UTC 和 06:30 UTC。[JDK ZonedDateTime 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/ZonedDateTime.html) [Spring CronExpression 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/scheduling/support/CronExpression.html)

`springContextLab` 关闭容器时先销毁 `client`，再销毁它依赖的 `storage`。`client` 的 `DisposableBean.destroy()` 故意抛出异常，Spring 记录该异常后继续销毁 `storage`，容器关闭正常返回。[Spring DisposableBean 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/beans/factory/DisposableBean.html)

`springHierarchyLab` 在父子容器分别声明名为 `setting` 的 `Setting` 和 `String`。指定名称及 `Setting.class` 时，子容器命中本地定义并报告类型不匹配。`BeanFactoryUtils` 枚举祖先的 `Setting` 时，子定义仍按名称遮蔽父定义。只调用 `getBean(Setting.class)` 时，子容器没有本地候选，返回父容器的实例。[BeanFactory 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/beans/factory/BeanFactory.html) [BeanFactoryUtils 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/beans/factory/BeanFactoryUtils.html)

`springProxyLab` 用 `DefaultIntroductionAdvisor` 将 `SessionLabel` 加到代理上。`DelegatingIntroductionInterceptor` 把标签方法交给各自的委托对象，`Greeting` 方法仍由共享目标处理。修改一个代理的标签，另一个代理仍保留初始值。[Spring AOP 引介文档](https://docs.spring.io/spring-framework/reference/core/aop-api/advice.html#advice-introduction)

`javaStructuredConcurrencyLab` 和 `javaScopedValuePropagationLab` 由 Gradle 在编译和运行时启用预览功能。直接用 `java` 运行这两项实验时需加 `--enable-preview`。

`javaScopedValuePropagationLab` 在绑定内部打开结构化任务作用域，子任务可以读取父调用的请求编号。普通线程池任务需要在提交前取得编号，再在任务入口绑定。使用同一个工作线程执行下一项任务时，可以验证上一项任务的绑定已经结束。[JDK ScopedValue 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/ScopedValue.html)

`springEventExecutorLab` 为事件广播配置执行器。将 `supportsAsyncExecution()` 设为 `false` 的监听器仍在发布线程执行，可读取发布时的绑定。异步监听器在工作线程执行，通过事件字段取得同一个请求编号。[Spring 事件广播文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/context/event/SimpleApplicationEventMulticaster.html)

`javaPathOperationsLab` 只操作路径值。尤其注意 `resolve` 遇到绝对路径会直接采用它，而 `normalize` 只处理路径组件，解析真实路径时还要考虑符号链接。[JDK Path 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/nio/file/Path.html)

`springGenericEventLab` 中的两次发布共享同一个运行时事件类。事件通过 `ResolvableTypeProvider` 将负载类型提供给 Spring，监听器才能按泛型签名匹配。[Spring 泛型事件文档](https://docs.spring.io/spring-framework/reference/core/beans/context-introduction.html#context-functionality-events-generics)

`javaStreamWindowLab` 中的 `gather` 是中间操作，可以把每个窗口交给后续的 `map`。如果平均值必须基于完整窗口，计算前还需要检查窗口长度，因为短输入也会产生窗口。[JDK Gatherers 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/stream/Gatherers.html)

`javaCustomCollectorLab` 通过供应器为每个分区创建独立的累加容器。合并器把后续分区的标题接在前一分区之后，完成器复制标题列表，之前生成的结果不会受累加容器修改影响。[JDK Collector 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/stream/Collector.html)

`javaListIteratorEditingLab` 的游标位于两个元素之间。`add()` 在游标位置插入，`set()` 和 `remove()` 则针对上次由 `next()` 或 `previous()` 返回的元素。直接修改列表结构后，实验用旧迭代器重现 `ArrayList` 的失效检测。[JDK ListIterator 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/ListIterator.html)

`springValidationMessageCodesLab` 使用 `BindingResult.rejectValue()` 生成同一字段错误的多级错误码。消息源优先尝试对象和字段都匹配的模板，再用字段、字段类型或通用码匹配。配置中没有对应语言的消息时，实验返回错误定义里的默认文本。[Spring DefaultMessageCodesResolver 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/validation/DefaultMessageCodesResolver.html)

`javaUnicodeLab` 用土耳其语规则把 `TITLE` 转成 `tıtle`，用 `Locale.ROOT` 则得到 `title`。德语 `straße` 可以转换成更长的 `STRASSE`，`equalsIgnoreCase()` 不会执行这种字符扩展。[JDK String 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/String.html#toLowerCase(java.util.Locale))

`springMessageSourceLab` 用同一份资源验证两类回退。中文资源缺少单个键时继续查基础文件。没有日文资源时，配置了中文默认语言的消息源会返回中文文案。两个配置都关闭了 JVM 默认语言回退。[Spring 消息源默认语言文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/context/support/AbstractResourceBasedMessageSource.html#setDefaultLocale(java.util.Locale))

`springExceptionResolutionLab` 将同一个包装异常交给两套 MockMvc 配置。同一个 Advice 内，外层异常匹配优先。存在多个 Advice 时，Spring 会先按顺序检查优先级高的 Advice，该 Advice 可以用内层原因匹配。[Spring MVC 异常匹配文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-exceptionhandler.html)

`javaFlightRecorderLab` 用 `begin`、`end` 标记时间，再调用 `commit` 提交事件。程序停止录制后导出文件，用 `RecordingFile` 按事件名读取字段。[JDK Recording 文档](https://docs.oracle.com/en/java/javase/25/docs/api/jdk.jfr/jdk/jfr/Recording.html)

`springStartupTimelineLab` 在本地注解容器刷新前安装 Spring Boot 的缓冲记录器。父步骤 ID 将自定义的索引步骤关联到 Bean 实例化，快照可以反复读取，取出时间线会移除已记录的数据。[Spring Boot 启动记录器文档](https://docs.spring.io/spring-boot/api/java/org/springframework/boot/context/metrics/buffering/BufferingApplicationStartup.html)

`javaCleanerLab` 由 `close()` 主动调用 `Cleanable.clean()`，所以实验无需等待垃圾回收。清理动作只持有释放槽位所需的计数器，避免捕获被清理的对象。[JDK Cleaner 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/ref/Cleaner.html)

`springRequestScopeLab` 让单例持有作用域代理。请求一返回 `1:1,1:2`，请求二返回 `2:1,2:2`，每次响应完成后都执行该请求对象的 `@PreDestroy`。[Spring Bean 作用域文档](https://docs.spring.io/spring-framework/reference/core/beans/factory-scopes.html)

`javaZipFileSystemLab` 使用两种路径。外层 `lessons.zip` 属于主机文件系统，`/lessons/java.txt` 属于打开后的 ZIP 文件系统。旧条目路径在关闭后会抛出 `ClosedFileSystemException`，重新打开时需重新取得条目路径。[JDK ZIP 文件系统文档](https://docs.oracle.com/en/java/javase/25/docs/api/jdk.zipfs/module-summary.html)

`springFallbackBeanLab` 用三个容器分别观察只有一个备用 Bean、一个普通 Bean 加一个备用 Bean、两个备用 Bean 三种场景。同一容器中的单值选择、限定名和集合注入可以得到不同结果。[Spring Primary 与 Fallback 文档](https://docs.spring.io/spring-framework/reference/core/beans/annotation-config/autowired-primary.html)

`springGenericInjectionLab` 的标题 Reader 从工厂方法取得泛型签名，页数 Reader 从实现类的继承签名取得泛型。单独查看基类字段 `value` 时只能读到 `T`，`ResolvableType.forField(field, PageReader.class)` 可在子类上下文中将它解析为 `Integer`。[Spring ResolvableType 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/core/ResolvableType.html)

`javaWatchServiceLab` 每次消费后用 `reset()` 让监听键能再次入队。收到 `OVERFLOW` 表示可能丢失了事件，依赖完整目录状态的应用应重新扫描。[JDK WatchService 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/nio/file/WatchService.html)

`springInitBinderLab` 将自定义编辑器限定到 `enrollment` 表单的日期字段。编辑器用 `IllegalArgumentException` 表达日期转换失败，Spring 将其记录为 `typeMismatch`。控制器从紧跟模型属性参数的 `BindingResult` 读取错误并返回 400。[Spring MVC InitBinder 文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-initbinder.html)

`springMvcConstructorBindingLab` 用 `@BindParam("page-size")` 给 record 构造参数指定表单字段名。请求先发 `topics[1]` 再发 `topics[0]`，列表仍按索引构造。页大小无法转换时，`typeMismatch` 指向请求字段，`NotNull` 指向未赋值的 record 组件。值可转换但小于下限时，仅报告组件的 `Min` 错误。[Spring MVC ModelAttribute 文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/modelattrib-method-args.html)

`springMvcDecimalValidationLab` 用 `@Digits(fraction = 2)` 限制输入的小数位数。即使 `12.340` 可以精确表示为整数分，它作为表单输入仍有三位小数，会触发 `Digits`。通过校验的 `12.34` 则转换成 `1234` 分。[Jakarta Digits 文档](https://jakarta.ee/specifications/bean-validation/3.1/apidocs/jakarta/validation/constraints/digits)

`javaVarHandleArrayLab` 用数组和下标确定操作位置。`compareAndSet` 报告是否更新，`compareAndExchange` 返回当时的值，该值等于预期值时表明更新成功。[JDK VarHandle 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/invoke/VarHandle.html)

`javaConcurrentMapLoadLab` 用门闩让两个调用都确认缺少索引再开始写入。分开调用 `get()` 和 `put()` 会产生两份索引。`computeIfAbsent()` 将加载与放入合成一次按键操作，两个调用共享成功写入的对象。[JDK ConcurrentHashMap 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/ConcurrentHashMap.html#computeIfAbsent(K,java.util.function.Function))

加载返回 `null` 或抛出异常时，键仍然缺失。实验验证异常会传回调用方，源恢复后的调用可以建立映射。

`springAliasForLab` 中的 `value` 和 `route` 都覆盖 `@RequestMapping.path`，因此成为隐式别名。原生反射仍读取声明值，用 `MergedAnnotations` 才能看到合并后的属性。[Spring AliasFor 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/core/annotation/AliasFor.html)

只写 `@LessonGet` 时，别名的空数组默认值覆盖元注解路径，MVC 将方法注册在根路径。显式设置 `route` 会注册 `/lesson/composed`，`withNonMergedAttributes()` 仍能读取元注解的原路径。要提供非空默认路径，可以像 `@DefaultLessonGet` 一样把路径声明为别名的默认值。[Spring MergedAnnotation 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/core/annotation/MergedAnnotation.html#withNonMergedAttributes())

`javaRepeatableAnnotationLab` 给同一个类声明两个 `@Topic`，再用 `getDeclaredAnnotationsByType` 展开编译器生成的容器。使用 `getAnnotationsByType` 时，带 `@Inherited` 的注解会沿父类查找，直到找到有声明的类。[JDK AnnotatedElement 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/reflect/AnnotatedElement.html)

`springAnnotationSearchLab` 对同一个目标类依次使用 `DIRECT`、`INHERITED_ANNOTATIONS` 和 `TYPE_HIERARCHY`。第三种策略也搜索接口。结果的元注解距离表示经过了几层注解，例如接口直接声明 `@AdvancedTrack`，由它查找到的 `@Track` 距离为 1。[Spring SearchStrategy 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/core/annotation/MergedAnnotations.SearchStrategy.html)

`javaClassTypeCheckLab` 用 `asSubclass` 把按名称加载的 `Class<?>` 收窄为 `Class<? extends Renderer>`。要判断一个值可否赋给某类型，`isAssignableFrom` 的接收者是目标类型。已有对象则可通过目标类的 `cast` 做运行时检查。[JDK Class 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Class.html)

`javaGenericTypeCaptureLab` 通过匿名类的父类型签名读出 `Map<String, List<Integer>>`。若匿名类声明的类型参数是泛型方法里的 `T`，反射读到的仍是 `TypeVariable`，即使调用时传入了字符串。[JDK ParameterizedType 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/reflect/ParameterizedType.html)

两级继承中，`getGenericSuperclass()` 每次读取一层。`IntegerListToken` 的父类签名是 `ListToken<Integer>`，`ListToken<E>` 的父类签名是 `TypeToken<List<E>>`。[JDK Class 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Class.html#getGenericSuperclass())

`javaRegexLab` 把搜索限制在括号内的订单号。区域锚点决定 `^` 和 `$` 是否匹配区域边界，透明边界决定后向断言能否看到区域外的左括号。`find(int)` 会重置区域，相同的匹配器因此可以找到括号外的订单号。[JDK Matcher 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/regex/Matcher.html)

`springExpressionLab` 用 `?.^` 从可能为 `null` 的列表取第一项达标课程。空引用和没有匹配都可以使用默认文案。安全索引 `?.[0]` 能处理 `null`，有列表但不存在第 0 项时仍会报错。[Spring SpEL 安全导航文档](https://docs.spring.io/spring-framework/reference/core/expressions/language-ref/operator-safe-navigation.html)

`javaRuntimeVersionLab` 用 JDK 自己的版本结构比较更新号。数字比较将 `25.0.10` 排在 `25.0.2` 之后，`compareToIgnoreOptional()` 则可以忽略同一构建上附加的 `LTS` 标识。[JDK Runtime.Version 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Runtime.Version.html)

`springBeanCandidateLab` 将同类型的三个 Bean 分别用于普通注入、限定注入和直接查找。`defaultCandidate = false` 允许匹配限定名，`autowireCandidate = false` 排除自动注入。直接按名称取 Bean 仍能获取第三个实例。[Spring Bean 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/context/annotation/Bean.html)

`javaComparatorLab` 用同一个分数比较器排序列表和构造 `TreeSet`。列表保留两条同分记录及其原始相对顺序。集合只保留一条 90 分记录，传入一个从未插入的同分对象也能匹配并删除它。[JDK List 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/List.html#sort(java.util.Comparator)) [JDK TreeSet 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/TreeSet.html)

`springOrderedCandidatesLab` 中，列表注入和 `orderedStream()` 都按工厂方法的 `@Order` 排列，并保留同为 `@Order(20)` 的两条规则。实验验证两者都位于 `10` 与 `100` 之间。单值注入由 `@Primary` 选中通用规则，它仍位于有序列表末尾。[Spring ObjectProvider 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/beans/factory/ObjectProvider.html#orderedStream()) [Spring OrderComparator 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/core/OrderComparator.html)

`javaFlowDemandLab` 用直接执行器固定回调时机，每一阶段都能立即观察。发布器关闭表示后续不能再提交，之前已进入缓冲的项目仍按订阅需求交付。[JDK SubmissionPublisher 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/SubmissionPublisher.html)

`springDeferredResultLab` 在 MockMvc 中先验证请求进入异步状态，再由后台线程补上结果，最后调用 `asyncDispatch` 检查最终响应。再次设置结果会返回 `false`，已接受的结果仍用于生成响应。[Spring MockMvc 异步请求文档](https://docs.spring.io/spring-framework/reference/testing/mockmvc/hamcrest/async-requests.html)

`javaInheritableThreadLocalLab` 在构造子线程后、启动前修改父线程的值，从而验证继承发生在构造时。单线程池的工作线程只在首次创建时继承，后续任务沿用当时的值。[JDK InheritableThreadLocal 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/InheritableThreadLocal.html)

`springSmartSingletonLab` 记录每个 Bean 自己的 `afterPropertiesSet()` 和预实例化完成后的 `afterSingletonsInstantiated()`。刷新后首次获取延迟单例，只会出现该 Bean 自身的初始化记录。[Spring SmartInitializingSingleton 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/beans/factory/SmartInitializingSingleton.html)

`javaSplittableRandomLab` 在提交任务前按固定顺序调用 `split()`。每个工作线程只使用自己的生成器，输出可与单线程基准逐项比较。[JDK SplittableRandom 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/SplittableRandom.html)

`springConditionalConverterLab` 先按类型对查找转换器，再由 `matches()` 检查目标字段的注解。编号类型包含主题和版号两个组件，让示例可以单独观察这条转换路径。[Spring 类型转换文档](https://docs.spring.io/spring-framework/reference/core/validation/convert.html)

`springCollectionConversionLab` 将 `List<String>` 转成 `List<Integer>` 时显式给出目标元素类型。`canConvert()` 确认存在类型转换路径，具体条目仍可能在实际处理时失败，例如无法转换成整数的 `bad`。[Spring TypeDescriptor 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/core/convert/TypeDescriptor.html)

`javaExchangerLab` 成功交换时，双方都能看到对方调用前写入的数据。示例将可变列表交给另一方后只访问收到的列表。[JDK Exchanger 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/Exchanger.html)

`springJdbcClientLab` 用 `GeneratedKeyHolder` 收集插入时生成的键，再用 `query(Lesson.class).optional()` 验证零行、一行和多行三种结果。[Spring JdbcClient 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/jdbc/core/simple/JdbcClient.html)

`javaFileLineStreamLab` 在 `filter` 中记录应用实际处理过的行。找到首条匹配记录时，`findFirst` 已经返回，`onClose` 要等到退出 try 块才执行。把 `findFirst` 改成 `toList`，可以对照过滤器收到的行数。[JDK Files.lines 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/nio/file/Files.html#lines(java.nio.file.Path,java.nio.charset.Charset))

处理失败后，两个 `onClose` 回调仍按注册顺序执行。处理异常是主异常，它的 `getSuppressed()` 包含第一个关闭异常，第二个关闭异常附在第一个关闭异常上。[JDK BaseStream 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/stream/BaseStream.html)

`javaBufferedLineBoundaryLab` 让 CRLF 的两个字符分别落在两次读取里。连续两个行结束符产生空字符串，最后一行没有结束符也可读出，文件结束才是 `null`。[JDK BufferedReader 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/io/BufferedReader.html#readLine())

`springRestClientLineStreamLab` 将 JSON 对象和 CRLF 分别切在响应片段之间。`exchange()` 回调中先检查状态，再读取并交付完整记录。第三行解析失败时，错误包含物理行号，第一行的交付已经发生。[Spring RestClient 文档](https://docs.spring.io/spring-framework/reference/integration/rest-clients.html)

`springRestClientGenericBodyLab` 把 `ParameterizedTypeReference<Envelope<List<Course>>>` 交给消息转换器，使每个嵌套对象都有明确类型。只传 `Envelope.class` 时，内层对象按通用 Map 读取。提供具体类型后，非法课程版号会触发 JSON 转换错误。[Spring ParameterizedTypeReference 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/core/ParameterizedTypeReference.html)

`javaFileMismatchLab` 用 `isSameFile()` 检查文件身份，用 `mismatch()` 检查内容。UTF-8 汉字会占多个字节，因此定位差异时使用字节偏移。较短文件完全匹配较长文件的开头时，返回较短文件的字节长度。[JDK Files.mismatch 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/nio/file/Files.html#mismatch(java.nio.file.Path,java.nio.file.Path))

`springResourceStreamLab` 直接读取一次性资源的长度会消费流。通过 `ResourceHttpMessageConverter` 写出 `InputStreamResource` 时，实验观察到转换器不预读长度，只打开一次并写出完整正文。`ByteArrayResource` 可重复写出，也可提供准确的 `Content-Length`。[Spring InputStreamResource 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/core/io/InputStreamResource.html)

`springJdbcStreamLab` 用单连接池观察查询流的关闭时机。事务内提前关闭流后，连接仍绑定到事务，同一线程的下一条 SQL 可以继续使用它。实验通过 `RowMapper` 的调用记录验证应用映射了几行。[Spring JdbcTemplate 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/jdbc/core/JdbcTemplate.html)

第二行映射抛出 `SQLException` 时，调用方收到包含原始原因的 `InvalidResultSetAccessException`。流退出后连接仍绑定在事务中，异常离开事务后归还连接，并撤销流打开前的更新。[Spring DataSourceTransactionManager 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/jdbc/datasource/DataSourceTransactionManager.html)

`springJdbcNullMappingLab` 读取可空分数后立即调用 `wasNull()`，再读取非空编号，观察后一次 `wasNull()` 已经针对编号。H2 的 `COUNT(*)` 包含分数缺失的行，`COUNT(points)` 只计算有分数的行。没有有效分数时，`SUM(points)` 返回 `NULL`。[JDBC ResultSet 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.sql/java/sql/ResultSet.html#wasNull()) [H2 聚合函数文档](https://h2database.com/html/functions-aggregate.html)

对同一批分数使用自动映射时，`DataClassRowMapper` 将 SQL `NULL` 保留为 record 的 `Integer` 空值。`BeanPropertyRowMapper` 默认拒绝向 `int` 属性赋空值。开启 `primitivesDefaultedForNullValue` 后，空分数保留 Bean 初始化时的 `-1`，实际的零仍会赋值。[Spring BeanPropertyRowMapper 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/jdbc/core/BeanPropertyRowMapper.html)

`springJdbcConcurrentInsertLab` 将请求键设为 H2 唯一列，两条单行插入分别使用自动提交。失败一侧收到 `DuplicateKeyException` 后读取已提交的回执，并核对标题是否与本次请求一致。若同一个键被用于不同标题，实验会报告冲突并保留原行。[Spring DuplicateKeyException 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/dao/DuplicateKeyException.html)

`javaChildProcessLab` 用标准输入控制子进程何时退出。`ProcessHandle.onExit()` 提供退出通知，退出码和标准输出仍通过 `Process` 获取。[JDK ProcessHandle 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/ProcessHandle.html)

`javaChildProcessLab` 也验证了逐项传参。含空格的 `--title=Java 25` 和 `notes spring.md` 分别保留为完整参数，最后的空字符串同样占一个参数位置。[JDK ProcessBuilder 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/ProcessBuilder.html)

`springBootArgumentsLab` 启动两次独立的非 Web 应用。`CommandLineRunner` 得到原始参数，`ApplicationRunner` 可读取重复选项、无值开关和位置参数。关闭命令行属性源后，两个 Runner 仍能读取参数，`Environment` 则保留默认配置。[Spring Boot 启动参数文档](https://docs.spring.io/spring-boot/reference/features/spring-application.html#features.spring-application.application-arguments)

`springLocaleNegotiationLab` 同时注册加拿大法语和通用法语，分别验证按权重选择 `fr-CA` 和从 `fr-FR` 回退至 `fr`。响应声明 `Content-Language`，并通过 `Vary: Accept-Language` 告知缓存需要按请求语言区分响应。[Spring MVC LocaleResolver 文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-servlet/localeresolver.html)

`javaBase64VariantsLab` 比较相同字节的三种编码方式。URL 编码可省略填充，MIME 编码默认用 CRLF 在 76 个字符处折行。解码时应选择与输入格式匹配的解码器。[JDK Base64 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Base64.html)

`springBeanRegistryLab` 故意先添加普通工厂后置处理器。容器仍先执行定义注册回调，所以普通工厂后置处理器能看到新定义并修改它，而此时目录对象还没创建。[Spring BeanDefinitionRegistryPostProcessor 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/beans/factory/support/BeanDefinitionRegistryPostProcessor.html)

`javaUriResolutionLab` 将 `java` 分别解析到 `/lessons/java` 和 `/java`，差异来自基址的尾斜杠。`getRawPath()` 保留百分号转义，`getPath()` 返回解码后的路径。[JDK URI 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/net/URI.html)

`javaFormEncodingLab` 把 `C++ 入门` 当作表单字段时，两个字面加号变成 `%2B`，空格变成 `+`。读取 URI 路径时用 `getPath()`，可以解码 `%20` 和中文并保留路径中的字面加号。[JDK URLEncoder 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/net/URLEncoder.html)

`springUriTemplateEncodingLab` 在模板上调用 `encode()`，再传入路径变量 `java/spring`，可以把变量里的斜杠编码为 `%2F`。已编码的 URI 由 `fromUri()` 读取后，可用 `build(true)` 告知构造器各组件已经编码。实验只替换了页码。[Spring URI 构建文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-uri-building.html)

`springFlashAttributesLab` 用 `addAttribute` 传递 URL 查询参数，用 `addFlashAttribute` 传递一次性提示。重定向目标的路径和查询参数用于匹配，响应刷新时提示已经被消费。[Spring MVC Flash 属性文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/flash-attributes.html)

`javaCheckedListLab` 给列表包装运行时写入检查。要让写入都接受检查，需要把该视图交给写入方，并控制底层列表引用的使用。[JDK Collections 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Collections.html#checkedList(java.util.List,java.lang.Class))

`springPathPatternLab` 用同一个 URL 前缀注册三种模式。访问 `latest` 命中固定路径，访问 `java` 捕获单段变量，访问 `java/streams` 用 `{*tail}` 读取剩余路径。[Spring MVC 请求映射文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-requestmapping.html)

`javaFileTreeVisitorLab` 在 `preVisitDirectory()` 返回 `SKIP_SUBTREE` 来跳过草稿目录。实验只比较同一目录的回调先后，因为并列目录的遍历顺序取决于文件系统。[JDK FileVisitor 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/nio/file/FileVisitor.html)

`springHttpRangeLab` 从控制器返回状态为 200 的 `ResponseEntity<Resource>`，再由 Spring MVC 根据请求的 `Range` 处理响应。`bytes=2-5` 返回 `2345`，`bytes=-2` 返回最后两个字节。超界时的 `Content-Range` 为 `bytes */10`。[Spring MVC Range 文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-range.html)

`javaCollatorLab` 对相同输入分别应用英语和瑞典语规则，得到 `[a, ä, z]` 和 `[a, z, ä]`。排序键应使用同一个比较器生成。[JDK Collator 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/text/Collator.html)

`springSynchronizedCacheLab` 在第一个源加载完成前确认两个请求都进入 `ConcurrentMapCache`，再放行加载并检查次数。`sync=true` 的同步能力取决于缓存实现。[Spring 同步缓存文档](https://docs.spring.io/spring-framework/reference/integration/cache/annotations.html#cache-annotations-cacheable-synchronized)

首次加载失败的场景使用独立缓存。第一个调用收到原始异常，等待的同键调用重新读取源数据并填充缓存。后续请求命中缓存，源读取总数保持为两次。

`javaTemporalAdjustersLab` 在周一调用 `nextOrSame(MONDAY)` 会保留当天，`next(MONDAY)` 则跳到下周。`dayOfWeekInMonth(5, MONDAY)` 可以跨月，需要限制在当月时应检查返回日期。[JDK TemporalAdjusters 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/temporal/TemporalAdjusters.html)

`springConditionalEventLab` 在条件表达式里用 `#a0` 引用第一个参数。只有通过条件的课程才生成索引事件。示例使用同步监听器，Spring 会发布索引监听器返回的对象。[Spring 应用事件文档](https://docs.spring.io/spring-framework/reference/core/beans/context-introduction.html#context-functionality-events-annotation)

`javaPhaserTimeoutLab` 将 `arrive()` 和 `awaitAdvanceInterruptibly()` 分开。后者超时后，当前阶段和参与者数量保持原值，已记录的到达仍计入阶段。[JDK Phaser 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/Phaser.html)

`springValidationSequenceLab` 先在两个普通组中校验相同输入，再用 `@GroupSequence` 指定先查必填字段、再查容量。组顺序按组短路，错误仍通过 Spring 的字段绑定结果读取。[Jakarta Bean Validation 分组顺序](https://jakarta.ee/specifications/bean-validation/3.0/jakarta-bean-validation-spec-3.0.html#constraintdeclarationvalidationprocess-groupsequence)

`javaFutureTimeoutLab` 用三个独立阶段观察超时。限时 `get` 只限制调用者的等待，`orTimeout` 在到期时使原 Future 异常完成。先 `copy()` 再设置回退，可以让消费方超时后取缓存值，其他调用方仍能读取源结果。[JDK CompletableFuture 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/CompletableFuture.html)

`javaElapsedTimeBudgetLab` 用固定的计时样本验证 `System.nanoTime()` 的差值算法。100 毫秒总预算已经用了 85 毫秒时，下一步只剩 15 毫秒。使用 `now - startedAt` 计算短间隔，即使计时值跨过 `Long.MAX_VALUE` 仍能得到正确的耗时。[JDK System.nanoTime 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/System.html#nanoTime())

`springJdbcBatchLab` 将重复主键放在三条插入的中间。H2 继续执行第三条，JDBC 更新计数为 `[1, EXECUTE_FAILED, 1]`。异常离开 `TransactionTemplate` 后，两条成功执行的插入都回滚。自动提交模式下，批次同样抛出异常，两条插入都已落库。JDBC 允许驱动在首次失败后停止或继续执行。[Spring JDBC 批量操作文档](https://docs.spring.io/spring-framework/reference/data-access/jdbc/advanced.html#jdbc-batch) [JDK BatchUpdateException 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.sql/java/sql/BatchUpdateException.html)

`javaDoubleOrderingLab` 用两个不同的位模式构造 NaN。原始比较中 NaN 与 NaN 不相等，`Double.equals()` 会把它们视为相等。自然排序同时区分正零与负零，并把 NaN 排在正无穷大之后。[JDK Double 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Double.html)

`springHttpMethodsLab` 运行在只监听本机回环地址的 Tomcat 中。这样客户端可以观察实际的 HEAD 响应，内容长度仍为 14，收到的正文长度为 0。OPTIONS 则从匹配的控制器方法计算 `Allow`。[Spring MVC 请求映射文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-requestmapping.html)

`javaSequencedMapLab` 通过 `reversed()` 操作同一份映射。`firstEntry()` 返回独立的条目快照。按键排序的 `TreeMap` 支持顺序访问，但拒绝显式指定插入位置。[JDK SequencedMap 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/SequencedMap.html)

`springCollectionBindingLab` 中，列表从 `[java, spring]` 变为 `[jdbc]`。Map 的 `catalog` 条目只覆盖超时并保留原地区，同时保留 `audit` 并加入 `metrics`。[Spring Boot 配置集合合并文档](https://docs.spring.io/spring-boot/reference/features/external-config.html#features.external-config.typesafe-configuration-properties.merging-complex-types)

高优先级配置只写 `topics[1]` 时，绑定失败，异常指出未绑定的索引。对于 Map，同一个 `api.v1` 在 `Map<String, String>` 里是一个键，在 `Map<String, Object>` 里是嵌套路径。使用 `[api.v2]` 和 `[/health]` 可保留字面键。[Spring Boot Map 绑定文档](https://docs.spring.io/spring-boot/reference/features/external-config.html#features.external-config.typesafe-configuration-properties.relaxed-binding.maps)

`javaUtf8ChunkDecoderLab` 在汉字的字节序列中间切分输入。调用 `compact()` 保留解码器尚未消耗的字节，接上下一块后恢复完整字符。最后一块用 `endOfInput=true`，使截断的内容能被报告为格式错误。[JDK CharsetDecoder 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/nio/charset/CharsetDecoder.html)

`springMultipartRequestLab` 用 `@RequestPart` 按名称读取部件，JSON 转换器根据该部件自己的 `Content-Type` 决定是否读取。MockMvc 提供已构造好的 multipart 部件，实验覆盖控制器参数绑定和错误响应。[Spring MVC multipart 文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/multipart-forms.html)

`javaPropertiesEncodingLab` 中，`load(InputStream)` 按 ISO-8859-1 读取，而 `load(Reader)` 使用调用方提供的字符解码。默认值可通过 `getProperty()` 取得，即使实例自身的 `keySet()` 中没有那个键。[JDK Properties 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Properties.html)

`javaPropertiesDefaultsLab` 保存后重新加载，验证 `store()` 只写当前对象的条目。要保存完整有效值，可以遍历 `stringPropertyNames()`，再用 `getProperty()` 复制每个值到独立对象。[JDK Properties 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Properties.html)

`springPropertyOriginLab` 用 Boot 的 `PropertiesPropertySourceLoader` 读取两份内存文件。绑定处理器记录超时覆盖值来自 `local.properties`，重试次数来自 `defaults.properties`。把覆盖值改为非法格式后，如果绑定异常缺少来源，就用异常中的属性键按优先级查找来源。[Spring Boot BindException 文档](https://docs.spring.io/spring-boot/api/java/org/springframework/boot/context/properties/bind/BindException.html)

Java 的 `Properties` 加载和保存后仍保留 `${lesson.shared.timeout}` 文本。Spring Boot 绑定时用被引用的属性得到 `900ms`，但超时字段的绑定来源仍指向 `local.properties` 的占位符声明。用 `lesson.shared.timeout` 查配置源，可定位到 `defaults.properties` 中提供实际值的行。[JDK Properties 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Properties.html) [Spring Boot 属性占位符文档](https://docs.spring.io/spring-boot/reference/features/external-config.html#features.external-config.files.property-placeholders)

`springResponseBodyAdviceLab` 的 `supports()` 同时检查方法标记和已选中的转换器。确认会用 Jackson 写出后，`beforeBodyWrite()` 才返回新的包装对象，纯文本继续由字符串转换器处理。[Spring ResponseBodyAdvice 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/servlet/mvc/method/annotation/ResponseBodyAdvice.html)

`javaCollectorsLab` 用同一个数量条件比较两条管道。分组前过滤时，文具组消失。用 `groupingBy` 的下游 `Collectors.filtering` 时，文具组仍存在，计数是 0。[JDK Collectors 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/stream/Collectors.html)

`javaIntSummaryStatisticsLab` 通过 `OptionalInt.stream()` 让缺失值产生空流，零分仍产生一个元素。用 `combine()` 合并两批结果时，平均分以总和、总计数计算。处理最小值和最大值前，可以先看 `getCount()` 是否为零。[JDK IntSummaryStatistics 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/IntSummaryStatistics.html)

`javaOptionalLookupLab` 的每个来源都返回 `Optional<String>`。前一个结果为空时，`or()` 才调用下一个来源，返回值仍可继续回退。四次查找分别命中草稿、目录、归档或完全缺失，日志会列出实际访问过的来源。[JDK Optional 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Optional.html#or(java.util.function.Supplier))

`javaMapUpdatesLab` 用 `containsKey` 区分缺键和显式存入的 `null`。`computeIfAbsent` 会尝试填补这两种情况，`computeIfPresent` 只处理已有非空值，回调返回 `null` 时删除映射。`compute` 的盘点回调对已有键和缺失键都抛出异常，已有库存保持原值，缺失键仍然缺失。[JDK Map 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Map.html)

`javaArrayBinarySearchLab` 只在返回值为负时使用 `-result - 1` 解出插入位置。搜索 `[1, 3)` 时，即使目标出现在原数组的其他位置，也会按该区间报告未命中。查找前要让搜索范围按同样的顺序排好。[JDK Arrays 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Arrays.html#binarySearch(int%5B%5D,int,int,int))

`javaArrayRuntimeTypeLab` 通过 `Object[]` 引用访问 `String[]`，写入时仍要符合数组实际的组件类型。用 `System.arraycopy()` 复制混合元素时，首个不兼容元素会触发异常，之前已经复制的元素仍留在目标数组里。[JDK System.arraycopy 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/System.html#arraycopy(java.lang.Object,int,java.lang.Object,int,int))

`springMvcFormatterLab` 将同一个日期格式器注册到 MVC 的转换服务。参数绑定执行 `parse`，控制器将次日转成文本时执行 `print`。可以只改 `Accept-Language`，对照 `03/05/2028` 的解析和输出。[Spring 字段格式化文档](https://docs.spring.io/spring-framework/reference/core/validation/format.html)

必填的 `day` 缺省时，MVC 报告参数缺失。传入 `day=` 时，转换结果为 `null`，异常的 `isMissingAfterConversion()` 返回 `true`。设置 `defaultValue` 后，这两种请求都用默认文本参与本地化解析，而显式传入无效日期会返回 400。[Spring MVC 类型转换文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/typeconversion.html) [Spring RequestParam 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/bind/annotation/RequestParam.html)

`springMvcNegotiationLab` 的 GET 对照中，权重相同的 `application/json` 优先于通配类型 `text/*`。POST 只接收 JSON 并生成纯文本。`Content-Type` 不匹配返回 415，`Accept` 不匹配返回 406，媒体类型均匹配时解析无效 JSON 返回 400。[Spring MVC 请求映射文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-requestmapping.html)

`springMvcApiVersionLab` 让同一路径接收请求头中的 API 版本。缺省请求使用 `1.0`，已支持的 `2.1` 使用 `2.0+` 基线处理方法，`2.2` 有独立映射。未支持的 `3.0` 返回 HTTP 400。[Spring MVC API 版本文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-config/api-version.html)

`springDataBinderGrowthLab` 先让绑定器为 `lessons[1].title` 自动补齐列表，再尝试越过扩展上限。上限约束创建缺失元素，已经存在的元素仍可绑定。[Spring DataBinder 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/validation/DataBinder.html)

`javaLongAccumulatorLab` 使用 `Long::max` 聚合两批负数。以 `Long.MIN_VALUE` 为单位元时得到 `-3`，以 `0` 开始会得到输入中没有的 `0`。两个工作线程结束后才执行 `getThenReset()`。[JDK LongAccumulator 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/atomic/LongAccumulator.html)

`springCacheLab` 的 `@CachePut` 使用与查询相同的键，把去掉首尾空格的返回值写回缓存。方法返回 `null` 时，`unless` 跳过写入，查询继续命中已有值。[Spring 缓存注解文档](https://docs.spring.io/spring-framework/reference/integration/cache/annotations.html)

实验先预热缓存，再单独修改存储中的标题。默认 `@CacheEvict` 在方法成功返回后清除缓存，方法抛出异常时查询仍命中旧标题。设置 `beforeInvocation = true` 会在调用前清除缓存，即使方法抛出异常，下一次查询也会从存储读取新标题。[Spring CacheEvict 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/cache/annotation/CacheEvict.html#beforeInvocation())

`springCacheExpiryLab` 用同一个可控 ticker 给两个 Caffeine 缓存计时。第 4 秒读取两个条目后，第 5 秒只有按写入计时的条目重载。按访问计时的条目在第 5 秒再次命中，再空闲 5 秒才重载。[Caffeine 过期策略文档](https://github.com/ben-manes/caffeine/wiki/Eviction)

`javaOptionalDateTimeFormatLab` 把日期之后的时间和秒分别做成可选段，用 `parseDefaulting()` 填补缺少的时间字段。可选段内的时和分仍需一起出现，例如 `2028-02-29T09` 会解析失败。[JDK DateTimeFormatterBuilder 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/format/DateTimeFormatterBuilder.html)

`javaLocalDateRangeLab` 用同一套左闭右开规则判断是否包含某天、是否与其他区间重叠，以及列出区间内的日期。两个区间首尾相接时，交集为空。起止日期相同也表示空区间，倒序则在构造时被拒绝。[JDK LocalDate 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/LocalDate.html#datesUntil(java.time.LocalDate))

`javaClockWindowLab` 将报名状态的当前时间交给 `Clock` 提供。通过 `fixed()` 和 `offset()` 可以直接验证截止前一纳秒仍开放、到截止瞬时立即关闭。切换时区后，UTC 的 3 月 1 日在洛杉矶仍是 2 月 29 日，报名已经关闭。[JDK Clock 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/Clock.html)

`springResourcePatternLab` 用独立类加载器提供一个目录和两个 JAR。其中一个 JAR 写入索引文件时省略了独立的目录条目。Java 的 `ClassLoader.getResources()` 可按文件名枚举三份索引，Spring 的 `classpath*:` 精确查询也找到三份。通配扫描先查找固定目录，再匹配目录下的文件，因此只找到两份。示例关闭 JAR 连接缓存，便于清理临时归档。[JDK ClassLoader 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/ClassLoader.html#getResources(java.lang.String)) [Spring PathMatchingResourcePatternResolver 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/core/io/support/PathMatchingResourcePatternResolver.html)

`javaTransferQueueLab` 在消费方取走数据前观察到 `transfer()` 仍在等待。该操作确认元素已被接收，接收方后续处理的完成需要另外协调。[JDK LinkedTransferQueue 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/LinkedTransferQueue.html)

`springMatrixVariableLab` 用 `pathVar` 指定同名参数来自哪个路径段，课程版本、章节版本和查询版本分别得到 25、2 和 99。章节标签同时支持逗号分隔和重复键。[Spring MVC 矩阵变量文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/matrix-variables.html)

`javaReferenceQueueLab` 在操作期间保持原对象强可达，因此可以独立观察显式 `clear()` 和 `enqueue()`。两者都会让弱引用的 `get()` 返回空值，后者会把引用对象放进队列。[JDK Reference 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/ref/Reference.html)

`springDynamicPropertyLab` 用 `@DynamicPropertySource` 为测试上下文注册一个供应函数。测试直接向 `Environment` 请求属性，因此每次解析时都可取到供应函数当时的值。[Spring TestContext 动态属性文档](https://docs.spring.io/spring-framework/reference/testing/testcontext-framework/ctx-management/dynamic-property-sources.html)

`javaStampedLockConversionLab` 在另一名读者持锁时验证升级失败，释放另一把读锁后再次升级。转换失败要继续持有原戳，转换成功后用新戳读取或释放锁。[JDK StampedLock 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/locks/StampedLock.html)

`springTransactionAwareCacheLab` 在真实 H2 事务内同时读取数据库和缓存，观察 `put` 从提交前保留旧值到提交后刷新。需要立即返回结果的 `putIfAbsent` 会直接调用底层缓存。[Spring 事务感知缓存文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/cache/transaction/TransactionAwareCacheDecorator.html)

在同一笔回滚事务中，`evict` 等待提交，`evictIfPresent` 则立即删除。回滚后，前者对应的课程标题仍可读取，后者删除的预览标题仍然缺失。全量操作中，`clear` 等到提交才清空缓存，`invalidate` 当场清空，回滚后条目仍然缺失。[Spring Cache 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/cache/Cache.html)

`springTransactionThreadLab` 在调用线程回滚前等待工作线程查库和写入。两边使用同一个 `JdbcTemplate`，只有调用线程使用绑定到当前事务的连接。工作线程单独写入一张表，便于观察回滚与自动提交的不同结果。[Spring Transactional 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/transaction/annotation/Transactional.html)

`springTransactionTimeoutLab` 在 H2 事务中先写入一条记录，再等待 Spring 为该事务设置的截止时间。下一次 `JdbcTemplate` 更新检查剩余时间时抛出 `TransactionTimedOutException`，异常离开事务模板后，先前的写入也回滚。[Spring DataSourceTransactionManager 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/jdbc/datasource/DataSourceTransactionManager.html)

`springTransactionFutureLab` 用同一个事务方法写入两次草稿。返回时 `CompletableFuture` 已携带运行时异常，Spring 按默认规则回滚写入。返回时 `CompletableFuture` 仍未完成，Spring 先提交事务。随后让第二个 `Future` 携带同一个异常，`join` 仍能取得原始原因，已提交的草稿保留。[Spring 声明式回滚文档](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/rolling-back.html)

`springRetryLab` 用 `MethodRetryEvent` 观察每次失败。重试耗尽时，Spring 还会发布携带 `RetryException` 的终止事件，调用方收到最后一次业务异常。另一个场景通过 `CompletableFuture.join()` 抛出 `CompletionException`，`includes` 匹配它内部的暂时性异常，第二次调用成功。[Spring MethodRetryEvent 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/resilience/retry/MethodRetryEvent.html) [Spring Retryable 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/resilience/annotation/Retryable.html)

`springAfterCommitWriteLab` 在 `AFTER_COMMIT` 监听器里使用 `REQUIRES_NEW`，让审计写入有自己的提交边界。第二笔订单的审计写入后刻意回滚，已提交的订单仍在。第三笔订单本身回滚，监听器没有写入审计。[Spring TransactionalEventListener 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/transaction/event/TransactionalEventListener.html)

第四笔订单提交后，审计监听器抛出异常并回滚审计。Spring 在 `afterCompletion` 阶段记录该异常，仍执行后续监听器，事务调用正常返回。第五笔订单用 `TransactionSynchronization.afterCommit()` 直接注册回调，异常会传给调用方，此时订单已提交。[Spring TransactionPhase 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/transaction/event/TransactionPhase.html#AFTER_COMMIT) [Spring TransactionSynchronization 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/transaction/support/TransactionSynchronization.html)

`javaExactArithmeticLab` 中，两个 50,000 相乘的正确结果是 2,500,000,000，已超出 `int`。在乘法前扩大操作数可保留结果，`multiplyExact` 和 `toIntExact` 可检测各自的越界情况。[JDK Math 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Math.html)

`javaDecimalRoundingBoundaryLab` 对三项 `0.005` 元分别舍入，得到 `0.03` 元。先汇总后使用同一个 `HALF_UP` 策略舍入，得到 `0.02` 元。业务要明确在哪一步舍入，之后才把结果精确转换为整数分。[JDK RoundingMode 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/math/RoundingMode.html)

`javaBigIntegerLab` 用显式正号将二进制字段作为无符号数读入。为了保留正号，`toByteArray()` 在八个 `FF` 前加了一个 `00`。首个字节为 `7F` 时，两种构造方式得到相同的值，并可精确转换为 `Long.MAX_VALUE`。[JDK BigInteger 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/math/BigInteger.html)

`springLookupMethodLab` 的单例在容器启动时就已创建，原型实例在调用查找方法时才初始化。查找方法需要能被子类重写。工厂方法返回的实例由方法体构造，容器不会用生成的子类替换它。[Spring 方法注入文档](https://docs.spring.io/spring-framework/reference/core/beans/dependencies/factory-method-injection.html)

`springArgumentResolverLab` 由 `supportsParameter()` 明确限定参数类型和注解，由 `resolveArgument()` 验证请求头。解析失败发生在控制器方法执行之前。[Spring HandlerMethodArgumentResolver 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/method/support/HandlerMethodArgumentResolver.html)

`javaCopyOnWriteListLab` 先取得迭代器，再让工作线程替换列表内容。旧迭代器读取创建时的快照，当前内容要通过新的迭代器取得。[JDK CopyOnWriteArrayList 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/CopyOnWriteArrayList.html)

`springAsyncLab` 固定一个执行线程和两个队列位置。饱和时提交会立即抛出 `TaskRejectedException`，而已接受任务的业务异常可从 `Future` 中读取。队列腾出空间后又能接受新任务。[Spring ThreadPoolTaskExecutor 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/scheduling/concurrent/ThreadPoolTaskExecutor.html)

保持同一个线程池饱和，切换到 `CallerRunsPolicy` 后，新的 `@Async` 调用在提交线程执行，调用返回时 `Future` 已完成。[JDK CallerRunsPolicy 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/ThreadPoolExecutor.CallerRunsPolicy.html)

`javaFutureCompositionLab` 用 `exceptionallyCompose()` 在主阶段失败后返回另一个阶段。备用阶段完成前，恢复结果仍在等待。`allOf()` 即使已有一项失败，也要等全部阶段结束才交回异常。[JDK CompletableFuture 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/CompletableFuture.html)

`springAsyncLab` 通过 `AsyncConfigurer` 配置异常处理器。`void` 方法执行失败时，处理器在工作线程收到异常、原方法和实参。返回 `Future` 的方法失败时，异常由调用方读取结果时取得。[Spring 异步异常管理文档](https://docs.spring.io/spring-framework/reference/integration/scheduling.html#scheduling-annotation-support-exception)

`javaInterruptStatusLab` 在独立工作线程上设置中断标志。实例方法 `isInterrupted()` 读后保留标志，静态方法 `Thread.interrupted()` 读后清除标志。进入等待前标志已设置时，`CountDownLatch.await()` 会抛出 `InterruptedException` 并清除标志，处理异常的一层可以重新设置标志。[JDK Thread 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Thread.html)

`springAsyncCancellationLab` 等到任务开始后才调用取消。用当前的 `ThreadPoolTaskExecutor` 时，代理返回的普通 `Future` 将中断请求传给工作线程。代理返回的 `CompletableFuture` 会进入取消状态，工作线程仍可在门闩打开后完成。[Spring Async 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/scheduling/annotation/Async.html) [JDK CompletableFuture 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/CompletableFuture.html#cancel(boolean))

## 线程、任务和异步结果

三个实验都在 `concurrent/ThreadBasicsLesson.java`，由 `javacore/basics/JavaBasicsLearningDemo.java` 提供运行入口。先从 `threads()` 对照线程的三种启动写法，再看 `threadPool()` 怎样声明并提交 `Runnable` 和 `Callable`。最后在 `futures()` 比较三种异步结果用法。 `Future` 提供等待和读取结果的接口，`FutureTask` 同时可以作为任务执行，`CompletableFuture` 可以把一个结果传给后续阶段。

## volatile：如何解释结果

写线程先写普通字段 `payload`，再写 `volatile ready=true`；读线程观察到该volatile写入后读取payload。读线程有超时和中断检查，不用可能永久运行的普通字段空循环演示可见性。

非原子性实验把 `counter++` 的读取、加一、写回显式展开。每轮两个线程先读同一值，通过屏障后分别写回，再通过屏障进入下一轮，保证丢失一次更新。屏障自身提供同步；此部分用于展示复合操作的问题，不用于比较普通字段与volatile的可见性，也不声称自然调度下一定出现固定次数的丢失。

## 对象与相等

Java传递的是值；引用类型参数收到的是引用的副本。`record` 的成员引用不可重新赋值，但成员指向的集合仍可变。示例比较的是共享成员与独立集合快照。参与equals/hashCode的成员应在作为哈希集合键期间保持稳定。

## Mark Word：观测边界

实验第一次打印布局前不调用目标对象的toString/hashCode/identityHashCode，避免污染fresh状态。随后对同一对象计算identity hash、持锁观察、释放锁后观察。持锁时不再次计算hash，以减少观测操作对锁状态的影响。

JOL 0.17是现有项目依赖；在新JVM上可能提示无法动态attach或无法获取Serviceability Agent。输出会包含其估算条件。对象头、压缩指针、压缩对象头、对齐方式及锁实现受VM参数和版本影响，本实验不把固定字节数、某个二进制位模式或“锁一定升级”作为通过条件。JDK25实验不使用偏向锁。不要把System.identityHashCode解释为对象内存地址。

## 类加载：观测边界

同一个定义类加载器中，类初始化只执行一次；实验必须在新JVM中运行。`Class.forName(name, false, loader)`只加载，`true`触发初始化；编译期常量在调用处内联，不触发目标类初始化。构造对象时父类实例初始化和构造器先于子类实例初始化和构造器。

独立加载器仅对无依赖的实验payload读取class字节并defineClass，其余类型继续双亲委派。类型身份由类名与定义加载器共同决定。`String.class.getClassLoader()==null`表示bootstrap加载器，不表示没有加载过程。此示例观察加载和初始化行为，没有尝试断言验证、准备、解析的内部执行时间。

## 继承：先选签名，再选实现

实验同时持有 `Parent parent = new Child()` 和 `Child child`。实例方法重写按实际对象分派；同名字段和static方法按引用声明类型选择。重载先根据调用处声明类型选签名，再对该签名动态分派，因此 `parent.accept("hello")` 选择Object签名的子类实现，`child.accept("hello")` 选择String签名。

向上转型不创建新对象。向下转型只有对象实际属于目标类型时才成功；实验捕获预期ClassCastException，同时展示instanceof检查。`super.describe()`直接调用父类实现。

## 抽象类：可执行行为和编译约束

`Shape` 保存名称并提供构造器、抽象area方法和final模板report方法；`Rectangle`实现area，接口`Named`提供默认label方法。实验通过抽象类型引用调用具体实现，并创建匿名具体子类。抽象类可以具有字段、构造器和具体方法。

以下是独立的**预期编译失败反例**，不要粘贴进正常实验源码。分别保存为同名java文件后执行 `javac 文件名.java`；预期非零退出，诊断文字随JDK语言环境变化。这些反例在教程中供手动编译，正常实验只运行合法代码。

```java
// NewAbstract.java：抽象类不能直接实例化
abstract class NewAbstract { static Object bad() { return new NewAbstract(); } }
```

```java
// MissingImplementation.java：非抽象子类必须实现继承的抽象方法
abstract class RequiredMethod { abstract int value(); }
class MissingImplementation extends RequiredMethod {}
```

```java
// OverrideFinal.java：final方法不能重写
class FinalParent { final void run() {} }
class OverrideFinal extends FinalParent { @Override void run() {} }
```

## 对象初始化：构造期间的默认值

首次new的日志顺序为：父类static、子类static、父类字段、父类实例块、父类构造器、子类重写方法观察到字段0、子类字段、子类实例块、子类带参构造器、子类无参构造器体。第二次new只重复实例部分。

子类无参构造器通过this调用带参构造器；实例字段和实例块只执行一次。父类构造器调用可重写方法会动态分派到子类，但此时子类字段尚未执行显式初始化。实际业务应避免在构造期间调用可重写方法或发布未完成对象。

本例采用传统的super在前构造顺序。JDK25允许受限的构造器前置语句，本实验不覆盖该变体。static只初始化一次，因此每个实验入口均在独立JVM运行。

## 值传递：修改成员与重绑形参

基本类型参数复制数值，引用类型参数复制引用值。通过引用副本修改同一个对象/数组/集合会对调用方可见；给参数变量重新赋值只改变局部副本。String拼接得到新字符串，不能替换调用方变量。swap交换的也是两个局部引用副本。

需要替换调用方值时，可返回新值并由调用方接收。实验把六种场景逐一打印和检查，避免将“对象修改可见”误认为Java按引用传递。
