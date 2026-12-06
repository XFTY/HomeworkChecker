# 分支模型

[← 返回贡献者指南](../CONTRIBUTING.md)

这是参与本项目最重要的一页。**动手写代码之前，请先确认自己理解并遵守下面的规则。**

## 三个层级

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

## 必须遵守的规则

1. **永远不要**在本地或自己的 Fork 上向 `master` 执行 `git commit` / `git push`。
2. 每个 Pull Request 的 **base 分支必须是 `develop`**，目标为 `master` 的 PR 会被直接关闭。
3. 每个功能都从最新的 `develop` 切出独立分支开发，完成后 PR 回 `develop`。
4. 不要手动把功能分支合并进 `master`；`master` 的更新由维护者在发布时统一完成。

> [!CAUTION]
> `master` 是发布分支，上面的每次提交都对应一个对外发布的版本。直接向 `master` 提交会打乱发布节奏，也会让您的改动无法经过审查与 CI。

## 一句话记住

> **功能分支 → PR 到 `develop` → 维护者发布时合并到 `master`。**

## 下一步

- 还没配置开发环境？前往[环境配置](./environment-setup.md)。
- 已经能构建运行？前往 [Git 工作流](./git-workflow.md)学习 Fork 与提交流程。

---

[← 返回贡献者指南](../CONTRIBUTING.md) | [下一篇：环境配置 →](./environment-setup.md)
