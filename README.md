# 夜灯 Nocturne

极简考研打卡 App。打开就知道今天学什么，点两下完成打卡。

- 本地优先：无账号、不联网，数据只存在本机
- 学习日边界：凌晨 4 点（可调 0–6 点），0–4 点的操作归属前一天
- 自定义达标线：默认 80%，历史记录固化当天规则
- 不做断签清零、不做排行榜

## 技术栈

Kotlin · Jetpack Compose · Material 3 · Navigation 3 · Room · DataStore · AGP 9（内置 Kotlin）

minSdk 26，compileSdk/targetSdk 37。

## 构建

需要 JDK 17+ 与 Android SDK Platform 37。

```powershell
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew installDebug
```

产物在 `app/build/outputs/apk/debug/app-debug.apk`。

## 结构

```
app/src/main/kotlin/io/github/rhysdawn/nocturne/
├── core/       学习日、主题、通用组件
├── data/       Room、DataStore、Repository
├── domain/     模型与纯逻辑（可单测）
├── feature/    今日 / 统计 / 模板 / 设置 / 引导
└── ui/         导航
```

依赖方向单向：`feature → domain → data`，`core` 可被任意层依赖。

## 文档

- [开发规划](doc/开发规划.md)
- [CLAUDE.md](CLAUDE.md)

## 第三方资源

- **思源宋体**（Source Han Serif SC）子集，仅用于倒计时与完成率的强调字阶。
  依 SIL Open Font License 1.1 使用，本仓库中的字体已子集化并改名（OFL 要求
  修改版不得沿用保留字体名「Source」），许可证全文见
  [licenses/SourceHanSerif-OFL.txt](licenses/SourceHanSerif-OFL.txt)。
