# D5 Git / GitHub 协作报告

> 仓库：<https://github.com/hbuas-se-2026fall/cs2412-team12-campus-overflow>
> 最终标签：`v1.0-final`｜统计时间：2026-12-07｜数据源：`git log` + GitHub API

---

## 一、仓库基本信息

| 项 | 值 |
|---|---|
| 仓库地址 | https://github.com/hbuas-se-2026fall/cs2412-team12-campus-overflow |
| 最终标签 | v1.0-final（main） |
| 总提交数（不含合并） | 58 |
| 已合并 PR | 11（#1–#10、#19） |
| 关闭的 Issue | 8（#11–#18，Lab 1 看板卡片，交付后关闭） |
| 贡献者 | 5 人（另有 2 条历史提交使用了旧 git 身份，见注） |
| 代码规模 | Java 4,691 行（main）+ 2,419 行（test）；TS/TSX 2,409 行 |

> 注：`thf <2735514862@qq.com>` 与 `unknown` 是早期未设置 `user.name` 的提交，按邮箱归属到陶浩峰（5 条）与刘铭洋/倪昊宇（各 1 条），已在统计中合并。

---

## 二、分支策略

采用 **GitHub Flow**：

```
main ──●────────●────────●────────●────────●──►
        \      /  \      /  \      /  \      /
         feature/lab4  feature/lab5  feature/lab6  feature/lab7  feature/lab8
```

| 分支 | 用途 | 生命周期 |
|---|---|---|
| `main` | 可演示、可部署的稳定分支 | 长期 |
| `feature/labN-*` | 每个 Lab/Sprint 的功能分支 | 合并后删除 |
| `fix/*`、`docs/*` | 缺陷与文档小改 | 合并后删除 |

命名示例：`feature/lab5-frontend`、`feature/lab6-sprint3`、`fix/ci-secrets-if`、`docs/lab1-kanban`。

---

## 三、提交规范

采用 **Conventional Commits**，正文说明"为什么"，并尽量关联 Issue：

```
feat(qa): 投票聚合与投票/改票/撤票接口（INV-V-01~04）
feat(reputation): 事件驱动的声誉持久化与查询接口（US-11/12）
test(qa): 补齐问答应用层与值对象测试（ArgumentCaptor 验证事件）
fix(ci): 修复工作流启动失败（Secrets 不能用于 if）
docs(lab8): 回填 CI 真实运行记录、镜像 digest 与真实 MySQL 测试说明
```

真实分布（`git log --oneline`）：

| 类型 | 条数 | 示例 |
|---|---|---|
| feat | 21 | `feat(qa): 回答提交与采纳事件扩展` |
| test | 6 | `test(integration): Testcontainers 真实 MySQL 与 OpenAPI 契约测试` |
| docs | 12 | `docs(lab1): 补全团队看板` |
| ci | 4 | `ci(cd): 镜像构建推送 GHCR 与 SSH 部署 smoke test` |
| build / refactor | 5 | `build(quality): 接入 JaCoCo 聚合覆盖率与 Checkstyle 门禁` |
| 其他（Lab 1–3 文档） | 10 | `docs(ddd): Lab3 事件风暴产出` |

---

## 四、成员贡献统计

| 成员 | 提交数（不含合并） | PR 发起 | 参与 Review 的 PR | 有实质意见的 Review | 主要负责模块 |
|---|---|---|---|---|---|
| 倪昊宇（ennonhy） | 12 | 4（#1 #3 #4 #5） | 3 | 2（PR-03、PR-06 归档） | co-qa 领域/应用、ADR、答辩材料 |
| 陈玉豪（215cyh） | 12 | 2（#7 分支发起、#19 文档） | 3 | 2（PR-05 迁移、PR-06） | 迁移、标签、CI/CD、评审 |
| 刘铭洋（215lmy） | 8 | 1（#5 分支） | 3 | 2（PR-04 前端、PR-06） | 前端工程、评论、评审 |
| 陶浩峰（7WenL7） | 17 | 6（#2 #6 #8 #9 #10 #19） | 3 | 2（PR-05 声誉、PR-06） | 问答后端、E2E、监控 |
| 程靖轩（Cheng-7-28） | 9 | 0（以 commit 为主） | 3 | 2（PR-03、PR-06） | 身份、声誉、容器指标 |

> 说明：GitHub 的 "PR 发起人" 记录的是**点按钮的人**，不等于代码作者。代码归属以 `git shortlog` 为准，
> 评审意见以 `docs/review/` 的 5 份记录为准（GitHub 上的 inline review 较少，见 §7）。

---

## 五、Code Review 示例（2 个）

### 示例 1：PR #5 声誉模块（作者 程靖轩，评审 陶浩峰）

| 项 | 内容 |
|---|---|
| 问题 | 改判采纳时，旧作者的 +15 永远不扣；`AnswerAccepted` 只带 `previousAcceptedAnswerId`，声誉侧无法反查作者 |
| 意见 | 「事件就是跨模块 API，字段少了下游就没有信息。建议把 `previousAnswerAuthorId` 放进事件，监听器写 `ACCEPT_REVERSED(-15)` 冲正明细」 |
| 修改 | 事件扩为 6 字段；监听器增加冲正分支；`Sprint3ApiIntegrationTest` 断言 21 分与冲正路径 |
| 提交 | `0aeb241`、`92c5ca9` |

### 示例 2：PR #5 迁移（作者 陈玉豪，评审 刘铭洋）

| 项 | 内容 |
|---|---|
| 问题 | `ON DUPLICATE KEY UPDATE tag = tag` 列名歧义（MySQL 1052），迁移失败并留下半成品库 |
| 意见 | 「目标表此时必然为空，直接删掉这个子句；失败后的清理步骤要写进验证记录」 |
| 修改 | 删除子句；补"drop 半成品表 + 删 version=2 失败记录"的清理流程 |
| 提交 | `178bdca`、`6aad81b` |

---

## 六、提交时间分布

| 日期 | 提交数 | 对应阶段 |
|---|---|---|
| 2026-10-22 | 4 | Sprint 1：Backlog 与 DDD |
| 2026-10-26 | 6 | Sprint 1：建模产出 |
| 2026-11-03 | 4 | Sprint 1：后端骨架 |
| 2026-11-04 | 1 | Sprint 2 起始 |
| 2026-11-10 | 24 | Sprint 2 末 + Sprint 3 主体 |
| 2026-11-23 | 18 | Sprint 4：质量门禁与上线 |
| 2026-11-26 | 1 | 补看板 |

> 提交集中在两个时间点，说明"Sprint 内持续推进、阶段性集成"的特征；不是均匀分布，
> 答辩时应如实说明"每周站会 + 周末集成"的节奏。

---

## 七、协作问题复盘

**事件：CI 连续三次 0 Job 失败（11-23）**

- **现象**：合并 Lab 7 后，Actions 运行 `conclusion=failure`，但 `jobs=0`，看不到任何步骤。
- **排查**：先怀疑 YAML 语法（本地解析通过），再查运行 API 发现没有 check-run；对比发现工作流里写了
  `if: ${{ secrets.SONAR_TOKEN != '' }}`——GitHub 不允许在 `if` 中直接引用 `secrets`，整个工作流被判非法。
- **修复**：把 secrets 落到 job 级 `env`，再判断 `env.SONAR_TOKEN != ''`（PR #8）。
- **预防**：CI 配置改动先在分支上跑 PR（`pull_request` 触发），绿了再合并；此条已写入团队评审清单 §6。

**事件二：pnpm workspace 缺 `packages` 字段**

- **现象**：frontend Job 在 `pnpm install` 处失败：`packages field missing or empty`。
- **原因**：`pnpm-workspace.yaml` 只写了 `onlyBuiltDependencies`，没有 `packages`；本地 pnpm 12 容忍，CI 的 pnpm 9 不容忍。
- **修复**：补 `packages: ['.']`，并同时保留 pnpm 9/12 两种构建白名单键。
- **预防**：本地用与 CI 相同的主版本（pnpm 9）跑一次安装。
