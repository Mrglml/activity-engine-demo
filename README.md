# Activity Engine · 轻量营销活动引擎

> 用一个可运行的最小实现回答一个问题：**当活动类型是有限枚举、生命周期节点是固定的时候，
> 怎么把「每个活动一套代码」收敛成「一条主链路 + 两个扩展点」？**

![Java](https://img.shields.io/badge/Java-8-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.7.18-green)
![Tests](https://img.shields.io/badge/tests-8%20passed-brightgreen)
![License](https://img.shields.io/badge/license-MIT-blue)

**33 个 Java 文件 / 约 1570 行 / 零外部依赖**——JDK 8 + Maven 即可运行，8 个单测全绿，
所有路由关系可通过 HTTP 接口直接查看。

| 机制 | 解决的问题 | 关键实现 |
|---|---|---|
| **解析器工厂**（扩展点 1） | 类型差异：原始配置 → 引擎认识的模型 | `ActivityParserFactory` 启动时扫全部实现建路由表，**子类型优先、类型兜底**，O(1) 取到 |
| **三段式钩子**（扩展点 2） | 节点差异：某一步要不要多做一件事 | `doBefore / doHook / doAfter` 分段限权，主逻辑只留 `doHook`，副作用关进 `doAfter` |
| **默认兜底**（钩子的配套机制） | 让扩展变成「可选项」而非「必答题」 | 类名 = bean 名 = 路由 key，**零注册代码**；取不到 bean 就 catch 住回退默认实现 |

### 30 秒跑起来

```bash
mvn spring-boot:run

# 看解析器路由表：哪种活动走哪个实现
curl http://localhost:8080/api/engine/parsers

# 看钩子矩阵：4 种活动 × 4 个节点，哪些走业务实现、哪些走默认兜底
curl http://localhost:8080/api/engine/hooks
```

> **说明**：这是我在会员营销中台工作中所解决问题的**抽象复刻**，
> 不包含任何公司代码、表结构或业务数据，业务模型也做了简化。

## 目录

- [一、要解决的问题](#一要解决的问题)
- [二、三个核心设计](#二三个核心设计)
- [三、目录结构](#三目录结构)
- [四、运行](#四运行)
- [五、演示脚本（六个场景）](#五演示脚本六个场景覆盖全部设计点)
- [六、设计取舍（被追问时这么答）](#六设计取舍被追问时这么答)
- [七、比原实现多做/改做的三件事](#七我在这版里比原实现多做改做的三件事)
- [八、升级到 Spring Boot 3 / Java 17](#八升级到-spring-boot-3--java-17)
- [九、License](#九license)

---

## 一、要解决的问题

营销活动的典型困境：

- 20 种活动类型、多个子类型，每种各写一套主流程，`if (type == xxx)` 散落在 Service 里；
- 新增一个活动，基本靠复制粘贴改代码，改一处不知道会影响谁；
- 活动之间 80% 的逻辑相同，差异只有「参数怎么解析」和「某个节点要不要多做一步」；
- 活动类型是**有限枚举**、生命周期节点是**固定**的，却用最笨的方式在扩展。

这个 Demo 给出的答案是：**一条主链路 + 两个扩展点**。

- 类型差异 → 交给**解析器**（把原始配置翻译成引擎认识的数据）
- 节点差异 → 交给**钩子**（在固定时间点插入个性化逻辑）
- 主链路从此不认识任何具体活动类型

---

## 二、三个核心设计

### 设计 A：解析器工厂，Map 做 O(1) 路由

```java
public IActivityDataParser getParser(short activityType, short activitySubType) {
    IActivityDataParser parser = null;
    if (activitySubType > 0) {
        parser = parserMap.get("parser:" + activitySubType);   // 子类型优先
    }
    if (parser == null) {
        parser = parserMap.get("parser:" + activityType);      // 活动类型兜底
    }
    if (parser == null) {
        throw new IllegalArgumentException("未找到解析器: ...");  // 明确报错，不返回 null
    }
    return parser;
}
```

三个要点：

1. **注册靠 Spring 生命周期自动完成**：实现 `InitializingBean`，在 `afterPropertiesSet()` 里 `getBeansOfType` 扫全部实现，没有手写注册表；
2. **粗细两层 key**：解析器声明了子类型就按子类型注册，没声明就按活动类型注册，一套机制覆盖两种粒度；
3. **注册时检测 key 冲突并直接启动失败**。这一点是我在自己的实现里补的——原先 `Map.put` 静默覆盖，谁盖掉谁要等线上功能不对才发现。

### 设计 B：三段式钩子，固定扩展点

| 段 | 允许做什么 | 不允许做什么 |
|---|---|---|
| `doBefore` | 参数补全、前置校验、上下文准备 | 产生副作用（写库、调 RPC） |
| `doHook` | 核心业务：真正的新增 / 发布 / 停止 | 建海报、发通知这类附加动作 |
| `doAfter` | 后置副作用：建海报、打标、发消息 | 抛异常影响主流程（必须自行容错） |

这个边界不是靠文档约定，是**靠执行器逐段调用**落实的：

```java
hook.doBefore(context);   // 校验失败直接抛，主链路不往下走
hook.doHook(context);     // 核心业务
hook.doAfter(context);    // 附加动作，自己 try-catch
```

### 设计 C：命名即路由，默认实现兜底

钩子 bean 名 = `decapitalize(活动类型 uniqueName + 钩子节点后缀)`：

```
FullAmount  +  AddActivityHook      → fullAmountAddActivityHook      → 类 FullAmountAddActivityHook
default     +  ReleaseActivityHook  → defaultReleaseActivityHook      → 类 DefaultReleaseActivityHook
```

Spring 默认 bean 名就是「类名首字母小写」，所以**类名天然等于 bean 名等于路由 key**，零注册代码。

取不到时：

```java
try {
    return applicationContext.getBean(beanName, IActivityHook.class);
} catch (NoSuchBeanDefinitionException e) {
    log.warn("钩子 bean 不存在，回退默认实现：{}", beanName);   // 故意只 warn，不抛
    return null;
}
```

**捕获 `NoSuchBeanDefinitionException` 而不是让异常上抛，才是「扩展可选」成立的原因。** 调用方永远能拿到一个非空钩子，不需要到处判空。

算一下账：4 种活动类型 × 4 个节点 × 3 段 = 48 个方法位。如果每个都必须实现，会有 40 多个空方法全是噪音。留空之后，只有真正有差异的「类型 × 节点」才写类。

---

## 三、目录结构

```
activity-engine-demo
├── parser/                          # 第一扩展点：数据翻译
│   ├── IActivityDataParser.java     # 接口：activityType / activitySubType / parse
│   ├── ActivityParserFactory.java   # 启动扫描 + 注册 + 两级路由 + 冲突检测
│   └── impl/
│       ├── AbstractActivityParser   # 公共字段装配
│       ├── FullAmountParser         # 路由 key: parser:5001（按类型）
│       ├── FullTimesParser          # 路由 key: parser:5002（按类型）
│       ├── RechargeParser           # 路由 key: parser:6001（按类型）
│       ├── ComboParser              # 路由 key: parser:6002（按类型，兜底角色）
│       └── ComboDiscountParser      # 路由 key: parser:2   （按子类型，优先命中）
├── hook/                            # 第二扩展点：生命周期差异
│   ├── IActivityHook.java           # doBefore / doHook / doAfter
│   ├── AbstractActivityHook.java    # 三段空实现，子类只覆盖关心的段
│   ├── HookType.java                # 节点枚举，后缀即类名后缀
│   ├── HookBeanNameUtil.java        # 命名约定拼装
│   ├── ActivityHookFactory.java     # 解析 + 回退默认
│   └── impl/
│       ├── DefaultAddActivityHook       # 默认兜底（三段全空）
│       ├── DefaultModifyActivityHook    # 默认兜底
│       ├── DefaultReleaseActivityHook   # 默认兜底
│       ├── DefaultStopActivityHook      # 默认兜底
│       ├── FullAmountAddActivityHook    # 三段全用的完整例子
│       └── RechargeReleaseActivityHook  # 校验 + 名额原子预占
├── service/ActivityService.java     # 主链路：解析 → 钩子 → 状态推进
├── api/                             # REST + 统一返回 + 异常出口
└── support/PosterService.java       # 模拟下游「建海报」，用于演示 doAfter 容错
```

---

## 四、运行

```bash
# JDK 8 + Maven 3.6 即可，无需任何额外配置
mvn spring-boot:run
```

跑测试：

```bash
mvn test
```

---

## 五、演示脚本（六个场景，覆盖全部设计点）

### 1. 看路由关系（面试演示从这里开始最直观）

```bash
curl http://localhost:8080/api/engine/parsers
curl http://localhost:8080/api/engine/hooks
```

`/hooks` 会返回 `活动类型 × 节点` 的解析矩阵，带 `fallback` 标记——**哪些节点在走默认兜底，一眼看全**。

### 2. 子类型优先：同类型下，子类型 2 走专属解析器

```bash
curl -X POST http://localhost:8080/api/activity -H "Content-Type: application/json" -d '{
  "activityType": 6002, "activitySubType": 2,
  "name": "周三组合折扣", "threshold": 0, "giftNum": 8, "totalNum": 100
}'
```

返回 `trace` 里会有：`解析器命中：ComboDiscountParser`。

### 3. 类型兜底：子类型 1 没有专属解析器，回退按类型注册的实现

```bash
curl -X POST http://localhost:8080/api/activity -H "Content-Type: application/json" -d '{
  "activityType": 6002, "activitySubType": 1,
  "name": "周三基础组合", "threshold": 0, "giftNum": 1, "totalNum": 100
}'
```

返回 `解析器命中：ComboParser`。

### 4. 三段式全流程 + doAfter 容错（最值得演示的一条）

```bash
# 活动名带「海报失败」四个字，模拟下游海报服务超时
curl -X POST http://localhost:8080/api/activity -H "Content-Type: application/json" -d '{
  "activityType": 5001, "activitySubType": 0,
  "name": "满100减20（海报失败）", "threshold": 100, "giftNum": 20, "totalNum": 500
}'
```

返回的 `trace` ：

```
解析器命中：FullAmountParser
钩子解析：fullAmountAddActivityHook -> FullAmountAddActivityHook（业务实现）
doBefore：校验门槛不低于 10 元（只读，未产生任何写入）
doHook：补全活动备注为「满 100 元减 20 元｜下单立减」
doAfter：海报生成失败（海报服务调用超时（模拟）），已忽略，活动仍新增成功
```

**海报失败了，活动照样新增成功。** 这就是「把副作用关进 doAfter」的价值——
如果建海报写在主流程里，一个下游抖动就能让活动创建失败。

### 5. 发布：校验 + 名额原子预占（命中业务钩子）

```bash
# 先建一个充值有礼活动
curl -X POST http://localhost:8080/api/activity -H "Content-Type: application/json" -d '{
  "activityType": 6001, "activitySubType": 0,
  "name": "充500送50", "threshold": 500, "giftNum": 50, "totalNum": 100
}'
# 假设返回 id=1001，发布
curl -X POST http://localhost:8080/api/activity/1001/release
```

`trace` ：

```
钩子解析：rechargeReleaseActivityHook -> RechargeReleaseActivityHook（业务实现）
doBefore：校验充值金额 500 元是 100 的整数倍
doHook：原子预占 50 个名额，剩余 50 个
主链路：状态 DRAFT -> RELEASED
```

**名额是「判断 + 扣减一步完成」，不是先查再改。** 若 `totalNum=30`、`giftNum=80`，发布会直接失败：
`名额不足，发布失败：需要 80 个，剩余 30 个`——不会出现「两个请求都读到剩 30、都以为够」的静默丢更新。

### 6. 停止：全部回退默认钩子，主链路照常推进

```bash
curl -X POST http://localhost:8080/api/activity/1001/stop
```

`trace` 里只有一条钩子记录：

```
钩子解析：defaultStopActivityHook -> DefaultStopActivityHook（默认兜底，无业务逻辑）
主链路：状态 RELEASED -> STOPPED
```

**没有任何活动类型实现「停止」钩子，但 4 种类型都能正常停止。** 「没有差异」不等于「不能执行」——
这正是默认兜底存在的意义，也是它危险的地方：如果本该有逻辑却忘了写，它同样会静默通过。

### 一个踩过的坑：默认实现少写一个，整张矩阵挂掉

`HookType` 有 4 个节点（新增 / 修改 / 发布 / 停止），一开始只写了 3 个默认实现——漏了「修改活动」。
后果不是「修改活动功能缺失」这么温和：`ActivityHookFactory.resolve()` 里回退也找不到默认实现时**会直接抛
`IllegalStateException`**，而 `/api/engine/hooks` 要遍历 `活动类型 × 节点` 全矩阵，于是整个接口 500。

这条经验值得记：**「每个节点都必须有默认实现」是这套设计的不变量，不是可选装饰。**
少一个，缺失的就不只是那个功能，而是所有依赖「回退后必有实现」这条假设的调用方。
所以生产环境应该在启动阶段就做校验——遍历 `HookType × ActivityType` 全矩阵解析一遍，
缺任何一个直接启动失败，别等到线上真的去改活动才报错。

观测接口本身也做了容错：单个组合解析失败只标记 `missing: true` 并带上错误原因，
不让整张矩阵挂掉——**观测工具必须比被测系统更稳，否则它自己就成了故障源**。

---

## 六、设计取舍（被追问时这么答）

### 为什么用「工厂 + 钩子」，不上规则引擎？

活动类型是**有限枚举**、生命周期节点是**固定**的，变的是「活动结构」而不是「规则表达式」。
枚举驱动 + 固定扩展点的改造成本最低，还能兼容存量代码。
规则引擎（Drools 一类）适合「规则本身频繁变」的场景，用它反而增加学习和运维成本。

### 三段为什么不合成一段？

合成一段会让「校验、业务、通知」混在一起：一个海报服务超时就能拖垮整个活动发布。
拆开才能分层容错——**校验失败要中断，业务失败要回滚，通知失败只需记日志**，三种失败语义完全不同。

### 为什么不直接返回 null 钩子，让调用方判空？

20 种类型 × 8 个节点 = 160 处 `if (hook != null)`，散落在主链路里。
默认实现让调用方永远能无脑三段调用，把判断收敛到工厂一处。

### 这套设计的代价是什么？（主动说，显得成熟）

1. **类会膨胀**：类型 × 有差异的节点，数量会慢慢长上来；
2. **注册依赖命名约定**：类名拼错、包放错，会静默回退默认，功能缺失但不报错——这是最难查的一类 bug；
3. **调用链看起来「什么都没干」**：三段全空实现时，断点进去发现一路返回 null，新人容易迷路。

---

## 七、我在这版里比原实现多做/改做的三件事

| 项 | 原实现 | 这里 |
|---|---|---|
| 解析器注册冲突 | `Map.put` 静默覆盖 | 检测到重复 key **直接启动失败**，把线上问题变成启动期问题 |
| 名额扣减 | `setSurplusNum(getSurplusNum() - n)`，先查后改，且未校验更新结果 | `tryDeduct(n)`：**判断与扣减一步完成**，扣不动直接拒绝发布 |
| 路由可观测性 | 只能翻代码或加日志 | `/api/engine/parsers`、`/api/engine/hooks` 直接输出路由表与兜底标记 |

第二项对应生产环境那条 SQL：

```sql
update activity_client
   set surplus_num = surplus_num - #{n}
 where id = #{id} and surplus_num >= #{n}
-- 影响行数为 0 就是「已领完」，不需要先 select 再判断
```

先查后改在并发下必然出问题：两个请求都读到「剩 2」，都算出「剩 1」，乐观锁只让一个成功，
另一个**静默丢掉更新**——结果就是剩余数偏大、实际多发。

---

## 八、升级到 Spring Boot 3 / Java 17

代码是按 Java 8 写的（为了在只有 JDK 8 的机器上直接跑），迁到现代栈只需三步：

1. `pom.xml` parent 换 `3.2.x`，`java.version` 换 `17`；
2. `javax.*` 换 `jakarta.*`（本项目只用到 `javax.validation` 之外的标准库，实际只需改 web 相关注解的包名）；
3. `WebMvcConfigurerAdapter` 之类已废弃的写法本项目未使用，无需处理。

业务代码（解析器、钩子、工厂）**零改动**——这也是这类设计的价值：核心与框架解耦。

---

## 九、License

[MIT](LICENSE) © 2026 gjm

