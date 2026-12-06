# 界面结构与组件映射（M3 Expressive，克制版）

> 目标：只取 5 项 expressive 能力，其余保持 M3 默认。hero moment 全 App 只有一个。
> 版本：Material3 1.5.0 / Compose BOM 2026.12.00 / minSdk 26

## 0. 与当前实现的差异（需要改回的）

上一轮为了"完全体 MD3E"做了几处超出本清单的改动，这版按你的原则回退：

| 当前 | 改回 |
|---|---|
| 自定义大圆角 Shapes（8/12/16/24/32dp） | 删除，用 `MaterialTheme` 默认 Shapes |
| 底部 `ShortNavigationBar`（MD3E） | 改回 M3 默认 `NavigationBar` |
| 「完美一天」常驻 `MaterialShapes.Sunny` 徽章 | 删除常驻徽章，只在 hero moment 出现 ≤1.2s |
| 设置页 `LoadingIndicator` 弹窗 | 改为纯文字「正在导出…」对话框，不放转圈组件 |
| 科目选择用 `ToggleButton` | 改回 `FilterChip`（ToggleButton 让给打卡交互） |
| 倒计时 `fontSize = 64.sp` 手写 | 改用 `typography.displayLargeEmphasized` |

## 1. 全局设计令牌

### 字体
不改 `Typography` 的其余样式，只把两个强调字阶换成衬线（思源宋体子集，见 `NocturneTypography.kt`）：

- 倒计时天数 → `displayLargeEmphasized` + `NocturneSerif`
- 今日完成率 → `displaySmallEmphasized` + `NocturneSerif`

其余全部沿用默认字阶。不做大标题。宋体只给这两处，
正文保持黑体，避免整屏变重。

### 动效
`MaterialTheme(motionScheme = MotionScheme.expressive())`，全局唯一来源。所有动画只用：

```kotlin
MaterialTheme.motionScheme.defaultSpatialSpec()   // 位移/尺寸/形状
MaterialTheme.motionScheme.fastEffectsSpec()      // 颜色/透明度
```

禁止 `tween(300)` 这类手写时长。

### 颜色
**不用动态取色。** 壁纸饱和度不可控，而「减压」要求界面整体安静，
所以颜色全部手写在 `NocturneColors.kt`，并且预先就压过饱和度——
不是取完色再降。

- 主色：暖棕 `#8F5233`（浅色）/ `#FFB68C`（深色）
- 底色：米白 `#FCF8F4` / 暖黑 `#16120F`
- 关键一条：`surfaceTint = Transparent`。M3 默认给抬起表面叠主色调，
  暖色系里会泛脏黄；关掉后层级只靠 `surfaceContainer` 区分
- 背景保持大留白：页面底色用 `surface`，卡片用 `surfaceContainer`

### 形状
比 M3 默认更圆一档（`NocturneShapes.kt`）：

| 令牌 | M3 默认 | 夜灯 |
|---|---|---|
| extraSmall | 4 | 8 |
| small | 8 | 14 |
| medium | 12 | 20 |
| large | 16 | 26 |
| extraLarge | 28 | 32 |

圆角一大，界面就从「系统控件」变成「纸片」。

## 2. 逐屏组件映射

### 今日页（唯一有 expressive 的页面）

| 区域 | 组件 | expressive 用法 |
|---|---|---|
| 页面容器 | `Scaffold`，**不设 TopAppBar** | 去掉顶部标题，页面直接从倒计时开始 |
| 倒计时 | `Column` + `Text` | 天数用 `displayLargeEmphasized`；「天」用 `labelLarge` |
| 完成率 | `Row` + `Text` | 数字用 `displaySmallEmphasized`，显示 `4/5` |
| 进度环 | 自绘 `Canvas`（保留达标线刻度） | 仅进度变化用 `defaultSpatialSpec()`；刻度静止 |
| 今日任务 | `ListItem` × N，包在一个 `Column` 里 | `ListItemDefaults.segmentedShapes(index, count)` 做整组分段圆角 |
| 任务勾选 | `ToggleButton` | `ToggleButtonShapes(shape = 小圆角方形, pressedShape = 压扁, checkedShape = CircleShape)` |
| 科目标签 | `FilterChip` | 无（M3 默认） |
| 快速添加 | `OutlinedTextField` + `FilledIconButton` | 无 |
| 欠账条 | `Surface` + `Row` | 无 |
| 凌晨提示 | `Surface` + `Text` | 无 |

`ListItem` 结构：

```
ListItem(
  leadingContent  = { ToggleButton(...) },        // 打卡控件
  supportingContent = { Text(subject) },
  trailingContent = { IconButton(Delete) },
  shapes = ListItemDefaults.segmentedShapes(index, count),
  colors = ListItemDefaults.colors(containerColor = surfaceContainer),
)
```

分段圆角：首项上圆角、中间直角、末项下圆角，整组像一个胶囊容器。这是第 4 项的全部内容，不加额外动效。

**整组必须放在同一个父容器里**，间距用 `ListItemDefaults.SegmentedGap`（2dp）。
放在 `LazyColumn` 的多个 item 里，外层 `spacedBy` 会把每张卡切成独立圆角块，
分段语义直接失效。

**`ToggleButton` 必须显式给颜色。** 未选中时的默认容器色就是 `surfaceContainer`，
和卡片同色，整个按钮在未完成状态下完全不可见。未选中用透明底 + `outline` 描边，
选中用 `primaryContainer` 填充。

### 统计页
纯 M3 默认。`TopAppBar` + 两个数字块 + 月历网格（现有实现不动）。无 expressive、无动效。

### 重复页
纯 M3 默认。`TopAppBar` + `ListItem` 列表 + `FloatingActionButton` + 编辑对话框。无 expressive。

### 设置页
纯 M3 默认。分组 `Card` + 滑杆 + 单选项 + 数据导入导出。
导出/导入进行中：弹一个只有文字「正在导出…」的 `AlertDialog`，不放任何转圈组件。

### 引导页
保持现状，不加 expressive。倒计时日期用默认字阶。

## 3. Hero moment（全 App 唯一）

**触发**：`result.isPerfect` 由 false 变 true 的那一刻，即当天最后一个任务被勾上。
**限制**：每个学习日只播一次（用 `learningDay` 做 key 的标记位），重进页面不重播。

**时序（总 1200ms）**：

| 时间 | 内容 |
|---|---|
| 0–250ms | 被点的那颗 `ToggleButton` 由方形弹簧变圆形（`checkedShape` + `defaultSpatialSpec`） |
| 250–700ms | 进度环补完最后一段，同时一道额外的浅色弧从起点扫过并收束到终点（「波浪收束」） |
| 700–1050ms | 进度环中心浮出一个 `MaterialShapes` 多边形，做一次形状变形（如 Cookie4Sided → Circle）后淡出 |
| 1050–1200ms | 全部静止。不留徽章、不留标记 |

**实现要点**：
- 形状变形用 `androidx.graphics.shapes.Morph(a, b)` + `Morph.toPath(progress)`
- 所有进度值由 `Animatable` 驱动，spec 来自 `motionScheme`
- ⚠️ 风险：`Morph` 要求两个多边形顶点数一致，否则抛异常。`Cookie4Sided` 与 `Circle` 是否匹配需要在实现时先验证；不匹配则退回「单个多边形 + 缩放旋转」，视觉近似

## 4. 明确不做

- 统计 / 重复 / 设置 / 引导页：零 expressive、零额外动效
- 不用 `LoadingIndicator`、不用任何常驻循环动画
- 不用 `ButtonGroup`（需要配套 `ButtonGroupMenuState`，为单个勾选引入过度设计）
- 不用 `Carousel`、`FloatingToolbar`、`SplitButton`
- 不用高饱和撞色；所有强调色只出现在两处数字和进度环
- 倒计时不做逐秒跳动，静态渲染
- 不给卡片加 hover/press 形变

## 5. 已确认

1. 「今日完成率」显示 `4/5`，不用百分比
2. 配色改为**手写固定暖色**，不用动态取色（见第 1 节）
3. 打卡控件用单个 `ToggleButton`，不用 `ButtonGroup`
