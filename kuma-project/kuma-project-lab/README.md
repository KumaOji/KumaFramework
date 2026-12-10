# KumaFramework Test Lab

这是一个独立的测试实验项目，用于集中保存框架和业务技术验证代码，避免临时测试污染正式业务模块。

实验以机制假设、可控执行交错、故障注入、真实观测证据和结果断言组织。每项说明成立条件、失败边界与设计取舍；完整场景用于串联机制，单项入口用于定位问题和对照验证。基础操作保留为前置环节，不把接口可达或一次成功运行当作架构保证。

## 启动方式

与 Blog / UAA 相同：从 Nacos 拉配置，本机地址写在 `bootstrap-local.yml`。

1. WSL 里 Nacos 已起来（`nacos-external` → `172.23.89.45:8848`）。
2. 复制 `src/main/resources/bootstrap-local.yml.example` 为 `bootstrap-local.yml`（已被 gitignore）。
3. 确认其中是 `SPRING_CLOUD_NACOS_SERVER_ADDR: 172.23.89.45:8848`。
4. 启动 `LabApplication`（profile 默认 `dev`）。

会依次加载：

- `kuma-shared-dev.yaml`（共享中间件变量）
- `kuma-cloud-lab-dev.yaml`（端口、数据源、Redis、Kafka、Lab 实验项；仓库镜像在 `.nacos-tmp/local/base/`）
- `bootstrap-local.yml`（只覆盖 Nacos 地址）

本地没有 `application.yml`。改配置改 Nacos 里的 `kuma-cloud-lab-dev.yaml`，再执行 `scripts/publish-nacos-dev.sh`。

## 日志

Lab 使用框架 `kuma-boot-starter-logger` 的默认 Logback 配置。文件日志默认写入用户主目录下的 `logs/kuma-cloud-lab/`，可通过 `logging.file.path`（环境变量 `LOGGING_FILE_PATH`）调整。

## 实验教程

运行命令、环境要求和预期结果见各专题教程。

- [Java 语法与对象基础](../../kuma-fronted-console/renderer/lab-guides/java-basics-labs.md)
- [Java 锁与并发](../../kuma-fronted-console/renderer/lab-guides/java-concurrency-labs.md)
- [运行时与资源](../../kuma-fronted-console/renderer/lab-guides/runtime-resource-labs.md)
- [数据库操作与事务](../../kuma-fronted-console/renderer/lab-guides/database-transaction-labs.md)
- [PostgreSQL MVCC、行锁与表锁](../../kuma-fronted-console/renderer/lab-guides/postgresql-mvcc-lock-labs.md)
- [MySQL、Redis 与线程池进阶实验](../../kuma-fronted-console/renderer/lab-guides/advanced-labs.md)
- [日志审计](../../kuma-fronted-console/renderer/lab-guides/audit-log-labs.md)
- [Elasticsearch](../../kuma-fronted-console/renderer/lab-guides/elasticsearch-labs.md)
- [可观测性中间件](../../kuma-fronted-console/renderer/lab-guides/monitoring-middleware-labs.md)
- [OpenTelemetry 与 SkyWalking](../../kuma-fronted-console/renderer/lab-guides/observability-labs.md)
- [各版本 JDK 功能](../../kuma-fronted-console/renderer/lab-guides/jdk-version-labs.md)
- [Socket 与 HTTP Session](../../kuma-fronted-console/renderer/lab-guides/socket-session-labs.md)
- [Webhook、TCP 与 UDP](../../kuma-fronted-console/renderer/lab-guides/network-labs.md)
- [Java 内存与 Linux 用户态 / 内核态](../../kuma-fronted-console/renderer/lab-guides/memory-labs.md)

## 源码目录

以下路径相对于 `src/main/java/com/kuma/cloud/lab`。按实验主题查找源码，每个主题的 HTTP 控制器和运行实现都可以在该主题目录里找到。控制台使用原有 HTTP 路径，终端课程继续用原来的 Gradle 任务和课程参数。

| 主题 | 源码位置 |
| --- | --- |
| Java 语法、对象、JDK 版本和 JVM | `javacore/basics`、`javacore/jdk`、`javacore/jvm` |
| Java 文件读写 | `javacore/io`，由 `javacore` 的 HTTP 入口调用 |
| Java 与 C 互操作 | `jni`，C 源码在 `src/main/c` |
| 线程、Future、volatile、锁与线程池 | `concurrent`、`concurrent/lock`、`concurrent/pool` |
| TCP/UDP、Socket 生命周期、HTTP Webhook 和 Session | `network/socket`、`network/http/webhook`、`network/http/session` |
| Spring IOC、生命周期、事件与 AOP 审计 | `spring`、`spring/auditlog` |
| JDBC、数据库事务和连接池 | `database`、`database/transaction`、`database/pool` |
| MySQL 语法、进阶实验和 Binlog | `mysql`、`mysql/binlog` |
| Redis 基础操作和进阶实验 | `redis` |
| 全文搜索与向量检索 | `search/elasticsearch`、`search/vector` |
| 链路追踪、监控组件、数据库观测 | `observability/tracing`、`observability/monitoring`、`observability/database` |
| Kafka 消息实验 | `kafka` |
| 布隆过滤器与雪花 ID | `algorithms/bloom`、`algorithms/snowflake` |
| Starter 探测 | `starter` |
| LeetCode 题解和运行入口 | `../leetcode` |

`LabApplication.java` 负责应用启动与 Starter 导入，`support` 放各主题共用的实验检查、报告和线程池清理代码。

## 并发与锁实验

实验代码位于 `src/main/java/com/kuma/cloud/lab/concurrent/lock/`，系统讲解写在代码注释中。
先阅读 `package-info.java` 中的实验路线，再直接运行 `LockLearningDemo.main()`。
示例仅依赖 JDK，无需启动 LabApplication、Nacos 或其他中间件。

按顺序阅读 `VolatileLesson`、`CasLesson`、`ReentrantLockLesson`、`AqsLesson`、
`CountDownLatchLesson`，每个实验都会检查结果，涵盖可见性、丢失更新、CAS 重试、ABA、
重入与超时、条件等待、自定义 AQS 独占锁，以及门闩完成通知和结果发布。
其中 AQS Mutex 是不可重入的示例实现；这些示例用于理解同步语义，不是性能基准。

## 事务测试

1. 在 MySQL 数据库执行 `src/main/resources/sql/transaction-test.sql`。
2. 按上文「启动方式」连上 Nacos 后启动 `LabApplication`。
3. 请求 `POST /api/lab/transaction/transfer`。

## MySQL Binlog

黑盒变更捕获需要 MySQL 开启 Row Binlog，MySQL 配置应包含：

```ini
[mysqld]
server-id=1
log-bin=mysql-bin
binlog-format=ROW
binlog-row-image=FULL
```

修改配置后需重启 MySQL。可使用以下 SQL 验证当前实例：

```sql
SHOW VARIABLES
WHERE Variable_name IN ('log_bin', 'binlog_format', 'binlog_row_image', 'server_id');
```

期望值为 `log_bin=ON`、`binlog_format=ROW`、`binlog_row_image=FULL`。

请求示例：

```json
{
  "fromAccountId": 1,
  "toAccountId": 2,
  "amount": 100,
  "failAfterDebit": false,
  "rollbackAfterExecution": true
}
```

返回结果包含是否回滚、修改行的前后快照，以及按执行顺序记录的 SQL、参数和影响行数。

Controller 不直接依赖 JDBC 实现，转账逻辑通过 `TransactionBlackBox` 黑盒协议执行。

## Redis 测试

1. 按上文「启动方式」连上 Nacos（`kuma-shared-dev.yaml` 已指向 WSL Redis `172.23.89.45:6379`）。
2. 启动 `LabApplication`。
4. 请求 `POST /api/lab/redis/scenario`，一次性验证 String / Hash / List / Set 与 TTL 行为。

手动测试示例：

```json
POST /api/lab/redis/string
{
  "key": "demo",
  "value": "hello",
  "ttlSeconds": 60
}
```

实验 key 默认带前缀 `lab:redis:`，避免污染业务数据。

## 向量数据库测试

基于 `kuma-boot-starter-data-vector` 的 `VectorStore` 抽象，默认使用内存实现（零外部依赖），也可切换为 Qdrant。

1. 启动 `LabApplication`（默认 `kuma.boot.data.vector.type=memory`）。
2. 请求 `POST /api/lab/vector/scenario`，一次性验证写入、相似度检索、元数据过滤与删除。

手动测试示例：

```json
POST /api/lab/vector/upsert
{
  "id": "doc-1",
  "content": "KumaFramework 向量检索实验",
  "metadata": {
    "source": "lab"
  }
}
```

```json
POST /api/lab/vector/search
{
  "query": "向量检索",
  "topK": 5,
  "minScore": 0.0
}
```

也可显式传入向量（维度需与配置一致，默认 4）：

```json
POST /api/lab/vector/search
{
  "queryVector": [0.9, 0.1, 0.0, 0.0],
  "topK": 3,
  "filter": {
    "category": "language"
  }
}
```

其他接口：

- `GET /api/lab/vector/status`：查看 provider、集合名与文档数量
- `DELETE /api/lab/vector/{id}`：按 ID 删除
- `DELETE /api/lab/vector/collection`：重置实验集合

切换 Qdrant 时，在 Nacos `kuma-cloud-lab-dev.yaml` 中修改：

```yaml
kuma:
  boot:
    data:
      vector:
        type: qdrant
        qdrant:
          host: localhost
          http-port: 6333
```

          http-port: 6333
```

## LeetCode 练习

题解、HTTP 接口和用例运行器统一位于 `src/main/java/com/kuma/cloud/leetcode/`。题解按四位题号分包（如 `p0001`），接口在 `controller`，题目和内置用例注册在 `config`。

1. 启动 `LabApplication`。
2. 查看题目列表：`GET /api/lab/leetcode/problems`
3. 运行全部内置测试：`POST /api/lab/leetcode/scenario`

### 入门题

以下六题从字符串和数组的基本操作练到双指针、集合去重和字符计数。每题包含中文解法注释、复杂度、JUnit 测试和内置用例。

| 题号 | 题目 | 方法 | `input` 示例 |
| --- | --- | --- | --- |
| 58 | [最后一个单词的长度](https://leetcode.com/problems/length-of-last-word/) | 从末尾跳过空格，再数单词中的字符 | `{"s":"learn Java  "}` |
| 66 | [加一](https://leetcode.com/problems/plus-one/) | 从个位逐位处理进位 | `{"digits":[2,9,9]}` |
| 26 | [删除有序数组中的重复项](https://leetcode.com/problems/remove-duplicates-from-sorted-array/) | 读指针扫描，写指针维护有效前缀 | `{"nums":[-2,-2,0,0,3]}` |
| 88 | [合并两个有序数组](https://leetcode.com/problems/merge-sorted-array/) | 比较两个数组末尾，从后向前写入 `nums1` | `{"nums1":[1,4,0,0],"m":2,"nums2":[2,5],"n":2}` |
| 217 | [存在重复元素](https://leetcode.com/problems/contains-duplicate/) | 用 `HashSet` 记录已见元素 | `{"nums":[4,5,6,4]}` |
| 242 | [有效的字母异位词](https://leetcode.com/problems/valid-anagram/) | 用长度为 26 的数组对比小写字母的出现次数 | `{"s":"baba","t":"aabb"}` |

运行第 26 题时，向 `POST /api/lab/leetcode/run/26` 发送 `{"input":{"nums":[-2,-2,0,0,3]}}`，返回的 `output` 为 `{"length":3,"nums":[-2,0,3]}`。第 88 题在 `output` 中返回合并后的 `nums1`。

### 其他练习

以下题目覆盖双指针、二分查找、贪心和动态规划：

| 题号 | 题目 | 难度 | 方法 | `input` 示例 |
| --- | --- | --- | --- | --- |
| 11 | 盛最多水的容器 | 中等 | 双指针 | `{"height":[1,8,6,2,5,4,8,3,7]}` |
| 33 | 搜索旋转排序数组 | 中等 | 二分查找 | `{"nums":[4,5,6,7,0,1,2],"target":0}` |
| 121 | 买卖股票的最佳时机 | 简单 | 历史最低价 | `{"prices":[7,1,5,3,6,4]}` |
| 198 | 打家劫舍 | 中等 | 滚动动态规划 | `{"nums":[2,7,9,3,1]}` |
| 704 | 二分查找 | 简单 | 闭区间二分 | `{"nums":[-1,0,3,5,9,12],"target":9}` |

例如运行第 33 题：`POST /api/lab/leetcode/run/33`，正文为
`{"input":{"nums":[4,5,6,7,0,1,2],"target":0}}`，结果索引为 `4`。
单题内置验证使用 `POST /api/lab/leetcode/problems/33/test`。

手动运行示例（第 1 题两数之和）：

```json
POST /api/lab/leetcode/run/1
{
  "input": {
    "nums": [2, 7, 11, 15],
    "target": 9
  }
}
```

其他接口：

- `GET /api/lab/leetcode/problems/{number}`：查看单题信息
- `POST /api/lab/leetcode/problems/{number}/test`：运行单题内置测试

新增一道题：复制 `p0001` 的 `Solution.java` 与 `SolutionTest.java` 目录，改名为对应题号包，并在 `LeetCodeBasicProblemRunnersConfiguration` 或 `LeetCodeStructureProblemRunnersConfiguration` 中注册 runner。

本地单元测试：

```bash
gradlew :kuma-project:kuma-project-lab:test
```

只运行一道题：

```bash
gradlew :kuma-project:kuma-project-lab:test --tests "com.kuma.cloud.leetcode.p0001.SolutionTest"
```

## Starter 测试

集中探测与验证 `kuma-boot-starter-*` 依赖是否引入、Bean 是否就绪，并对已注册探测器执行冒烟测试。

1. 启动 `LabApplication`。
2. 查看 Starter 目录：`GET /api/lab/starter/catalog`
3. 查看当前 classpath 已引入的 Starter：`GET /api/lab/starter/catalog/on-classpath`
4. 查看已注册探测器诊断结果：`GET /api/lab/starter/probes`
5. 一键场景测试：`POST /api/lab/starter/scenario`

单个 Starter 测试示例：

```text
GET  /api/lab/starter/kuma-boot-starter-core/diagnose
POST /api/lab/starter/kuma-boot-starter-cache-redis/smoke-test
```

扩展方式：在 `com.kuma.cloud.lab.starter.probe.impl` 下新增 `StarterProbe` 实现类即可自动注册。

默认已内置以下探测器：

- `kuma-boot-starter-common`
- `kuma-boot-starter-core`
- `kuma-boot-starter-web`
- `kuma-boot-starter-data-datasource`
- `kuma-boot-starter-cache-redis`
- `kuma-boot-starter-data-vector`
- `kuma-boot-starter-springdoc`

## JNI / C 语言测试

通过 JNI 调用 `src/main/c/lab_math.c` 中编译出的动态库，验证 Java 与 C 的互操作。

1. 编译 C 动态库：

```bash
./gradlew :kuma-project:kuma-project-lab:compileNative
```

Windows 优先使用本机 `gcc`；仅当系统未安装 GCC 时，构建才会自动下载便携版 TinyCC 到 `build/tools/tcc`。Linux / macOS 需本机安装 `gcc`。

2. 启动 `LabApplication`。
3. 请求 `POST /api/lab/jni/scenario`，一次性验证 add / multiply / greet / sumArray。

手动测试示例：

```json
POST /api/lab/jni/add
{
  "left": 21,
  "right": 21
}
```

```json
POST /api/lab/jni/greet
{
  "name": "KumaFramework"
}
```

IDE 直启时若提示找不到动态库，可先执行 `compileNative`，或在 VM options 中设置：

```text
-Djava.library.path=kuma-project/kuma-project-lab/build/native
```

## Kafka 测试

### 完整流程实验（异步，可逐步查询）

`POST /api/lab/kafka/scenario`，正文如下（需要 `kuma.lab.kafka.enabled=true`）：

```json
{
  "partitions": 3,
  "messageCount": 6,
  "replicationFactor": 1,
  "message": "Hello Kafka\n观察生产、消费和 offset 提交",
  "demonstrateRebalance": true
}
```

接口立即返回 `experimentId`、独立 `topic`、消费组和 `RUNNING` 状态；每秒调用
`GET /api/lab/kafka/experiments/{id}` 可获取实时 `steps`，直到 `SUCCEEDED` / `FAILED`。
每一步包含 `sequence`、`stage`、`operation`、`explanation`、时间、耗时和实际 `evidence`；
失败时保留已完成步骤和错误原因。`checks` 是根据实际 broker 返回结果计算的断言。

实验顺序：

1. 发现 cluster / broker / controller，创建独立的多分区 topic，读取 leader / replicas / ISR。
2. UTF-8 序列化，前两条相同 key 验证同分区，其余显式选择分区；记录真实发送确认的 partition、offset、timestamp 和字节数。
3. 手动 assign 分区并消费，记录 key / value / headers / partition / offset；对比本地 position 与尚未提交的 committed offset。
4. 关闭消费者并以相同 group 重新读取，验证未提交消息会再次出现。
5. 按每个分区最后已处理 offset + 1 执行 commitSync，重新查询 broker 保存的提交位置。
6. seek 回退并重新读取；不提交回退位置，再创建消费者从已提交位置恢复。
7. 换独立 group 再读全部消息，验证各组的消费位置独立。
8. 两个消费者以同一独立 group 使用 subscribe，通过实际 coordinator 分配观察互斥且完整的分区归属。
9. 读取最终 beginning / end / committed offset 与 lag。

其他接口：

| 方法 / 路径 | 用途 |
| --- | --- |
| `GET /api/lab/kafka/cluster` | 集群、broker 地址和 topic 列表 |
| `GET /api/lab/kafka/topic?topic=…&groupId=…` | 分区 leader、副本、ISR、offset、lag 和 topic 配置 |
| `GET /api/lab/kafka/experiments` | 最近 20 次实验 |
| `DELETE /api/lab/kafka/experiments/{id}` | 清理已结束实验创建的独立 topic 和消费组 |

默认保留实验 topic，方便再次查询；实验记录存在当前 Lab 进程内，最多保留 100 次，重启前请清理。
不会改动日常监听 topic 或 group；运行中不能清理，同时最多执行两个实验。
这是客户端 API 和 broker 返回结果的观察，不是 broker 磁盘写入或网络包追踪。
默认单副本适合本机单 broker，不能据此验证多副本故障恢复；`enable.idempotence=true` 是生产配置，不代表本实验验证了 Kafka 事务或重试去重。

**WSL 地址注意**：bootstrap 端口能连通还不够，Kafka 返回的 `advertised.listeners` 也必须可达。
2026-10-02 检查时 WSL 地址为 `172.23.89.45`，但 external listener 仍公布 `172.17.170.123`，
需要按实际机器修正 Kafka listener 配置；这里不把环境地址写死在实验代码中。

普通测试：`./gradlew :kuma-project:kuma-project-lab:test --tests '*KafkaScenario*Test'`。
设置 `KAFKA_LAB_IT_BOOTSTRAP` 后会额外执行真实 broker 的完整生命周期测试，并清理它自己创建的 topic。

1. 按上文「启动方式」连上 Nacos（`kuma-cloud-lab-dev.yaml` 默认 Kafka `172.23.89.45:9092`）。
2. 预先创建测试 topic（默认 `kuma-lab-test`），或确保 broker 允许自动创建 topic。
3. 启动 `LabApplication`。
5. 发送测试消息：`POST /api/lab/kafka/send`

请求示例：

```json
{
  "key": "demo-1",
  "message": "hello kafka"
}
```

6. 查看监听器状态：`GET /api/lab/kafka/status`
7. 查看最近消息：`GET /api/lab/kafka/messages?limit=100&direction=CONSUMED`

返回结果包含 topic、partition、offset，以及内存中缓存的最近生产/消费消息。

## 布隆过滤器测试

演示布隆过滤器的核心特性：无假阴性、允许假阳性、以极小内存做存在性预判。

1. 启动 `LabApplication`。
2. 请求 `POST /api/lab/bloom/scenario`，一次性验证插入、命中与假阳性行为。

手动测试示例：

```json
POST /api/lab/bloom/add/user:1001
```

```json
POST /api/lab/bloom/contains
{
  "value": "user:1001"
}
```

场景测试会返回位数组大小、哈希函数数量、已置位数等元信息。

## 雪花算法测试

基于框架内置 `SequenceUtils`（Twitter Snowflake 变体）演示分布式 ID 生成与位段解析。

1. 启动 `LabApplication`。
2. 请求 `POST /api/lab/snowflake/scenario`，批量生成 ID 并验证唯一性与递增趋势。

手动测试示例：

```json
POST /api/lab/snowflake/generate
{
  "count": 5
}
```

```text
GET /api/lab/snowflake/parse/1234567890123456789
```

返回结果包含时间戳、数据中心 ID、工作机器 ID 与毫秒内序列号。可在 Nacos `kuma-cloud-lab-dev.yaml` 中调整 `kuma.lab.snowflake.worker-id` 与 `datacenter-id`。

## Java 基础机制实验

零基础复习使用 [Java 语法与对象基础实验](../../kuma-fronted-console/renderer/lab-guides/java-basics-labs.md)。该清单按五个阶段列出 24 节课的源码入口与预期结果，也包含注解、反射和 Spring 的续学路线。

基础课结束后，可以用 `javaSpringLabs` 批量运行续学清单中的 Java 常用 API 与 Spring 实验，或选一节单独运行。事务事件课使用临时 H2 数据库，MVC 课复用项目的 Controller。

```powershell
.\gradlew.bat :kuma-project:kuma-project-lab:javaBasicsLab -PjavaBasicsLesson=syntax-zero
```

演示类加载、对象头 Mark Word、HashMap 内部结构、TCP Socket 通信与 NIO 文件处理。

1. 启动 `LabApplication`。
2. 请求 `POST /api/lab/javacore/scenario`，一次性跑通全部子场景。

分项接口：

| 主题 | 方法 | 路径 |
|------|------|------|
| 类加载器 | GET | `/api/lab/javacore/classloader` |
| Mark Word | GET | `/api/lab/javacore/markword` |
| HashMap 碰撞 | GET | `/api/lab/javacore/hashmap/collision` |
| HashMap 自定义 key | POST | `/api/lab/javacore/hashmap/inspect` |
| Socket 回显 | POST | `/api/lab/javacore/socket/send` |
| 文件综合 | POST | `/api/lab/javacore/file/scenario` |
| 写文件 | POST | `/api/lab/javacore/file/write` |
| 读文件 | POST | `/api/lab/javacore/file/read` |

手动测试示例：

```json
POST /api/lab/javacore/hashmap/inspect
{
  "keys": ["user:1", "user:2", "order:100"]
}
```

```json
POST /api/lab/javacore/socket/send
{
  "message": "hello tcp"
}
```

```json
POST /api/lab/javacore/file/write
{
  "relativePath": "notes/jvm.txt",
  "content": "类加载双亲委派\n",
  "append": false
}
```

Mark Word 观察依赖 [JOL](https://github.com/openjdk/jol)（`jol-core`）。Socket 默认监听 `127.0.0.1:19091`，文件实验目录默认为 `data/lab-javacore`，可在 Nacos `kuma-cloud-lab-dev.yaml` 的 `kuma.lab.javacore` 下调整。

## Spring 核心机制实验

可以先运行 `springContextLab` 和 `springProxyLab`，在终端观察依赖注入、作用域、事件、生命周期和代理的自调用行为。这两个 Gradle 任务可独立运行，无需启动 `LabApplication`。

覆盖 IOC、事件监听、ApplicationContext 与经典分层架构，适合对照源码理解 Spring 容器工作原理。

1. 启动 `LabApplication`。
2. 请求 `POST /api/lab/spring/scenario`，一次性体验四大主题。

分主题接口：

| 接口 | 主题 | 说明 |
|------|------|------|
| `GET /api/lab/spring/ioc` | IOC | `@Primary`、`@Qualifier`、prototype 作用域 |
| `GET /api/lab/spring/context` | 上下文 | Bean 数量、Profile、`ApplicationContextAware` |
| `POST /api/lab/spring/events/publish` | 事件 | `ApplicationEventPublisher` + `@EventListener` |
| `POST /api/lab/spring/architecture` | 架构 | Controller → Service → Repository + 领域事件 |

事件发布示例：

```json
POST /api/lab/spring/events/publish
{
  "username": "kuma",
  "source": "lab-api"
}
```

源码阅读建议路径：

1. `spring/ioc` — 接口多实现与依赖注入
2. `spring/context` — `ApplicationContextAware` 回调
3. `spring/listener` — `@EventListener` 监听自定义事件与 `ContextRefreshedEvent`
4. `spring/architecture` — 分层职责与事件驱动解耦
5. `spring/lifecycle` — `@PostConstruct` / prototype 作用域

## MySQL 基础语法

复习建表、加列、分组、开窗。静态目录不连库也能看；场景接口会在当前 Lab 数据源里重建 `sql_lab_*` 表并跑一遍。

对照稿：`src/main/resources/sql/mysql-basics.sql`（可在 MySQL 客户端按段落执行）。

1. 按上文「启动方式」连上 Nacos 后启动 `LabApplication`。
2. 看语法目录：`GET /api/lab/mysql/syntax`。
3. 一键演示：`POST /api/lab/mysql/scenario`。

| 接口 | 主题 | 说明 |
|------|------|------|
| `GET /api/lab/mysql/syntax` | 目录 | 建表 / 加列 / SELECT / GROUP BY / 开窗模板 |
| `POST /api/lab/mysql/scenario` | 综合 | 重建实验表后依次跑四项演示 |
| `POST /api/lab/mysql/ddl/create-table` | 建表 | 重建 `sql_lab_dept` / `sql_lab_employee` |
| `POST /api/lab/mysql/ddl/add-column` | 加列 | `ALTER TABLE ... ADD COLUMN title` |
| `GET /api/lab/mysql/group-by` | 分组 | `GROUP BY` + `HAVING COUNT(*) >= 2` |
| `GET /api/lab/mysql/window` | 开窗 | `ROW_NUMBER` / `RANK` / `SUM() OVER (PARTITION BY)` |

要点：

- `GROUP BY` 把多行收成一组；窗口函数保留每一行，只是多算一列。
- `PARTITION BY` 按部门切窗口，部门内再 `ORDER BY`。
- 研发 Alice / Carol 工资并列：`ROW_NUMBER` 仍是 1、2，`RANK` 都是 1 然后跳到 3。
