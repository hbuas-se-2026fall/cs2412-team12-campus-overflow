# v1.1-auth 变更说明（答辩后补充）

> 时间：2026-12-09｜基线：`v1.0-final`（答辩版本）｜新版本：`v1.1-auth`

## 为什么有这个版本

`v1.0-final` 是答辩冻结版本，当时 US-02（登录会话）未实现，前端用"自动创建演示账号"绕过登录。
答辩后按需求补齐登录与注册，用 `v1.1-auth` 替代旧行为。

## 改了什么

| 层 | 变更 |
|---|---|
| 后端 | `POST /api/v1/auth/login`（邮箱+密码换 JWT，HS256，2h）、`GET /api/v1/auth/me` |
| 后端 | 错误码 `AUTH_INVALID_CREDENTIALS`(401)、`AUTH_ACCOUNT_NOT_ACTIVE`(403)、`AUTH_UNAUTHORIZED`(401) |
| 前端 | 新增 `/login`、`/register`；注册后自动验证并登录；路由守卫；退出登录 |
| 前端 | **删除** `ensureSession()` 自动演示账号逻辑（`sessionStore`、`AppShell`） |
| 契约 | `docs/api/openapi.yaml` 增加 auth 路径、`LoginRequest`/`LoginResponse`、`bearerAuth` |
| 测试 | 新增 `AuthApplicationServiceTest`(7)、`AuthApiIntegrationTest`(5)；E2E 改为"注册登录后注入会话" |

## 影响

- 打开前端不再自动登录，必须先注册/登录；
- `README` 4.6 节与 API 清单已同步；
- D1 演示文稿、D2 总结报告是**答辩当时的快照**，其中"US-02 未实现"的表述已过时；
  如需重新提交材料，请以本说明为准或重新生成 D1/D2。

## 验证

```text
mvn verify   → BUILD SUCCESS（Checkstyle 0、覆盖率门禁通过）
pnpm e2e     → 2 passed
CI（main）   → backend / frontend / images / deploy 全绿（run 48277112213）
```

## 补丁：票数下限 0（INV-V-05）

答辩排练时发现：票数从 0 被踩一次会显示 −1。修复内容：

- 新增不变式 `INV-V-05`：展示票数 = `max(0, 赞成 − 反对)`；
- 投票/改票/撤票后不再对投影做加减，而是按 `vote` 表**重算**，避免"夹紧到 0 后再撤销导致漂移"；
- `Question` / `Answer` 增加 `recountVoteCount`，`applyVoteProjection` 同样夹到 0；
- `VoteRepository.scoreOf` + `SpringDataVoteRepository` 计数；
- 迁移 `V3__clamp_vote_count.sql` 把历史负值夹到 0；
- 测试：单测新增 `downvoteAtZeroKeepsNonNegative`，改票用例期望改为 0，`Sprint3ApiIntegrationTest` 断言同步。

实测：0 → 踩 → 仍为 0；0 → 赞 → 1；撤票 → 0。

