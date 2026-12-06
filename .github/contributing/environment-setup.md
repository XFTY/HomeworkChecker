# 环境配置与首次运行

[← 返回贡献者指南](../CONTRIBUTING.md)

本页指导您安装 JDK 25、Maven 3.9.x，配置 IDE，并完成项目的首次构建与运行。

> 开始前请先阅读[分支模型](./branch-model.md)：`master` 禁止直接提交，所有改动只能合并到 `develop`。

## 1. 系统与工具要求

操作系统：

- Windows 10 / 11（x64）
- macOS 13+（Intel / Apple Silicon）
- Debian Linux 及其衍生版（Ubuntu、Linux Mint、Deepin 等，需支持 Java 25）

> PS：其他 Linux 发行版或许也可以，但未经验证。

工具链：

| 工具 | 版本要求 | 说明 |
| --- | --- | --- |
| Git | 2.30+ | 克隆、分支与 PR 操作 |
| JDK | **OpenJDK 25** | 项目 `source` / `target` 均为 25，JDK 17、21 无法编译 |
| Maven | 3.9.x | 构建与运行 |
| IDE | VS Code（首选）或 IntelliJ IDEA 2025.2+ | 代码编辑与调试 |

下载地址：

- [Git](https://git-scm.com/downloads)
- [OpenJDK 25](https://learn.microsoft.com/zh-cn/java/openjdk/download)（也可使用 [Eclipse Temurin 25](https://adoptium.net/temurin/releases/?version=25)）
- [Apache Maven 3.9.x](https://maven.apache.org/download.cgi)
- [Visual Studio Code](https://code.visualstudio.com/download) / [IntelliJ IDEA](https://www.jetbrains.com/zh-cn/idea/download/)

## 2. 安装 JDK 25 与 Maven

### Windows

1. 安装 JDK 25（Temurin 或 Microsoft OpenJDK），假设安装目录为 `C:\Program Files\Java\jdk-25`。
2. 打开「系统属性 → 高级 → 环境变量」：
   - 新建系统变量 `JAVA_HOME`，值为 `C:\Program Files\Java\jdk-25`；
   - 在 `Path` 中新增 `%JAVA_HOME%\bin`。
3. 解压 Maven 3.9.x 到 `C:\Program Files\Apache\maven`：
   - 新建系统变量 `MAVEN_HOME`，值为该目录；
   - 在 `Path` 中新增 `%MAVEN_HOME%\bin`。
4. **重新打开** PowerShell 或 CMD，执行下面的「验证安装」命令。

> 不要用 `setx PATH "...;%PATH%"` 批量改写 `Path`，容易触发 1024 字符截断；请通过图形界面编辑。

### macOS

使用 Homebrew 安装（若 `openjdk@25` 不可用，请改用 Temurin 25 的 `.pkg` 安装包）：

```bash
brew install openjdk@25 maven git
sudo ln -sfn "$(brew --prefix openjdk@25)/libexec/openjdk.jdk" /Library/Java/JavaVirtualMachines/openjdk-25.jdk
```

让终端默认使用 JDK 25（写入 `~/.zshrc`）：

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 25)"
```

Apple Silicon 机器无需手动指定 JavaFX 平台，Maven 会自动选用 `mac-aarch64` 依赖。

### Debian / Ubuntu

```bash
sudo apt update
sudo apt install -y git openjdk-25-jdk maven
```

如果软件源中没有 `openjdk-25-jdk`（较老的发行版），请安装 [Temurin 25](https://adoptium.net/temurin/releases/?version=25)，并手动设置 `JAVA_HOME` 指向其安装目录。

## 3. 验证安装

```bash
java -version
mvn -version
```

- `java -version` 应显示 `openjdk version "25.x"`。
- `mvn -version` 应显示 `Apache Maven 3.9.x`，且其中的 **Java version 必须是 25**。

如果 Maven 显示的 Java 版本是 17 / 21，说明它没有使用 `JAVA_HOME`：检查环境变量，并重启终端与 IDE。Windows 可用 `where java`、macOS / Linux 可用 `which java` 确认实际使用的 JDK。

## 4. 可选：配置国内镜像加速依赖下载

在 `~/.m2/settings.xml`（Windows 为 `C:\Users\<你的用户名>\.m2\settings.xml`）中加入阿里云镜像：

```xml
<settings>
  <mirrors>
    <mirror>
      <id>aliyunmaven</id>
      <mirrorOf>central</mirrorOf>
      <name>阿里云公共仓库</name>
      <url>https://maven.aliyun.com/repository/central</url>
    </mirror>
  </mirrors>
</settings>
```

## 5. 配置 IDE

### Visual Studio Code（首选）

1. 安装扩展 **Extension Pack for Java**（已包含 Maven、调试、项目导入能力）。
2. 用 VS Code 打开仓库根目录（`pom.xml` 所在目录），等待状态栏的 Maven 导入完成。
3. 在设置中把 JDK 25 注册为运行时（路径请换成自己的实际安装路径）：

```json
{
  "java.configuration.runtimes": [
    {
      "name": "JavaSE-25",
      "path": "C:\\Program Files\\Java\\jdk-25",
      "default": true
    }
  ]
}
```

4. 调试配置：项目是模块化 JavaFX 应用，请使用模块形式的 main class。可在 `.vscode/launch.json` 中添加：

```json
{
  "type": "java",
  "name": "HomeworkChecker",
  "request": "launch",
  "mainClass": "com.xfty.homeworkchecker/com.xfty.homeworkchecker.Entry",
  "projectName": "homeworkChecker"
}
```

> `.vscode/` 已被 `.gitignore` 忽略，属于个人本地配置，不会提交到仓库。

### IntelliJ IDEA

1. `File → Open`，选择仓库根目录的 `pom.xml`，以 **Open as Project** 方式导入。
2. `File → Project Structure → Project SDK` 选择 JDK 25，`Language level` 设为 **25**。
3. `Settings → Editor → File Encodings` 全部设为 **UTF-8**。
4. 推荐通过右侧 Maven 面板运行：`homeworkChecker → Plugins → javafx → javafx:run`。

## 6. 首次构建与运行

在仓库根目录执行：

```bash
# 构建（跳过测试，与 CI 一致）
mvn -DskipTests clean package

# 运行（日常开发、调试请使用这一条）
mvn javafx:run
```

首次构建会下载 Maven 依赖，视网络情况通常需要几分钟，请耐心等待。

构建成功后主要产物：

- `target/classes/`：编译后的 class 文件；
- `target/homeworkChecker-<version>-shaded.jar`：包含全部依赖的 fat jar，当前版本对应 `target/homeworkChecker-1.7.0-rc1-shaded.jar`（版本号取自 `pom.xml`）。

> [!WARNING]
> `shaded.jar` 是提供给 `jpackage` 打包使用的，**不能**直接 `java -jar` 运行。主类 `Entry` 继承自 `Application`，在纯 classpath 下启动会报「缺少 JavaFX 运行时组件」。请使用 `mvn javafx:run` 启动。

首次启动会创建用户数据目录 `~/homeworkChecker/`（Windows 为 `C:\Users\<你的用户名>\homeworkChecker`），完成 5 步初始化向导后进入主界面。该目录位于仓库之外，不会被误提交。

运行测试：

```bash
mvn test
```

> 当前仓库尚未包含单元测试，命令会直接通过；如果您新增了测试，请放在 `src/test/java` 下。

## 下一步

环境就绪后，前往 [Git 工作流](./git-workflow.md)学习 Fork 仓库、切分支与发起 PR。遇到报错可先查[常见问题](./faq.md)。

---

[← 返回贡献者指南](../CONTRIBUTING.md) | [下一篇：Git 工作流 →](./git-workflow.md)
