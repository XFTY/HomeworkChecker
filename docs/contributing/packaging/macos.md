# 在 macOS 上打包

[← 本地打包](./README.md) | [贡献者指南](../../../CONTRIBUTING.md)

> 说明：正式 `.dmg` 由 [`publish-master-macos-apple.yml`](../../../.github/workflows/publish-master-macos-apple.yml)（Apple Silicon）和 [`publish-master-macos-intel.yml`](../../../.github/workflows/publish-master-macos-intel.yml)（Intel）自动构建，贡献者不需要提供。本页仅用于在本地验证 macOS 打包相关改动。

## 前置条件

- macOS 13+，且**本机架构与目标安装包一致**（`jpackage` 不能交叉打包）；
- JDK 25，架构与 Mac 一致（Apple Silicon 用 aarch64，Intel 用 x64）；
- Maven 3.9.x；
- Xcode Command Line Tools：`xcode-select --install`（提供 `sips`、`iconutil`、`codesign`）；
- Python 3.12（仅生成 DMG 时需要）；
- 与 `pom.xml` 中 `<javafx.version>` 一致的 JavaFX jmods。

## 步骤

### 1. 确认架构并选择 jmods 平台标识

```bash
uname -m    # arm64 = Apple Silicon，x86_64 = Intel
java -XshowSettings:properties -version 2>&1 | grep 'os.arch'
```

两者的架构应一致。随后设置变量：

```bash
case "$(uname -m)" in
  arm64)   JFX_PLATFORM="osx-aarch64"; CHIP_LABEL="Apple_Chip" ;;
  x86_64)  JFX_PLATFORM="osx-x64";     CHIP_LABEL="Intel_Chip" ;;
  *) echo "不支持的架构: $(uname -m)"; exit 1 ;;
esac
echo "jmods 平台: $JFX_PLATFORM，产物标识: $CHIP_LABEL"
```

### 2. 下载 JavaFX jmods

```bash
VERSION="$(sed -n 's:.*<version>\(.*\)</version>.*:\1:p' pom.xml | head -1)"
APP_VERSION="${VERSION%%-*}"
JFX_VERSION="$(sed -n 's:.*<javafx.version>\(.*\)</javafx.version>.*:\1:p' pom.xml | head -1)"

curl -fSL --retry 3 --retry-delay 5 -o javafx-jmods.zip \
  "https://download2.gluonhq.com/openjfx/${JFX_VERSION}/openjfx-${JFX_VERSION}_${JFX_PLATFORM}_bin-jmods.zip"
unzip -q javafx-jmods.zip -d .
test -f "javafx-jmods-${JFX_VERSION}/javafx.controls.jmod"
```

`javafx-jmods-*` 目录体积较大，无需提交到 Git。

### 3. 构建 fat jar

```bash
mvn -q -Plinux-deb -DskipTests clean package
test -f "target/homeworkChecker-${VERSION}-shaded.jar"
```

> `-Plinux-deb` 这个 profile 名字是历史遗留，作用只是让 shaded jar **排除 JavaFX**，由 jmods 在 jpackage 运行时镜像中提供，避免原生库重复。macOS 打包同样使用它，与 CI 一致。

### 4. 生成 `.icns` 图标

jpackage 在 macOS 上要求 `.icns` 图标，用 `sips` + `iconutil` 从 `launcher/logo.png` 生成：

```bash
ICONSET=".build/logo.iconset"
rm -rf "$ICONSET"
mkdir -p "$ICONSET"

for size in 16 32 128 256 512; do
  sips -z "$size" "$size" launcher/logo.png --out "$ICONSET/icon_${size}x${size}.png" >/dev/null
done
# Retina 所需的 @2x 尺寸
sips -z 32 32 launcher/logo.png --out "$ICONSET/icon_16x16@2x.png" >/dev/null
sips -z 64 64 launcher/logo.png --out "$ICONSET/icon_32x32@2x.png" >/dev/null
sips -z 256 256 launcher/logo.png --out "$ICONSET/icon_128x128@2x.png" >/dev/null
sips -z 512 512 launcher/logo.png --out "$ICONSET/icon_256x256@2x.png" >/dev/null
sips -z 1024 1024 launcher/logo.png --out "$ICONSET/icon_512x512@2x.png" >/dev/null

iconutil -c icns "$ICONSET" -o .build/logo.icns
test -f .build/logo.icns
```

### 5. 生成 `.app`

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
  --icon "$PWD/.build/logo.icns" \
  --vendor XFTY \
  --app-version "$APP_VERSION" \
  --mac-package-identifier com.xfty.homeworkchecker \
  --mac-package-name HomeworkChecker \
  --mac-app-category public.app-category.education

test -d .build/app-image/HomeworkChecker.app
open .build/app-image/HomeworkChecker.app
```

### 6. Ad-hoc 签名

未签名的应用在 Apple Silicon / Gatekeeper 下可能被判定为已损坏，CI 会做 ad-hoc 签名：

```bash
codesign --force --deep --sign - .build/app-image/HomeworkChecker.app
codesign --verify --deep --strict .build/app-image/HomeworkChecker.app
```

> ad-hoc 签名只适用于本地测试，不是分发签名，也不等于公证（notarization）。

### 7. 生成 `.dmg`（可选）

先安装 `dmgbuild`（CI 固定使用 2.0.0）：

```bash
python3 -m venv .venv-dmg
. .venv-dmg/bin/activate
python -m pip install --quiet --upgrade pip
python -m pip install --quiet 'dmgbuild==2.0.0' pillow
```

写一个最小的拖拽式布局配置：

```bash
mkdir -p .build final
cat > .build/dmg-settings.py <<'PY'
files = [defines["app_path"]]
symlinks = {"Applications": "/Applications"}
icon_locations = {
    "HomeworkChecker.app": (168, 232),
    "Applications": (492, 232),
}
window_rect = ((200, 140), (660, 420))
default_view = "icon-view"
icon_size = 112
PY
```

生成 DMG：

```bash
DMG_PATH="final/HomeworkChecker-${VERSION}-macOS-${CHIP_LABEL}.dmg"
dmgbuild -s .build/dmg-settings.py \
  -D app_path="$PWD/.build/app-image/HomeworkChecker.app" \
  "HomeworkChecker ${VERSION}" \
  "$DMG_PATH"

test -f "$DMG_PATH"
hdiutil imageinfo "$DMG_PATH" >/dev/null
ls -lh final
```

> CI 还会生成品牌渐变背景、箭头引导和精确图标坐标，完整脚本见对应工作流中的「Build DMG with dmgbuild」步骤。上面的配置只保留基本拖拽安装能力。

## 验证清单

- [ ] `open .build/app-image/HomeworkChecker.app` 能启动应用；
- [ ] `codesign --verify --deep --strict` 通过；
- [ ] 打开 DMG 后可将应用拖入「应用程序」并正常启动；
- [ ] 在测试机或虚拟机中测试，避免影响真实数据（用户数据位于 `~/homeworkChecker`）。

## 常见问题

| 现象 | 处理 |
| --- | --- |
| `sips: command not found` / `iconutil` 不可用 | 安装 Xcode Command Line Tools：`xcode-select --install` |
| 打出的包在另一台 Mac 上无法运行 | 架构不匹配：Apple Silicon 与 Intel 需分别打包 |
| 提示应用「已损坏」 | 确认已执行第 6 步 ad-hoc 签名；本地测试可对自建产物执行 `xattr -dr com.apple.quarantine <App路径>`（不用于分发） |
| `dmgbuild` 安装失败 | 确认 Python 3.12 可用，并在虚拟环境中安装 `dmgbuild==2.0.0` |
| 提示找不到 `javafx.controls.jmod` | jmods 平台标识或版本与 `pom.xml` 不一致 |

## 对应工作流

- Apple Silicon：[`publish-master-macos-apple.yml`](../../../.github/workflows/publish-master-macos-apple.yml)
- Intel：[`publish-master-macos-intel.yml`](../../../.github/workflows/publish-master-macos-intel.yml)

---

[← Windows 打包](./windows.md) | [Linux 打包 →](./linux.md)
