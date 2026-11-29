使用简体中文回答。

`SUM.md` 是项目架构：做规划前先读取，改动项目结构后更新。

善用 codegraph MCP 工具（存在 `.codegraph/` 时优先于 grep/read，可大幅省时）。

**强制写注释**：所有新增/修改的代码都要写中文注释（类与方法用 Javadoc，关键逻辑加行内注释，魔法数字标注含义）。此条优先级高于「不要加注释」的通用默认规则。

## 编码准则

1. **先思考再动手**：显式说明假设；有歧义先提问，不擅自选择；有更简方案就提出；不清楚就停下问。
2. **简单优先**：只写解决问题的最少代码；不做未被要求的特性、抽象、配置或冗余容错。
3. **外科手术式改动**：只碰必须改的；不顺手"改进"无关代码/注释/格式；匹配现有风格；只清理自己改动产生的孤儿代码，不动既有死代码。
4. **目标驱动**：把任务转成可验证目标；多步任务先列计划（步骤 → 验证），循环到验证通过为止。

<!-- CODEGRAPH_START -->
## CodeGraph

In repositories indexed by CodeGraph (a `.codegraph/` directory exists at the repo root), reach for it BEFORE grep/find or reading files when you need to understand or locate code:

- **MCP tool** (when available): `codegraph_explore` answers most code questions in one call — the relevant symbols' verbatim source plus the call paths between them, including dynamic-dispatch hops grep can't follow. Name a file or symbol in the query to read its current line-numbered source. If it's listed but deferred, load it by name via tool search.
- **Shell** (always works): `codegraph explore "<symbol names or question>"` prints the same output.

If there is no `.codegraph/` directory, skip CodeGraph entirely — indexing is the user's decision.
<!-- CODEGRAPH_END -->
