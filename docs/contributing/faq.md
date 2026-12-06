# 常见问题

[← 返回贡献者指南](../../CONTRIBUTING.md)

可以根据报错关键字查找；如仍未解决，可通过 [Issue](https://github.com/XFTY/HomeworkChecker/issues) 反馈。

## 编译报错 `invalid target release: 25` / `release version 25 not supported`

Maven 使用的 JDK 低于 25。执行 `mvn -version` 查看 Java 版本，按[环境配置](./environment-setup.md)修正 `JAVA_HOME` 后重启终端与 IDE。

## `mvn: command not found` / `'mvn' 不是内部或外部命令`

Maven 未安装或未加入 `Path`。检查 `MAVEN_HOME` 与 `Path` 后，重新打开终端。安装步骤见[环境配置](./environment-setup.md)。

## `./mvnw` 报找不到 `.mvn/wrapper/maven-wrapper.properties`

仓库当前未提交 Maven Wrapper 配置，`mvnw` 不可用。可使用本机安装的 Maven 3.9.x（`mvn`）。

## 依赖下载很慢或失败

可按[环境配置](./environment-setup.md)配置阿里云镜像；也可临时指定本地仓库：

```bash
mvn -Dmaven.repo.local=/path/to/repo clean package
```

## 启动时报「缺少 JavaFX 运行时组件」

`shaded.jar` 不应通过 `java -jar` 或 `java -cp` 启动，启动方式为 `mvn javafx:run`。原因见[环境配置](./environment-setup.md)中的构建说明。

## 控制台中文乱码

- Windows PowerShell 可先执行 `chcp 65001`；
- 设置 `MAVEN_OPTS=-Dfile.encoding=UTF-8`；
- 确认 IDEA 的 File Encodings 为 UTF-8。

## Linux 下 `mvn javafx:run` 报显示相关错误

JavaFX 需要图形环境。服务器 / WSL 无桌面时无法启动，需在带图形环境的系统中运行，或使用 X11 转发。

## Fork 里没有 `develop` 分支

在本地执行：

```bash
git fetch upstream develop
git switch -c develop --track upstream/develop
```

Fork 时保持 “Copy the master branch only” 未勾选。完整步骤见 [Git 工作流](./git-workflow.md)。

## 误将提交放在 master 上

可先保留改动，再让本地 `master` 与上游一致：

```bash
# 0) 确保已获取上游最新提交
git fetch upstream

# 1) 基于当前 master 新建功能分支，保留已有提交
git switch -c fix/move-off-master

# 2) 把本地 master 重置为上游 master（会丢弃 master 上的本地提交，确认改动已在新分支后执行）
git switch master
git reset --hard upstream/master

# 3) 回到功能分支继续开发，PR 目标选 develop
git switch fix/move-off-master
```

如果已经把改动推送到**自己 Fork** 的 `master`，可在重置后执行 `git push --force-with-lease origin master` 覆盖自己的远端分支（仅影响您的 Fork，不影响上游）。如果仅在本地提交且尚未推送，则无需推送 `master`。

分支规则见[分支模型](./branch-model.md)。

## 首次启动反复进入向导 / 数据异常

可先备份并重命名用户数据目录，以排除旧配置影响：

```bash
mv ~/homeworkChecker ~/homeworkChecker.bak
```

Windows 下对应 `C:\Users\<你的用户名>\homeworkChecker`，在文件资源管理器中重命名即可。

---

[← 返回贡献者指南](../../CONTRIBUTING.md) | [下一篇：PR 检查清单 →](./checklist.md)
