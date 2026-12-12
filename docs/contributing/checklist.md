# PR 检查清单

[← 返回贡献者指南](../../CONTRIBUTING.md)

发起 Pull Request 前，可逐项确认。以下项目同时以勾选项的形式出现在 PR 描述模板中（`.github/pull_request_template.md`），在网页上发起 PR 时直接在描述里勾选即可，无需另行填写。

- [ ] 分支从最新的 `develop` 切出，PR 的 base 分支是 `develop`
- [ ] 没有向 `master` 提交或推送任何内容
- [ ] 一次 PR 只对应**一个**功能，未混装多个功能或无关的格式化 / 重构（见[最小改动原则](./code-requirements.md#最小改动原则)）
- [ ] 未写死 `cmd` / PowerShell / bash 命令；确需调用时已按平台分支，且处理了不支持的平台（见[跨平台代码](./code-requirements.md#跨平台代码)）
- [ ] 新增或修改的代码带有中文注释，含 AI 工具生成的部分（见[注释要求](./code-requirements.md#注释要求)）
- [ ] 本地 `mvn -DskipTests clean package` 构建通过
- [ ] 未提交 `target/`、`.build/`、`package/`、IDE 配置、jmods、密钥等文件
- [ ] PR 描述说明了改动目的、验证方式，并关联相关 Issue
- [ ] UI 改动附有截图或录屏

> 关于 `master` / `develop` 的说明见[分支模型](./branch-model.md)；代码要求见 [PR 代码要求](./code-requirements.md)。

## 需要帮助？

- 通过 [Issue](https://github.com/XFTY/HomeworkChecker/issues) 反馈问题或讨论方案；
- 在 Pull Request 中直接 @ 维护者；
- 环境与报错问题可先查阅[常见问题](./faq.md)。

提交贡献即表示您同意您的代码以本项目的 [Apache License 2.0](../../LICENSE) 协议发布。

---

[← 返回贡献者指南](../../CONTRIBUTING.md) | [上一篇：常见问题](./faq.md)
