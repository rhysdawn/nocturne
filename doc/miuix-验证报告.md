# Miuix 组件库验证报告

> 日期：2026-12-06　版本：`top.yukonga.miuix.kmp:miuix-ui:0.9.4`

## 结论：可以引入，但不建议现在整体替换

能用、能共存、体积影响很小，但它还处于 **0.9.x 且标注 experimental**，API 会变，不适合作为核心 UI 的唯一依赖。

## 实测数据

| 项 | 结果 |
|---|---|
| 依赖解析 | 通过（Maven Central，Apache-2.0） |
| 与现有技术栈共存 | 通过（Kotlin 2.4.21 / Compose BOM 2026.12 / AGP 9.5 / Room / Navigation 3 均无冲突） |
| 编译 | 通过，无需额外配置 |
| 真机运行 | 通过，无崩溃 |
| Release 包体积变化 | **0 字节**（R8 在未使用时完全移除） |
| 运行时内存 | PSS 约 119 MB（与其他 Compose App 相当） |
| 组件可用性 | Card / Button / TextField / Checkbox / Switch / TopAppBar / SmallTitle / CircularProgressIndicator 全部正常 |

## 验证方式

用同一份 `TodayViewModel` 和 Room 数据渲染了两个界面：
- Material 3 版本：`feature/today/TodayScreen.kt`
- Miuix 版本：`feature/miuix/MiuixTodayScreen.kt`

通过构建参数切换：`./gradlew assembleDebug -PmiuixPreview=true`。

## 值得注意的点

1. **API 签名与 Material 3 不同**。例如 `Checkbox` 用的是 `state = ToggleableState` + `onClick`，不是 `checked` + `onCheckedChange`。迁移时每个组件都要改。
2. **`CircularProgressIndicator` 在 0% 时只画一个起点小点**，不是空白圆环。这是它的设计，但和 Material 3 观感差异明显。
3. **`miuix-icons-symbol` 没有 0.9.4 版本**，目前只有 `miuix-ui` 可用；图标需另找方案。
4. **`CircularProgressIndicator` 尺寸由自身参数控制**，外部用 `Modifier.width()` 会把圆压扁。
5. 依赖 `org.jetbrains.compose` 系列（Compose Multiplatform 的构建产物），但通过 Gradle 变体解析到 `androidApiElements`，在纯 Android 项目中正常工作。

## 建议

**现在不要整体替换。** 理由：
- 0.9.x + experimental 标注，意味着 API 可能随时 breaking change
- 每个组件都要重写调用方式，工作量不小
- 现有的 Material 3 界面已经能正常工作

**可以考虑的用法：**
- 只在少数页面局部引入，做视觉差异化（比如设置页、关于页）
- 等它发布 1.0 稳定版后再评估整体迁移
- 如果决定要小米风格，直接按它的设计规范自己写 Compose 组件可能更可控

## 验证代码位置

`app/src/main/kotlin/io/github/rhysdawn/nocturne/feature/miuix/MiuixTodayScreen.kt`

默认不编译进正式版（`MIUIX_PREVIEW` 开关为 false，R8 会移除）。
