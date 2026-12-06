# 贡献者指南

感谢您关注并参与 HomeworkChecker 的开发。

> **分支约定**
>
> `master` 为发布分支，仅由维护者从 `develop` 发起合并；外部贡献者发往 `master` 的 Pull Request 会被直接关闭。贡献代码需推送到个人分支，并以 `develop` 为目标分支发起 Pull Request。
>
> Pull Request 提交后自动运行 CI（Linux / Windows / macOS 三平台编译与打包），检查未通过时无法合并。

## 文档导航

| 文档 | 内容 | 阅读时机 |
| --- | --- | --- |
| [分支模型](docs/contributing/branch-model.md) | `master` / `develop` / 功能分支的职责与合并约定 | 开始开发前 |
| [环境配置与首次运行](docs/contributing/environment-setup.md) | 系统与工具要求、JDK 25 + Maven 安装、IDE 配置、构建与运行 | 第一次参与开发 |
| [Git 工作流](docs/contributing/git-workflow.md) | Fork、克隆、关联上游、切分支、提交、发起 PR、同步上游 | 准备提交代码 |
| [PR 代码要求](docs/contributing/code-requirements.md) | 跨平台代码、最小改动原则、注释要求（含正反示例） | 动手写代码前 |
| [本地打包](docs/contributing/packaging/README.md) | 按操作系统选择 Windows / macOS / Linux 打包方式 | 验证打包改动（可选） |
| [常见问题](docs/contributing/faq.md) | 环境、构建、启动、分支操作的高频报错 | 遇到问题时 |
| [PR 检查清单](docs/contributing/checklist.md) | 发起 PR 前的自查项与求助方式 | 发起 PR 前 |

建议阅读顺序：分支模型 → 环境配置与首次运行 → Git 工作流 → PR 代码要求 → PR 检查清单。

## 快速开始

1. 阅读[分支模型](docs/contributing/branch-model.md)：`master` 不接受直接提交，改动通过 PR 合并到 `develop`。
2. 按[环境配置与首次运行](docs/contributing/environment-setup.md)安装 JDK 25、Maven 3.9.x，并完成首次构建。
3. 按 [Git 工作流](docs/contributing/git-workflow.md)Fork 仓库，从 `develop` 切出功能分支。
4. 按 [PR 代码要求](docs/contributing/code-requirements.md)编写代码：跨平台实现、一次 PR 只做一个功能、中文注释齐全。
5. 开发并提交后，向 `develop` 发起 Pull Request，并按 [PR 检查清单](docs/contributing/checklist.md)确认。

## 接受的贡献类型

[Issue](https://github.com/XFTY/HomeworkChecker/issues)：您可以根据提交表单创建 issue，反馈使用过程中遇到的 bug，也可以提出功能改进或新功能建议。  
[Pull Requests](https://github.com/XFTY/HomeworkChecker/pulls)：Fork 本仓库并为项目添加新功能（包括但不限于文档、代码），然后向 `develop` 分支发起 Pull Request，审核通过后您的代码会合并进 `develop`。

## 分支速览

| 分支 | 用途 | 谁可以写入 |
| --- | --- | --- |
| `master` | 发布分支，对应正式版 / 预发布版 | 仅维护者（从 `develop` 合并） |
| `develop` | 集成分支，所有贡献的汇合处 | 维护者通过 Pull Request 合并 |
| `feat/*`、`fix/*`、`docs/*` 等 | 您自己的功能分支 | 您本人 |

分支流向：功能分支 → PR 到 `develop` → 发布时由维护者合并到 `master`。完整规则与流程图见[分支模型](docs/contributing/branch-model.md)。

## 需要帮助？

- 提交 [Issue](https://github.com/XFTY/HomeworkChecker/issues) 反馈问题或讨论方案；
- 在 Pull Request 中直接 @ 维护者；
- 环境与报错问题可先查阅[常见问题](docs/contributing/faq.md)。

提交贡献即表示您同意您的代码以本项目的 [Apache License 2.0](LICENSE) 协议发布。
