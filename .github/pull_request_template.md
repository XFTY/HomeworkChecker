<!--
标题格式：<type>: <中文摘要>
type 与分支前缀一致：feat / fix / docs / refactor / chore
示例：feat: 支持把卡片导出为图片
-->

## 关联 Issue

<!-- 无关联 Issue 时填写「无」；有关联时用 Closes #123，合并后自动关闭 -->

## 改动目的

<!--
说明本次改动解决的问题或新增的能力，以及改动背景。
方案如需取舍，可注明在哪个 Issue 中讨论过。
-->

## 改动内容

<!--
逐条列出改动。一个 PR 对应一个功能，与本功能无关的改动拆到其他 PR。
-->

## 验证方式

- [ ] 本地 `mvn -DskipTests clean package` 构建通过
- [ ] 已验证平台（勾选实际运行过的）：
  - [ ] Linux
  - [ ] Windows
  - [ ] macOS
- [ ] UI 改动已附截图或录屏（无 UI 改动可跳过）

<!-- 未验证的平台一并注明，便于评审时复核。 -->

## 自查清单

- [ ] 分支基于最新的 `develop`，PR 的 base 分支为 `develop`，未向 `master` 提交或推送任何内容
- [ ] 未写死 `cmd` / PowerShell / bash 命令；确需调用时已按 `System.getProperty("os.name")` 分支，并处理了不支持的平台（见[跨平台代码](https://github.com/XFTY/HomeworkChecker/blob/develop/docs/contributing/code-requirements.md#跨平台代码)）
- [ ] 新增或修改的代码带中文注释，包括 AI 工具生成的部分（见[注释要求](https://github.com/XFTY/HomeworkChecker/blob/develop/docs/contributing/code-requirements.md#注释要求)）
- [ ] 一次 PR 只对应一个功能，未混入无关的格式化、重构或依赖升级（见[最小改动原则](https://github.com/XFTY/HomeworkChecker/blob/develop/docs/contributing/code-requirements.md#最小改动原则)）
- [ ] 未提交 `target/`、`.build/`、`package/`、IDE 配置、`javafx-jmods-*`、密钥等文件
- [ ] 涉及项目结构时，已同步更新 `SUM.md`

<!-- 以上检查项与 https://github.com/XFTY/HomeworkChecker/blob/develop/docs/contributing/checklist.md 一致。 -->
