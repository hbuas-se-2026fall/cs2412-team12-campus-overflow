import type { APIRequestContext, Page } from '@playwright/test';

/**
 * E2E 公共步骤：注册并登录一个新账号，再把会话写进 localStorage。
 *
 * <p>为什么要注入 localStorage：登录态由 zustand persist（`campus-overflow-session`）
 * 与 axios 令牌（`co.token`）两处组成，直接种进去比走 UI 登录快且稳定。</p>
 */
export async function loginAsNewUser(page: Page, request: APIRequestContext): Promise<void> {
  const suffix = Math.random().toString(36).slice(2, 8);
  const email = `e2e-${suffix}@hbuas.edu.cn`;
  const password = 'abc12345';
  const nickname = `E2E-${suffix}`;

  const registered = await request.post('/api/v1/users', {
    data: { email, nickname, password },
  });
  const created = (await registered.json()) as { id: string };
  await request.post(`/api/v1/users/${created.id}/email-verification`);
  const logged = await request.post('/api/v1/auth/login', { data: { email, password } });
  const session = (await logged.json()) as {
    token: string;
    user: { id: string; nickname: string; email: string };
  };

  await page.addInitScript(
    ([user, token]) => {
      window.localStorage.setItem(
        'campus-overflow-session',
        JSON.stringify({ state: { user, token }, version: 0 }),
      );
      window.localStorage.setItem('co.token', token as string);
    },
    [session.user, session.token],
  );
}
