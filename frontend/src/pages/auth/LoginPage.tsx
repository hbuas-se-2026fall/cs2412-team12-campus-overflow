import { useState } from 'react';
import { Alert, Button, Card, Form, Input, Typography } from 'antd';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';

import { authErrorMessage, login } from '@/features/auth/api';
import { useSessionStore } from '@/shared/store/sessionStore';

interface LoginForm {
  email: string;
  password: string;
}

/** 登录页（US-02）。 */
export function LoginPage() {
  const user = useSessionStore((state) => state.user);
  const setSession = useSessionStore((state) => state.setSession);
  const navigate = useNavigate();
  const location = useLocation();
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  if (user) {
    return <Navigate to="/questions" replace />;
  }

  const from = (location.state as { from?: string } | null)?.from ?? '/questions';

  const onFinish = async (values: LoginForm): Promise<void> => {
    setSubmitting(true);
    setError(null);
    try {
      const result = await login(values.email.trim(), values.password);
      setSession(
        { id: result.user.id, nickname: result.user.nickname, email: result.user.email },
        result.token,
      );
      navigate(from, { replace: true });
    } catch (err) {
      setError(authErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div
      style={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        background: '#f5f7fa',
      }}
    >
      <Card style={{ width: 420, boxShadow: '0 8px 24px rgba(31,35,40,.08)' }}>
        <Typography.Title level={3} style={{ marginBottom: 4 }}>
          CampusOverflow
        </Typography.Title>
        <Typography.Paragraph type="secondary">登录后即可提问、回答与投票</Typography.Paragraph>

        {error ? (
          <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} />
        ) : null}

        <Form<LoginForm> layout="vertical" onFinish={onFinish} requiredMark={false}>
          <Form.Item
            label="邮箱"
            name="email"
            rules={[
              { required: true, message: '请输入邮箱' },
              { type: 'email', message: '邮箱格式不正确' },
            ]}
          >
            <Input size="large" placeholder="you@hbuas.edu.cn" autoComplete="username" />
          </Form.Item>
          <Form.Item
            label="密码"
            name="password"
            rules={[{ required: true, message: '请输入密码' }]}
          >
            <Input.Password
              size="large"
              placeholder="至少 8 位，含字母与数字"
              autoComplete="current-password"
            />
          </Form.Item>
          <Button type="primary" htmlType="submit" size="large" block loading={submitting}>
            登录
          </Button>
        </Form>

        <div style={{ marginTop: 16, textAlign: 'center' }}>
          <Typography.Text type="secondary">还没有账号？</Typography.Text>{' '}
          <Link to="/register">去注册</Link>
        </div>
      </Card>
    </div>
  );
}
