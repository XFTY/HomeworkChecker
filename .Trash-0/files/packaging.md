# 本地打包（可选）

[← 返回贡献者指南](../CONTRIBUTING.md)

普通贡献者无需打包：Windows 与 macOS 安装包由 GitHub Actions 生成，不支持本地交叉编译。

Linux `.deb` 可在本地构建，用于验证安装包改动。

## 前置条件

- 已完成[环境配置](./environment-setup.md)，本机 `mvn -version` 显示 JDK 25；
- 安装 `fakeroot`、`unzip`（`dpkg-deb` 由 `dpkg` 提供）；
- 下载与 `pom.xml` 中 `<javafx.version>` 一致的 JavaFX jmods。

## 构建步骤

```bash
sudo apt install -y fakeroot dpkg unzip

# 版本号需与 pom.xml 的 <javafx.version> 一致，当前为 25.0.1
curl -LO https://download2.gluonhq.com/openjfx/25.0.1/openjfx-25.0.1_linux-x64_bin-jmods.zip
unzip openjfx-25.0.1_linux-x64_bin-jmods.zip

./build-deb.sh
```

产物位于 `package/` 目录。

`build-deb.sh` 会自动探测仓库根目录下的 `javafx-jmods-*`；该目录体积很大，请勿提交。如需长期忽略，可在 `.git/info/exclude` 中添加 `javafx-jmods-*/`（不要修改仓库的 `.gitignore`）。

> 打包前建议先在本地跑通构建与启动，参见[环境配置](./environment-setup.md)。

---

[← 返回贡献者指南](../CONTRIBUTING.md) | [下一篇：常见问题 →](./faq.md)
