import axios from 'axios';

import { AppApiError } from '@/api/http';
import type { ErrorResponse } from '@/api/generated';

export interface AuthUser {
  id: string;
  nickname: string;
  email: string;
}

export interface LoginResult {
  token: string;
  expiresAt: string;
  user: AuthUser;
}

/** 把 axios 错误统一翻译成 {@link AppApiError}，页面只处理 code/message。 */
function toAppError(error: unknown): AppApiError {
  if (axios.isAxiosError(error) && error.response) {
    const body = error.response.data as Partial<ErrorResponse> | undefined;
    return new AppApiError({
      code: body?.code ?? `HTTP_${error.response.status}`,
      message: body?.message ?? '请求失败',
      status: error.response.status,
      traceId: body?.traceId ?? undefined,
      details: body?.details,
    });
  }
  return new AppApiError({
    code: 'NETWORK_ERROR',
    message: '网络异常，请确认后端已启动',
    status: 0,
  });
}

export async function login(email: string, password: string): Promise<LoginResult> {
  try {
    const { data } = await axios.post<LoginResult>('/api/v1/auth/login', { email, password });
    return data;
  } catch (error) {
    throw toAppError(error);
  }
}

export async function fetchMe(token: string): Promise<AuthUser> {
  try {
    const { data } = await axios.get<AuthUser>('/api/v1/auth/me', {
      headers: { Authorization: `Bearer ${token}` },
    });
    return data;
  } catch (error) {
    throw toAppError(error);
  }
}

export async function register(
  email: string,
  nickname: string,
  password: string,
): Promise<AuthUser> {
  try {
    const { data } = await axios.post<AuthUser>('/api/v1/users', { email, nickname, password });
    return data;
  } catch (error) {
    throw toAppError(error);
  }
}

/** 开发环境没有真实邮件：注册后直接调用验证接口，模拟"点了邮件里的链接"。 */
export async function verifyEmail(userId: string): Promise<AuthUser> {
  try {
    const { data } = await axios.post<AuthUser>(`/api/v1/users/${userId}/email-verification`);
    return data;
  } catch (error) {
    throw toAppError(error);
  }
}

/** 把后端错误码翻译成用户能看懂的话。 */
export function authErrorMessage(error: unknown): string {
  if (error instanceof AppApiError) {
    switch (error.code) {
      case 'AUTH_INVALID_CREDENTIALS':
        return '邮箱或密码不正确';
      case 'AUTH_ACCOUNT_NOT_ACTIVE':
        return error.message || '账号未验证或已被禁用';
      case 'AUTH_UNAUTHORIZED':
        return '登录已失效，请重新登录';
      case 'INV-U-01':
        return '该邮箱已注册，请直接登录';
      case 'INV-U-03':
        return '密码至少 8 位，且同时包含字母与数字';
      default:
        return error.message;
    }
  }
  return error instanceof Error ? error.message : '操作失败，请稍后再试';
}
