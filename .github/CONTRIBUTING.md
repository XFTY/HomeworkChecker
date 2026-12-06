# 贡献者指南

首先，再次感谢您打算对项目做出贡献！

> [!IMPORTANT]
> **禁止向 `master` 分支提交任何改动，也不要向 `master` 发起 Pull Request。**
> `master` 是发布分支，只接受维护者从 `develop` 合并；所有贡献都必须推送到你自己的功能分支，再以 **`develop`** 为目标分支发起 Pull Request。

## 文档导航

| 文档 | 内容 | 建议阅读时机 |
| --- | --- | --- |
| [分支模型](./contributing/branch-model.md) | `master` / `develop` / 功能分支的职责与硬性规则 | **动手前必读** |
| [环境配置与首次运行](./contributing/environment-setup.md) | 系统与工具要求、JDK 25 + Maven 安装、IDE 配置、构建与运行 | 第一次参与开发 |
| [Git 工作流](./contributing/git-workflow.md) | Fork、克隆、关联上游、切分支、提交、发起 PR、同步上游 | 准备提交代码 |
| [本地打包](./contributing/packaging/README.md) | 按操作系统选择 Windows / macOS / Linux 打包方式 | 验证打包改动（可选） |
| [常见问题](./contributing/faq.md) | 环境、构建、启动、分支操作的高频报错 | 遇到问题时 |
| [PR 检查清单](./contributing/checklist.md) | 发起 PR 前的自查项与求助方式 | 发起 PR 前 |

推荐阅读顺序：**分支模型 → 环境配置与首次运行 → Git 工作流 → PR 检查清单**。

## 快速开始

1. **先读[分支模型](./contributing/branch-model.md)**：`master` 禁止直接提交，所有改动只允许通过 PR 合并到 `develop`。
2. 按[环境配置与首次运行](./contributing/environment-setup.md)安装 JDK 25、Maven 3.9.x，并完成首次构建。
3. 按 [Git 工作流](./contributing/git-workflow.md)Fork 仓库，从 `develop` 切出功能分支。
4. 开发并提交后，向 `develop` 发起 Pull Request，并用 [PR 检查清单](./contributing/checklist.md)自查。

## 接受的贡献类型

[Issue](https://github.com/XFTY/HomeworkChecker/issues)：您可以根据提交表单创建 issue，反馈使用过程中遇到的 bug，也可以提出功能改进或新功能建议。  
[Pull Requests](https://github.com/XFTY/HomeworkChecker/pulls)：Fork 本仓库并为项目添加新功能（包括但不限于文档、代码），然后向 `develop` 分支发起 Pull Request，审核通过后您的代码会被合并进 `develop`。

## 分支速览

| 分支 | 用途 | 谁可以写入 |
| --- | --- | --- |
| `master` | 发布分支，对应正式版 / 预发布版 | 仅维护者（从 `develop` 合并） |
| `develop` | 集成分支，所有贡献的汇合处 | 维护者通过 Pull Request 合并 |
| `feat/*`、`fix/*`、`docs/*` 等 | 您自己的功能分支 | 您本人 |

一句话记住：**功能分支 → PR 到 `develop` → 维护者发布时合并到 `master`。** 完整规则与流程图见[分支模型](./contributing/branch-model.md)。

## 需要帮助？

- 提交 [Issue](https://github.com/XFTY/HomeworkChecker/issues) 反馈问题或讨论方案；
- 在 Pull Request 中直接 @ 维护者；
- 环境与报错问题可先查[常见问题](./contributing/faq.md)。

提交贡献即表示您同意您的代码以本项目的 [Apache License 2.0](../LICENSE) 协议发布。
