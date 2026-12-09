import { useState } from 'react';
import { Alert, Button, Card, Form, Input, Typography } from 'antd';
import { Link, Navigate, useNavigate } from 'react-router-dom';

import { authErrorMessage, login, register, verifyEmail } from '@/features/auth/api';
import { useSessionStore } from '@/shared/store/sessionStore';

interface RegisterForm {
  email: string;
  nickname: string;
  password: string;
  confirm: string;
}

/**
 * 注册页（US-01 + US-02）：
 * 注册 → 开发环境直接模拟邮箱验证 → 自动登录 → 进入问题列表。
 *
 * <p>真实环境里第二步应当由用户点击邮件链接完成；这里与后端
 * `POST /users/{id}/email-verification` 对齐，避免演示时卡在"收不到邮件"。</p>
 */
export function RegisterPage() {
  const user = useSessionStore((state) => state.user);
  const setSession = useSessionStore((state) => state.setSession);
  const navigate = useNavigate();
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  if (user) {
    return <Navigate to="/questions" replace />;
  }

  const onFinish = async (values: RegisterForm): Promise<void> => {
    setSubmitting(true);
    setError(null);
    try {
      const email = values.email.trim();
      const created = await register(email, values.nickname.trim(), values.password);
      await verifyEmail(created.id);
      const result = await login(email, values.password);
      setSession(
        { id: result.user.id, nickname: result.user.nickname, email: result.user.email },
        result.token,
      );
      navigate('/questions', { replace: true });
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
        padding: '32px 0',
      }}
    >
      <Card style={{ width: 460, boxShadow: '0 8px 24px rgba(31,35,40,.08)' }}>
        <Typography.Title level={3} style={{ marginBottom: 4 }}>
          注册 CampusOverflow
        </Typography.Title>
        <Typography.Paragraph type="secondary">
          使用学校邮箱注册；演示环境会自动完成邮箱验证
        </Typography.Paragraph>

        {error ? (
          <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} />
        ) : null}

        <Form<RegisterForm> layout="vertical" onFinish={onFinish} requiredMark={false}>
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
            label="昵称"
            name="nickname"
            rules={[
              { required: true, message: '请输入昵称' },
              { min: 2, max: 20, message: '昵称 2–20 个字符' },
            ]}
          >
            <Input size="large" placeholder="例如：陶同学" />
          </Form.Item>
          <Form.Item
            label="密码"
            name="password"
            rules={[
              { required: true, message: '请输入密码' },
              { min: 8, message: '密码至少 8 位' },
              {
                pattern: /^(?=.*[A-Za-z])(?=.*\d).+$/,
                message: '密码需同时包含字母与数字',
              },
            ]}
          >
            <Input.Password
              size="large"
              placeholder="至少 8 位，含字母与数字"
              autoComplete="new-password"
            />
          </Form.Item>
          <Form.Item
            label="确认密码"
            name="confirm"
            dependencies={['password']}
            rules={[
              { required: true, message: '请再次输入密码' },
              ({ getFieldValue }) => ({
                validator(_, value: string) {
                  if (!value || getFieldValue('password') === value) {
                    return Promise.resolve();
                  }
                  return Promise.reject(new Error('两次输入的密码不一致'));
                },
              }),
            ]}
          >
            <Input.Password size="large" placeholder="再输一次" autoComplete="new-password" />
          </Form.Item>
          <Button type="primary" htmlType="submit" size="large" block loading={submitting}>
            注册并登录
          </Button>
        </Form>

        <div style={{ marginTop: 16, textAlign: 'center' }}>
          <Typography.Text type="secondary">已经有账号？</Typography.Text>{' '}
          <Link to="/login">去登录</Link>
        </div>
      </Card>
    </div>
  );
}
