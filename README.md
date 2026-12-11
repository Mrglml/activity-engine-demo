# activity-engine-demo

一个用「工厂 + 钩子」组织活动创建流程的示例项目。

活动类型是有限枚举，生命周期节点是固定的（新增、修改、发布、停止）。这个项目把每种活动各写一套
流程的写法，改成一条公共主流程加两个扩展点，主流程里不出现 `if (activityType == xxx)`。
新增一种活动只需要加一个实现类。

Java 8 + Spring Boot 2.7，无外部依赖。

## 结构

```mermaid
flowchart TB
    Req["HTTP 请求<br/>类型 + 子类型"] --> PF(["ActivityParserFactory"])
    PF -->|"parser:2"| P1["ComboDiscountParser"]
    PF -->|"parser:6002"| P2["ComboParser"]
    PF -->|"parser:5001"| P3["FullAmountParser"]
    P1 --> S["ActivityService<br/>主流程"]
    P2 --> S
    P3 --> S
    S --> HF(["ActivityHookFactory"])
    HF -->|"命中"| H1["FullAmountAddActivityHook"]
    HF -->|"未命中"| H2["DefaultAddActivityHook"]
    H1 --> T["doBefore / doHook / doAfter"]
    H2 --> T
    T --> End["DRAFT → RELEASED"]
```

`ActivityService` 只依赖两个工厂，不引用任何具体活动类型。

另外有一条自然语言入口（`/api/agent/draft`），它理解出来的草稿最终也调 `ActivityService.create`，
不另开一条链路，见「用一句话生成配置」一节。

## 快速开始

```bash
mvn spring-boot:run
mvn test        # 14 个用例：解析器路由 4 个，钩子解析 4 个，闸门 6 个
```

启动后有两个接口可以直接看路由关系：

```bash
# 解析器路由表
curl http://localhost:8080/api/engine/parsers

# 钩子矩阵：4 种活动 × 4 个节点，每行标注实现类与是否走默认兜底
curl http://localhost:8080/api/engine/hooks
```

`/api/engine/parsers` 返回：

```json
{"parser:2":"ComboDiscountParser","parser:6002":"ComboParser",
 "parser:5001":"FullAmountParser","parser:5002":"FullTimesParser",
 "parser:6001":"RechargeParser"}
```

`parser:2` 是按子类型注册的，`parser:6002` 是按活动类型注册的。查 `6002/子类型2` 命中
`parser:2`，查 `6002/子类型1` 回退到 `parser:6002`。

## 解析器工厂

`IActivityDataParser` 负责把原始配置翻译成引擎认识的数据。路由用两层 key：

```java
public IActivityDataParser getParser(short activityType, short activitySubType) {
    IActivityDataParser parser = null;
    if (activitySubType > 0) {
        parser = parserMap.get("parser:" + activitySubType);   // 子类型优先
    }
    if (parser == null) {
        parser = parserMap.get("parser:" + activityType);      // 按类型兜底
    }
    if (parser == null) {
        throw new IllegalArgumentException("未找到解析器: ...");
    }
    return parser;
}
```

注册在 `afterPropertiesSet()` 里完成：`getBeansOfType` 扫出所有实现，实现类声明了子类型就按子类型
注册，没声明就按活动类型注册。没有手写注册表，也不用改配置文件。

同一个 key 被注册两次时直接抛异常让启动失败。用 `Map.put` 的话后者会静默覆盖前者，线上表现是
某个活动走了别的解析器，排查起来很麻烦。

## 钩子

`IActivityHook` 分三段，由执行器依次调用：

```java
hook.doBefore(context);   // 参数补全、前置校验，不写库不调 RPC
hook.doHook(context);     // 核心业务：新增 / 发布 / 停止
hook.doAfter(context);    // 建海报、发通知这类附加动作，自行 try-catch
```

分成三段是为了让三类失败走不同的处理：校验失败要中断，业务失败要回滚，通知失败只记日志。
合在一段里，海报服务超时就会导致整个活动发布失败。

### 命名约定

钩子 bean 名由「活动类型 uniqueName + 节点后缀」拼出来：

```
FullAmount + AddActivityHook      → fullAmountAddActivityHook
default    + ReleaseActivityHook  → defaultReleaseActivityHook
```

Spring 默认 bean 名是类名首字母小写，所以类名、bean 名、路由 key 是同一个字符串，不需要注册代码。

`ActivityHookFactory` 取 bean 时捕获 `NoSuchBeanDefinitionException` 并返回 null，由调用方回退到默认实现：

```java
try {
    return applicationContext.getBean(beanName, IActivityHook.class);
} catch (NoSuchBeanDefinitionException e) {
    log.warn("钩子 bean 不存在，回退默认实现：{}", beanName);
    return null;
}
```

这样每种活动类型不必把每个节点都实现一遍，只写有差异的组合。

### 默认实现

`impl` 下每个节点都有一个 `Default*Hook`，三段全空。本项目的 4 个节点都有默认实现：

- `DefaultAddActivityHook`
- `DefaultModifyActivityHook`
- `DefaultReleaseActivityHook`
- `DefaultStopActivityHook`

开发时漏写 `DefaultModifyActivityHook` 出现过一次问题：工厂回退时也找不到默认实现，直接抛
`IllegalStateException`，而 `/api/engine/hooks` 要遍历全矩阵，整个接口 500。
所以每个节点都必须有默认实现，缺一个会影响所有依赖回退的调用点。

`/api/engine/hooks` 对单个组合的解析失败做了容错，只标记 `missing: true` 并带上原因，不影响其他行。

## 目录

```
parser/
  IActivityDataParser.java         接口：activityType / activitySubType / parse
  ActivityParserFactory.java       启动扫描、注册、两级路由、冲突检测
  impl/
    AbstractActivityParser         公共字段装配
    FullAmountParser               5001
    FullTimesParser                5002
    RechargeParser                 6001
    ComboParser                    6002
    ComboDiscountParser            子类型 2
hook/
  IActivityHook.java               doBefore / doHook / doAfter
  AbstractActivityHook.java        三段空实现
  HookType.java                    节点枚举
  HookBeanNameUtil.java            命名约定拼装
  ActivityHookFactory.java         解析 + 回退
  impl/
    Default*ActivityHook           4 个默认实现
    FullAmountAddActivityHook      三段都覆盖的完整例子
    RechargeReleaseActivityHook    校验 + 名额预占
service/ActivityService.java       解析 → 钩子 → 状态推进
agent/
  ActivityDraft.java               草稿：理解结果 + 命中规则 + 缺失字段
  ActivityDraftGenerator.java      自然语言 → 草稿（正则模拟，可换成模型）
  ActivityDraftGate.java           闸门：解析校验、金额试算、待确认
  ActivityDraftStore.java          草稿暂存，10 分钟过期，确认后作废
  ActivityDraftService.java        理解 → 过闸门 → 确认 → 创建
api/                               REST 接口、统一返回、异常处理
support/PosterService.java         模拟建海报，用来演示 doAfter 容错
```

## 示例请求

每个请求的返回里带 `trace` 字段，记录解析器和钩子的命中过程。

**子类型优先**

```bash
curl -X POST http://localhost:8080/api/activity -H "Content-Type: application/json" -d '{
  "activityType": 6002, "activitySubType": 2,
  "name": "周三组合折扣", "threshold": 0, "giftNum": 8, "totalNum": 100
}'
```

```
解析器命中：ComboDiscountParser
```

**按类型兜底**：同样的活动类型，子类型换成 1，没有专属解析器，回退到 `ComboParser`。

```bash
curl -X POST http://localhost:8080/api/activity -H "Content-Type: application/json" -d '{
  "activityType": 6002, "activitySubType": 1,
  "name": "周三基础组合", "threshold": 0, "giftNum": 1, "totalNum": 100
}'
```

**三段全流程**：活动名里带「海报失败」四个字时，`PosterService` 模拟下游超时。

```bash
curl -X POST http://localhost:8080/api/activity -H "Content-Type: application/json" -d '{
  "activityType": 5001, "activitySubType": 0,
  "name": "满100减20（海报失败）", "threshold": 100, "giftNum": 20, "totalNum": 500
}'
```

```
解析器命中：FullAmountParser
钩子解析：fullAmountAddActivityHook -> FullAmountAddActivityHook（业务实现）
doBefore：校验门槛不低于 10 元
doHook：补全活动备注为「满 100 元减 20 元｜下单立减」
doAfter：海报生成失败（海报服务调用超时（模拟）），已忽略，活动仍新增成功
```

海报服务失败只影响 `doAfter`，活动本身照常创建。

**发布**：先建一个充值活动，再发布。

```bash
curl -X POST http://localhost:8080/api/activity -H "Content-Type: application/json" -d '{
  "activityType": 6001, "activitySubType": 0,
  "name": "充500送50", "threshold": 500, "giftNum": 50, "totalNum": 100
}'
# 返回的 activityId 自增，首次为 1001
curl -X POST http://localhost:8080/api/activity/1001/release
```

```
钩子解析：rechargeReleaseActivityHook -> RechargeReleaseActivityHook（业务实现）
doBefore：校验充值金额 500 元是 100 的整数倍
doHook：原子预占 50 个名额，剩余 50 个
主流程：状态 DRAFT -> RELEASED
```

名额扣减用的是条件更新，判断和扣减在同一条 SQL 里完成：

```sql
update activity_client
   set surplus_num = surplus_num - #{n}
 where id = #{id} and surplus_num >= #{n}
```

影响行数为 0 就说明名额不够，不需要先 select 再判断。先查后改在并发下会丢更新：两个请求都读到
剩 30，都算出剩 20，其中一个的修改被覆盖，结果剩余数偏大。这里的 `tryDeduct` 模拟这个行为，
`totalNum=30`、`giftNum=80` 时发布会失败并提示剩余名额。

**停止**：没有任何活动类型实现停止钩子，走 `DefaultStopActivityHook`，状态正常推进。

```bash
curl -X POST http://localhost:8080/api/activity/1001/stop
```

```
钩子解析：defaultStopActivityHook -> DefaultStopActivityHook（默认兜底，无业务逻辑）
主流程：状态 RELEASED -> STOPPED
```

## 用一句话生成配置

活动配置有 6 个字段、20 种类型，商家不一定记得住编码。这一节加了一个入口：输入一句话，
系统理解成配置草稿，**过闸门之后由人确认才创建活动**。

两个接口分工明确，中间不能跳过：

```bash
# 只理解，不落地
curl -X POST http://localhost:8080/api/agent/draft -H "Content-Type: application/json" \
  -d '{"text":"满100减20，发500张"}'

# 人工确认后才创建
curl -X POST http://localhost:8080/api/agent/draft/{draftId}/confirm \
  -H "Content-Type: application/json" -d '{"confirmed":true}'
```

第一次请求返回：

```json
{
  "draftId": "0dde5e08",
  "understood": {"activityType":5001,"activitySubType":0,"threshold":100,"giftNum":20,"totalNum":500},
  "hitRules": ["「满 X 减 Y」→ 满额减免 5001，门槛 100 元减 20 元",
               "「名额 X」→ 总名额 500"],
  "missing": [],
  "confidence": 100,
  "gate": {
    "parsePassed": true,
    "parserName": "FullAmountParser",
    "policyEvaluated": true,
    "policyPassed": true,
    "estimate": {"maxCost":10000,"costBasis":"名额 500 × 每份 20 元","riskLevel":"MEDIUM"},
    "requireConfirm": true,
    "blocked": false
  },
  "nextStep": "等待人工确认：POST /api/agent/draft/0dde5e08/confirm"
}
```

### 闸门的三关

| 关 | 做什么 | 不通过时 |
|---|---|---|
| 解析校验 | 把草稿交给 `ActivityParserFactory` 取到的解析器，复用活动创建那套校验 | 返回解析器原话，例如「减免金额必须小于门槛金额，否则会亏」 |
| 金额试算 | 按名额 × 每份让利算出最坏情况要花多少钱，超过 10 万直接拦 | 返回超限金额和上限 |
| 人工确认 | 前两关都过了也不执行，必须带 `confirmed: true` | 拒绝创建，提示这是草稿 |

第一关是这套设计的关键：**Agent 没有任何绕过校验的路径**。它和手工配置走同一个解析器、
同一个 `ActivityService.create`，草稿能不能落地由现有规则决定，不是由「模型觉得可以」决定。

### 四种结果

| 输入 | 结论 |
|---|---|
| `满100减20，发500张` | 三关全过，等待确认；确认后创建成功，草稿作废 |
| `满100减200，发500张` | 第一关拒绝：减免大于门槛会亏，`policyEvaluated: false`（第二关没跑） |
| `满100减50，发10000张` | 第一关通过，第二关拦截：让利 50 万超过上限 |
| `搞个活动，热闹一下` | 识别不出类型，`missing` 记明缺什么，解析器找不到直接拦下 |

四种情况都不会创建活动，只有第一种在确认后才会。

### 几个实现细节

- **理解层用正则，不是模型。** 换成真正的大模型只需要替换 `ActivityDraftGenerator`，后面的闸门和
  创建链路一行不用改。用正则的好处是识别错了能立刻定位是哪条规则的问题。
- **草稿暂存 10 分钟，确认后立即作废。** 确认时重新过一遍闸门，不复用生成时的结论——草稿放着
  这段时间，配置或规则都可能变，用旧结论放行等于跳过校验。
- **识别不出来的字段不猜。** 记进 `missing` 交给调用方判断，而不是填一个看起来合理的默认值。
  名额没识别到时按 100 处理，同时会在 `missing` 里说明。
- **`policyEvaluated` 和 `policyPassed` 分开。** 第一关就被拒时第二关没执行，此时 `policyPassed`
  没有意义，用 `policyEvaluated: false` 区分「没通过」和「没评估」。

## 一些取舍

**没有用规则引擎。** 活动类型是有限枚举，节点是固定的，变的是活动结构而不是规则表达式。
规则引擎适合规则本身频繁变化的场景，这里用不上，反而多一层学习和运维成本。

**默认实现而不是返回 null。** 如果工厂直接返回 null，调用方每处都要判空，判断会散在业务流程里。
默认实现把判断收在工厂一处，调用方三段直接调。

**代价。** 类是随「类型 × 有差异的节点」增长的，时间长了会变多；路由依赖命名约定，类名拼错或包
放错会静默回退默认实现，功能缺失但不报错；三段全空时断点进去一路返回，第一次读代码容易迷路。

## 未实现的部分

- 活动数据存在 `ConcurrentHashMap` 里，没有持久化，重启即丢
- 没有事务、分布式锁、幂等处理
- 券库存、每人限领、金额计算、人群圈选都在下游系统，这里只做「发不发、发几张」的编排
- 只覆盖 4 种活动类型和 4 个节点，够说明结构，不追求完整
- 自然语言入口的理解层是 5 条正则，不是模型；它演示的是闸门，不是理解能力
- 没有做配置的回归评测集，真实场景下每次改理解规则都应该跑一遍对比

## 升级到 Java 17

代码按 Java 8 写，迁到 Spring Boot 3 需要两步：

1. `pom.xml` 的 parent 换成 `3.2.x`，`java.version` 换成 `17`
2. `javax.*` 换成 `jakarta.*`，本项目只用到 Spring Web 的注解，改动集中在 `api/`

解析器、钩子、工厂不用改。

## License

[MIT](LICENSE) © 2026 gjm
