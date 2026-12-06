# 考研打卡 App 开发规划

> 本文档是产品与技术的唯一事实来源（single source of truth），可直接交给开发 Agent 执行。
> 文中所有规则均为已确认决策，实现时不要自行改动；标有「待确认」的条目需要先与产品负责人确认。
> 编写日期：2026-12-06

---

## 1. 产品定位

一句话：**打开就知道今天学什么，点两下就能完成打卡的极简考研陪伴工具。**

目标用户是正在备考研究生入学考试的学生。产品不追求大而全，核心价值是「每天使用成本足够低」。判断任何功能是否要做，标准只有一条：它是否让每日使用更简单。

设计原则：

1. 减压优先。考研是长跑，工具不能制造焦虑，不做断签清零、不做排行榜。
2. 首页做减法。第一屏只放倒计时和今日任务，统计与设置收进二级页面。
3. 本地优先。无账号、不联网也能完整使用，数据只存在手机本地，这是卖点而非妥协。
4. 正反馈即时但克制。勾选有轻微动画，全部完成有小庆祝，不弹窗轰炸。

---

## 2. 技术选型与工程结构

### 2.1 选型原则

1. **用平台的收敛能力换简洁。** AGP 9 已内置 Kotlin 编译，不再安装 `org.jetbrains.kotlin.android` 插件，构建脚本少一层版本对齐。
2. **单 module 起步。** 靠包边界和约定维持工程性；只有出现第二个消费者或构建明显变慢时才拆模块（见 2.6）。
3. **前瞻只做零成本的。** `Clock` 注入、Repository 接口、日期抽象这类"现在不做将来要返工"的地方预留；KMP、多平台、插件化一律不做。
4. **每个新依赖都要能回答"它替我省了哪段代码"。** 答不上来就不加。

### 2.2 版本基线（2026-12 核对，以脚手架创建时最新稳定版为准）

| 组件 | 版本 | 说明 |
|---|---|---|
| AGP | 9.5.0 | 要求 Gradle ≥ 9.6、JDK 17，最高支持 API 37 |
| Gradle | 9.9.x | 开启配置缓存与构建缓存 |
| Kotlin | 由 AGP 内置（9.0–9.5 默认 2.2.10） | 不装 kotlin-android；需要更新时显式覆盖 KGP |
| compileSdk / targetSdk | 37（Android 17） | Compose 1.12+ 要求 compileSdk 37 且 AGP 9 |
| minSdk | 26 | 可用 java.time，不引 desugar |
| Compose BOM | 2026.12.00 | Material 3 |
| Navigation 3 | 1.2.2（stable） | `NavDisplay` + 回退栈即状态 |
| Room | 2.8.5 | KSP2，`@TypeConverters` 存 `LocalDate` |
| DataStore | 1.3.0 | Preferences 存设置项 |
| Glance | 1.2.0（`glance-material3`） | 小组件 |
| KSP | 2.3.x | 与 Kotlin 版本对齐 |

依赖统一写进 `gradle/libs.versions.toml`，禁止在模块脚本里硬编码版本号。

### 2.3 分层与目录

单 module，按"core / data / domain / feature"包分层，依赖方向单向：`feature → domain → data`，`core` 可被任意层依赖，反向依赖一律禁止。

```
app/
├── build.gradle.kts
└── src/main/kotlin/io/github/rhysdawn/nocturne/
    ├── NocturneApp.kt          // Application + AppContainer（手动 DI）
    ├── MainActivity.kt         // 单 Activity，edge-to-edge，NavDisplay 宿主
    ├── core/
    │   ├── time/               // LearningDayProvider、Clock、跨日广播接收
    │   └── ui/                 // Theme、通用组件
    ├── data/
    │   ├── db/                 // Room 实体 / DAO / Converters / Migrations
    │   ├── prefs/              // DataStore 设置
    │   └── repo/               // Task / CheckIn / Settings / Export Repository
    ├── domain/
    │   ├── model/              // Task、CheckIn、Template、Settings
    │   └── logic/              // CheckInCalculator、TemplateGenerator、OverdueResolver
    ├── feature/
    │   ├── today/              // TodayScreen + TodayViewModel
    │   ├── stats/
    │   ├── templates/
    │   └── settings/
    ├── widget/                 // Glance 1x1 / 2x2
    └── notify/                 // AlarmScheduler、BroadcastReceiver
```

`src/test` 放纯逻辑 JVM 单测，`src/androidTest` 放 Compose UI 测试。

### 2.4 关键决策

| 主题 | 选择 | 理由 |
|---|---|---|
| 形态 | 安卓原生，APK 直装 | 暂不上架；不引 Flutter / WebView |
| UI | Compose + Material 3，edge-to-edge | 动态取色、自适应布局为平台默认能力 |
| 导航 | Navigation 3（`NavDisplay`） | 回退栈是普通 `SnapshotStateList`，无需字符串路由；比 Navigation Compose 少一层样板 |
| 状态 | ViewModel + StateFlow，每屏单一不可变 `UiState` | 单向数据流；导航交给 Nav3 后，一次性事件几乎消失 |
| DI | 手动 `AppContainer` | 4 个页面、依赖图小；比 Hilt 少一套注解和 KSP 开销 |
| 数据 | Room + DataStore | 业务表走 Room，设置项走 DataStore；不做两套存储 |
| 日期 | java.time + 注入 `Clock` | 业务日期只经 `LearningDayProvider`；测试注入固定 Clock |
| 提醒 | AlarmManager + BroadcastReceiver | 精确闹钟需 `SCHEDULE_EXACT_ALARM`；用 `canScheduleExactAlarms()` 检测，未授权降级 `setWindow` |
| 小组件 | Glance，`updatePeriodMillis = 0` | 只由跨日广播与任务完成事件推送 |
| 导入导出 | SAF + JSON（带 `schemaVersion`） | 先校验后全量替换 |
| 图片 | Compose 离屏渲染 → Bitmap | 壁纸走 `WallpaperManager`，分享走 FileProvider |
| 构建 | version catalog + 内置 Kotlin + 缓存 | 无 convention plugin，直到拆模块 |
| 测试 | `kotlin.test` + JUnit 5；Robolectric 按需 | 纯逻辑必须覆盖；UI 测试只覆盖关键路径 |
| CI | GitHub Actions：assemble + test + lint | 单人项目最小可用流水线 |

### 2.5 现在做 / 推迟做

**M1 就做：** 单 module 骨架、version catalog、内置 Kotlin、`AppContainer`、Navigation 3、Room + DataStore、`Clock` 注入、`kotlin.test` 单测、GitHub Actions（`assembleDebug` + `testDebugUnitTest` + `lint`）。

**明确推迟：**

| 事项 | 触发条件 |
|---|---|
| 拆多 module / convention plugin | 某个包编译变慢，或出现第二个消费者 |
| Hilt | 手动构造超过约 30 处、或依赖图出现循环 |
| KMP / Compose Multiplatform | 真有 iOS 或桌面需求 |
| 截图测试（Roborazzi） | UI 视觉稳定后，优先覆盖首页与统计页 |
| Baseline Profile | 出现可感知的启动或滚动性能问题 |
| detekt | ktlint + Android Lint 已不够用时 |

### 2.6 模块拆分触发条件

出现以下任一情况才拆：① 某个包的单元测试执行时间超过 30 秒；② 需要被小组件或独立进程复用；③ 构建配置开始重复。拆的时候按 `core` / `data` / `feature:*` 切，不要按"技术层"切。

applicationId：`io.github.rhysdawn.nocturne`（首次打包前定死，发布后不可更改）；`namespace` 可设为更短形式（如 `nocturne`）。

---

## 3. 已确认的产品规则

以下规则是实现的基础，任何日期与统计逻辑都必须遵守。

### 3.1 学习日边界：凌晨 4 点

- 一个「学习日」从当天 04:00 开始，到次日 04:00 结束。
- 0:00–4:00 期间完成的任务，归属前一天。
- 统一实现为一个 `LearningDayProvider`，核心逻辑只有一行：
  `fun today(now: LocalDateTime = LocalDateTime.now()): LocalDate = now.minusHours(boundaryHour.toLong()).toLocalDate()`
  `boundaryHour` 读取设置项（默认 4）；测试时注入固定 `Clock`，不依赖设备时间。
- **硬性约束：项目中任何地方都不得直接调用 `LocalDate.now()` 计算业务日期**，必须经过 LearningDayProvider。否则打卡与统计必然对不上。
- 夜里 0–4 点打开 App 时，界面上给出轻提示：「凌晨 4 点前，仍算作 X 月 X 日」。
- App 处于前台跨过 4 点时，需实时切换学习日并刷新首页；跨日刷新不能只依赖 `onCreate`。

### 3.2 打卡判定：自定义完成率

- 设置项 `thresholdPercent`，预设 50%–100%，步进 10%，**默认 80%**。
- 展示时换算成任务数，例如「完成 4/5 项即达标」，不要只显示百分比。
- 任务数很少时提前说明实际要求（例如 3 个任务、80% 达标线即要求全部完成）。
- 首页进度环在达标线位置画一个小刻度，让用户看到距离达标还有多远；达标瞬间环变色；完成率 100% 追加「完美一天」角标。
- 当天任务数为 0 时不评比：既不算打卡，也不算断签，允许休息日存在。
- **历史固化**：DailyCheckIn 必须保存当天的达标线、完成数、任务总数、是否达标。用户日后修改达标线，不得影响历史记录。
- 固化范围仅限 `thresholdPercent`；`completedCount` / `totalCount` / `achieved` / `isPerfect` 在该学习日任务集合变化时（补做、顺延、放弃、归档、自动归档）重算，保证任务与统计始终一致。

### 3.3 未完成任务顺延

- 昨日（及更早）未完成的任务，在首页顶部以「待处置」条展示。
- 处理方式三选一：补做（保留在原学习日）、顺延（改到当前学习日）、放弃（归档）。
- 只展示最近 3 天的欠账，更早的未完成任务自动归档，避免任务列表堆积。
- 顺延在数据层只是修改 `learningDay` 字段，不复制任务；处置后原学习日与当前学习日的打卡记录都要重算。
- 自动归档在每次跨日结算时执行。

### 3.4 连续与累计打卡

- 视觉上以「累计打卡天数」为主，「连续天数」作为小字辅助，不强调断签。
- 连续天数在遇到未达标且任务数 > 0 的日子时中断；任务数为 0 的日子不中断也不增加。

---

## 4. 功能范围

### 4.1 MVP（必须完成）

- 初试倒计时：首页大数字「距初试还有 X 天」，考试日期可配置。
- 今日任务：添加、勾选完成、删除，显示完成进度。
- 任务模板：每日 / 每周固定任务，设置一次后自动生成。
- 本地持久化：关闭 App 后任务与进度保留。
- 打卡判定与记录：按第 3.2 节规则计算并保存。
- 基础设置：考试日期、目标院校、达标线、学习日边界、提醒时间。

### 4.2 第二阶段（差异化重点）

- 桌面小组件（Glance）：
  - 1x1：仅显示「距考研 XX 天」。
  - 2x2：倒计时 + 今日完成进度环。
  - 刷新触发点只有两个：日期变化（跨 4 点）与任务完成事件。禁止轮询。
- 可操作通知：
  - 早间：今日任务概览。
  - 晚间：未完成提醒，通知上带「去打卡」「顺延未完成」两个按钮，后者不打开 App 直接处理。
- 打卡日历与周报：日历热力图、完成率、各科投入。
- 倒计时壁纸生成与打卡海报（本地生成，可分享）。
- 数据导出 / 导入（JSON）。

### 4.3 后续可选

- 番茄钟（从任务直接开始计时）、学习时长累计。
- 目标院校卡片、关键节点倒计时（报名、确认、准考证、查分）。
- 初试后自动切换复试 / 查分倒计时；初试两天专属模式。
- 每日一句鼓励、心情 + 一句话复盘。
- 反内卷提醒：「连续高强度 N 天，建议休息半天」。

### 4.4 明确不做

- 题库、课程、错题本（另一个赛道，重内容重运营）。
- 排行榜、PK（制造比较焦虑，与定位冲突）。
- 账号体系（MVP 不需要）。
- 广告。
- 社交功能（研友互看等需要服务器与隐私设计，放到最远期）。

---

## 5. 页面设计

共四个主页面，外加首次启动引导。复盘做成首页底部的小卡片，不单独占页。

### 5.1 首页（核心）

从上到下：

1. 倒计时大数字（视觉主角）。
2. 今日完成进度环，含达标线刻度。
3. 今日任务列表：勾选、删除、科目标签、预计时长（可选）。
4. 快速添加任务输入框。
5. 昨日欠账「待处置」条（有欠账时才出现）。
6. 每日一句 / 复盘小卡片。

交互细节：勾选有轻微动画；全部达标时进度环变色；完成率 100% 显示「完美一天」。

### 5.2 统计页

- 打卡日历（月视图热力图，颜色深浅按完成率）。
- 累计 / 连续打卡天数。
- 周报卡片：本周完成率、各科投入、一句话总结。
- 里程碑倒计时列表（报名、确认、准考证等）。

### 5.3 模板管理页

- 模板列表：标题、科目、重复规则（每天 / 每周几）、预计时长。
- 新增 / 编辑 / 删除 / 归档。
- 说明文案：模板每天自动生成到当天任务。

### 5.4 设置页

- 考试日期（日期选择器）。
- 目标院校（文本）。
- 打卡达标线（滑杆，50%–100%，默认 80%）。
- 学习日边界（默认 4 点，可调 0–6 点，非必要不暴露）。
- 早 / 晚提醒时间与开关。
- 数据导出 / 导入。
- 主题：跟随系统 / 浅色 / 深色。
- 关于与版本号。

### 5.5 首次启动引导

三步以内：设置考试日期 → 设置目标院校（可跳过）→ 选择打卡达标线（默认 80%）。完成后进入首页。

---

## 6. 数据模型（Room）

字段名与类型为建议实现，语义不可更改。

### TaskTemplate

| 字段 | 类型 | 说明 |
|---|---|---|
| id | Long (PK, auto) | |
| title | String | 任务标题 |
| subject | String? | 科目：政治 / 英语 / 数学 / 专业课 |
| repeatType | DAILY / WEEKLY | 重复类型 |
| weekdays | String? | WEEKLY 时存 1–7 的集合（如 "1,3,5"） |
| estimateMinutes | Int? | 预计时长 |
| archived | Boolean | 归档标记 |
| createdAt | Instant | |

### DailyTask

| 字段 | 类型 | 说明 |
|---|---|---|
| id | Long (PK, auto) | |
| learningDay | LocalDate | **归属学习日，统计与顺延的唯一依据** |
| title | String | |
| subject | String? | |
| done | Boolean | |
| completedAt | Instant? | |
| originTemplateId | Long? | 来自模板时记录 |
| status | TODO / DEFERRED / ARCHIVED | |
| sortOrder | Int | 手动排序 |

### DailyCheckIn

| 字段 | 类型 | 说明 |
|---|---|---|
| learningDay | LocalDate (PK) | |
| completedCount | Int | |
| totalCount | Int | |
| thresholdPercent | Int | **当天生效的达标线，历史固化** |
| achieved | Boolean | |
| isPerfect | Boolean | 完成率 100% |

### DailyReview

| 字段 | 类型 | 说明 |
|---|---|---|
| learningDay | LocalDate (PK) | |
| mood | Int? | 心情表情编号 |
| note | String? | 一句话复盘 |

### DataStore 设置项

`examDate: LocalDate`、`targetSchool: String`、`thresholdPercent: Int = 80`、`dayBoundaryHour: Int = 4`、`morningReminder: LocalTime?`、`eveningReminder: LocalTime?`、`theme: SYSTEM/LIGHT/DARK`。

所有日期字段在 Room 中以 ISO 字符串或 epochDay 存储，读取时统一转换。数据库升级使用显式 `Migration`，禁止 `fallbackToDestructiveMigration()`；发版前用导出 JSON 兜底。

---

## 7. 关键技术实现要点

### 7.1 学习日与跨日

- `LearningDayProvider` 是唯一日期入口，注入 ViewModel 与 Repository。
- 前台跨 4 点：使用协程定时器计算距离下一个 4 点的时长，到点后刷新 StateFlow 并触发 UI 重组；从后台回到前台（onResume）时也要重算，不能只依赖定时器。
- 监听 `ACTION_TIME_CHANGED`、`ACTION_TIMEZONE_CHANGED`、`ACTION_DATE_CHANGED`，重算学习日并刷新小组件。
- 任务生成：每次进入首页或跨日时，检查当天是否已由模板生成任务，用 `learningDay + originTemplateId` 去重，避免重复生成。

### 7.2 通知

- 早间 / 晚间各一条，AlarmManager 设定。优先 `setExactAndAllowWhileIdle`；Android 12+ 若未授予 `SCHEDULE_EXACT_ALARM`，降级为 `setWindow`（允许几分钟误差），不要因权限失败而静默不提醒。
- Android 13+ 处理 `POST_NOTIFICATIONS` 运行时权限；被拒后在设置页给出应用内提示，引导去系统设置开启。
- 通知按钮通过 BroadcastReceiver 处理，使用 `goAsync()` 在后台线程写 Room，完成后调用 `PendingIntent` 的 result 回调。
- 开机后重新注册闹钟（监听 `BOOT_COMPLETED`）。
- 国产 ROM（MIUI、EMUI、ColorOS 等）需在设置页提供「后台自启动 / 电池优化」引导说明。

### 7.3 小组件（Glance）

- 两个尺寸：1x1 倒计时、2x2 倒计时 + 进度环。
- 使用 `updatePeriodMillis = 0`，只在跨日广播与任务完成时手动 `updateAll`。
- 点击小组件打开 App 首页。

### 7.4 壁纸与海报

- 用 Compose 离屏渲染（`GraphicsLayer.toImageBitmap()`）生成图片。
- 壁纸经 `WallpaperManager.setBitmap` 设置，需处理系统不支持或权限异常。
- 分享用 FileProvider，文件写入 `cacheDir` 下的共享目录。

### 7.5 导出 / 导入

- SAF 选择文件位置，导出 JSON，包含 `schemaVersion`。
- 导入前校验 `schemaVersion`，不兼容或格式错误直接拒绝并提示，不得部分写入。
- 导入策略：MVP 阶段采用「全量覆盖」，导入前二次确认。

---

## 8. 开发顺序与验收标准

每个里程碑都必须产出可安装、可自测的 APK。

### M1 骨架与今日任务

内容：单 module 骨架（version catalog、AGP 9 内置 Kotlin、Navigation 3、AppContainer 手动 DI）、LearningDayProvider、Room（DailyTask / DailyCheckIn）、首页任务增删勾选、打卡计算、DataStore 基础设置、GitHub Actions 最小流水线。

验收：

- 能添加、勾选、删除任务，关闭重开数据仍在。
- 任务归属正确的学习日；0–4 点添加的任务归属前一天。
- 达标线与「完美一天」计算正确，历史记录不受后续设置修改影响。

### M2 模板与顺延

内容：TaskTemplate 的增删改、每日自动生成、跨日滚动、昨日欠账处置条。

验收：

- 模板每天只生成一次，不重复。
- 顺延后任务出现在今天，原学习日不再显示。
- 超过 3 天的欠账自动归档。
- 前台跨 4 点，首页自动切换到新一天。

### M3 通知提醒

内容：早晚提醒、通知按钮、权限流程、开机重注册。

验收：

- 拒绝通知权限时有应用内提示，不崩溃。
- 通知「顺延未完成」按钮不打开 App 即可生效，再次进入 App 数据一致。
- 重启手机后提醒仍然有效。

### M4 桌面小组件

内容：Glance 1x1 与 2x2、点击跳转、跨日与任务完成刷新。

验收：

- 跨 4 点后小组件日期自动更新。
- 完成任务后进度环立即刷新。
- 重启手机后小组件自愈，不显示空白或旧数据。

### M5 统计与周报

内容：打卡日历热力图、累计 / 连续天数、周报、里程碑倒计时。

验收：

- 日历颜色与当日完成率一致，任务数为 0 的日子显示为休息日。
- 连续天数在未达标日中断，休息日不中断。
- 周报数字与每日记录可逐条核对一致。

### M6 壁纸、海报与导出

内容：倒计时壁纸生成、打卡海报分享、JSON 导出导入。

验收：

- 壁纸生成与设置成功，异常有提示。
- 分享图片可被其他 App 正常打开。
- 导出后清空数据再导入，记录完整恢复；坏文件被拒绝且原数据不受影响。

### M7 打磨

内容：深色模式、动态取色、动效、边到边、备份恢复入口。

验收：

- 深浅色切换无硬编码颜色残留。
- 无 ANR、无明显掉帧。

---

## 9. 易错点与测试清单

实现时重点检查：

1. 任何地方直接调用 `LocalDate.now()` 计算业务日期 —— 禁止。
2. 前台跨 4 点未刷新 —— 首页、小组件、通知必须同步。
3. 时区或系统时间被修改后学习日错乱 —— 监听广播并重算。
4. 通知权限被拒后静默失败 —— 必须有应用内提示。
5. 国产 ROM 后台限制导致提醒失效 —— 提供自启动白名单引导。
6. 小组件轮询刷新 —— 禁止，只在跨日与任务完成时更新。
7. 模板重复生成任务 —— 用学习日 + 模板 ID 去重。
8. 修改达标线导致历史打卡「变脸」 —— 历史记录必须固化当时规则。
9. 导入坏文件部分写入 —— 必须先校验再整体替换。
10. 0 个任务的日子被算作断签 —— 应视为休息日。

必测场景：前台跨 4 点、0–4 点操作、修改系统时区、拒绝通知权限、重启手机、清空数据后导入、任务数很少时的达标线换算。

纯逻辑（LearningDayProvider、达标判定、顺延/归档）用固定 `Clock` 写 JVM 单测，不依赖设备时间。

---

## 10. 待确认事项

- 应用名：夜灯（拼音 yedeng，GitHub 仓库名检索 0 结果，待最终确认）。
- 英文名：Nocturne（已确认）。
- 包名：`io.github.rhysdawn.nocturne`（已确认；GitHub 登录用户名已于 2026-12-06 改为 rhysdawn，全部小写）。注意：applicationId 一经发布不可更改，首次打包前务必定死；`namespace` 可独立设置为更短的形式。
- 是否在 M1 就加入目标院校设置，或延后到 M5。
- 提醒文案的具体措辞与语气（建议温和、不催促）。
- 小组件 2x2 的具体视觉稿。
- 是否需要在首版加入「任务预计时长」，还是留到番茄钟阶段。

---

## 11. 给接手 Agent 的说明

- 本文档中的规则（学习日 4 点边界、自定义完成率、顺延策略、不做清单）已由产品负责人确认，实现时不要更改。
- 技术选型已定（见第 2 节），不要替换为 Flutter、uni-app 或 WebView 方案；也不要为了"更现代"引入 Hilt、多 module 或 KMP，触发条件见 2.5 / 2.6。
- 第 2.2 节的版本号是 2026-12 核对结果；脚手架创建时若有更新的稳定版，以官方最新稳定版为准，并把本表同步更新。
- 按 M1 → M7 顺序开发，每个里程碑完成后先自测第 9 节清单，再进入下一阶段。
- 遇到本文档未覆盖的交互细节，优先选择更简单、更少打扰用户的方案，并在代码注释或提交说明中记录决策。
- 所有用户可见文案使用简体中文，语气温和、不制造焦虑。
