# i黄金 · iGold

[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/platform-Android%207.0%2B-3DDC84.svg)](#下载与安装)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF.svg)](#五构建)
[![Version](https://img.shields.io/badge/version-1.1.2-orange.svg)](CHANGELOG.md)

一个只做一件事的 Android 行情 App：**以秒级刷新显示国际金价（美元/盎司）与人民币金价（元/克）**，并把全球主要黄金相关品种放在同一屏对比。苹果风格、圆润卡片、暖橙奶油配色，打开即看，不需要任何输入。

## 下载与安装

- 安装包在 [Releases](https://github.com/GTR369/i-gold/releases) 页面，下载 `i黄金-1.1.2.apk`（约 5.9 MB），支持 Android 7.0 及以上。
- 首次安装需在系统设置里允许「安装未知来源应用」。
- 自己从源码编译出的包与官方包签名不同，不能覆盖安装官方版本；如需替换，先卸载再装。

## 界面

| 浅色 · 元/克 | 深色 · 元/克 | 秒时曲线 |
| --- | --- | --- |
| <img src="docs/screenshots/01-home-light.png" width="230"> | <img src="docs/screenshots/02-home-dark.png" width="230"> | <img src="docs/screenshots/03-chart-second.png" width="230"> |

| 美元/盎司 | 设置页 |
| --- | --- |
| <img src="docs/screenshots/04-usd-ounce.png" width="230"> | <img src="docs/screenshots/05-settings.png" width="230"> |

- 应用名：**i黄金**
- 版本：**1.1.2**（versionCode 160）
- 包名：`com.igold.app`
- 技术栈：Kotlin + Jetpack Compose（Compose BOM 2024.05.00）+ Paparazzi 离屏截图自检
- 最低系统：Android 7.0（API 24），compileSdk / targetSdk 34
- 签名：本地 `igold-release.jks`（CN=iGold），与 1.0.0 同一证书，可直接覆盖安装

---

## 一、界面里有什么

| 模块 | 内容 |
| --- | --- |
| 顶部栏 | i黄金标志、版本标签、右上角设置按钮 |
| 实时栏 | 设备时间（秒级跳动）、在线呼吸点、数据源行情时间（秒）、刷新间隔 1s / 3s / 5s / 10s、立即刷新 |
| 主图卡片 | 当前主品种大号价格、涨跌额与涨跌幅、交易中 / 休市 / 已停盘 / 行情滞后状态、秒时 / 分时 / 日K / 周K 四档图表（右侧价格轴、底部时间轴、虚线网格、今开参考点线）、今开 / 最高 / 最低 / 昨收、该品种交易时段 |
| 计价单位 | 美元/盎司 ・ 元/克 ・ 元/千克 三档一键切换，图表刻度与高低标签跟随单位 |
| 指标网格 | 金银比、国际金价折算人民币、国内溢价（元/克）、美元人民币汇率 |
| 可收纳板块 | 交易时段 / 行情列表 / 汇率换算三个大选项，默认收起，点按展开（弹簧动画 + 箭头旋转） |
| 行情列表 | 全部 / 国际现货 / 国际期货 / 中国市场 分组筛选，点击卡片即设为主图 |
| 汇率换算 | 17 种常见货币互算：输入金额 + 选择基准货币，即时算出全部币种结果 |
| 设置页 | 通用（主界面风格 / 刷新频率 / 计价单位 / 恢复默认）、使用指南、权限说明、隐私政策、用户协议、APP 简介、版本 |

指南、权限、隐私、协议均以「从被点那行长出来的浮层」呈现，不跳二级页面。

## 二、覆盖的行情品种

| 品种 | 代码 | 市场 | 原始单位 |
| --- | --- | --- | --- |
| 伦敦金现（现货黄金） | XAU/USD | 国际现货 | 美元/盎司 |
| COMEX 黄金 | GC | 国际期货（纽约商品交易所） | 美元/盎司 |
| COMEX 白银 | SI | 国际期货 | 美元/盎司 |
| 沪金主连 | AU0 | 上海期货交易所 | 元/克 |
| 黄金 T+D | AUTD | 上海黄金交易所 | 元/克 |
| 沪金 99.99 | AU9999 | 上海黄金交易所 | 元/克 |

汇率：USD / EUR / GBP / JPY / HKD / AUD / CAD / CHF / SGD / KRW / NZD / MYR / TWD / RUB / INR / TRY 对人民币。

## 三、数据来源与口径

- 行情快照：`hq.sinajs.cn`（需带 `Referer: https://finance.sina.com.cn`，GBK 解码），字段含今开 / 最高 / 最低 / 昨收 / 秒级行情时间。
- 图表：`stock2.finance.sina.com.cn` 的 jsonp 接口——外盘分时 `getGlobalFuturesMinLine`、日K `getGlobalFuturesDailyKLine`、内盘分钟线 `getFewMinLine`、日K `getDailyKLine`；周K 由日K 按自然周聚合。
- 上金所 AUTD / AU9999 无独立 K 线接口，图表回退到沪金主连并在图上注明。
- 秒时曲线由 App 内按刷新频率实时采样累积，只保留最近若干点。

**两处高低值为什么可能不同**（App 内「使用指南」第七节也写了）：图内「今日最低 / 最高」取自曲线采样点，分时是每分钟一个价格；卡片下方「最高 / 最低」是数据源逐笔统计，能包含分钟内的瞬时冲高与插针。因此图内极值通常落在快照高低之间、范围更窄，属正常口径差异，不是数据错误。想知道当天真实高低点看下方「最高 / 最低」，想知道当前相对今开涨跌看线条颜色（高于今开为红、低于为绿）。

## 四、版本号规则（十二进制，仅内部使用，App 界面只显示 v 号）

每位取值 **0 ~ 11**，满 12 进 1，10 记作 **A**、11 记作 **B**；`versionCode = major*144 + minor*12 + patch`。

```
1.0.0 → 1.0.1 → … → 1.0.9 → 1.0.A → 1.0.B → 1.1.0
```

1.0.C / 1.0.D 曾误用过 B 之后的字符，1.1.0 起回归规则；为保证已安装版本能覆盖升级，1.1.0 取 versionCode 158、1.1.1 取 159、1.1.2 取 160，按顺序单调递增。

## 五、构建

环境：JDK 17、Android SDK Platform 34 + Build-Tools 34.0.0、Gradle 8.7。

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
export PATH=$JAVA_HOME/bin:$PATH

gradle --no-daemon assembleRelease   # 产物 app/build/outputs/apk/release/app-release.apk
gradle --no-daemon recordPaparazziDebug   # 生成界面截图 app/src/test/snapshots/images/*.png
```

`local.properties` 里至少需要 `sdk.dir=...`；仓库已包含 `gradlew`、`gradlew.bat` 与 `gradle/wrapper/gradle-wrapper.jar`，检出后直接 `./gradlew assembleRelease` 即可，无需另装 Gradle。

### 签名配置（不写进仓库）

签名文件与口令都放在 `local.properties`（已被 gitignore），或用同名环境变量：

```properties
igold.storeFile=igold-release.jks
igold.storePassword=***
igold.keyAlias=igold
igold.keyPassword=***
```

没有 keystore 时 release 构建会退化为未签名产物，源码仍可正常编译，方便只做代码检出与调试。

## 六、工程结构

```
app/src/main/java/com/igold/app/
├── MainActivity.kt          入口、主题模式、页面路由
├── data/
│   ├── GoldRepository.kt    行情快照拉取与解析
│   ├── ChartRepository.kt   分时 / 日K / 周K，含 3 分钟缓存
│   ├── GoldData.kt          Quote / MarketSnapshot / MarketState 等模型
│   ├── TradingHours.kt      各市场交易时段、节假日休市与滞后兜底判定
│   ├── MarketCalendar.kt    美历 / 国内法定节假日表
│   ├── Http.kt              OkHttp 封装（Referer / UA / GBK）
│   └── Prefs.kt             仅持久化 theme_mode
└── ui/
    ├── Theme.kt             浅 / 深两套调色板，GoldColors 唯一色值出口
    ├── Components.kt        SoftCard / ListRow / SegmentedControl 等
    ├── HomeScreen.kt        首页：实时栏、主图卡片、计价单位、指标、三块收纳区、汇率
    ├── Charts.kt            折线图（单色 + 今开点线 + 高低标签）与 K 线图
    └── SettingsScreen.kt    设置页、文档浮层、屏幕路由定义
```

测试：`HomeScreenshotTest` 用 Paparazzi 在 JVM 上渲染 20 个界面场景（浅/深色、三档计价单位、四档图表、三块收纳、文档浮层等）；`ChartEdgeCaseTest` 覆盖图表边界数据（空序列、单点、两点、整段全平、含 0 值、180 点实时段）；`QuoteStatusTest` 覆盖节假日休市、行情滞后与时段开关盘判定；`TradingHoursTest` 打印各时点的交易时段文案并校验节假日命中。

## 七、说明

- 全部行情来自公开接口，可能延迟或中断；本 App 仅供个人参考，不构成投资建议。
- 不收集任何个人数据，无账号体系、无统计 SDK，行情与汇率请求里只有品种代码。
- 行情与汇率数据来自新浪财经等公开接口，**数据版权归各数据提供方所有**；本项目与新浪财经、同花顺、上海黄金交易所、CME Group 等机构无任何关联，未获其授权或背书，请勿将本项目用于商业数据分发。
- 版本变更明细见 [CHANGELOG.md](CHANGELOG.md)。

## 八、许可

本项目以 [Apache License 2.0](LICENSE) 开源，Copyright © 2026 GTR369。

你可以自由使用、修改、分发，包括商业用途，但需保留版权与许可声明；如修改后分发，请在改动文件中注明。许可同时包含专利授权条款。第三方库遵循各自许可（Kotlin、Jetpack Compose、OkHttp 等）。
