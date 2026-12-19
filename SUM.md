# HomeworkChecker 项目总结

## 概述

JavaFX 桌面应用，帮助教师在教室展示作业。功能：作业隐式保存、历史查询、一键截屏、锁定防误触、警示卡片、云同步（含连接测试）。版本 `1.7.0-beta`，Maven 构建，目标 Windows x64（NSIS）、Linux x86_64（jpackage `.deb`）与 macOS Intel/Apple Silicon（jpackage + dmgbuild `.dmg`）。

**多语言仅维护 3 种**：简体中文 `zh_CN`、繁体中文 `zh_HK`、英语 `en_US`。其余 8 种（es/fr/ar/ru/bn/de/ja/pt）`.properties` 保留但 UI 已隐藏，不再新增或维护翻译。

> 项目结构请用 codegraph MCP 获取；若无 `.codegraph/`，停止作业并提示用户安装。

---

## 依赖栈

JavaFX 25.0.1（controls/fxml/web）、FastJSON 2.0.47、OkHttp 4.12.0、CommonMark 0.21.0、Logback 1.5.13、Commons IO 2.15.1、JUnit 5.10.0、RichTextFX 0.11.7（编辑控件，JavaFX 25 需 0.11.6+）

---

## 架构

**MVC + Service Layer**：

- **Model**：`Idf`（全局状态池，静态变量共享配置/语言包/缓存）
- **View**：24 FXML + 22 CSS（6 份主题令牌 + 16 份与主题无关的控件/语义样式）
- **编辑控件**：界面多行编辑区统一使用 `service/ui/richtext/RichTextEditor`（RichTextFX `StyleClassedTextArea` + `VirtualizedScrollPane` 封装，样式见 `theme/controls/richtext/rich-text-editor.css`）；当前保持旧版纯文本读写语义以兼容已有数据，样式类与嵌入式对象能力预留给后续富文本/公式扩展。开源许可页与错误详情两处遗留 `TextArea` 暂不切换。
- **图标资源**：`resources/com/xfty/homeworkchecker/icon/` 下按主题分两套完整图标集——`darkness/`（白色线性图标）与 `light/`（黑色线性图标），两者文件名与子目录结构一一对应；彩色图标（`网络.png`、`card/删除.png`、`red.png`、`green.png`）两套共用且内容相同。`logo.png`、`logo-classic.png`、`background/` 不随主题变化，留在 `icon/` 根目录
- **Controller**：`controller/` 处理 FXML 事件与 UI 状态
- **Service**：`service/` 封装业务逻辑，`service/ui/` 按模块分子包

`service/ui/mainPage/` 内部再按职责分子包：
`card/`（卡片渲染/交互/持久化）、`editor/`（编辑区、锁、自动保存）、`toolbar/`（顶栏按钮功能：截屏/历史/设置）、`popup/`（弹窗壳层）、`page/`（主页初始化与窗口监听）、`animation/`（动效工具）

`card/` 内部按「编排 / 编辑态 / 列表数据 / 动效 / 视图构件 / 持久化」再分层（单文件均 ≤500 行）：
`CardUiService`（编排门面，对 MainPage 暴露的唯一入口）→ `CardEditSession`（编辑态+交互锁）、`CardListStore`（列表数据与重建）、`CardEditAnimator`（编辑进出动效+警示色渐变）、`CardListAnimator`（按钮栏/编辑按钮/新增按钮动效）、`CardInsertDeleteAnimator`（插入删除动效）、`CardEditConfirmFlow`（未保存确认）、`CardRenderer`（只读卡片）+ `CardEditBodyFactory`（编辑控件）+ `CardConfirmViews`（删除确认层/保存弹窗）+ `CardUiFactory`（图标按钮与节点属性键）+ `CardFontConfig`；持久化由 `ReminderCardService`（门面）→ `CardStorage`（JSON+SHA256）/ `CardImageStore`（图片文件）承担
- **持久化**：JSON 文件数据库，位于 `~/homeworkChecker/`

---

## 核心数据流

```
Entry.main()
  ├─ 首次运行 → SetupWizard(5步) → FileInitManager.initializeFirstRun()
  └─ 正常启动 → FileInitManager.initializeUserDirectories()
                → 读 config.json / initTemple.txt / config/language.json 到 Idf
                → SingletonInstanceManager(文件锁+WatchService 防多开) → MainPage

MainPage:
  编辑作业 → LockService.unlock() → 编辑 → LockService.lock()(缓存+写库)
  自动保存看门狗: EditStateService 每5s检测, 30s无变化 → LockService.lock()
  警示卡片: CardUiService.onAddCard → ReminderCardService.addCardAtTop(写库+persistentCards.json)
            → CardInsertDeleteAnimator.playInsert → CardListStore.reload(CardRenderer 渲染)
            → 编辑: CardEditAnimator(进出动效) / 删除: CardConfirmViews 确认 → 收起动画 → 落库
  历史查询: LoadHistoryHomework → WeekdayCalculatorService → HomeworkContentFetcherService
            → HomeworkDatabase → HistoryHomeworkChecker 展示
  设置: 字体/字号/图片 → HomeworkArea(Service) → HomeworkDatabase.updateConfig() → config.json
        初始模板 → InitTemplateEditor → changeInitTemple() → initTemple.txt
        语言切换 → languageChooser → changeLanguage() → language.json
        更新 → UpdaterService → HttpClientService(GitHub API) → 下载 .msi → msiexec
        重置 → ResetThings → Idf.needHomeworkShowingAreaClear
```

---

## 关键文件

| 文件 | 职责/依赖 |
|------|-----------|
| `Entry.java` | 启动入口；依赖 `FileInitManager`、`SingletonInstanceManager`、`MainPage`、`SetupWizardController` |
| `Idf.java` | 全局引用池，被所有 controller/service 引用 |
| `MainPage.java` | 主控；依赖约 11 个服务（`HomeworkDatabase`、`MainPageInitService`、`TopButtonService.*`、`PopupService`、`EditMainService`、`EditStateService`、`WindowListener`、`CardUiService`、`LockService`、`ReminderCardService`）；管理 cardContainer 折叠（divider ≥0.90 时 `setManaged(false)`） |
| `HomeworkDatabase.java` | 核心数据服务，被 `MainPage`/`HomeworkArea`/`MainPageInitService`/`HomeworkContentFetcherService`/`Index`/`languageChooser`/`LockService` 使用 |
| `TopButtonService.java` | 含 4 内部类：ScreenshotService、HistoryHomeworkService、SettingsService、AboutService |
| `CardUiService.java` | 卡片区域编排门面（`card/CardUiService`，~450 行）：对外 API + 增删改查流程；按职责拆给 `CardEditSession`/`CardListStore`/`CardEditAnimator`/`CardListAnimator`/`CardInsertDeleteAnimator`/`CardEditConfirmFlow` |
| `service/ui/motion/MotionEasing.java` | 统一动画缓动曲线（`SPRING`/`SPRING_EXIT`/`EASE_OUT_CUBIC`/`SPRING_FADE`） |
| `service/ui/motion/WindowCornerAnimator.java` | 窗口最大化圆角动画：20px ↔ 0px 渐变，支持独立 `Stage` 与设置面板内最大化 |
| `LockService.java` | 锁定/解锁；依赖 `HomeworkDatabase`、`Idf` |
| `ReminderCardService.java` | 卡片数据门面：CRUD + 图片读写；内部委托 `CardStorage`（当日 JSON + SHA256 + persistentCards.json）与 `CardImageStore`（images/ 下的 png） |
| `UpdaterService.java` | 依赖 `HttpClientService`、OkHttp 下载、CommonMark 渲染；内部 `generateUpdateInfoHtml()` 替代旧 `HtmlBuilder` |
| `SetupWizardController.java` | 5 步向导，依赖 `Entry` 加载子步骤 FXML |
| `Settings/Index.java` | 设置面板导航，动态加载子页面到右侧；关于页的许可入口在右侧面板内切换并带返回按钮 |
| `HomeworkArea(Service).java` | 字体/字号/图片卡片设置，封装配置读写与 `updateConfig()` 持久化；字体选择控件为 `FontFamilyPicker`（ComboBox 派生，下拉限高并内置滚动条，样式见 `choicebox.css` + `app.css` 弹出层段） |
| `LoadHistoryHomework.java` | 依赖 `WeekdayCalculatorService`/`HomeworkContentFetcherService`/`ButtonStateManagerService` |
| `DataBaseEditor(Service).java` | 数据库编辑器：列表渲染、查看/删除（含图片清理）、大小计算、retentionDays 持久化 |
| `service/ui/richtext/RichTextEditor.java` | 统一富文本编辑控件封装：主题样式、标准快捷键、右键菜单、占位符、图片粘贴、字体应用与纯文本存储兼容；被主界面/历史查看/设置页/卡片编辑/向导步骤使用 |
| `Personalization(Service).java` | 个性化设置页：3 深 3 浅共 6 套配色卡片（经典/暮色/墨绿/米白色/粉色系/薄荷绿）选中态，theme 代码持久化到 config.json |
| `CloudSync.java` | 云同步设置页：总开关 + 服务器连接测试（OkHttp，复用截屏成功动画反馈） |

---

## 主题与色彩令牌

配色方案由 `theme/<主题>/tokens.css` 的 `-c-*` 令牌唯一定义，界面里不出现任何十六进制色值：

| 路径 | 作用 |
|---|---|
| `theme/classic/tokens.css` | 经典（深色，灰底 + 蓝强调） |
| `theme/dusk/tokens.css` | 暮色（深色，炭灰底 + 琥珀强调） |
| `theme/forest/tokens.css` | 墨绿（深色，墨绿炭底 + 翡翠绿强调） |
| `theme/cream/tokens.css` | 米白色（暖调浅色） |
| `theme/pink/tokens.css` | 粉色系（浅色柔和，淡樱花粉画布 + 低饱和淡粉按钮 + 柔和草莓粉强调） |
| `theme/mint/tokens.css` | 薄荷绿（浅色柔和，淡薄荷画布 + 低饱和淡薄荷按钮 + 柔和青绿强调） |
| `theme/controls/app.css` | 语义类（`.page-root`、`.window-titlebar`、`.panel-titlebar`、`.nav-button`、`.theme-preview-*` 等），只引用令牌 |
| `theme/controls/**` | 既有控件样式（choicebox/slider/datepicker/…），与主题解耦，仅引用令牌 |

- **3 深 3 浅**：深色为经典/暮色/墨绿，浅色为米白/粉色系/薄荷绿；受支持代码统一登记在 `Idf.THEME_CODES`，`Idf.DARK_THEME_CODES` 决定图标目录。
- **浅色主题逻辑**：米白色为近白微暖画布、中性深灰文字、暖棕点缀；粉色系/薄荷绿走柔和淡彩方向——近白淡彩画布、低饱和按钮与选中态、带主题色的深色文字（深莓紫/深松绿）、柔和强调色。强调柔色底（`-c-accent-soft`）上的文字统一用 `-c-text-on-accent-soft`（米白与深色主题为白字，粉色系/薄荷绿为深色字）。深色主题维持「画布最暗、抬升越亮」，暮色/墨绿的控件层采用低饱和色以免发亮。

- `ThemeService.apply(Scene)`：按 `PersonalizationService.getThemeCode()` 给窗口挂上 `tokens.css` + `app.css` 并同步图标；所有 `new Scene(...)`（Entry、About、LoadHistoryHomework、DataBaseEditor 等 8 处）都要调用。首次调用发生在 skin 构建之前，图标另排一次 `Platform.runLater` 补刷。
- **即时换肤**：`ThemeService.applyTheme(code)` 写 config、摘掉旧主题令牌、给所有 `Window` 重挂新令牌、重刷图标，再通知订阅者重绘 Java 侧颜色（导航高亮、配色卡外圈）。订阅用弱引用，订阅方需用字段持有回调，否则会被回收。
- **动态加载要补图标**：设置弹窗（`PopupService.showPopup`）、设置子页（`Index.loadSection`）、向导步骤（`SetupWizardController.loadStep`）都是运行中才解析的，挂载后必须调用 `ThemeIcons.applyToCurrentTheme(root)`；该方法会先 `applyCss()` 触发 skin 构建，并在下一帧再补一次，否则 ScrollPane 内的图标遍历不到。
- **图标随主题**：两套同名资源 `icon/darkness/**`（深色主题，白色线性）与 `icon/light/**`（浅色主题，深色线性）；目录映射由 `ThemeService.iconDirectory()` 统一给出，经典/暮色/墨绿走 darkness，米白色/粉色系/薄荷绿走 light。Java 侧禁止写死 `icon/darkness/`，统一用 `ThemeIcons.setIcon(view, "card/警告.png")`（记录逻辑路径，切换时按路径重载）或 `ThemeService.iconResource(...)`；FXML 里的 `<Image>` 由 `ThemeIcons` 按 URL 目录替换。
- `ThemeService.palette()` / `ThemePalette`：解析 tokens.css 供 Java 取色（导航高亮动画、卡片选中环、截屏绘制、更新日志 HTML），CSS 与 Java 不各存一份色值。
- 卡片/子树需要独立主题时挂 `styleClass="theme-scope"` + 对应 `tokens.css`（个性化页的六张配色卡即如此，缩略图由真实令牌渲染）。
- FXML 的 `styleClass` 属性**不按空格拆分**；一个节点多个类必须用 `<styleClass><String fx:value="…"/></styleClass>`。
- 设置子页共用 `app.css` 语义类组织层次：`.settings-section`（分组面板）、`.settings-tip`（提示条）、`.section-title` / `.section-desc`（标题与说明）、`.field-label` / `.field-value`（字段标签与数值回显）。
- 字体选择器 `FontFamilyPicker` 的下拉层是独立 `PopupControl`，**不继承控件自身 `stylesheets`**；`.combo-box-popup` 相关样式必须放在 Scene 级 `app.css`，收起态 `.font-picker` 样式在 `choicebox.css`。

## 配置文件目录（`~/homeworkChecker/`）

首次启动由 `FileInitManager` 创建：

```
config.json              # 用户配置(字体/字号/自动化清理/theme 配色方案，configVersion=2)
initTemple.txt           # 初始作业模板
config/language.json     # 语言设置
homeworkDatabase/        # 作业数据库(YYYYMMDD, JSON含SHA256)
progress.lock            # 单例文件锁(运行时)
repeatedly.start         # 激活信号文件(临时)
```

---

## 关键特性

- **单例运行**：文件锁防多开；WatchService 监听激活信号使已有窗口前置
- **自动隐式保存**：看门狗每 5s 检测，30s 无变化自动保存并锁定
- **SHA256 校验**：数据库每条记录携带 `dataSHA256`
- **一键截图**：Canvas 渲染文本为图片并存入剪贴板
- **自动更新**：检测 GitHub Releases，下载 .msi 经 msiexec 静默安装（Windows 专属）
- **多语言**：ResourceBundle + properties，仅维护 zh_CN/zh_HK/en_US
- **主题令牌化**：全部界面色值集中在 `theme/<主题>/tokens.css`，换主题 = 换一份令牌；FXML/Java 不再写死颜色
- **配置版本迁移**：`FileInitManager.migrateConfig()` 启动时按 `configVersion` 升级（v1→v2 仅补 `theme` 字段），只追加不改用户已有设置
- **首次向导**：5 步设置语言/字体/模板，含动画
- **彩蛋**：About 页面快速连点触发 EggPlant 游戏
- **自动缩进**：编辑区 Enter 保持当前行缩进
- **可折叠卡片容器**：SplitPane 分隔线 ≥ 9:1 自动折叠，拖回恢复（`setManaged` 控制）
- **警示卡片**：三种严重程度（提示/警告/严重），彩色边框+图标，hover 内联编辑/删除（编辑展开与删除收起均为动画），删除前在卡片内播放模糊变暗确认层（标题/说明/红灰按钮渐显，取消可逆），持久化至作业库 + `persistentCards.json`

---

## Controller ↔ FXML 映射

**直接绑定（FXML 内 `fx:controller`）**：`mainPage`→MainPage；`about`→About；`settings/about`→SettingsAbout；`openSourceLicence`→OpenSourceLicensePanel；`eggPlant`→EggPlant；`languageChooser`→languageChooser；`loadHistoryHomework`、`historyHomeworkChecker`；`settings/{index,homeworkArea,personalization,initTemplateEditor,updater,reset,dataBaseEditor,cloudsync}`；`setupWizard`→SetupWizardController。

**无独立控制器（被动态加载）**：`cardItem`（CardUiService）、`setupWizard/{welcome,language,fontSettings,initialTemplate,finish}`（SetupWizardController）。

**动态加载（加载方 → FXML → 显示方式）**：

| 加载方 | FXML | 显示方式 |
|---|---|---|
| `Entry` | `setupWizard` / `mainPage` | 独立 `Stage` |
| `TopButtonService.{Settings,HistoryHomework,About}Service` | `settings/index`、`loadHistoryHomework`、`about` | `PopupService.showPopup()`→`centerShowingArea` |
| `Index` | `settings/{homeworkArea,personalization,dataBaseEditor,reset,updater,about,cloudsync}`、`languageChooser`、`historyHomeworkChecker`、`openSourceLicence` | `rightShowingArea.setContent()`（关于↔开源许可可返回切换） |
| `LoadHistoryHomework` | `historyHomeworkChecker` | 独立模态 `Stage` |
| `About` | `openSourceLicence`、`eggPlant` | 独立模态 `Stage` |

---

## Linux .deb 打包

`build-deb.sh`（JDK 25 的 `jpackage`）：

```bash
./build-deb.sh                         # 或 JAVAFX_JMODS=/path ./build-deb.sh
# 产物：package/homeworkchecker_<version>_amd64.deb
```

**构建机依赖**：JDK 25（含 jpackage/jlink）、`dpkg-deb`、`fakeroot`、JavaFX jmods（下载解压到仓库根，目录名 `javafx-jmods-<ver>`，脚本自动探测）。

**要点**：
- `linux-deb` profile 的 shade 排除 `org.openjfx:*`，JavaFX 由 jmods 以模块进入 jlink 镜像，避免 `libjfxwebkit.so` 重复打包（67MB → 10MB）。
- 以**非模块化 fat jar** 运行（`--main-jar`）：依赖含 automatic module，jlink 不支持 `--module`；JavaFX 用 `--add-modules` 运行时解析。
- 版本号从 pom 解析：`1.7.0-beta2` → `--app-version 1.7.0` + `--linux-app-release beta2`。
- jpackage 自动扫描原生库生成依赖（GTK/X11 等 `*-t64`），脚本仅补 `fonts-noto-cjk`。
- 安装到 `/opt/homeworkchecker`，启动器 `/opt/homeworkchecker/bin/HomeworkChecker`，创建 `Education` 菜单项。

**适配注意**：自动更新为 Windows 专属（非 Windows 调 `onUnsupportedPlatform()` 提示）；用户数据目录用 `user.home`，跨平台一致。

---

## macOS .dmg 打包

两个独立 GitHub Actions 工作流，分别对应芯片架构（jpackage 不能交叉打包，必须使用对应架构的 runner）：

| 工作流 | Runner | JavaFX jmods | 产物 |
|---|---|---|---|
| `publish-master-macos-intel.yml` | `macos-15-intel`（Intel_Chip） | `openjfx-<ver>_osx-x64_bin-jmods.zip` | `HomeworkChecker-<ver>-macOS-Intel_Chip.dmg` |
| `publish-master-macos-apple.yml` | `macos-15`（Apple_Chip） | `openjfx-<ver>_osx-aarch64_bin-jmods.zip` | `HomeworkChecker-<ver>-macOS-Apple_Chip.dmg` |

**流程**：复用 `linux-deb` profile 构建不含 JavaFX 的 fat jar → `sips`/`iconutil` 由 `launcher/logo.png` 生成 `.icns` → `jpackage --type app-image` 生成 `.app` → ad-hoc `codesign` → `dmgbuild` 封装成带自定义背景与图标布局的拖拽式 DMG。

**触发**：`workflow_dispatch` 手动触发（可选保留 Actions Artifact），或 Release 发布（非 Draft）时自动上传到 Release Assets。

**依赖**：JDK 25、Python 3.12（`dmgbuild` + `Pillow`，仅用于生成 DMG 背景图与布局）。

---

## CI 与 PR 闸门

`.github/workflows/ci.yml`：PR 目标分支为 `develop` 或 `master` 时自动触发（默认 `opened`/`synchronize`/`reopened`）。

- **矩阵**：`ubuntu-latest`（Linux x64）、`windows-latest`（Windows x64）、`macos-15`（Apple Silicon/aarch64），各跑一次 `mvn -B -DskipTests clean package` 并校验 `target/homeworkChecker-<version>-shaded.jar` 非空。
- **闸门 job**：`build` 矩阵全绿后汇总 job `CI Success` 才通过；`if: always()` 保证矩阵失败时它也给出明确失败，避免 required check 一直挂着。
- **阻断合并**：依赖仓库分支保护把 `CI Success` 设为 Required status check（工作流文件本身无法禁用 Merge 按钮）。
- **约束**：不得给该工作流加 `paths` 过滤，否则被跳过的 required check 会永久卡住 PR。

其余 4 个工作流（Windows `.exe`、Debian `.deb`、macOS Intel/Apple `.dmg`）只由 `workflow_dispatch` 或 `release: published` 触发，与 PR 阶段解耦。

PR 描述模板为 `.github/pull_request_template.md`，新建 PR 时自动套用；其勾选项与 `docs/contributing/checklist.md` 对应，改动清单时两处同步。
