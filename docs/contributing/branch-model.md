# 分支模型

[← 返回贡献者指南](../../CONTRIBUTING.md)

本页说明项目的分支划分与合并约定，开始开发前建议先阅读。

## 分支层级

| 分支 | 用途 | 谁可以写入 |
| --- | --- | --- |
| `master` | 发布分支，对应正式版 / 预发布版 | 仅维护者（从 `develop` 合并） |
| `develop` | 集成分支，所有贡献的汇合处 | 维护者通过 Pull Request 合并 |
| `feat/*`、`fix/*`、`docs/*` 等 | 您自己的功能分支 | 您本人 |

```mermaid
flowchart LR
    F["你的功能分支<br/>feat/xxx"] -->|"Pull Request<br/>base = develop"| D["上游 develop<br/>集成分支"]
    D -->|"发布时由维护者合并"| M["master<br/>发布分支"]
    D -.->|"fetch / merge 保持同步"| F
```

## 分支约定

1. `master` 不接受本地或 Fork 上的直接提交与推送。
2. 外部贡献者的 Pull Request 目标分支为 `develop`；发往 `master` 的 PR 会被直接关闭。`master` 只接受维护者从 `develop` 发起的发布合并。
3. 每项功能从最新的 `develop` 切出独立分支开发，完成后通过 PR 合并回 `develop`。
4. `master` 由维护者在发布时从 `develop` 更新，功能分支不直接合并进 `master`。
5. Pull Request 提交后会自动运行 CI（Linux / Windows / macOS 三平台编译与打包），检查全部通过后才能合并。

> 说明：`master` 上的提交对应发布版本。改动经由 `develop` 汇总和审查后，再由维护者合并到 `master`。

## 分支流向

功能分支 → PR 到 `develop` → 发布时由维护者合并到 `master`。

## 下一步

- 尚未配置开发环境：参见[环境配置](./environment-setup.md)。
- 已能构建运行：参见 [Git 工作流](./git-workflow.md)了解 Fork 与提交流程。

---

[← 返回贡献者指南](../../CONTRIBUTING.md) | [下一篇：环境配置 →](./environment-setup.md)
