# Git 工作流

[← 返回贡献者指南](../CONTRIBUTING.md)

本页覆盖从 Fork 到发起 Pull Request 的完整流程。

> 前置条件：已完成[环境配置](./environment-setup.md)（`mvn javafx:run` 能启动），并已阅读[分支模型](./branch-model.md)。
>
> 再次强调：**不能向 `master` 提交，PR 只能以 `develop` 为目标分支。**

## 1. Fork 仓库

1. 注册并登录 GitHub，确保本机已安装 Git、JDK 25 与 Maven 3.9.x。
2. 打开[项目主页](https://github.com/XFTY/HomeworkChecker)，点击右上角的 **Fork**。

   <img src="../image/how-to-fork.png" alt="GitHub 页面右上角的 Fork 按钮" width="600">

3. 在创建页面中：
   - **Owner** 选择您自己的账号；
   - **不要勾选 “Copy the master branch only”**。勾选后您的 Fork 只有 `master`，没有 `develop`，后续无法正常提交；
   - 点击 **Create fork**。

> Fork 只是把仓库复制到您的账号下。您没有上游仓库（`XFTY/HomeworkChecker`）的写权限，因此必须通过 Pull Request 贡献代码。

## 2. 克隆您的 Fork

把 `<你的用户名>` 替换为您的 GitHub 用户名：

```bash
git clone https://github.com/<你的用户名>/HomeworkChecker.git
cd HomeworkChecker
git remote -v
```

`git remote -v` 中的 `origin` 应指向 `https://github.com/<你的用户名>/HomeworkChecker.git`。

首次使用 Git 时，请先设置提交身份（建议只对本仓库设置，避免影响其他项目）：

```bash
git config user.name "你的名字"
git config user.email "你的邮箱"
```

## 3. 关联上游并切换到 develop

```bash
git remote add upstream https://github.com/XFTY/HomeworkChecker.git
git fetch upstream --prune
git switch develop
git branch --set-upstream-to=origin/develop develop
git branch --show-current
```

最后一条命令**必须输出 `develop`**。克隆后默认会检出 `master`，请立即切换，不要留在 `master` 上开发。

> 如果 `git remote add upstream` 提示 `remote upstream already exists`，说明之前已添加过，跳过该行即可。

如果提示 `develop` 不存在（例如 Fork 时误勾选了 “Copy the master branch only”，或 Fork 中的 `develop` 落后），从上游补建：

```bash
git fetch upstream develop
git switch -c develop --track upstream/develop
git push -u origin develop   # 可选：把 develop 同步到自己的 Fork
```

> 注意上面推送的是 `develop`，不是 `master`。

## 4. 创建功能分支

每次开发前，先让 `develop` 与上游同步，再切出功能分支：

```bash
git switch develop
git fetch upstream
git merge --ff-only upstream/develop   # 若提示无法快进，改用 git pull --rebase upstream develop
git switch -c feat/your-feature
```

分支命名建议：

| 前缀 | 用途 | 示例 |
| --- | --- | --- |
| `feat/` | 新功能 | `feat/card-export` |
| `fix/` | 修复 bug | `fix/lock-state` |
| `docs/` | 文档 | `docs/contributing` |
| `refactor/` | 重构（不改变行为） | `refactor/card-renderer` |
| `chore/` | 构建、依赖、杂项 | `chore/bump-javafx` |

## 5. 编码约定

- 所有新增 / 修改的代码都要写**中文注释**（类与方法用 Javadoc，关键逻辑加行内注释，魔法数字标注含义）。
- 只改与本次目标相关的代码，不要顺手格式化或“改进”无关文件。
- 涉及项目结构调整时，先阅读 `SUM.md`（项目架构说明），改动后同步更新。
- 提交信息格式为 `<type>: <中文摘要>`，`type` 与分支前缀一致（`feat` / `fix` / `docs` / `refactor` / `chore`）。

## 6. 提交并推送到您的 Fork

```bash
git status                 # 确认改动文件，不要包含构建产物
git add <文件1> <文件2>    # 建议显式添加，少用 git add .
git commit -m "feat: 简要说明本次改动"
git push -u origin feat/your-feature
```

提交前请确认：

- 没有提交 `target/`、`.build/`、`package/`、`logs/` 等构建产物；
- 没有提交 `.vscode/`、`.idea/` 等 IDE 个人配置；
- 没有提交 `javafx-jmods-*` 目录（体积很大，仅本地打包时需要）；
- 没有提交密钥、令牌、个人数据。

> **永远不要执行 `git push origin master`。** 如果已经误操作，请参考[常见问题](./faq.md)中的补救步骤。

## 7. 向上游 develop 发起 Pull Request

1. 打开下面的链接（把 `<你的用户名>`、`<分支名>` 换成实际值）：

   ```text
   https://github.com/XFTY/HomeworkChecker/compare/develop...<你的用户名>:HomeworkChecker:<分支名>?expand=1
   ```

2. 在页面上再次确认：
   - **base repository**：`XFTY/HomeworkChecker`
   - **base branch**：`develop`（不是 `master`）
   - **head repository**：您的 Fork
   - **compare branch**：您的功能分支
3. 填写标题与描述：改了什么、为什么改、如何验证、关联的 Issue（如 `Closes #123`），UI 改动请附截图。
4. 点击 **Create pull request**。
5. 等待 CI 与维护者审查。根据意见继续在**同一分支**提交并推送，PR 会自动更新，无需重新开 PR。

> PR 合并进 `develop` 后，维护者会在发布时统一把 `develop` 合并到 `master`。请不要自行操作 `master`。
>
> 发起 PR 前，建议先用 [PR 检查清单](./checklist.md)自查一遍。

## 8. 保持分支同步

定期同步上游，减少冲突：

```bash
git fetch upstream
git switch develop
git merge --ff-only upstream/develop
git push origin develop
```

如果功能分支落后于 `develop`，可变基：

```bash
git switch feat/your-feature
git rebase develop
git push --force-with-lease origin feat/your-feature
```

> 使用 `--force-with-lease` 而不是 `--force`；如果 PR 已进入审查，强制推送前请先在 PR 中说明。

## 下一步

- 提交 PR 前逐项核对 [PR 检查清单](./checklist.md)。
- 需要验证安装包改动？参见[本地打包](./packaging/README.md)（可选，正式产物由 GitHub Actions 生成）。
- 遇到报错？参见[常见问题](./faq.md)。

---

[← 返回贡献者指南](../CONTRIBUTING.md) | [下一篇：本地打包 →](./packaging/README.md)
