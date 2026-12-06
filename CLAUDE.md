# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 项目状态

产品与技术规划见 [doc/开发规划.md](doc/开发规划.md)。规划文档是需求事实来源，但它**不是金科玉律**：实现中若发现更简单的做法，可以改文档，保持小而精。产品负责人已确认不可改动的只有：学习日 4 点边界、自定义完成率、顺延策略、"不做"清单、技术选型（Kotlin + Compose，不得换成 Flutter / uni-app / WebView）。

## 产品一句话

考研备考的极简打卡 App：打开就知道今天学什么，点两下完成打卡。本地优先、无账号、无排行榜、不做断签清零。所有用户可见文案为简体中文，语气温和。

## 技术栈

- 安卓原生，Kotlin + Jetpack Compose + Material 3，minSdk 26 / targetSdk 37
- AGP 9.5 + Gradle 9.9，**AGP 内置 Kotlin 编译**，不要加 `org.jetbrains.kotlin.android` 插件
- Navigation 3（`NavDisplay`），不用 Navigation Compose 字符串路由
- 单 module，包分层 `core / data / domain / feature`，依赖单向：feature → domain → data
- 不引入 Hilt，手动 `AppContainer`；Room 2.8 + DataStore 1.3；Glance 1.2；java.time + 注入 `Clock`
- 版本统一写在 `gradle/libs.versions.toml`
- 完整版本表与决策理由见 [doc/开发规划.md](doc/开发规划.md) 第 2 节

## 常用命令

项目脚手架建好后使用标准 Gradle Wrapper（当前目录还没有 `gradlew`，先按 M1 建骨架）：
```powershell
.\gradlew assembleDebug
.\gradlew installDebug
.\gradlew testDebugUnitTest
.\gradlew testDebugUnitTest --tests "*.LearningDayProviderTest"
.\gradlew connectedDebugAndroidTest
.\gradlew lint
```

每个里程碑结束都必须产出可安装的 APK 并手工自测（规划文档第 8 节验收标准）。

## 架构要点（读多个文件才能拼出来的部分）

**唯一日期入口。** 业务日期一律经 `LearningDayProvider`（`now.minusHours(boundaryHour).toLocalDate()`，默认 4 点）。任何地方直接 `LocalDate.now()` 算业务日期都是 bug。ViewModel 与 Repository 都注入它，测试时注入固定 `Clock`。

**依赖方向单向。** `feature → domain → data`，`core` 可被任意层依赖，反向依赖一律禁止。新代码先问放哪一层，再动手。

**不过度工程化。** 单 module、手动 DI 是刻意的选择，不要为了"更现代"引入 Hilt、多 module、KMP。拆分触发条件见规划文档 2.6。

**学习日贯穿一切。** `DailyTask.learningDay` 是统计和顺延的唯一依据；顺延 = 改 `learningDay`，不复制任务。打卡判定、日历热力图、连续天数都按学习日聚合，0 任务的日子是休息日，既不算打卡也不算断签。

**历史固化有边界。** `DailyCheckIn` 固化当天的 `thresholdPercent`（改设置不影响历史）；但 `completedCount`/`totalCount`/`achieved` 在当天任务集合变化时必须重算，否则统计和任务对不上。

**跨日刷新是多入口的。** 前台定时器、`onResume`、`ACTION_TIME_CHANGED`/`ACTION_TIMEZONE_CHANGED`/`ACTION_DATE_CHANGED` 广播、`BOOT_COMPLETED` 都要触发重算，并同步刷新首页、小组件、闹钟。不能只靠 `onCreate`。

**模板生成幂等。** 用 `learningDay + originTemplateId` 去重，每次进首页或跨日时检查，保证一天只生成一次。

**小组件只推送不轮询。** `updatePeriodMillis = 0`，仅在跨日与任务完成事件时 `updateAll`。

## 易错点（提交前自查）

1. 直接调用 `LocalDate.now()` 算业务日期
2. 前台跨 4 点未刷新首页 / 小组件 / 通知
3. 修改达标线导致历史打卡"变脸"
4. 模板重复生成任务
5. 0 任务的日子被算作断签
6. 导入坏文件部分写入（必须先校验 `schemaVersion`，再全量替换）
7. Room 使用 `fallbackToDestructiveMigration()`（必须写显式 Migration）
8. 通知权限被拒后静默失败（必须有应用内提示与降级）

## 开发顺序

M1 骨架与今日任务 → M2 模板与顺延 → M3 通知 → M4 小组件 → M5 统计周报 → M6 壁纸/海报/导入导出 → M7 打磨。规划文档未覆盖的交互细节，选更简单、更少打扰用户的方案，并在代码注释或提交说明中记录决策。
