# 在 Linux 上打包

[← 本地打包](./README.md) | [贡献者指南](../../../CONTRIBUTING.md)

> 说明：正式 `.deb` 由 [`publish-master-debian.yml`](../../../.github/workflows/publish-master-debian.yml)在 `ubuntu-latest` 上调用仓库根目录的 [`build-deb.sh`](../../../build-deb.sh)自动构建，贡献者不需要提供。本页仅用于在本地验证 Linux 打包相关改动。

## 前置条件

- Debian / Ubuntu x64（需支持 Java 25）；
- JDK 25（含 `jpackage`、`jlink`）；
- Maven 3.9.x；
- `fakeroot`、`dpkg`（提供 `dpkg-deb`）、`unzip`；
- 与 `pom.xml` 中 `<javafx.version>` 一致的 **linux-x64** JavaFX jmods。

## 步骤

### 1. 安装构建依赖

```bash
sudo apt update
sudo apt install -y fakeroot dpkg unzip
java -version
mvn -version
jpackage --version
```

### 2. 下载 JavaFX jmods

```bash
VERSION="$(sed -n 's:.*<version>\(.*\)</version>.*:\1:p' pom.xml | head -1)"
JFX_VERSION="$(sed -n 's:.*<javafx.version>\(.*\)</javafx.version>.*:\1:p' pom.xml | head -1)"

curl -fSL --retry 3 --retry-delay 5 -o javafx-jmods.zip \
  "https://download2.gluonhq.com/openjfx/${JFX_VERSION}/openjfx-${JFX_VERSION}_linux-x64_bin-jmods.zip"
unzip -q javafx-jmods.zip -d .
test -f "javafx-jmods-${JFX_VERSION}/javafx.controls.jmod"
```

`build-deb.sh` 会自动探测仓库根目录下的 `javafx-jmods-*`；也可以用环境变量 `JAVAFX_JMODS` 指定路径。该目录体积较大，无需提交到 Git。

### 3. 执行打包脚本

```bash
chmod +x build-deb.sh
./build-deb.sh
```

脚本的内部流程与 CI 一致：

1. 读取 `pom.xml` 版本，拆分 `app-version` 与 Debian release；
2. `mvn -q -Plinux-deb -DskipTests clean package` 生成排除 JavaFX 的 shaded jar；
3. 检查 jar 中不含 JavaFX 原生库；
4. 定位 jmods，调用 `jpackage --type deb` 生成安装包；
5. 输出到 `package/`。

成功后 `package/` 下会出现 `.deb`，例如：

```text
package/homeworkchecker_1.7.0-rc1_amd64.deb
```

### 4. 可覆盖的打包参数

`build-deb.sh` 支持以下环境变量：

| 变量 | 默认值 | 作用 |
| --- | --- | --- |
| `JAVAFX_JMODS` | 自动探测 `javafx-jmods-*` | 指定 JavaFX jmods 路径 |
| `DEB_MAINTAINER` | `xfty@example.com` | Debian 包维护者 |
| `VENDOR` | `XFTY` | 供应商标识 |
| `PACKAGE_DEPS` | `fonts-noto-cjk` | 额外系统依赖 |

例如：

```bash
DEB_MAINTAINER="you@example.com" ./build-deb.sh
```

### 5. 验证安装包

```bash
dpkg-deb -I package/*.deb | head -20
sudo apt install ./package/*.deb
```

安装后从应用菜单的「教育 / Education」分类启动 HomeworkChecker。安装测试建议在虚拟机中进行，卸载命令：

```bash
sudo apt remove homeworkchecker
```

## 关于预发布版本号

`build-deb.sh` 会把 `1.7.0-rc1` 直接交给 jpackage，生成 `1.7.0-rc1`，其排序**高于**正式版 `1.7.0`。CI 在打包后会把 control 中的版本改写为 `1.7.0~rc1-1`（`~` 表示低于正式版）。

本地脚本不含这一步，因此本地产物适合功能验证；正式产物以 Actions 为准。

## 常见问题

| 现象 | 处理 |
| --- | --- |
| `jpackage: command not found` | JDK 25 未安装或未加入 `PATH` |
| 提示未找到 JavaFX jmods | 未解压到仓库根目录，或版本与 `pom.xml` 不一致；也可设置 `JAVAFX_JMODS` |
| `jpackage` 报缺少 `fakeroot` / `dpkg-deb` | 执行第 1 步安装依赖 |
| jar 中仍包含 JavaFX，脚本报错 | 确认使用脚本内置的 `-Plinux-deb`，不使用默认 profile |
| 安装后菜单中没有图标 | 检查 `--linux-menu-group` / `--linux-shortcut` 是否被修改；必要时在虚拟机重装验证 |

## 对应工作流与脚本

- 工作流：[`publish-master-debian.yml`](../../../.github/workflows/publish-master-debian.yml)
- 打包脚本：[`build-deb.sh`](../../../build-deb.sh)

---

[← macOS 打包](./macos.md) | [返回本地打包](./README.md)
