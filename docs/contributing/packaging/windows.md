# 在 Windows 上打包

[← 本地打包](./README.md) | [贡献者指南](../../../CONTRIBUTING.md)

> 说明：正式 `.exe` 由 [`build-windows-exe.yml`](../../../.github/workflows/build-windows-exe.yml)在 `windows-latest` 上自动构建，贡献者不需要提供。本页仅用于在本地验证 Windows 打包相关改动。

## 前置条件

- Windows 10 / 11（x64）；
- JDK 25 **x64**（需包含 `jpackage`、`jlink`）；
- Maven 3.9.x；
- Git Bash（Git for Windows 自带）；
- NSIS（生成 `.exe` 安装程序）；
- 与 `pom.xml` 中 `<javafx.version>` 一致的 **windows-x64** JavaFX jmods。

## 步骤

### 1. 确认工具链

在 Git Bash 中执行：

```bash
java -version
mvn -version
jpackage --version
```

三者都应正常工作，且 Java 为 64 位 JDK 25。

### 2. 安装 NSIS

以管理员身份打开 PowerShell：

```powershell
choco install nsis --no-progress -y
```

没有 Chocolatey 时，可从 [NSIS 官网](https://nsis.sourceforge.io/Download)下载安装。安装完成后确认：

```bash
ls "/c/Program Files (x86)/NSIS/makensis.exe"
```

### 3. 下载 JavaFX jmods

在 PowerShell 中执行（自动读取 `pom.xml` 的 JavaFX 版本）：

```powershell
$jfx = (Select-String -Path pom.xml -Pattern '<javafx.version>([^<]+)</javafx.version>').Matches[0].Groups[1].Value
Invoke-WebRequest -Uri "https://download2.gluonhq.com/openjfx/${jfx}/openjfx-${jfx}_windows-x64_bin-jmods.zip" -OutFile javafx-jmods.zip
Expand-Archive -Path javafx-jmods.zip -DestinationPath . -Force
Test-Path "javafx-jmods-$jfx\javafx.controls.jmod"
```

最后应输出 `True`。`javafx-jmods-*` 目录体积较大，无需提交到 Git。

### 4. 构建 fat jar

回到 Git Bash，在仓库根目录执行：

```bash
VERSION="$(sed -n 's:.*<version>\(.*\)</version>.*:\1:p' pom.xml | head -1)"
APP_VERSION="${VERSION%%-*}"
JFX_VERSION="$(sed -n 's:.*<javafx.version>\(.*\)</javafx.version>.*:\1:p' pom.xml | head -1)"

mvn -q -Plinux-deb -DskipTests clean package
test -f "target/homeworkChecker-${VERSION}-shaded.jar"
```

> `-Plinux-deb` 这个 profile 名字是历史遗留，作用只是让 shaded jar **排除 JavaFX**。JavaFX 由 jmods 在 jpackage 运行时镜像中提供，避免原生库重复。Windows 打包同样使用它，与 CI 一致。

### 5. 生成 app-image

```bash
rm -rf .build/input .build/app-image
mkdir -p .build/input
cp "target/homeworkChecker-${VERSION}-shaded.jar" .build/input/

jpackage \
  --type app-image \
  --name HomeworkChecker \
  --dest .build/app-image \
  --input .build/input \
  --main-jar "homeworkChecker-${VERSION}-shaded.jar" \
  --main-class com.xfty.homeworkchecker.Entry \
  --module-path "javafx-jmods-${JFX_VERSION}" \
  --add-modules "java.se,jdk.unsupported,jdk.crypto.ec,jdk.charsets,jdk.zipfs,javafx.controls,javafx.fxml,javafx.web" \
  --java-options "--add-modules=javafx.controls,javafx.fxml,javafx.web" \
  --java-options "--enable-native-access=javafx.graphics,javafx.web" \
  --java-options "--add-opens=java.base/java.lang=ALL-UNNAMED" \
  --java-options "--add-opens=java.base/java.util=ALL-UNNAMED" \
  --java-options "--add-exports=javafx.graphics/com.sun.javafx.sg.prism=ALL-UNNAMED" \
  --java-options "--add-exports=javafx.web/com.sun.javafx.sg.prism.web=ALL-UNNAMED" \
  --icon launcher/logo.ico \
  --vendor XFTY \
  --app-version "$APP_VERSION"

test -f .build/app-image/HomeworkChecker/HomeworkChecker.exe
```

此时可运行 `.build/app-image/HomeworkChecker/HomeworkChecker.exe`，验证程序是否正常启动。

### 6. 准备 NSIS 输入文件

```bash
rm -rf InstallFiles
mkdir -p InstallFiles
cp -r .build/app-image/HomeworkChecker/. InstallFiles/
cp launcher/logo.ico InstallFiles/logo.ico
cp LICENSE InstallFiles/LICENSE
```

### 7. 生成 `.exe` 安装包

仓库中的 `.nsi` 写的是旧版本号，并用 `HomeworkCheckerLauncher.vbs` 作为快捷方式目标。CI 会生成临时副本，注入当前版本并把快捷方式改为 jpackage 生成的 `HomeworkChecker.exe`；本地按同样方式处理：

```bash
ORIG_VERSION="$(sed -n 's/^!define PRODUCT_VERSION "\(.*\)"/\1/p' Installer/HomeworkCheckerInstaller.nsi | head -1)"
VERSION_DWORD="${APP_VERSION}.0"          # NSIS 版本资源需要 4 段数字
ORIG_VERSION_ESC="${ORIG_VERSION//./\\.}" # 转义点号，避免被当作正则通配符

sed \
  -e "s/${ORIG_VERSION_ESC}/${VERSION}/g" \
  -e "s/^!define PRODUCT_VERSION_DWORD \".*\"/!define PRODUCT_VERSION_DWORD \"${VERSION_DWORD}\"/" \
  -e "s/HomeworkCheckerLauncher\.vbs/HomeworkChecker.exe/g" \
  Installer/HomeworkCheckerInstaller.nsi > HomeworkCheckerInstaller.local.nsi

"/c/Program Files (x86)/NSIS/makensis.exe" HomeworkCheckerInstaller.local.nsi
rm -f HomeworkCheckerInstaller.local.nsi
```

成功后会在仓库根目录得到 `HomeworkChecker-${VERSION}-Setup.exe`。

### 8. 统一产物名称

```bash
mkdir -p final
cp "HomeworkChecker-${VERSION}-Setup.exe" "final/HomeworkChecker-${VERSION}-Windows-x64.exe"
ls -lh final
```

`final/` 为本地输出目录，无需提交。

## 验证清单

- [ ] `.build/app-image/HomeworkChecker/HomeworkChecker.exe` 能启动应用；
- [ ] 安装包能完成安装，开始菜单/桌面快捷方式指向 `HomeworkChecker.exe`；
- [ ] 安装后能正常启动、卸载；
- [ ] 在虚拟机或测试机中测试，避免影响真实数据（用户数据位于 `%USERPROFILE%\homeworkChecker`）。

## 常见问题

| 现象 | 处理 |
| --- | --- |
| `jpackage: command not found` | JDK 25 未安装或 `%JAVA_HOME%\bin` 未加入 `Path`，重启终端后重试 |
| `makensis` 不存在 | 未安装 NSIS，或实际路径不是 `C:\Program Files (x86)\NSIS`，以实际路径为准 |
| 提示找不到 `javafx.controls.jmod` | jmods 未解压到仓库根目录，或版本与 `pom.xml` 不一致 |
| `jpackage` 报架构不匹配 | 使用了 32 位 JDK 或 ARM 版 JDK，需使用 x64 JDK 25 |
| NSIS 编译报错找不到 `InstallFiles` | 第 6 步未执行，或不在仓库根目录执行打包 |

## 对应工作流

完整逻辑见 [`build-windows-exe.yml`](../../../.github/workflows/build-windows-exe.yml)。

---

[← 本地打包](./README.md) | [macOS 打包 →](./macos.md)
