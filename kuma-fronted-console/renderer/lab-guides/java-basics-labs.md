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
| 2 | `wrappers` | `WrapperLesson` | 自动装箱和拆箱。两个 `Integer` 相加得 42，拆箱 `null` 抛异常 |
| 3 · 面向对象 | `classes` | `ClassLesson` | 构造器初始化独立实例，setter 拒绝负数后保留原值 |
| 3 | `inheritance` | `ObjectSemanticsLessons inheritance` | 父类引用调用子类重写方法。非法向下转型抛异常 |
| 3 | `interfaces` | `InterfaceLesson` | 一个对象可通过两个接口使用，接口提供默认方法和静态方法 |
| 3 | `enums` | `EnumLesson` | `values()` 列举状态，`switch` 对 `RUNNING` 选择「等待」 |
| 3 | `record` | `RecordLesson` | 组件值相等的对象相等，构造时检查标题并复制列表 |
| 4 · 异常与集合 | `exceptions` | `ExceptionLesson` | `throw`、`throws`、`catch` 和 `finally`。异常链保留原始原因 |
| 4 | `resources` | `ResourceLesson` | 退出代码块时逆序关闭资源，关闭异常随主异常保留 |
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

基础课后，可以先用 `objects`、`initialization`、`annotations` 复习对象相等、构造器顺序、运行时注解和反射，再按表继续。源码路径省略了 `com/kuma/cloud/lab` 包路径。Bean 方法调用、Boot 属性 Bean 与自动配置、MVC 和 HTTP 客户端的教学入口在 `src/test/java`，其余入口在 `src/main/java`。可在 Console 中搜课程主题，也可在命令里替换对应的任务名。

### Java 常用 API

| Gradle 任务 | Java 入口 | 运行时观察 |
| --- | --- | --- |
| `javaDecimalLab` | `javacore/number/DecimalMoneyLesson` | 金额从十进制文本构造。1 元分成 0.33、0.33、0.34，比较 0.30 和 0.300 的数值与精度 |
| `javaDoubleOrderingLab` | `javacore/number/DoubleOrderingLesson` | 对比原始比较、`Double.equals()` 和自然排序，观察 NaN 与带符号的零在集合中的行为 |
| `javaExactArithmeticLab` | `javacore/number/ExactArithmeticLesson` | 对比普通整数溢出与精确检查，观察先扩大类型和计算后才扩大类型的不同结果 |
| `javaSplittableRandomLab` | `javacore/number/SplittableRandomLesson` | 用固定种子按相同顺序分流，改变并行任务的提交顺序后仍可复现每个任务的采样 |
| `javaLocalizedNumberLab` | `javacore/number/LocalizedNumberLesson` | 同一金额显示为 `1.234,50` 或 `1,234.50`。完整解析拒绝多余的单位，严格模式拒绝错误分组 |
| `javaTimeLab` | `javacore/time/JavaTimeLesson` | 跨纽约夏令时加一天只过了 23 小时，秋季同一个本地钟点则可能对应两个真实时刻。严格模式拒绝无效日期 |
| `javaElapsedTimeLab` | `javacore/time/ElapsedTimeLesson` | 用同一个计时源的采样差值判断超时。模拟长整型回绕后，仍能算出经过的 5 纳秒 |
| `javaTemporalAdjustersLab` | `javacore/time/TemporalAdjustersLesson` | 比较是否包含当天、月内最后一个周一与可能跨月的第五个周一，再编写跳过周末的调整器 |
| `javaOptionalDateTimeFormatLab` | `javacore/time/OptionalDateTimeFormatLesson` | 用同一个严格解析器接受日期、到分钟和到秒的输入，缺省时分秒补零 |
| `javaHashKeyLab` | `javacore/collections/HashKeyLesson` | 等值键可以查到同一个值。更改示例中的可变键后，遍历仍看到条目，查找失败 |
| `javaEnumCollectionsLab` | `javacore/collections/EnumCollectionsLesson` | 用 `EnumSet` 求交集、补集，用 `EnumMap.merge` 按状态累加并按枚举顺序迭代 |
| `javaComparatorLab` | `javacore/collections/ComparatorLesson` | 先按分数再按姓名排序，观察 TreeSet 怎样判重以及减法比较时的整数溢出 |
| `javaNavigableMapLab` | `javacore/collections/NavigableMapLesson` | 查询最邻近的课程，观察左闭右开区间。子视图修改会回写原课表，快照保留旧记录 |
| `javaLinkedHashMapLruLab` | `javacore/collections/LinkedHashMapLruLesson` | 比较插入顺序和访问顺序。读取使 Java 成为较新条目，超容量时淘汰 Spring |
| `javaSequencedMapLab` | `javacore/collections/SequencedMapLesson` | 修改反向视图会同步到原映射，首项条目快照保留旧值。TreeMap 拒绝手动指定首项 |
| `javaPriorityQueueLab` | `javacore/collections/PriorityQueueLesson` | 最急的任务先出队，显式比较序号保证同级按入队先后。空队列的 `peek` 返回 null，`element` 抛异常 |
| `javaDequeLab` | `javacore/collections/ArrayDequeLesson` | 从两端操作实现先进先出，从同一端操作实现后进先出。空时可返回 null，但元素本身不能是 null |
| `javaListViewsLab` | `javacore/collections/ListViewsLesson` | `Arrays.asList` 支持替换元素但长度固定。只读视图随源变化，`List.copyOf` 保留复制时的内容 |
| `javaCheckedListLab` | `javacore/collections/CheckedListLesson` | 通过检查视图写入错误类型时立即报错。直接写入底层列表时，错误会在按声明类型读取时出现 |
| `javaCopyOnWriteListLab` | `concurrent/CopyOnWriteListLesson` | 工作线程更新列表后，旧迭代器保留快照，新迭代器看到更新。迭代器拒绝修改 |
| `javaRecordArrayLab` | `javacore/collections/RecordArrayLesson` | 数组组件默认按引用比较。按内容实现相等契约并在构造、访问时复制，可保持哈希查找稳定 |
| `javaBitSetLab` | `javacore/collections/BitSetLesson` | 用位集合记录完成的课号。比较置位数量和最高位位置，并通过差集找出漏掉的课程 |
| `javaIdentityTraversalLab` | `javacore/collections/IdentityTraversalLesson` | 带环图的两个节点标题相同、对象不同。按对象身份标记访问可以走到同名节点后面的续篇 |
| `javaSpliteratorLab` | `javacore/collections/SpliteratorLesson` | 将数组分成前缀和后缀，用两种方式消费元素。长度未知的遍历器仍然可能有元素 |
| `javaStreamWindowLab` | `javacore/collections/StreamWindowLesson` | 对比滑动窗口和固定分组。每三节课的移动平均依次为 20、25、30 分钟，并观察短输入与空输入 |
| `javaCollectorsLab` | `javacore/collections/StreamCollectorsLesson` | 比较分组计数与数量汇总，给重复 SKU 提供合并规则，观察组内过滤如何保留零计数类别 |
| `javaStreamReductionLab` | `javacore/collections/StreamReductionLesson` | 用不可变累加结果比较顺序与并行归约。固定加 10 放在归约结束后，避免每个分区都加一次 |
| `javaUtf8FileLab` | `javacore/io/Utf8FileLesson` | 正常读取两行 UTF-8 文本，改用 ASCII 读取会抛出解码异常，运行结束清理临时文件 |
| `javaUtf8ChunkDecoderLab` | `javacore/io/Utf8ChunkDecoderLesson` | 保留首块末尾不完整的 UTF-8 字节，拼上末块恢复字符。若输入就此结束，解码器报告格式错误 |
| `javaPropertiesEncodingLab` | `javacore/io/PropertiesEncodingLesson` | 对比字节流、UTF-8 Reader 和 Unicode 转义，验证缺少本地键时如何查默认值 |
| `javaByteBufferLab` | `javacore/io/ByteBufferLesson` | 写完先 `flip` 再读，`compact` 保留未读数据。比较字节序，并观察切片和只读视图共享底层字节 |
| `javaFileChannelLab` | `javacore/io/FileChannelLesson` | 将四字节长度头和 UTF-8 正文写入临时文件。循环读满，截断一字节时报告提前到达文件尾 |
| `javaStagedFileLab` | `javacore/io/StagedFileReplaceLesson` | 在同目录先暂存新内容，放弃草稿时旧文件仍可读。发布时观察原子移动或普通替换 |
| `javaPathOperationsLab` | `javacore/io/PathOperationsLesson` | 消去 `draft/..`，相对化得到 `java/notes.md`。路径组件比较可区分 `courses` 与同级的 `courses-archive` |
| `javaZipFileSystemLab` | `javacore/io/ZipFileSystemLesson` | 用 NIO 将两份讲义写入 ZIP。关闭后旧条目路径失效，重新打开归档后可以列出并读取条目 |
| `javaWatchServiceLab` | `javacore/io/WatchServiceLesson` | 在临时目录观察文件创建和删除，按相对路径定位条目，消费完一批事件后重置监听键 |
| `javaFileTreeVisitorLab` | `javacore/io/FileTreeVisitorLesson` | 观察同一目录的进入、文件访问和退出顺序。跳过草稿子目录后，其文件不进入访问结果 |
| `javaUnicodeLab` | `javacore/text/UnicodeTextLesson` | 比较 UTF-16 代码单元、码点和 UTF-8 字节数。用字素边界保留组合重音和连写的表情 |
| `javaBase64VariantsLab` | `javacore/text/Base64VariantsLesson` | 对照基础、URL 和 MIME 编码的字母表、填充和折行。基础解码器拒绝 URL 专用字母和 MIME 换行 |
| `javaUriResolutionLab` | `javacore/text/UriResolutionLesson` | 对比基址末尾有无斜杠的相对路径结果，验证根路径解析、百分号转义和字面加号 |
| `javaCollatorLab` | `javacore/text/CollatorLesson` | 比较英语与瑞典语的字母顺序，以及法语不同强度下的重音、大小写和排序键 |
| `javaRegexLab` | `javacore/text/RegexLesson` | 整段匹配和查找子串的用途不同。提取 0042、0100，练习按字面点号拆分和按字面替换 `$` |
| `javaGenericReflectionLab` | `javacore/reflect/GenericReflectionLesson` | 两种泛型实参的 ArrayList 具有相同运行时类，反射还能读到声明类型和生成的桥接方法 |
| `javaTypeUseAnnotationLab` | `javacore/reflect/TypeUseAnnotationLesson` | 区分字段声明、容器类型和泛型元素的注解，读取 `List<Integer>` 元素上的标签 |
| `javaMethodHandleLab` | `javacore/reflect/MethodHandleLesson` | 找到实例方法并绑定接收者，比较 `invokeExact` 的准确类型要求和 `invoke` 支持的适配 |
| `javaClassValueLab` | `javacore/reflect/ClassValueLesson` | 按 Class 缓存反射元数据，同类实例共用结果。移除一个类型的值仅让这个类型重新计算 |
| `javaStackWalkerLab` | `javacore/jvm/StackWalkerLesson` | 读取当前线程的调用类和前三层方法。帧流只能在 walk 回调中消费，调用信息可先收集后返回 |
| `javaFlightRecorderLab` | `javacore/jvm/FlightRecorderLesson` | 将自定义事件录到临时 .jfr 文件，读回课程名与索引条数。只标记时间的草稿没有被录入 |
| `javaChildProcessLab` | `javacore/jvm/ChildProcessLesson` | 启动当前 JDK 的子进程，通过标准输入放行，再验证退出通知的 PID、标准输出和退出码 |
| `javaCleanerLab` | `javacore/jvm/CleanerLesson` | 显式关闭立即归还模拟槽位，重复关闭只清理一次。退出 try-with-resources 后槽位归零 |
| `javaReferenceQueueLab` | `javacore/jvm/ReferenceQueueLesson` | 显式清除弱引用后队列仍为空，显式入队后可以取回原引用对象 |
| `javaServiceLoaderLab` | `javacore/spi/ServiceLoaderLesson` | 从 `META-INF/services` 发现两种实现，再用 `Provider.get()` 只构造选中的实现 |
| `javaStructuredConcurrencyLab` | `concurrent/StructuredConcurrencyLesson` | 用 JDK 25 预览 API `fork/join` 合并子任务。一个子任务失败时，另一个任务收到中断 |
| `javaFutureCompositionLab` | `concurrent/FutureCompositionLesson` | 用 `thenCompose` 扁平化阶段，`allOf` 等待多个任务。比较 `exceptionally`、`handle` 的回退与 `whenComplete` 的异常传播 |
| `javaFutureTimeoutLab` | `concurrent/FutureTimeoutLesson` | 对比限时 `get`、`orTimeout` 和副本上的 `completeOnTimeout`，验证共享阶段是否受影响 |
| `javaCompletionServiceLab` | `concurrent/CompletionServiceLesson` | 按实际完成顺序取 Future，后提交的快任务可以先出队，异常任务也会进入完成队列 |
| `javaConcurrentCountersLab` | `concurrent/ConcurrentCountersLesson` | 两个工作线程用 `AtomicLong` 发出 1000 个唯一编号，用 `LongAdder` 汇总两类事件 |
| `javaLongAccumulatorLab` | `concurrent/LongAccumulatorLesson` | 汇总两个线程的负数最大值，对比单位元选错时的结果，并在工作结束后取值和重置 |
| `javaVarHandleArrayLab` | `concurrent/VarHandleArrayLesson` | 两个线程争用一个数组槽位，只有一个成功。对比 CAS 的布尔结果与比较交换返回的旧值 |
| `javaStampedLockConversionLab` | `concurrent/lock/StampedLockConversionLesson` | 另一名读者存在时升级返回 0，原读锁戳仍有效。升级或降级成功后改用新戳 |
| `javaFlowDemandLab` | `concurrent/FlowDemandLesson` | 每次 `request(1)` 获得一条记录。关闭发布器后，最后一条交付完才收到完成通知 |
| `javaExchangerLab` | `concurrent/ExchangerLesson` | 单方等待到期会超时，后续仍可配对。两个工作线程分别收到对方写入的批次 |
| `javaTransferQueueLab` | `concurrent/TransferQueueLesson` | 对比普通入队、只向等待者交付以及等待消费者取走后才返回的操作 |
| `javaPhaserTimeoutLab` | `concurrent/PhaserTimeoutLesson` | 阶段等待超时后保留已记录的到达，第二方随后到达时阶段仍会推进 |
| `javaInheritableThreadLocalLab` | `concurrent/InheritableThreadLocalLesson` | 子线程继承构造时的值，线程池复用时保留旧值。线程构建器可以禁用继承 |
| `javaFutureCancellationLab` | `concurrent/FutureCancellationLesson` | 启动前取消的任务体不会执行。运行中 `cancel(false)` 后，任务体可正常退出，Future 仍显示已取消 |
| `javaDelayQueueLab` | `concurrent/DelayQueueLesson` | `peek` 能查看未到期队首，`poll` 和 `drainTo` 只会取出到期项 |

### Spring

| Gradle 任务 | Java 入口 | 运行时观察 |
| --- | --- | --- |
| `springContextLab` | `spring/ioc/SpringContextLesson` | 构造器注入选择 `@Primary` 和 `@Qualifier`，观察 Bean 生命周期和同步事件 |
| `springScopeLab` | `spring/ioc/SpringBeanScopeLesson` | 直接注入的 prototype 随单例长期复用，`ObjectProvider.getObject()` 每次取新实例。显式销毁才会触发该实例的销毁回调 |
| `springLazyBeanLab` | `spring/ioc/SpringLazyBeanLesson` | 直接构造依赖会迫使延迟 Bean 在启动时创建。使用 `ObjectProvider` 则可推迟到首次使用 |
| `springFallbackBeanLab` | `spring/ioc/SpringFallbackBeanLesson` | 唯一普通候选优先于备用 Bean，限定名和集合注入仍包含备用 Bean。两个备用候选都存在时，`getIfUnique()` 返回 null |
| `springGenericInjectionLab` | `spring/ioc/SpringGenericInjectionLesson` | 用泛型签名区分 Bean。原始接口有多个候选时，`getIfUnique()` 返回 null，`getIfAvailable()` 抛歧义异常 |
| `springFactoryBeanLab` | `spring/ioc/SpringFactoryBeanLesson` | 普通名称拿到产品，`&` 前缀拿到工厂。工厂本身是单例，产品可以共享，也可以每次新建 |
| `springCircularDependencyLab` | `spring/ioc/SpringCircularDependencyLesson` | 互相构造注入时容器启动失败。改成单向组合后，容器和展示服务均可运行 |
| `springHierarchyLab` | `spring/context/SpringContextHierarchyLesson` | 子容器可以查找父容器 Bean，同名时使用子容器定义。事件向父容器传播，关闭子容器后父容器仍可用 |
| `springEventErrorLab` | `spring/context/SpringEventErrorLesson` | 默认同步监听异常会传给发布者并中止广播。配置记录后正常返回的错误处理器，后续监听器仍执行 |
| `springGenericEventLab` | `spring/context/SpringGenericEventLesson` | 通过 `ResolvableTypeProvider` 补充泛型实参，课程和报名事件只进入各自的监听器 |
| `springConditionalEventLab` | `spring/context/SpringConditionalEventLesson` | 通用监听器记录每次变更。索引监听器按 SpEL 条件挑选已发布的 Java 课程，并返回后续事件 |
| `springMessageSourceLab` | `spring/context/SpringMessageSourceLesson` | 读取 UTF-8 资源，按语言选择文案并替换占位符。缺键时使用默认文案或抛异常 |
| `springResourceLab` | `spring/context/SpringResourceLesson` | 外层 JAR 是文件，条目通过 `jar:` URL 访问。对条目调用 `getFile()` 会失败，通过流仍能读取 UTF-8 |
| `springResourcePatternLab` | `spring/context/SpringResourcePatternLesson` | 对比 `classpath:` 查找第一份索引与 `classpath*:` 批量匹配目录和 JAR 里的同名文件 |
| `springBindingLab` | `spring/config/SpringConfigurationBindingLesson` | `750ms` 覆盖 `2s` 并转成 `Duration`，高优先级错误值触发绑定异常 |
| `springCollectionBindingLab` | `spring/config/SpringCollectionBindingLesson` | 高优先级列表整体替换默认列表。Map 可跨配置源合并键和键下的字段 |
| `springConditionalConverterLab` | `spring/validation/SpringConditionalConverterLesson` | 同类型字段中，仅有注解的字段启用转换器。`java-25` 转成结构化课程编号，`JAVA-XX` 产生类型错误 |
| `springValuePlaceholderLab` | `spring/config/SpringValuePlaceholderLesson` | 用 `@Value` 注入默认值与表达式结果。宽松解析保留未解析的占位符，严格解析会在启动时失败 |
| `springBootPropertiesLab` | `spring/config/SpringBootPropertiesLesson` | 注册构造器绑定的配置 Bean，观察默认值和局部覆盖。无效的嵌套重试次数导致启动失败 |
| `springDynamicPropertyLab` | `spring/config/SpringDynamicPropertyLesson` | 用 TestContext 验证动态属性按需读取、覆盖静态测试属性，并在后续解析时反映新的供应值 |
| `springExpressionLab` | `spring/config/SpringExpressionLesson` | 用 SpEL 读取属性、变量并筛选投影。语法错在解析时报错，属性缺失在求值时报错 |
| `springConditionalLab` | `spring/config/SpringConditionalBeanLesson` | 缺失或 false 都不注册 Bean。布尔开关拼成 `treu` 时，未指定 `havingValue` 的条件照样匹配 |
| `springProfileLab` | `spring/config/SpringProfileLesson` | `dev & !readonly` 只在开发且非只读时匹配。只激活无关的 `metrics` 也会使 `default` 停用 |
| `springAutoConfigurationLab` | `spring/config/SpringAutoConfigurationLesson` | 用真实审计 Starter 验证属性开关、用户 Bean 让默认实现退让，以及缺少可选类时的行为 |
| `springBeanMethodsLab` | `spring/config/SpringBeanMethodsLesson` | 对照配置类开关。关闭方法代理后，直接调用 `@Bean` 方法会创建另一个对象，用方法参数注入仍得到容器单例 |
| `springPostProcessorLab` | `spring/lifecycle/SpringPostProcessorLesson` | 先修改 Bean 定义，然后构造对象、注入属性，并依次观察初始化前后的回调 |
| `springBeanRegistryLab` | `spring/lifecycle/SpringBeanRegistryLesson` | 先动态注册目录 Bean，再由工厂处理器修改构造参数，最后实例化并注入单例 |
| `springSmartLifecycleLab` | `spring/lifecycle/SpringSmartLifecycleLesson` | 按 phase 由小到大启动，关闭顺序相反。显式依赖优先于 phase，非自动组件可手动启动 |
| `springStartupTimelineLab` | `spring/lifecycle/SpringStartupTimelineLesson` | 比对 Bean 实例化和自定义启动步骤的父子 ID，观察快照与取出后清空缓冲的区别 |
| `springSmartSingletonLab` | `spring/lifecycle/SpringSmartSingletonLesson` | 常规单例全部初始化后执行容器启动回调。稍后创建的延迟单例只执行自身的初始化 |
| `springProxyLab` | `spring/aop/SpringProxyLesson` | 比较 JDK 接口代理和类代理。外部会拦截，自调用与类代理的 final 方法会绕过拦截器 |
| `springAdviceOrderLab` | `spring/aop/SpringAdviceOrderLesson` | `@Order` 数字小的切面先进入、后退出。目标抛错时，内外两层仍按逆序执行清理 |
| `auditLogLab` | `spring/auditlog/AuditLogLearningDemo` | 对照项目的审计注解和代理行为，再进入[数据库与事务实验](database-transaction-labs.md) |
| `springCacheLab` | `spring/cache/SpringCacheLesson` | 对比缓存命中、键失效和 `@CachePut` 刷新。用 `unless` 根据返回值决定是否写缓存 |
| `springSynchronizedCacheLab` | `spring/cache/SpringSynchronizedCacheLesson` | 两个并发查询同时到达同一个缓存键时，仅一次调用读取源数据，两方共享结果 |
| `springTransactionAwareCacheLab` | `spring/cache/SpringTransactionAwareCacheLesson` | 普通 `put` 在事务提交后才写入，回滚时跳过。对照立即生效的 `putIfAbsent` |
| `springAsyncLab` | `spring/async/SpringAsyncLesson` | 对比代理调用、自调用、Future 中的业务异常和线程池达到容量时的提交拒绝 |
| `springTaskDecoratorLab` | `spring/async/SpringTaskDecoratorLesson` | 提交时捕获请求上下文，任务结束或失败时恢复工作线程原值 |
| `springCronLab` | `spring/async/SpringCronLesson` | 用固定时钟计算工作日计划。慢任务结束后，按完成时间推算会跳过错过的时间，按计划时间推算可补跑 |
| `springTaskSchedulerLab` | `spring/async/SpringTaskSchedulerLesson` | 到期任务由调度线程执行，另一个未到期任务取消后从队列中移除 |
| `springRetryLab` | `spring/resilience/SpringRetryLesson` | 最多重试两次，首次加重试共三次。暂时性失败可以恢复，参数错误立即抛出 |
| `springRetryIdempotencyLab` | `spring/resilience/SpringRetryIdempotencyLesson` | 写入成功但回复丢失时，直接重试会产生重复记录。幂等键让重试复用旧回执，并拒绝同键的不同内容 |
| `springJdbcQueryLab` | `spring/jdbc/SpringJdbcQueryLesson` | 使用 RowMapper 映射结果，比较单行和批量查询。重复主键转换为 Spring 的 `DuplicateKeyException` |
| `springJdbcAggregateLab` | `spring/jdbc/SpringJdbcAggregateLesson` | 从一对多的三行结果组装两个订单。LEFT JOIN 中没有明细的订单保留空列表 |
| `springJdbcClientLab` | `spring/jdbc/SpringJdbcClientLesson` | 用命名参数插入课程并取得生成的 ID。按键查询返回 record 或空 Optional，多行则报错 |
| `springJdbcBatchLab` | `spring/jdbc/SpringJdbcBatchLesson` | 查看每条插入的更新计数。后续记录违反主键约束后，事务回滚撤销已经执行的插入 |
| `springTransactionEventLab` | `spring/transaction/SpringTransactionEventLesson` | H2 只保留已提交的订单。监听器按提交或回滚触发，事务外发布需要显式启用 fallback |
| `springSavepointCallbacksLab` | `spring/transaction/SpringSavepointCallbacksLesson` | 观察 NESTED 回滚到保存点时的回调。外层仍可提交，整笔回滚时不会执行提交回调 |
| `springRetryTransactionLab` | `spring/transaction/SpringRetryTransactionLesson` | 让重试 Bean 调用事务 Bean。第一次写入后抛异常，第二次从空表开始并只提交一行 |
| `springMvcRequestLab` | `spring/mvc/SpringMvcRequestLesson` | 合法请求发布事件。校验失败和 JSON 解析失败各有不同的 400 异常，错误的 Content-Type 返回 415。用 Advice 输出带字段名的 `ProblemDetail` |
| `springMultipartRequestLab` | `spring/mvc/SpringMultipartRequestLesson` | 同一 multipart 请求分别绑定 JSON 元数据和文件。缺少文件返回 400，部件类型错误返回 415 |
| `springResponseBodyAdviceLab` | `spring/mvc/SpringResponseBodyAdviceLesson` | 在 Jackson 写出之前为标注的 JSON 加上 `data` 层，其他 JSON 和纯文本保持原结构 |
| `springMvcNegotiationLab` | `spring/mvc/SpringMvcNegotiationLesson` | 同一路径可返回 JSON 或 UTF-8 纯文本。`Accept` 的权重影响选择，仅接受 XML 时得到 406 |
| `springLocaleNegotiationLab` | `spring/mvc/SpringLocaleNegotiationLesson` | 按 `Accept-Language` 权重选择语言，逐一验证地区匹配、通用语言和默认语言 |
| `springFlashAttributesLab` | `spring/mvc/SpringFlashAttributesLesson` | POST 返回 303，编号进入重定向 URL。提示只在同会话中首次匹配的 GET 上出现 |
| `springPathPatternLab` | `spring/mvc/SpringPathPatternLesson` | 固定路径优先于单段变量，单段变量优先于剩余路径捕获。剩余路径可以跨多段或为空 |
| `springMatrixVariableLab` | `spring/mvc/SpringMatrixVariableLesson` | 按路径段分别绑定同名版本参数，并区分查询参数、重复值和缺少必需参数 |
| `springArgumentResolverLab` | `spring/mvc/SpringArgumentResolverLesson` | 用请求头构造强类型版次参数，普通查询参数照常绑定。请求头缺失或格式非法时返回 400 |
| `springMvcRequestChainLab` | `spring/mvc/SpringMvcRequestChainLesson` | 观察 Filter、两个拦截器和 Controller 的顺序。后一个拦截器短路时，前一个仍执行完成回调 |
| `springExceptionResolutionLab` | `spring/mvc/SpringExceptionResolutionLesson` | 同一 Advice 内外层异常优先，返回 500。新增高优先级 Advice 后，它先匹配第二层原因并返回 404 |
| `springRequestScopeLab` | `spring/mvc/SpringRequestScopeLesson` | 两个请求复用同一控制器，各自创建并销毁请求对象。请求外调用作用域代理会失败 |
| `springInitBinderLab` | `spring/mvc/SpringInitBinderLesson` | 仅绑定指定的表单字段，按 `dd/MM/uuuu` 严格解析日期。2028 年的闰日通过，2027 年的同一天返回 400 |
| `springAliasForLab` | `spring/mvc/SpringAliasForLesson` | 由组合注解的两个别名覆盖 GET 路径。Spring MVC 使用该路径，两个别名值冲突时合并失败 |
| `springDeferredResultLab` | `spring/mvc/SpringDeferredResultLesson` | 初次请求进入异步状态，后台线程完成结果后再分派。成功返回 200，后台异常由 Advice 转成 503 |
| `springConditionalGetLab` | `spring/mvc/SpringConditionalGetLesson` | ETag 匹配时返回无正文的 304，版本改变后携旧 ETag 请求会得到 200 和新版正文 |
| `springHttpRangeLab` | `spring/mvc/SpringHttpRangeLesson` | 完整资源返回 200，指定范围和后缀范围返回 206，超界请求返回 416 和资源总长度 |
| `springHttpMethodsLab` | `spring/mvc/SpringHttpMethodsLesson` | 在本地 Tomcat 验证 HEAD 复用 GET 元数据但无正文，OPTIONS 返回 `Allow`，未映射的 DELETE 返回 405 |
| `springJacksonJsonLab` | `spring/http/JacksonJsonLesson` | 使用 `TypeReference` 把数组转为有类型的集合。区分 JSON 缺字段和显式 null，比较未知字段的兼容与严格模式 |
| `springRestClientLab` | `spring/http/SpringRestClientLesson` | 用 URI 模板编码查询词、读取 JSON。404 可保留 HTTP 异常或转成领域异常，声明式接口可复用同一客户端 |
| `springDataBindingLab` | `spring/validation/SpringDataBindingLesson` | 表单状态字段被抑制。日期转型失败为 `typeMismatch`，空白姓名校验失败为 `NotBlank` |
| `springDataBinderGrowthLab` | `spring/validation/SpringDataBinderGrowthLesson` | 自动增长上限为 2 时可创建索引 1，拒绝创建索引 2。已有索引仍可更新 |
| `springMethodValidationLab` | `spring/validation/SpringMethodValidationLesson` | 草稿可以暂缺作者，发布要求标题和作者都存在。服务方法由代理校验，直接 new 得到的对象不执行校验 |
| `springCrossFieldValidationLab` | `spring/validation/SpringCrossFieldValidationLesson` | 类级约束比较开始和结束日期，将日期倒序错误关联到结束字段。缺值由 `@NotNull` 报告 |
| `springValidationSequenceLab` | `spring/validation/SpringValidationSequenceLesson` | 对比并列校验组和 `@GroupSequence`。必填检查失败时跳过容量检查 |

```powershell
.\gradlew.bat :kuma-project:kuma-project-lab:springContextLab
.\gradlew.bat :kuma-project:kuma-project-lab:javaSpringLabs
```

`javaSpringLabs` 批量运行两张进阶表中的实验，每课仍在独立 JVM 中执行。全部可以在本机运行，Spring JDBC 和事务课使用临时 H2 数据库。

`javaStructuredConcurrencyLab` 由 Gradle 在编译和运行时启用预览功能。直接用 `java` 运行该类时需加 `--enable-preview`。

`javaPathOperationsLab` 只操作路径值。尤其注意 `resolve` 遇到绝对路径会直接采用它，而 `normalize` 只处理路径组件，解析真实路径时还要考虑符号链接。[JDK Path 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/nio/file/Path.html)

`springGenericEventLab` 中的两次发布共享同一个运行时事件类。事件通过 `ResolvableTypeProvider` 将负载类型提供给 Spring，监听器才能按泛型签名匹配。[Spring 泛型事件文档](https://docs.spring.io/spring-framework/reference/core/beans/context-introduction.html#context-functionality-events-generics)

`javaStreamWindowLab` 中的 `gather` 是中间操作，可以把每个窗口交给后续的 `map`。如果平均值必须基于完整窗口，计算前还需要检查窗口长度，因为短输入也会产生窗口。[JDK Gatherers 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/stream/Gatherers.html)

`springExceptionResolutionLab` 将同一个包装异常交给两套 MockMvc 配置。同一个 Advice 内，外层异常匹配优先。存在多个 Advice 时，Spring 会先按顺序检查优先级高的 Advice，该 Advice 可以用内层原因匹配。[Spring MVC 异常匹配文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-exceptionhandler.html)

`javaFlightRecorderLab` 用 `begin`、`end` 标记时间，再调用 `commit` 提交事件。程序停止录制后导出文件，用 `RecordingFile` 按事件名读取字段。[JDK Recording 文档](https://docs.oracle.com/en/java/javase/25/docs/api/jdk.jfr/jdk/jfr/Recording.html)

`springStartupTimelineLab` 在本地注解容器刷新前安装 Spring Boot 的缓冲记录器。父步骤 ID 将自定义的索引步骤关联到 Bean 实例化，快照可以反复读取，取出时间线会移除已记录的数据。[Spring Boot 启动记录器文档](https://docs.spring.io/spring-boot/api/java/org/springframework/boot/context/metrics/buffering/BufferingApplicationStartup.html)

`javaCleanerLab` 由 `close()` 主动调用 `Cleanable.clean()`，所以实验无需等待垃圾回收。清理动作只持有释放槽位所需的计数器，避免捕获被清理的对象。[JDK Cleaner 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/ref/Cleaner.html)

`springRequestScopeLab` 让单例持有作用域代理。请求一返回 `1:1,1:2`，请求二返回 `2:1,2:2`，每次响应完成后都执行该请求对象的 `@PreDestroy`。[Spring Bean 作用域文档](https://docs.spring.io/spring-framework/reference/core/beans/factory-scopes.html)

`javaZipFileSystemLab` 使用两种路径。外层 `lessons.zip` 属于主机文件系统，`/lessons/java.txt` 属于打开后的 ZIP 文件系统。旧条目路径在关闭后会抛出 `ClosedFileSystemException`，重新打开时需重新取得条目路径。[JDK ZIP 文件系统文档](https://docs.oracle.com/en/java/javase/25/docs/api/jdk.zipfs/module-summary.html)

`springFallbackBeanLab` 用三个容器分别观察只有一个备用 Bean、一个普通 Bean 加一个备用 Bean、两个备用 Bean 三种场景。同一容器中的单值选择、限定名和集合注入可以得到不同结果。[Spring Primary 与 Fallback 文档](https://docs.spring.io/spring-framework/reference/core/beans/annotation-config/autowired-primary.html)

`javaWatchServiceLab` 每次消费后用 `reset()` 让监听键能再次入队。收到 `OVERFLOW` 表示可能丢失了事件，依赖完整目录状态的应用应重新扫描。[JDK WatchService 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/nio/file/WatchService.html)

`springInitBinderLab` 将自定义编辑器限定到 `enrollment` 表单的日期字段。编辑器用 `IllegalArgumentException` 表达日期转换失败，Spring 将其记录为 `typeMismatch`。控制器从紧跟模型属性参数的 `BindingResult` 读取错误并返回 400。[Spring MVC InitBinder 文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-initbinder.html)

`javaVarHandleArrayLab` 用数组和下标确定操作位置。`compareAndSet` 报告是否更新，`compareAndExchange` 返回当时的值，该值等于预期值时表明更新成功。[JDK VarHandle 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/invoke/VarHandle.html)

`springAliasForLab` 中的 `value` 和 `route` 都覆盖 `@RequestMapping.path`，因此成为隐式别名。原生反射仍读取声明值，用 `MergedAnnotations` 才能看到合并后的属性。[Spring AliasFor 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/core/annotation/AliasFor.html)

`javaFlowDemandLab` 用直接执行器固定回调时机，每一阶段都能立即观察。发布器关闭表示后续不能再提交，之前已进入缓冲的项目仍按订阅需求交付。[JDK SubmissionPublisher 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/SubmissionPublisher.html)

`springDeferredResultLab` 在 MockMvc 中先验证请求进入异步状态，再由后台线程补上结果，最后调用 `asyncDispatch` 检查最终响应。再次设置结果会返回 `false`，已接受的结果仍用于生成响应。[Spring MockMvc 异步请求文档](https://docs.spring.io/spring-framework/reference/testing/mockmvc/hamcrest/async-requests.html)

`javaInheritableThreadLocalLab` 在构造子线程后、启动前修改父线程的值，从而验证继承发生在构造时。单线程池的工作线程只在首次创建时继承，后续任务沿用当时的值。[JDK InheritableThreadLocal 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/InheritableThreadLocal.html)

`springSmartSingletonLab` 记录每个 Bean 自己的 `afterPropertiesSet()` 和预实例化完成后的 `afterSingletonsInstantiated()`。刷新后首次获取延迟单例，只会出现该 Bean 自身的初始化记录。[Spring SmartInitializingSingleton 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/beans/factory/SmartInitializingSingleton.html)

`javaSplittableRandomLab` 在提交任务前按固定顺序调用 `split()`。每个工作线程只使用自己的生成器，输出可与单线程基准逐项比较。[JDK SplittableRandom 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/SplittableRandom.html)

`springConditionalConverterLab` 先按类型对查找转换器，再由 `matches()` 检查目标字段的注解。编号类型包含主题和版号两个组件，让示例可以单独观察这条转换路径。[Spring 类型转换文档](https://docs.spring.io/spring-framework/reference/core/validation/convert.html)

`javaExchangerLab` 成功交换时，双方都能看到对方调用前写入的数据。示例将可变列表交给另一方后只访问收到的列表。[JDK Exchanger 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/Exchanger.html)

`springJdbcClientLab` 用 `GeneratedKeyHolder` 收集插入时生成的键，再用 `query(Lesson.class).optional()` 验证零行、一行和多行三种结果。[Spring JdbcClient 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/jdbc/core/simple/JdbcClient.html)

`javaChildProcessLab` 用标准输入控制子进程何时退出。`ProcessHandle.onExit()` 提供退出通知，退出码和标准输出仍通过 `Process` 获取。[JDK ProcessHandle 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/ProcessHandle.html)

`springLocaleNegotiationLab` 同时注册加拿大法语和通用法语，分别验证按权重选择 `fr-CA` 和从 `fr-FR` 回退至 `fr`。响应声明 `Content-Language`，并通过 `Vary: Accept-Language` 告知缓存需要按请求语言区分响应。[Spring MVC LocaleResolver 文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-servlet/localeresolver.html)

`javaBase64VariantsLab` 比较相同字节的三种编码方式。URL 编码可省略填充，MIME 编码默认用 CRLF 在 76 个字符处折行。解码时应选择与输入格式匹配的解码器。[JDK Base64 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Base64.html)

`springBeanRegistryLab` 故意先添加普通工厂后置处理器。容器仍先执行定义注册回调，所以普通工厂后置处理器能看到新定义并修改它，而此时目录对象还没创建。[Spring BeanDefinitionRegistryPostProcessor 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/beans/factory/support/BeanDefinitionRegistryPostProcessor.html)

`javaUriResolutionLab` 将 `java` 分别解析到 `/lessons/java` 和 `/java`，差异来自基址的尾斜杠。`getRawPath()` 保留百分号转义，`getPath()` 返回解码后的路径。[JDK URI 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/net/URI.html)

`springFlashAttributesLab` 用 `addAttribute` 传递 URL 查询参数，用 `addFlashAttribute` 传递一次性提示。重定向目标的路径和查询参数用于匹配，响应刷新时提示已经被消费。[Spring MVC Flash 属性文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/flash-attributes.html)

`javaCheckedListLab` 给列表包装运行时写入检查。要让写入都接受检查，需要把该视图交给写入方，并控制底层列表引用的使用。[JDK Collections 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Collections.html#checkedList(java.util.List,java.lang.Class))

`springPathPatternLab` 用同一个 URL 前缀注册三种模式。访问 `latest` 命中固定路径，访问 `java` 捕获单段变量，访问 `java/streams` 用 `{*tail}` 读取剩余路径。[Spring MVC 请求映射文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-requestmapping.html)

`javaFileTreeVisitorLab` 在 `preVisitDirectory()` 返回 `SKIP_SUBTREE` 来跳过草稿目录。实验只比较同一目录的回调先后，因为并列目录的遍历顺序取决于文件系统。[JDK FileVisitor 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/nio/file/FileVisitor.html)

`springHttpRangeLab` 从控制器返回状态为 200 的 `ResponseEntity<Resource>`，再由 Spring MVC 根据请求的 `Range` 处理响应。`bytes=2-5` 返回 `2345`，`bytes=-2` 返回最后两个字节。超界时的 `Content-Range` 为 `bytes */10`。[Spring MVC Range 文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-range.html)

`javaCollatorLab` 对相同输入分别应用英语和瑞典语规则，得到 `[a, ä, z]` 和 `[a, z, ä]`。排序键应使用同一个比较器生成。[JDK Collator 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/text/Collator.html)

`springSynchronizedCacheLab` 在第一个源加载完成前确认两个请求都进入 `ConcurrentMapCache`，再放行加载并检查次数。`sync=true` 的同步能力取决于缓存实现。[Spring 同步缓存文档](https://docs.spring.io/spring-framework/reference/integration/cache/annotations.html#cache-annotations-cacheable-synchronized)

`javaTemporalAdjustersLab` 在周一调用 `nextOrSame(MONDAY)` 会保留当天，`next(MONDAY)` 则跳到下周。`dayOfWeekInMonth(5, MONDAY)` 可以跨月，需要限制在当月时应检查返回日期。[JDK TemporalAdjusters 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/temporal/TemporalAdjusters.html)

`springConditionalEventLab` 在条件表达式里用 `#a0` 引用第一个参数。只有通过条件的课程才生成索引事件。示例使用同步监听器，Spring 会发布索引监听器返回的对象。[Spring 应用事件文档](https://docs.spring.io/spring-framework/reference/core/beans/context-introduction.html#context-functionality-events-annotation)

`javaPhaserTimeoutLab` 将 `arrive()` 和 `awaitAdvanceInterruptibly()` 分开。后者超时后，当前阶段和参与者数量保持原值，已记录的到达仍计入阶段。[JDK Phaser 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/Phaser.html)

`springValidationSequenceLab` 先在两个普通组中校验相同输入，再用 `@GroupSequence` 指定先查必填字段、再查容量。组顺序按组短路，错误仍通过 Spring 的字段绑定结果读取。[Jakarta Bean Validation 分组顺序](https://jakarta.ee/specifications/bean-validation/3.0/jakarta-bean-validation-spec-3.0.html#constraintdeclarationvalidationprocess-groupsequence)

`javaFutureTimeoutLab` 用三个独立阶段观察超时。限时 `get` 只限制调用者的等待，`orTimeout` 在到期时使原 Future 异常完成。先 `copy()` 再设置回退，可以让消费方超时后取缓存值，其他调用方仍能读取源结果。[JDK CompletableFuture 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/CompletableFuture.html)

`springJdbcBatchLab` 在 H2 批次执行失败后先从事务内检查数据，此时能看到第一条写入。让异常离开 `TransactionTemplate` 后，再检查该行已回滚。批量调用提供批次提交接口，事务决定这些写入能否一起提交。[Spring JDBC 批量操作文档](https://docs.spring.io/spring-framework/reference/data-access/jdbc/advanced.html#jdbc-batch)

`javaDoubleOrderingLab` 用两个不同的位模式构造 NaN。原始比较中 NaN 与 NaN 不相等，`Double.equals()` 会把它们视为相等。自然排序同时区分正零与负零，并把 NaN 排在正无穷大之后。[JDK Double 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Double.html)

`springHttpMethodsLab` 运行在只监听本机回环地址的 Tomcat 中。这样客户端可以观察实际的 HEAD 响应，内容长度仍为 14，收到的正文长度为 0。OPTIONS 则从匹配的控制器方法计算 `Allow`。[Spring MVC 请求映射文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-requestmapping.html)

`javaSequencedMapLab` 通过 `reversed()` 操作同一份映射。`firstEntry()` 返回独立的条目快照。按键排序的 `TreeMap` 支持顺序访问，但拒绝显式指定插入位置。[JDK SequencedMap 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/SequencedMap.html)

`springCollectionBindingLab` 中，列表从 `[java, spring]` 变为 `[jdbc]`。Map 的 `catalog` 条目只覆盖超时并保留原地区，同时保留 `audit` 并加入 `metrics`。[Spring Boot 配置集合合并文档](https://docs.spring.io/spring-boot/reference/features/external-config.html#features.external-config.typesafe-configuration-properties.merging-complex-types)

`javaUtf8ChunkDecoderLab` 在汉字的字节序列中间切分输入。调用 `compact()` 保留解码器尚未消耗的字节，接上下一块后恢复完整字符。最后一块用 `endOfInput=true`，使截断的内容能被报告为格式错误。[JDK CharsetDecoder 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/nio/charset/CharsetDecoder.html)

`springMultipartRequestLab` 用 `@RequestPart` 按名称读取部件，JSON 转换器根据该部件自己的 `Content-Type` 决定是否读取。MockMvc 提供已构造好的 multipart 部件，实验覆盖控制器参数绑定和错误响应。[Spring MVC multipart 文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/multipart-forms.html)

`javaPropertiesEncodingLab` 中，`load(InputStream)` 按 ISO-8859-1 读取，而 `load(Reader)` 使用调用方提供的字符解码。默认值可通过 `getProperty()` 取得，即使实例自身的 `keySet()` 中没有那个键。[JDK Properties 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Properties.html)

`springResponseBodyAdviceLab` 的 `supports()` 同时检查方法标记和已选中的转换器。确认会用 Jackson 写出后，`beforeBodyWrite()` 才返回新的包装对象，纯文本继续由字符串转换器处理。[Spring ResponseBodyAdvice 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/servlet/mvc/method/annotation/ResponseBodyAdvice.html)

`javaCollectorsLab` 用同一个数量条件比较两条管道。分组前过滤时，文具组消失。用 `groupingBy` 的下游 `Collectors.filtering` 时，文具组仍存在，计数是 0。[JDK Collectors 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/stream/Collectors.html)

`springDataBinderGrowthLab` 先让绑定器为 `lessons[1].title` 自动补齐列表，再尝试越过扩展上限。上限约束创建缺失元素，已经存在的元素仍可绑定。[Spring DataBinder 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/validation/DataBinder.html)

`javaLongAccumulatorLab` 使用 `Long::max` 聚合两批负数。以 `Long.MIN_VALUE` 为单位元时得到 `-3`，以 `0` 开始会得到输入中没有的 `0`。两个工作线程结束后才执行 `getThenReset()`。[JDK LongAccumulator 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/atomic/LongAccumulator.html)

`springCacheLab` 的 `@CachePut` 使用与查询相同的键，把去掉首尾空格的返回值写回缓存。方法返回 `null` 时，`unless` 跳过写入，查询继续命中已有值。[Spring 缓存注解文档](https://docs.spring.io/spring-framework/reference/integration/cache/annotations.html)

`javaOptionalDateTimeFormatLab` 把日期之后的时间和秒分别做成可选段，用 `parseDefaulting()` 填补缺少的时间字段。可选段内的时和分仍需一起出现，例如 `2028-02-29T09` 会解析失败。[JDK DateTimeFormatterBuilder 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/time/format/DateTimeFormatterBuilder.html)

`springResourcePatternLab` 用独立类加载器提供一个目录和一个 JAR。通配符放在固定目录之后，使两个位置中的同名文件都可匹配。示例关闭该解析器的 JAR 缓存，便于关闭类加载器后清理临时归档。[Spring PathMatchingResourcePatternResolver 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/core/io/support/PathMatchingResourcePatternResolver.html)

`javaTransferQueueLab` 在消费方取走数据前观察到 `transfer()` 仍在等待。该操作确认元素已被接收，接收方后续处理的完成需要另外协调。[JDK LinkedTransferQueue 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/LinkedTransferQueue.html)

`springMatrixVariableLab` 用 `pathVar` 指定同名参数来自哪个路径段，课程版本、章节版本和查询版本分别得到 25、2 和 99。章节标签同时支持逗号分隔和重复键。[Spring MVC 矩阵变量文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/matrix-variables.html)

`javaReferenceQueueLab` 在操作期间保持原对象强可达，因此可以独立观察显式 `clear()` 和 `enqueue()`。两者都会让弱引用的 `get()` 返回空值，后者会把引用对象放进队列。[JDK Reference 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/ref/Reference.html)

`springDynamicPropertyLab` 用 `@DynamicPropertySource` 为测试上下文注册一个供应函数。测试直接向 `Environment` 请求属性，因此每次解析时都可取到供应函数当时的值。[Spring TestContext 动态属性文档](https://docs.spring.io/spring-framework/reference/testing/testcontext-framework/ctx-management/dynamic-property-sources.html)

`javaStampedLockConversionLab` 在另一名读者持锁时验证升级失败，释放另一把读锁后再次升级。转换失败要继续持有原戳，转换成功后用新戳读取或释放锁。[JDK StampedLock 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/locks/StampedLock.html)

`springTransactionAwareCacheLab` 在真实 H2 事务内同时读取数据库和缓存，观察 `put` 从提交前保留旧值到提交后刷新。需要立即返回结果的 `putIfAbsent` 会直接调用底层缓存。[Spring 事务感知缓存文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/cache/transaction/TransactionAwareCacheDecorator.html)

`javaExactArithmeticLab` 中，两个 50,000 相乘的正确结果是 2,500,000,000，已超出 `int`。在乘法前扩大操作数可保留结果，`multiplyExact` 和 `toIntExact` 可检测各自的越界情况。[JDK Math 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Math.html)

`springArgumentResolverLab` 由 `supportsParameter()` 明确限定参数类型和注解，由 `resolveArgument()` 验证请求头。解析失败发生在控制器方法执行之前。[Spring HandlerMethodArgumentResolver 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/method/support/HandlerMethodArgumentResolver.html)

`javaCopyOnWriteListLab` 先取得迭代器，再让工作线程替换列表内容。旧迭代器读取创建时的快照，当前内容要通过新的迭代器取得。[JDK CopyOnWriteArrayList 文档](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/CopyOnWriteArrayList.html)

`springAsyncLab` 固定一个执行线程和两个队列位置。饱和时提交会立即抛出 `TaskRejectedException`，而已接受任务的业务异常可从 `Future` 中读取。队列腾出空间后又能接受新任务。[Spring ThreadPoolTaskExecutor 文档](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/scheduling/concurrent/ThreadPoolTaskExecutor.html)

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
