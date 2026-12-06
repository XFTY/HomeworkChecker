# PR 代码要求

[← 返回贡献者指南](../../CONTRIBUTING.md)

本页列出合入 `develop` 的代码需要满足的三项要求，评审时按此逐条核对。

项目在 Linux / Windows / macOS 三个平台上由 CI 编译打包，运行环境为 Java 25 + JavaFX。在单一平台上可用的代码，不一定在其他平台可用；包含多个互不相关改动的 PR，评审范围与回滚范围都不明确。以下三项要求在评审中作为合并依据。

## 跨平台代码

目标：代码在三个平台上都能构建并运行；平台差异由显式的分支或降级处理覆盖。

### 原则

1. 优先使用 Java 标准库（`java.nio.file`、`java.util.prefs`、`java.awt.Desktop` 等）完成文件、路径与系统交互。用标准库实现的操作不需要平台判断。
2. 不在业务逻辑中直接调用 `cmd`、PowerShell 或 bash。仅在标准库无法实现时（例如调用平台专有安装器）才调用系统命令。
3. 调用系统命令前，用 `System.getProperty("os.name")` 判断平台，并为每个平台提供对应实现。
4. 对不支持的平台给出明确处理：提示用户、禁用入口，或抛出带说明的异常。避免出现仅在 Windows 可用、其他平台抛异常或静默失败的情况。

### 示例一：打开文件或目录

反例：系统命令直接写在业务逻辑中。macOS 与 Linux 上没有 `cmd`，`exec` 会抛出 `IOException`。

```java
Runtime.getRuntime().exec("cmd /c start " + file.getAbsolutePath());
```

正例：先使用标准 API，不可用时按平台分支，并为其余平台保留异常出口。

```java
/** 系统名称（小写），用于平台分支判断 */
private static final String OS_NAME = System.getProperty("os.name").toLowerCase();

/**
 * 使用系统默认程序打开文件。
 *
 * @param file 待打开的文件
 * @throws IOException 当前平台没有可用的打开方式时抛出
 */
public void openFile(File file) throws IOException {
    // 桌面环境支持时走标准 API，覆盖 Windows、macOS 与常见 Linux 桌面
    if (DESKTOP.isSupported(Desktop.Action.OPEN)) {
        DESKTOP.open(file);
        return;
    }

    // 无桌面支持时按平台调用系统命令
    if (OS_NAME.contains("win")) {
        new ProcessBuilder("explorer", file.getAbsolutePath()).start();
    } else if (OS_NAME.contains("mac")) {
        new ProcessBuilder("open", file.getAbsolutePath()).start();
    } else if (OS_NAME.contains("linux")) {
        new ProcessBuilder("xdg-open", file.getAbsolutePath()).start();
    } else {
        // 未知平台不做静默降级，交由调用方提示用户
        throw new UnsupportedOperationException("当前平台不支持打开文件：" + OS_NAME);
    }
}
```

### 示例二：路径拼接

反例：分隔符写死；同时用路径内容推断平台，而该结果与平台上有哪些命令可用无关。

```java
String path = "data\\cards.json";
boolean isWindows = path.contains("\\");
```

正例：由 `Path` 处理分隔符，用户目录取自系统属性。

```java
// 分隔符由 Path 按平台处理
Path cardFile = Path.of("data", "cards.json");

// 用户目录使用系统属性，不拼接固定路径
Path home = Path.of(System.getProperty("user.home"));
```

### 示例三：项目中的现有实现

`src/main/java/com/xfty/homeworkchecker/service/ui/settings/UpdaterService.java` 的 `installUpdate` 按平台分支：Windows 分支执行下载与安装，其他平台调用 `installCallback.onUnsupportedPlatform()`，由界面提示用户手动更新。

```java
String osName = System.getProperty("os.name").toLowerCase();

if (osName.contains("win")) {
    // Windows：下载并运行安装包
    startDownload(downloadUrl, installCallback);
} else {
    // macOS / Linux：自动更新暂不支持，交由界面提示
    installCallback.onUnsupportedPlatform();
}
```

### 检查项

- 新增代码中是否出现 `cmd`、`powershell`、`bash`、`sh -c` 等命令字符串；出现时是否确有必要。
- 系统命令是否有对应的平台分支，判断依据是否为 `System.getProperty("os.name")`。
- 不支持的平台是否有明确处理（提示、禁用入口或带说明的异常），是否存在空的 `catch`。
- 路径、换行符、编码是否通过 Java API 处理（`Path`、`System.lineSeparator()`、显式 `Charset`），是否硬编码了 `C:\`、`/tmp`、`\r\n`。
- PR 描述是否注明已验证的平台；未验证的平台一并注明，便于评审时复核。

## 最小改动原则

一个 Pull Request 对应一个功能。改动范围明确、可独立回滚的 PR，评审与问题定位都更直接。

### 规则

1. 一个 PR 对应一个功能：例如「调整卡片圆角」「新增查看历史作业页面」「新增导出功能」这类可独立描述、可独立回滚的改动。
2. 同一 PR 中不混装多个功能，也不混入构建脚本与依赖版本的改动。
3. 重构与功能分开提交：重构 PR 只改结构、不改行为；功能 PR 基于重构后的代码。
4. 不做与目标无关的格式化：全文件重排、缩进调整、import 排序、术语批量替换都会使 diff 难以定位实际改动。
5. 只清理本次改动产生的无引用代码；既有的未使用代码与旧注释不在本次范围。

> 对同时包含多个功能、大面积重构或全仓库格式化的 PR，维护者可以不做逐行评审直接关闭。

### 示例：范围明确的功能 PR

分支 `feat/card-export`，标题「feat: 支持把卡片导出为图片」，改动范围：

- 新增 `CardExportService`，负责截图与保存；
- 主页面卡片右键菜单新增「导出图片」一项；
- 文案资源文件新增两条文案；
- `SUM.md` 增补该服务的说明。

### 示例：包含多个改动的 PR

分支 `update` 同时包含以下改动：

- 调整卡片圆角与阴影；
- 新增「查看历史作业」页面；
- `CardStorage` 由静态工具类改为实例并引入依赖注入；
- 全仓库缩进改为 4 空格；
- 升级 JavaFX 版本。

这类 PR 的评审对象不明确：难以判断回归风险的来源；其中任一项被否决时整个 PR 需要重做；回滚会同时撤回已认可的改动；格式化改动使实际 diff 被大量空白行掩盖。上述改动建议按功能拆分为多个 PR。

### 拆分方式

- 以改动块为单位判断：删掉该改动后本次功能是否仍成立；成立则属于其他 PR。
- 存在依赖时按顺序拆分：先提重构 PR，合入后再提功能 PR，并在两个 PR 描述中互相引用。
- 随功能必需的配套改动属于同一 PR：新增文案、注册服务、更新 `SUM.md`、修复本次改动引入的编译错误。
- 拆分方式不确定时，可先在 Issue 中说明整体方案，由维护者协助划分边界。

### 检查项

- PR 标题是否能用一句话概括，且只有一个动作（如「新增 …」「修复 …」「调整 …」）。
- diff 中是否包含与目标无关的格式化、重命名、依赖升级或注释改写。
- 是否改动了与目标无关的既有实现；如有必要，是否已在 Issue 中与维护者确认。
- 若包含重构，重构与功能是否分属两个 PR。
- 改动涉及项目结构时，是否同步更新 `SUM.md`。

## 注释要求

新增和修改的代码需要写中文注释。该要求与代码来源（手写、AI 生成、复制）和代码复杂度无关。

### 规则

1. 类与方法使用 Javadoc：类注释说明职责，方法注释说明用途、参数与副作用。
2. 关键逻辑添加行内注释：分支条件、循环意图、异步回调、状态变更、边界处理需说明原因。
3. 非 0/1 的字面量提取为具名常量，并注明单位与取值依据。
4. 注释说明设计原因，不复述语句本身。
5. 功能代码变更时同步更新相关注释，避免注释与实现不一致。
6. 只更新本次改动涉及的注释，其余注释保持原样，以减少无关 diff（见[最小改动原则](#最小改动原则)）。

### 示例一：类与方法

反例：缺少注释，方法的副作用未说明。

```java
public class CardStorage {
    public void save(Card card) throws IOException { ... }
}
```

正例：类注释说明职责，方法注释说明行为与失败条件。

```java
/**
 * 卡片本地存储：负责卡片 JSON 的读写与目录初始化。
 */
public class CardStorage {

    /**
     * 将卡片写入本地 JSON 文件；已存在同 id 卡片时覆盖。
     *
     * @param card 待保存的卡片，id 不能为空
     * @throws IOException 目录不可写或磁盘写入失败时抛出
     */
    public void save(Card card) throws IOException { ... }
}
```

### 示例二：魔法数字

反例：`480` 的含义与单位未说明，阅读代码时无法判断该阈值的来源。

```java
if (containerWidth > 480) {
    applyTwoColumnLayout();
}
```

正例：提取为具名常量，并注明单位与用途。

```java
/** 卡片双列布局的宽度阈值（像素）：小于该值时改为单列，避免文字被挤压 */
private static final double TWO_COLUMN_WIDTH_THRESHOLD = 480;

if (containerWidth > TWO_COLUMN_WIDTH_THRESHOLD) {
    applyTwoColumnLayout();
}
```

### 示例三：关键逻辑

反例：延时 200 毫秒的原因未说明。

```java
PauseTransition delay = new PauseTransition(Duration.millis(200));
delay.setOnFinished(e -> refreshCardList());
delay.play();
```

正例：注释说明该延时解决的时序问题。

```java
// 卡片列表的删除动画需要一帧时间完成布局回收，
// 立即刷新会读到过期的子节点数量，因此等待 200ms（动画时长）后再重排。
PauseTransition delay = new PauseTransition(Duration.millis(200));
delay.setOnFinished(e -> refreshCardList());
delay.play();
```

### 使用 AI 编程工具时

AI 生成的代码同样需要中文注释。多数工具的默认输出不带注释或使用英文注释，可在提示词中说明要求，并在提交前逐文件补充。

以下情况在评审中通常会被要求修改：

- 整段英文注释；
- 仅复述语句的注释；
- 与实现不一致的过期注释；
- 示例或占位注释留在生产代码中。

仓库根目录的 [`AGENTS.md`](../../AGENTS.md) 已将注释要求写入 AI 助手准则，使用 AI 工具时可确认其被读取生效。

### 检查项

- 新增的类、方法是否有中文 Javadoc，并说明职责与副作用。
- 新增的分支、异步回调、边界处理是否有说明原因的行内注释。
- 非 0/1 字面量是否提取为具名常量并注明单位与含义。
- 是否残留英文注释、复述语句的注释，或与代码不一致的注释。
- AI 生成的部分是否已逐段检查并补充中文注释。

---

[← 返回贡献者指南](../../CONTRIBUTING.md) | [下一篇：本地打包 →](./packaging/README.md)
