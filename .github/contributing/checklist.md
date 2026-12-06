# PR 检查清单

[← 返回贡献者指南](../CONTRIBUTING.md)

发起 Pull Request 前，请逐项确认：

- [ ] 分支从最新的 `develop` 切出，PR 的 base 分支是 **`develop`**
- [ ] 没有向 `master` 提交或推送任何内容
- [ ] 改动聚焦，未包含无关的格式化 / 重构
- [ ] 新增或修改的代码带有中文注释
- [ ] 本地 `mvn -DskipTests clean package` 构建通过
- [ ] 未提交 `target/`、`.build/`、`package/`、IDE 配置、jmods、密钥等文件
- [ ] PR 描述说明了改动目的、验证方式，并关联相关 Issue
- [ ] UI 改动附有截图或录屏

> 任一关于 `master` / `develop` 的疑问，请回看[分支模型](./branch-model.md)。

## 需要帮助？

- 提交 [Issue](https://github.com/XFTY/HomeworkChecker/issues) 反馈问题或讨论方案；
- 在 Pull Request 中直接 @ 维护者；
- 环境与报错问题可先查[常见问题](./faq.md)。

提交贡献即表示您同意您的代码以本项目的 [Apache License 2.0](../../LICENSE) 协议发布。

---

[← 返回贡献者指南](../CONTRIBUTING.md) | [上一篇：常见问题](./faq.md)
